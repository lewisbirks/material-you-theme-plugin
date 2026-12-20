package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import io.jenkins.plugins.theme.materialyou.mcu.dynamiccolor.DynamicScheme;
import io.jenkins.plugins.theme.materialyou.mcu.hct.Hct;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeContent;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeExpressive;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeFidelity;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeFruitSalad;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeMonochrome;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeNeutral;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeRainbow;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeTonalSpot;
import io.jenkins.plugins.theme.materialyou.mcu.scheme.SchemeVibrant;
import java.util.Locale;
import java.util.function.Supplier;

/** Material 3 dynamic colour scheme variants. */
public enum MaterialYouScheme {
    TONAL_SPOT(
            Messages::MaterialYouScheme_TONAL_SPOT_displayName,
            Messages::MaterialYouScheme_TONAL_SPOT_description,
            SchemeTonalSpot::new),
    CONTENT(
            Messages::MaterialYouScheme_CONTENT_displayName,
            Messages::MaterialYouScheme_CONTENT_description,
            SchemeContent::new),
    FIDELITY(
            Messages::MaterialYouScheme_FIDELITY_displayName,
            Messages::MaterialYouScheme_FIDELITY_description,
            SchemeFidelity::new),
    VIBRANT(
            Messages::MaterialYouScheme_VIBRANT_displayName,
            Messages::MaterialYouScheme_VIBRANT_description,
            SchemeVibrant::new),
    EXPRESSIVE(
            Messages::MaterialYouScheme_EXPRESSIVE_displayName,
            Messages::MaterialYouScheme_EXPRESSIVE_description,
            SchemeExpressive::new),
    NEUTRAL(
            Messages::MaterialYouScheme_NEUTRAL_displayName,
            Messages::MaterialYouScheme_NEUTRAL_description,
            SchemeNeutral::new),
    MONOCHROME(
            Messages::MaterialYouScheme_MONOCHROME_displayName,
            Messages::MaterialYouScheme_MONOCHROME_description,
            SchemeMonochrome::new),
    RAINBOW(
            Messages::MaterialYouScheme_RAINBOW_displayName,
            Messages::MaterialYouScheme_RAINBOW_description,
            SchemeRainbow::new),
    FRUIT_SALAD(
            Messages::MaterialYouScheme_FRUIT_SALAD_displayName,
            Messages::MaterialYouScheme_FRUIT_SALAD_description,
            SchemeFruitSalad::new);

    @FunctionalInterface
    private interface SchemeFactory {
        DynamicScheme create(Hct sourceColor, boolean isDark, double contrastLevel);
    }

    private final Supplier<String> displayName;
    private final Supplier<String> description;
    private final SchemeFactory factory;

    MaterialYouScheme(Supplier<String> displayName, Supplier<String> description, SchemeFactory factory) {
        this.displayName = displayName;
        this.description = description;
        this.factory = factory;
    }

    @NonNull
    public String getDisplayName() {
        return displayName.get();
    }

    @NonNull
    public String getDescription() {
        return description.get();
    }

    @NonNull
    public DynamicScheme createScheme(@NonNull Hct sourceColor, boolean isDark, double contrastLevel) {
        return factory.create(sourceColor, isDark, contrastLevel);
    }

    @CheckForNull
    public static MaterialYouScheme parseOrNull(@CheckForNull String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
