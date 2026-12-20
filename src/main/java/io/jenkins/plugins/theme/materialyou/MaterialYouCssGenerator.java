package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.NonNull;
import io.jenkins.plugins.theme.materialyou.mcu.blend.Blend;
import io.jenkins.plugins.theme.materialyou.mcu.dynamiccolor.DynamicColor;
import io.jenkins.plugins.theme.materialyou.mcu.dynamiccolor.DynamicScheme;
import io.jenkins.plugins.theme.materialyou.mcu.dynamiccolor.MaterialDynamicColors;
import io.jenkins.plugins.theme.materialyou.mcu.hct.Hct;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Generates namespaced Material You CSS custom properties for Jenkins from a {@link
 * MaterialYouSettings} configuration using classpath CSS templates, caching generated stylesheets
 * in a bounded LRU cache.
 */
public final class MaterialYouCssGenerator {

    private static final int MAX_CACHE_ENTRIES = 256;

    private static final MaterialDynamicColors MDC = new MaterialDynamicColors();

    private static final String THEME_TEMPLATE = loadTemplate("theme.template.css");
    private static final String DARK_OVERRIDES_TEMPLATE = loadTemplate("dark-overrides.template.css");

    /** Material 3 dynamic roles emitted as {@code --md-sys-color-*} CSS custom properties. */
    private static final Map<String, DynamicColor> M3_ROLES;

    /** Base Jenkins palette colours (sRGB ARGB) harmonized toward the user's seed hue. */
    private static final Map<String, Integer> BASE_SEMANTIC_COLORS;

    static {
        Map<String, DynamicColor> roles = new LinkedHashMap<>();
        roles.put("--md-sys-color-primary", MDC.primary());
        roles.put("--md-sys-color-on-primary", MDC.onPrimary());
        roles.put("--md-sys-color-primary-container", MDC.primaryContainer());
        roles.put("--md-sys-color-on-primary-container", MDC.onPrimaryContainer());
        roles.put("--md-sys-color-secondary", MDC.secondary());
        roles.put("--md-sys-color-secondary-container", MDC.secondaryContainer());
        roles.put("--md-sys-color-tertiary", MDC.tertiary());
        roles.put("--md-sys-color-surface", MDC.surface());
        roles.put("--md-sys-color-surface-container-low", MDC.surfaceContainerLow());
        roles.put("--md-sys-color-surface-container", MDC.surfaceContainer());
        roles.put("--md-sys-color-surface-container-high", MDC.surfaceContainerHigh());
        roles.put("--md-sys-color-surface-container-highest", MDC.surfaceContainerHighest());
        roles.put("--md-sys-color-on-surface", MDC.onSurface());
        roles.put("--md-sys-color-on-surface-variant", MDC.onSurfaceVariant());
        roles.put("--md-sys-color-outline", MDC.outline());
        roles.put("--md-sys-color-outline-variant", MDC.outlineVariant());
        M3_ROLES = Collections.unmodifiableMap(roles);

        Map<String, Integer> colors = new LinkedHashMap<>();
        colors.put("red", 0xFFD93025);
        colors.put("orange", 0xFFE37400);
        colors.put("yellow", 0xFFF29900);
        colors.put("green", 0xFF1E8E3E);
        colors.put("blue", 0xFF1A73E8);
        colors.put("cyan", 0xFF12B5CB);
        colors.put("teal", 0xFF00897B);
        colors.put("indigo", 0xFF3F51B5);
        colors.put("purple", 0xFF9334E6);
        colors.put("pink", 0xFFE52592);
        colors.put("brown", 0xFF8D6E63);
        BASE_SEMANTIC_COLORS = Collections.unmodifiableMap(colors);
    }

    private record CacheKey(MaterialYouSettings settings, boolean isDark) {}

