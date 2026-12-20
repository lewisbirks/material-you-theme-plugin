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

/** Material 3 dynamic colour scheme variants. */
public enum MaterialYouScheme {
    TONAL_SPOT("Tonal Spot", SchemeTonalSpot::new),
    CONTENT("Content", SchemeContent::new),
    FIDELITY("Fidelity", SchemeFidelity::new),
    VIBRANT("Vibrant", SchemeVibrant::new),
    EXPRESSIVE("Expressive", SchemeExpressive::new),
    NEUTRAL("Neutral", SchemeNeutral::new),
    MONOCHROME("Monochrome", SchemeMonochrome::new),
    RAINBOW("Rainbow", SchemeRainbow::new),
    FRUIT_SALAD("Fruit Salad", SchemeFruitSalad::new);

    @FunctionalInterface
    private interface SchemeFactory {
        DynamicScheme create(Hct sourceColor, boolean isDark, double contrastLevel);
    }

    private final String displayName;
    private final SchemeFactory factory;

    MaterialYouScheme(String displayName, SchemeFactory factory) {
        this.displayName = displayName;
        this.factory = factory;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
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
