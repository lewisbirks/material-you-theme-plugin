/*
 * Fetches upstream Google Material Color Utilities Java sources and applies the mechanical package
 * and annotation transformations required for this plugin (requires Java 25+).
 *
 * Usage (from repository root):
 *   java scripts/SyncMaterialColorUtilities.java                  # Sync latest upstream default branch
 *   java scripts/SyncMaterialColorUtilities.java <ref>            # Sync specific SHA, tag, or branch
 *   java scripts/SyncMaterialColorUtilities.java --dry-run [ref]  # Preview without writing changes
 */

final String UPSTREAM_REPO = "https://github.com/material-foundation/material-color-utilities.git";
final String BASE_PACKAGE = "io.jenkins.plugins.theme.materialyou.mcu";
final List<String> PACKAGES = List.of(
        "blend", "contrast", "dislike", "dynamiccolor", "hct", "palettes", "scheme", "temperature", "utils");

final String PKG_ALT = String.join("|", PACKAGES);
final Pattern PACKAGE_DECL = Pattern.compile("^package\\s+(" + PKG_ALT + ");", Pattern.MULTILINE);
final Pattern INTERNAL_IMPORT = Pattern.compile("^import\\s+(static\\s+)?(" + PKG_ALT + ")\\.", Pattern.MULTILINE);
final Pattern ERRORPRONE_IMPORT =
        Pattern.compile("^import\\s+com\\.google\\.errorprone\\.annotations\\.\\w+;\\R", Pattern.MULTILINE);
final Pattern ERRORPRONE_LINE_ANN =
        Pattern.compile("^[ \\t]*@(CanIgnoreReturnValue|CheckReturnValue)\\s*\\R", Pattern.MULTILINE);
final Pattern ERRORPRONE_INLINE_ANN = Pattern.compile("@(CanIgnoreReturnValue|CheckReturnValue|Var)\\s+");
final Pattern SUSPICIOUS_IMPORT =
        Pattern.compile("^import\\s+(?:static\\s+)?((?:androidx|com\\.google)\\.[^;]+);", Pattern.MULTILINE);
final Pattern COMMIT_SHA_PATTERN = Pattern.compile("\\b[0-9a-f]{40}\\b");

boolean dryRun;
String ref;

void main(String[] args) throws Exception {
    for (String arg : args) {
        switch (arg) {
            case "--dry-run", "-n" -> dryRun = true;
            case "--help", "-h" -> {
                printUsage();
                return;
            }
            default -> {
                if (ref != null) {
                    System.err.println("Unexpected argument: " + arg);
                    printUsage();
                    System.exit(1);
                }
                ref = arg;
            }
        }
    }

    Path repoRoot = Path.of("").toAbsolutePath();
    Path mcuRoot = repoRoot.resolve("src/main/java/io/jenkins/plugins/theme/materialyou/mcu");
    Path noticesFile = repoRoot.resolve("THIRD_PARTY_NOTICES.md");
    Path packageInfoFile = mcuRoot.resolve("package-info.java");

    if (!Files.isRegularFile(repoRoot.resolve("pom.xml")) || !Files.isDirectory(mcuRoot)) {
        System.err.println("Run this script from the root of material-you-theme-plugin.");
        System.exit(1);
    }

    Path tempDir = Files.createTempDirectory("mcu-sync-");
    try {
        IO.println("Fetching " + UPSTREAM_REPO + (ref != null ? " (" + ref + ")" : " (default branch)") + "...");
        String commitSha = fetchUpstream(tempDir);
        IO.println("Resolved upstream commit: " + commitSha);

        Path upstreamJava = tempDir.resolve("java");
        if (!Files.isDirectory(upstreamJava)) {
            throw new IllegalStateException("Upstream repository does not contain a 'java' directory.");
        }

        int added = 0;
        int updated = 0;
        int unchanged = 0;
        int removed = 0;
        List<String> warnings = new ArrayList<>();

        for (String pkg : PACKAGES) {
            Path srcPkgDir = upstreamJava.resolve(pkg);
            if (!Files.isDirectory(srcPkgDir)) {
                warnings.add("Missing expected upstream package directory: java/" + pkg);
                continue;
            }

            Path dstPkgDir = mcuRoot.resolve(pkg);
            if (!dryRun) {
                Files.createDirectories(dstPkgDir);
            }

            Set<String> seenFiles = new HashSet<>();
            for (Path srcFile : listJavaFiles(srcPkgDir)) {
                String fileName = srcFile.getFileName().toString();
                seenFiles.add(fileName);

                String transformed = transformSource(Files.readString(srcFile, StandardCharsets.UTF_8));
                Matcher suspicious = SUSPICIOUS_IMPORT.matcher(transformed);
                while (suspicious.find()) {
                    warnings.add(pkg + "/" + fileName + ": unexpected import " + suspicious.group(1));
                }

                Path dstFile = dstPkgDir.resolve(fileName);
                if (!Files.exists(dstFile)) {
                    added++;
                    IO.println("  + " + pkg + "/" + fileName);
                    if (!dryRun) {
                        Files.writeString(dstFile, transformed, StandardCharsets.UTF_8);
                    }
                } else if (Files.readString(dstFile, StandardCharsets.UTF_8).equals(transformed)) {
                    unchanged++;
                } else {
                    updated++;
                    IO.println("  ~ " + pkg + "/" + fileName);
                    if (!dryRun) {
                        Files.writeString(dstFile, transformed, StandardCharsets.UTF_8);
                    }
                }
            }

            for (Path existingFile : listJavaFiles(dstPkgDir)) {
                if (!seenFiles.contains(existingFile.getFileName().toString())) {
                    removed++;
                    IO.println("  - " + pkg + "/" + existingFile.getFileName());
                    if (!dryRun) {
                        Files.delete(existingFile);
                    }
                }
            }
        }

        boolean noticesChanged = updateCommitSha(noticesFile, commitSha);
        boolean pkgInfoChanged = updateCommitSha(packageInfoFile, commitSha);

        IO.println("");
        IO.println((dryRun ? "[dry-run] " : "")
                + "Summary: %d added, %d updated, %d unchanged, %d removed"
                        .formatted(added, updated, unchanged, removed));
        if (noticesChanged || pkgInfoChanged) {
            IO.println((dryRun ? "[dry-run] Would update" : "Updated")
                    + " recorded commit SHA in THIRD_PARTY_NOTICES.md / mcu/package-info.java");
        }

        if (!warnings.isEmpty()) {
            IO.println("\nWarnings:");
            for (String w : warnings) {
                IO.println("  ! " + w);
            }
        }

        if (!dryRun && (added > 0 || updated > 0 || removed > 0)) {
            IO.println("\nNext step: run 'mvn verify' to verify compilation and golden CSS fixtures.");
        }
    } finally {
        deleteRecursively(tempDir);
    }
}