    private static final Map<CacheKey, String> CSS_CACHE =
            Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<CacheKey, String> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            });

    private MaterialYouCssGenerator() {}

    @NonNull
    public static String generateCss(@NonNull MaterialYouSettings settings, boolean isDark) {
        CacheKey key = new CacheKey(settings, isDark);
        String cached = CSS_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        String generated = buildCss(settings, isDark);
        CSS_CACHE.put(key, generated);
        return generated;
    }

    /** Generates a JSON-serializable map of Light & Dark preview tokens for the Appearance UI. */
    @NonNull
    public static Map<String, Object> generatePreviewTokens(@NonNull MaterialYouSettings settings) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("seedColor", settings.seedColor());
        payload.put("scheme", settings.scheme().name());
        payload.put("contrast", settings.contrast().name());
        payload.put("light", buildPreviewMode(settings, false));
        payload.put("dark", buildPreviewMode(settings, true));
        return payload;
    }

    static void clearCache() {
        CSS_CACHE.clear();
    }

    private static Map<String, String> buildPreviewMode(MaterialYouSettings settings, boolean isDark) {
        int seedArgb = settings.toArgb();
        DynamicScheme scheme = settings.scheme()
                .createScheme(Hct.fromInt(seedArgb), isDark, settings.contrast().getLevel());

        Map<String, String> tokens = new LinkedHashMap<>();
        tokens.put("background", toHex(MDC.surface().getArgb(scheme)));
        tokens.put("elevation1", toHex(MDC.surfaceContainerLow().getArgb(scheme)));
        tokens.put("elevation2", toHex(MDC.surfaceContainer().getArgb(scheme)));
        tokens.put("elevation3", toHex(MDC.surfaceContainerHigh().getArgb(scheme)));
        tokens.put("accent", toHex(MDC.primary().getArgb(scheme)));
        tokens.put("onAccent", toHex(MDC.onPrimary().getArgb(scheme)));
        tokens.put("secondaryContainer", toHex(MDC.secondaryContainer().getArgb(scheme)));
        tokens.put("text", toHex(MDC.onSurface().getArgb(scheme)));
        tokens.put("textSecondary", toHex(MDC.onSurfaceVariant().getArgb(scheme)));
        tokens.put("border", toHex(MDC.outlineVariant().getArgb(scheme)));
        tokens.put("red", toHex(harmonizeForMode(BASE_SEMANTIC_COLORS.get("red"), seedArgb, isDark)));
        tokens.put("green", toHex(harmonizeForMode(BASE_SEMANTIC_COLORS.get("green"), seedArgb, isDark)));
        tokens.put("orange", toHex(harmonizeForMode(BASE_SEMANTIC_COLORS.get("orange"), seedArgb, isDark)));
        tokens.put("blue", toHex(harmonizeForMode(BASE_SEMANTIC_COLORS.get("blue"), seedArgb, isDark)));
        return tokens;
    }

    private static String buildCss(MaterialYouSettings settings, boolean isDark) {
        int seedArgb = settings.toArgb();
        DynamicScheme scheme = settings.scheme()
                .createScheme(Hct.fromInt(seedArgb), isDark, settings.contrast().getLevel());

        Map<String, String> tokenMap = new LinkedHashMap<>();
        M3_ROLES.forEach((varName, role) -> tokenMap.put(varName, toHex(role.getArgb(scheme))));
        BASE_SEMANTIC_COLORS.forEach(
                (name, baseArgb) -> tokenMap.put("--" + name, toHex(harmonizeForMode(baseArgb, seedArgb, isDark))));

        String tokensBlock = tokenMap.entrySet().stream()
                .map(entry -> "  " + entry.getKey() + ": " + entry.getValue() + ";")
                .collect(Collectors.joining("\n"));

        String themeKey = isDark ? MaterialYouDarkTheme.THEME_KEY : MaterialYouLightTheme.THEME_KEY;
        String css = THEME_TEMPLATE
                .replace("{{seedColor}}", settings.seedColor())
                .replace("{{scheme}}", settings.scheme().name())
                .replace("{{contrast}}", settings.contrast().name())
                .replace("{{colorScheme}}", isDark ? "dark" : "light")
                .replace("{{themeKey}}", themeKey)
                .replace("{{tokens}}", tokensBlock);

        if (isDark) {
            css = css + DARK_OVERRIDES_TEMPLATE.replace("{{themeKey}}", themeKey);
        }
        return css;
    }

    private static String loadTemplate(String resourceName) {
        try (InputStream in = MaterialYouCssGenerator.class.getResourceAsStream(resourceName)) {
            if (in == null) {
                throw new IllegalStateException("Missing CSS template resource: " + resourceName);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load CSS template: " + resourceName, e);
        }
    }

    private static int harmonizeForMode(int baseArgb, int seedArgb, boolean isDark) {
        int harmonized = Blend.harmonize(baseArgb, seedArgb);
        Hct hct = Hct.fromInt(harmonized);
        double targetTone = isDark ? 76.0 : 45.0;
        return Hct.from(hct.getHue(), hct.getChroma(), targetTone).toInt();
    }

    @NonNull
    static String toHex(int argb) {
        return String.format("#%06X", argb & 0xFFFFFF);
    }
}
