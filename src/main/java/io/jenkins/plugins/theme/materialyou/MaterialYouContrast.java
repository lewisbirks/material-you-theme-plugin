package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import java.util.Locale;

/** Material 3 contrast level presets. */
public enum MaterialYouContrast {
    STANDARD("Standard", 0.0),
    MEDIUM("Medium", 0.5),
    HIGH("High", 1.0);

    private final String displayName;
    private final double level;

    MaterialYouContrast(String displayName, double level) {
        this.displayName = displayName;
        this.level = level;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    public double getLevel() {
        return level;
    }

    @CheckForNull
    public static MaterialYouContrast parseOrNull(@CheckForNull String value) {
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
