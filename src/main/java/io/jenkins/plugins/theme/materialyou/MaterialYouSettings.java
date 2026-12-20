package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.model.User;
import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/** Immutable validated settings for Material You theme generation. */
public record MaterialYouSettings(
        @NonNull String seedColor,
        @NonNull MaterialYouScheme scheme,
        @NonNull MaterialYouContrast contrast) {

    public static final String DEFAULT_SEED_COLOR = "#6750A4";
    public static final MaterialYouScheme DEFAULT_SCHEME = MaterialYouScheme.TONAL_SPOT;
    public static final MaterialYouContrast DEFAULT_CONTRAST = MaterialYouContrast.STANDARD;

    private static final Pattern HEX_PATTERN = Pattern.compile("^#?([0-9A-Fa-f]{6})$");

    public MaterialYouSettings {
        seedColor = normalizeHexOrDefault(seedColor);
        scheme = Objects.requireNonNullElse(scheme, DEFAULT_SCHEME);
        contrast = Objects.requireNonNullElse(contrast, DEFAULT_CONTRAST);
    }

    @NonNull
    public static MaterialYouSettings defaults() {
        return new MaterialYouSettings(DEFAULT_SEED_COLOR, DEFAULT_SCHEME, DEFAULT_CONTRAST);
    }

    /**
     * Resolves the effective settings for the current request/user.
     *
     * <p>If user themes are allowed and the signed-in user has opted into custom Material You
     * settings, their settings are used; otherwise the instance-wide {@link
     * MaterialYouGlobalConfiguration} (or defaults) is returned.
     */
    @NonNull
    public static MaterialYouSettings resolveEffective() {
        ThemeManagerPageDecorator decorator = ThemeManagerPageDecorator.get();
        if (decorator == null || !decorator.isDisableUserThemes()) {
            User current = User.current();
            if (current != null) {
                MaterialYouUserProperty prop = current.getProperty(MaterialYouUserProperty.class);
                if (prop != null && prop.isCustomThemeEnabled()) {
                    return prop.toSettings();
                }
            }
        }
        MaterialYouGlobalConfiguration global = MaterialYouGlobalConfiguration.get();
        return global != null ? global.toSettings() : defaults();
    }

    public static boolean isValidHex(@CheckForNull String value) {
        return value != null && HEX_PATTERN.matcher(value.trim()).matches();
    }

    @CheckForNull
    public static String normalizeHexOrNull(@CheckForNull String value) {
        if (value == null) {
            return null;
        }
        var matcher = HEX_PATTERN.matcher(value.trim());
        if (!matcher.matches()) {
            return null;
        }
        return "#" + matcher.group(1).toUpperCase(Locale.ROOT);
    }

    @NonNull
    public static String normalizeHexOrDefault(@CheckForNull String value) {
        String normalized = normalizeHexOrNull(value);
        return normalized != null ? normalized : DEFAULT_SEED_COLOR;
    }

    /** Hex value without leading {@code #}, e.g. {@code 6750A4}. */
    @NonNull
    public String hexDigits() {
        return seedColor.substring(1);
    }

    /** 32-bit ARGB integer with full alpha ({@code 0xFFRRGGBB}). */
    public int toArgb() {
        return 0xFF000000 | Integer.parseInt(hexDigits(), 16);
    }

    /** Deterministic URL query string parameters ({@code c=...&s=...&k=...}). */
    @NonNull
    public String toQueryString() {
        return "c=" + hexDigits() + "&s=" + scheme.name() + "&k=" + contrast.name();
    }
}
