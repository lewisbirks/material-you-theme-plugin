import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Fetches upstream Google Material Color Utilities Java sources and applies the mechanical package
 * and annotation transformations required for this plugin.
 *
 * <p>Usage (from repository root):
 *
 * <pre>
 * java scripts/SyncMaterialColorUtilities.java                  # Sync latest upstream default branch
 * java scripts/SyncMaterialColorUtilities.java &lt;ref&gt;            # Sync specific SHA, tag, or branch
 * java scripts/SyncMaterialColorUtilities.java --dry-run [ref]  # Preview without writing changes
 * </pre>
 */
public class SyncMaterialColorUtilities {

    private static final String UPSTREAM_REPO = "https://github.com/material-foundation/material-color-utilities.git";
    private static final String BASE_PACKAGE = "io.jenkins.plugins.theme.materialyou.mcu";
    private static final List<String> PACKAGES = List.of(
            "blend", "contrast", "dislike", "dynamiccolor", "hct", "palettes", "scheme", "temperature", "utils");

    private static final String PKG_ALT = String.join("|", PACKAGES);
    private static final Pattern PACKAGE_DECL =
            Pattern.compile("^package\\s+(" + PKG_ALT + ");", Pattern.MULTILINE);
    private static final Pattern INTERNAL_IMPORT =
            Pattern.compile("^import\\s+(static\\s+)?(" + PKG_ALT + ")\\.", Pattern.MULTILINE);
    private static final Pattern ERRORPRONE_IMPORT =
            Pattern.compile("^import\\s+com\\.google\\.errorprone\\.annotations\\.\\w+;\\R", Pattern.MULTILINE);
    private static final Pattern ERRORPRONE_LINE_ANN =
            Pattern.compile("^[ \\t]*@(CanIgnoreReturnValue|CheckReturnValue)\\s*\\R", Pattern.MULTILINE);
    private static final Pattern ERRORPRONE_INLINE_ANN =
            Pattern.compile("@(CanIgnoreReturnValue|CheckReturnValue|Var)\\s+");
    private static final Pattern SUSPICIOUS_IMPORT =
            Pattern.compile("^import\\s+(?:static\\s+)?((?:androidx|com\\.google)\\.[^;]+);", Pattern.MULTILINE);
    private static final Pattern COMMIT_SHA_PATTERN = Pattern.compile("\\b[0-9a-f]{40}\\b");

    private static boolean dryRun;
    private static String ref;

    public static void main(String[] args) throws Exception {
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
            System.out.println(
                    "Fetching " + UPSTREAM_REPO + (ref != null ? " (" + ref + ")" : " (default branch)") + "...");
            String commitSha = fetchUpstream(tempDir);
            System.out.println("Resolved upstream commit: " + commitSha);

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
                        System.out.println("  + " + pkg + "/" + fileName);
                        if (!dryRun) {
                            Files.writeString(dstFile, transformed, StandardCharsets.UTF_8);
                        }
                    } else if (Files.readString(dstFile, StandardCharsets.UTF_8).equals(transformed)) {
                        unchanged++;
                    } else {
                        updated++;
                        System.out.println("  ~ " + pkg + "/" + fileName);
                        if (!dryRun) {
                            Files.writeString(dstFile, transformed, StandardCharsets.UTF_8);
                        }
                    }
                }

                for (Path existingFile : listJavaFiles(dstPkgDir)) {
                    if (!seenFiles.contains(existingFile.getFileName().toString())) {
                        removed++;
                        System.out.println("  - " + pkg + "/" + existingFile.getFileName());
                        if (!dryRun) {
                            Files.delete(existingFile);
                        }
                    }
                }
            }

            boolean noticesChanged = updateCommitSha(noticesFile, commitSha);
            boolean pkgInfoChanged = updateCommitSha(packageInfoFile, commitSha);

            System.out.println();
            System.out.printf(
                    "%sSummary: %d added, %d updated, %d unchanged, %d removed%n",
                    dryRun ? "[dry-run] " : "", added, updated, unchanged, removed);
            if (noticesChanged || pkgInfoChanged) {
                System.out.println((dryRun ? "[dry-run] Would update" : "Updated")
                        + " recorded commit SHA in THIRD_PARTY_NOTICES.md / mcu/package-info.java");
            }

            if (!warnings.isEmpty()) {
                System.out.println("\nWarnings:");
                for (String w : warnings) {
                    System.out.println("  ! " + w);
                }
            }

            if (!dryRun && (added > 0 || updated > 0 || removed > 0)) {
                System.out.println("\nNext step: run 'mvn verify' to verify compilation and golden CSS fixtures.");
            }
        } finally {
            deleteRecursively(tempDir);
        }
    }

    private static List<Path> listJavaFiles(Path dir) throws IOException {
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

    private static String transformSource(String content) {
        String out = PACKAGE_DECL.matcher(content).replaceAll("package " + BASE_PACKAGE + ".$1;");
        out = INTERNAL_IMPORT.matcher(out).replaceAll("import $1" + BASE_PACKAGE + ".$2.");
        out = out.replace("import androidx.annotation.NonNull;", "import edu.umd.cs.findbugs.annotations.NonNull;");
        out = out.replace("import androidx.annotation.Nullable;", "import edu.umd.cs.findbugs.annotations.Nullable;");
        out = ERRORPRONE_IMPORT.matcher(out).replaceAll("");
        out = ERRORPRONE_LINE_ANN.matcher(out).replaceAll("");
        out = ERRORPRONE_INLINE_ANN.matcher(out).replaceAll("");
        return out;
    }

    private static String fetchUpstream(Path tempDir) throws IOException, InterruptedException {
        if (ref == null) {
            runGit(tempDir.getParent(), "clone", "--depth", "1", UPSTREAM_REPO, tempDir.toString());
        } else {
            runGit(tempDir, "init", "-q");
            runGit(tempDir, "fetch", "--depth", "1", UPSTREAM_REPO, ref);
            runGit(tempDir, "checkout", "-q", "FETCH_HEAD");
        }
        return runGit(tempDir, "rev-parse", "HEAD").trim();
    }

    private static String runGit(Path workingDir, String... gitArgs) throws IOException, InterruptedException {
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

    private static boolean updateCommitSha(Path file, String newSha) throws IOException {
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

    private static void deleteRecursively(Path dir) throws IOException {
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

    private static void printUsage() {
        System.out.println("Usage: java scripts/SyncMaterialColorUtilities.java [--dry-run] [ref]");
    }
}