List<Path> listJavaFiles(Path dir) throws IOException {
    if (!Files.isDirectory(dir)) {
        return List.of();
    }
    try (Stream<Path> entries = Files.list(dir)) {
        return entries
                .filter(Files::isRegularFile)
                .filter(p -> p.getFileName().toString().endsWith(".java"))
                .sorted()
                .toList();
    }
}

String transformSource(String content) {
    String out = PACKAGE_DECL.matcher(content).replaceAll("package " + BASE_PACKAGE + ".$1;");
    out = INTERNAL_IMPORT.matcher(out).replaceAll("import $1" + BASE_PACKAGE + ".$2.");
    out = out.replace("import androidx.annotation.NonNull;", "import edu.umd.cs.findbugs.annotations.NonNull;");
    out = out.replace("import androidx.annotation.Nullable;", "import edu.umd.cs.findbugs.annotations.Nullable;");
    out = ERRORPRONE_IMPORT.matcher(out).replaceAll("");
    out = ERRORPRONE_LINE_ANN.matcher(out).replaceAll("");
    out = ERRORPRONE_INLINE_ANN.matcher(out).replaceAll("");
    return out;
}

String fetchUpstream(Path tempDir) throws IOException, InterruptedException {
    if (ref == null) {
        runGit(tempDir.getParent(), "clone", "--depth", "1", UPSTREAM_REPO, tempDir.toString());
    } else {
        runGit(tempDir, "init", "-q");
        runGit(tempDir, "fetch", "--depth", "1", UPSTREAM_REPO, ref);
        runGit(tempDir, "checkout", "-q", "FETCH_HEAD");
    }
    return runGit(tempDir, "rev-parse", "HEAD").trim();
}

String runGit(Path workingDir, String... gitArgs) throws IOException, InterruptedException {
    List<String> cmd = new ArrayList<>();
    cmd.add("git");
    cmd.addAll(List.of(gitArgs));

    Process process = new ProcessBuilder(cmd)
            .directory(workingDir.toFile())
            .redirectErrorStream(true)
            .start();
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    int exit = process.waitFor();
    if (exit != 0) {
        throw new IOException("git " + String.join(" ", gitArgs) + " failed (exit " + exit + "):\n" + output);
    }
    return output;
}

boolean updateCommitSha(Path file, String newSha) throws IOException {
    if (!Files.isRegularFile(file)) {
        return false;
    }
    String original = Files.readString(file, StandardCharsets.UTF_8);
    String updated = COMMIT_SHA_PATTERN.matcher(original).replaceAll(newSha);
    if (original.equals(updated)) {
        return false;
    }
    if (!dryRun) {
        Files.writeString(file, updated, StandardCharsets.UTF_8);
    }
    return true;
}

void deleteRecursively(Path dir) throws IOException {
    if (!Files.exists(dir)) {
        return;
    }
    Files.walkFileTree(dir, new SimpleFileVisitor<>() {
        @Override
        public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
            Files.deleteIfExists(file);
            return FileVisitResult.CONTINUE;
        }

        @Override
        public FileVisitResult postVisitDirectory(Path d, IOException exc) throws IOException {
            Files.deleteIfExists(d);
            return FileVisitResult.CONTINUE;
        }
    });
}

void printUsage() {
    IO.println("Usage: java scripts/SyncMaterialColorUtilities.java [--dry-run] [ref]");
}
