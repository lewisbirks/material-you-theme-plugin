package io.jenkins.plugins.theme.materialyou;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.sameInstance;

import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class MaterialYouCssGeneratorTest {

    static Stream<Arguments> allCombinations() {
        return Stream.of(MaterialYouScheme.values())
                .flatMap(scheme -> Stream.of(MaterialYouContrast.values())
                        .flatMap(contrast -> Stream.of(
                                Arguments.of(scheme, contrast, false), Arguments.of(scheme, contrast, true))));
    }

    @ParameterizedTest(name = "{0} / {1} / dark={2}")
    @MethodSource("allCombinations")
    void generatesValidNamespacedCssForEveryVariantAndContrast(
            MaterialYouScheme scheme, MaterialYouContrast contrast, boolean isDark) {
        MaterialYouSettings settings = new MaterialYouSettings("#0B57D0", scheme, contrast);
        String css = MaterialYouCssGenerator.generateCss(settings, isDark);

        String expectedKey = isDark ? MaterialYouDarkTheme.THEME_KEY : MaterialYouLightTheme.THEME_KEY;
        assertThat(css, containsString("[data-theme=" + expectedKey + "]"));
        assertThat(css, containsString(".app-theme-picker__picker[data-theme=" + expectedKey + "]"));
        assertThat(css, containsString("color-scheme: " + (isDark ? "dark" : "light") + ";"));
        assertThat(css, containsString("--background: var(--md-sys-color-surface);"));
        assertThat(css, containsString("--accent-color: var(--md-sys-color-primary);"));
        assertThat(css, containsString("--elevation-1-background:"));
        assertThat(css, containsString("--elevation-4-background:"));
        assertThat(css, containsString("--red: #"));
        assertThat(css, containsString("--green: #"));
        assertThat(css, containsString("--orange: #"));
        assertThat(css, containsString("--blue: #"));
    }

    @Test
    void cachesGeneratedCssForIdenticalSettings() {
        MaterialYouCssGenerator.clearCache();
        MaterialYouSettings settings =
                new MaterialYouSettings("#386A20", MaterialYouScheme.VIBRANT, MaterialYouContrast.MEDIUM);

        String first = MaterialYouCssGenerator.generateCss(settings, true);
        String second = MaterialYouCssGenerator.generateCss(settings, true);

        assertThat(second, is(sameInstance(first)));
    }

    @Test
    void differentSchemesProduceDifferentPalettes() {
        MaterialYouSettings tonalSpot =
                new MaterialYouSettings("#0061A4", MaterialYouScheme.TONAL_SPOT, MaterialYouContrast.STANDARD);
        MaterialYouSettings expressive =
                new MaterialYouSettings("#0061A4", MaterialYouScheme.EXPRESSIVE, MaterialYouContrast.STANDARD);

        String cssA = MaterialYouCssGenerator.generateCss(tonalSpot, false);
        String cssB = MaterialYouCssGenerator.generateCss(expressive, false);

        assertThat(cssA, is(not(cssB)));
    }

    @Test
    @SuppressWarnings("unchecked")
    void previewTokensContainBothLightAndDarkPalettes() {
        MaterialYouSettings settings =
                new MaterialYouSettings("#B3261E", MaterialYouScheme.FIDELITY, MaterialYouContrast.HIGH);
        Map<String, Object> preview = MaterialYouCssGenerator.generatePreviewTokens(settings);

        assertThat(preview.get("seedColor"), is("#B3261E"));
        assertThat(preview.get("scheme"), is("FIDELITY"));
        assertThat(preview.get("contrast"), is("HIGH"));

        Map<String, String> light = (Map<String, String>) preview.get("light");
        Map<String, String> dark = (Map<String, String>) preview.get("dark");
        assertThat(light.get("background"), is(not(dark.get("background"))));
        assertThat(light.get("accent"), containsString("#"));
        assertThat(dark.get("green"), containsString("#"));
    }
}
