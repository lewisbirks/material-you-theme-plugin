package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.NonNull;
import io.jenkins.plugins.theme.materialyou.mcu.blend.Blend;
import io.jenkins.plugins.theme.materialyou.mcu.dynamiccolor.DynamicScheme;
import io.jenkins.plugins.theme.materialyou.mcu.dynamiccolor.MaterialDynamicColors;
import io.jenkins.plugins.theme.materialyou.mcu.hct.Hct;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates namespaced Material You CSS custom properties for Jenkins from a {@link
 * MaterialYouSettings} configuration, caching generated stylesheets in a bounded LRU cache.
 */
public final class MaterialYouCssGenerator {

    private static final int MAX_CACHE_ENTRIES = 256;

    private static final MaterialDynamicColors MDC = new MaterialDynamicColors();

    /** Base Jenkins palette colours (sRGB ARGB) harmonized toward the user's seed hue. */
    private static final Map<String, Integer> BASE_SEMANTIC_COLORS;

    static {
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
        Hct sourceHct = Hct.fromInt(seedArgb);
        DynamicScheme scheme = settings.scheme()
                .createScheme(sourceHct, isDark, settings.contrast().getLevel());

        String themeKey = isDark ? MaterialYouDarkTheme.THEME_KEY : MaterialYouLightTheme.THEME_KEY;
        String surface = toHex(MDC.surface().getArgb(scheme));
        String surfaceContainerLow = toHex(MDC.surfaceContainerLow().getArgb(scheme));
        String surfaceContainer = toHex(MDC.surfaceContainer().getArgb(scheme));
        String surfaceContainerHigh = toHex(MDC.surfaceContainerHigh().getArgb(scheme));
        String surfaceContainerHighest = toHex(MDC.surfaceContainerHighest().getArgb(scheme));
        String primary = toHex(MDC.primary().getArgb(scheme));
        String onPrimary = toHex(MDC.onPrimary().getArgb(scheme));
        String primaryContainer = toHex(MDC.primaryContainer().getArgb(scheme));
        String onPrimaryContainer = toHex(MDC.onPrimaryContainer().getArgb(scheme));
        String secondary = toHex(MDC.secondary().getArgb(scheme));
        String secondaryContainer = toHex(MDC.secondaryContainer().getArgb(scheme));
        String tertiary = toHex(MDC.tertiary().getArgb(scheme));
        String onSurface = toHex(MDC.onSurface().getArgb(scheme));
        String onSurfaceVariant = toHex(MDC.onSurfaceVariant().getArgb(scheme));
        String outline = toHex(MDC.outline().getArgb(scheme));
        String outlineVariant = toHex(MDC.outlineVariant().getArgb(scheme));

        StringBuilder css = new StringBuilder(2048);
        css.append("/* Generated by Material You Theme (seed=")
                .append(settings.seedColor())
                .append(", scheme=")
                .append(settings.scheme().name())
                .append(", contrast=")
                .append(settings.contrast().name())
                .append(", mode=")
                .append(isDark ? "dark" : "light")
                .append(") */\n");

        css.append("[data-theme=")
                .append(themeKey)
                .append("], .app-theme-picker__picker[data-theme=")
                .append(themeKey)
                .append("] {\n");

        // Material 3 system colour tokens
        css.append("  --md-sys-color-primary: ").append(primary).append(";\n");
        css.append("  --md-sys-color-on-primary: ").append(onPrimary).append(";\n");
        css.append("  --md-sys-color-primary-container: ")
                .append(primaryContainer)
                .append(";\n");
        css.append("  --md-sys-color-on-primary-container: ")
                .append(onPrimaryContainer)
                .append(";\n");
        css.append("  --md-sys-color-secondary: ").append(secondary).append(";\n");
        css.append("  --md-sys-color-secondary-container: ")
                .append(secondaryContainer)
                .append(";\n");
        css.append("  --md-sys-color-tertiary: ").append(tertiary).append(";\n");
        css.append("  --md-sys-color-surface: ").append(surface).append(";\n");
        css.append("  --md-sys-color-surface-container-low: ")
                .append(surfaceContainerLow)
                .append(";\n");
        css.append("  --md-sys-color-surface-container: ")
                .append(surfaceContainer)
                .append(";\n");
        css.append("  --md-sys-color-surface-container-high: ")
                .append(surfaceContainerHigh)
                .append(";\n");
        css.append("  --md-sys-color-surface-container-highest: ")
                .append(surfaceContainerHighest)
                .append(";\n");
        css.append("  --md-sys-color-on-surface: ").append(onSurface).append(";\n");
        css.append("  --md-sys-color-on-surface-variant: ")
                .append(onSurfaceVariant)
                .append(";\n");
        css.append("  --md-sys-color-outline: ").append(outline).append(";\n");
        css.append("  --md-sys-color-outline-variant: ").append(outlineVariant).append(";\n\n");

        // Jenkins surfaces & elevation
        css.append("  --background: var(--md-sys-color-surface);\n");
        css.append("  --elevation-1-background: var(--md-sys-color-surface-container-low);\n");
        css.append("  --elevation-2-background: var(--md-sys-color-surface-container);\n");
        css.append("  --elevation-3-background: var(--md-sys-color-surface-container-high);\n");
        css.append("  --elevation-4-background: var(--md-sys-color-surface-container-highest);\n\n");

        // Accent & text
        css.append("  --accent-color: var(--md-sys-color-primary);\n");
        css.append("  --text-color: var(--md-sys-color-on-surface);\n");
        css.append("  --text-color-secondary: var(--md-sys-color-on-surface-variant);\n");
        css.append("  --jenkins-border-color: var(--md-sys-color-outline-variant);\n");
        css.append("  --panel-border-color: var(--md-sys-color-outline-variant);\n");
        css.append("  --tabs-item-background--selected: var(--md-sys-color-secondary-container);\n\n");

        // Interactive states
        css.append("  --button-background: oklch(from var(--text-color-secondary) l c h / 0.075);\n");
        css.append("  --button-background--hover: oklch(from var(--text-color-secondary) l c h / 0.125);\n");
        css.append("  --button-background--active: oklch(from var(--text-color-secondary) l c h / 0.175);\n");
        css.append("  --button-box-shadow--focus: oklch(from var(--accent-color) l c h / 0.25);\n");
        css.append("  --item-background--hover: oklch(from var(--text-color-secondary) l c h / 0.1);\n");
        css.append("  --item-background--active: oklch(from var(--text-color-secondary) l c h / 0.15);\n");
        css.append("  --item-box-shadow--focus: oklch(from var(--accent-color) l c h / 0.2);\n\n");

        // Harmonized Jenkins semantic palette colours
        for (Map.Entry<String, Integer> entry : BASE_SEMANTIC_COLORS.entrySet()) {
            String name = entry.getKey();
            String hex = toHex(harmonizeForMode(entry.getValue(), seedArgb, isDark));
            css.append("  --").append(name).append(": ").append(hex).append(";\n");
        }
        css.append("\n");
        for (String name : BASE_SEMANTIC_COLORS.keySet()) {
            css.append("  --light-")
                    .append(name)
                    .append(": oklch(from var(--")
                    .append(name)
                    .append(") calc(l + 0.18) c h);\n");
            css.append("  --dark-")
                    .append(name)
                    .append(": oklch(from var(--")
                    .append(name)
                    .append(") calc(l - 0.18) c h);\n");
        }
        css.append("\n");

        css.append("  color-scheme: ").append(isDark ? "dark" : "light").append(";\n\n");

        // Backwards compatibility aliases matching modern Jenkins theme plugins
        css.append("  --card-background: var(--elevation-2-background);\n");
        css.append("  --table-background: var(--elevation-2-background);\n");
        css.append("  --input-color: var(--elevation-2-background);\n");
        css.append("  --overlay-surface-background: var(--elevation-3-background);\n");
        css.append("  --dialog-background: var(--elevation-3-background);\n");
        css.append("  --body-background-top: color-mix(in oklch, white 2%, var(--elevation-1-background));\n");
        css.append("  --body-background-bottom: color-mix(in oklch, black 0.5%, var(--elevation-1-background));\n");
        css.append("}\n");

        if (isDark) {
            css.append("\n[data-theme=")
                    .append(themeKey)
                    .append("] .app-page-frame__background::before,\n.app-theme-picker__picker[data-theme=")
                    .append(themeKey)
                    .append("] .app-page-frame__background::before {\n")
                    .append("  --background: var(--body-background-bottom);\n")
                    .append("  background-color: var(--body-background-bottom);\n")
                    .append("}\n\n")
                    .append("[data-theme=")
                    .append(themeKey)
                    .append(
                            "] .jenkins-bottom-app-bar__shadow:not(.jenkins-dialog *),\n.app-theme-picker__picker[data-theme=")
                    .append(themeKey)
                    .append("] .jenkins-bottom-app-bar__shadow:not(.jenkins-dialog *) {\n")
                    .append("  --background: var(--body-background-bottom);\n")
                    .append("}\n");
        }

        return css.toString();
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
