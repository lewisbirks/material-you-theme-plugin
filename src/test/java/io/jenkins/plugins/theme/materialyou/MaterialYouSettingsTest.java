package io.jenkins.plugins.theme.materialyou;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MaterialYouSettingsTest {

    @Test
    void defaultsAreValid() {
        MaterialYouSettings defaults = MaterialYouSettings.defaults();
        assertThat(defaults.seedColor(), is("#6750A4"));
        assertThat(defaults.scheme(), is(MaterialYouScheme.TONAL_SPOT));
        assertThat(defaults.contrast(), is(MaterialYouContrast.STANDARD));
        assertThat(defaults.hexDigits(), is("6750A4"));
        assertThat(defaults.toArgb(), is(0xFF6750A4));
        assertThat(defaults.toQueryString(), is("c=6750A4&s=TONAL_SPOT&k=STANDARD"));
    }

    @Test
    void normalizesLowercaseAndHashlessHex() {
        assertThat(MaterialYouSettings.normalizeHexOrNull("0b57d0"), is("#0B57D0"));
        assertThat(MaterialYouSettings.normalizeHexOrNull("  #abcdef "), is("#ABCDEF"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "#123", "#GGGGGG", "red", "#123456; body{color:red}"})
    void rejectsInvalidHexValues(String invalid) {
        assertThat(MaterialYouSettings.isValidHex(invalid), is(false));
        assertThat(MaterialYouSettings.normalizeHexOrNull(invalid), is(nullValue()));
        assertThat(MaterialYouSettings.normalizeHexOrDefault(invalid), is(MaterialYouSettings.DEFAULT_SEED_COLOR));
    }

    @Test
    void recordConstructorSanitizesNullAndInvalidInputs() {
        MaterialYouSettings settings = new MaterialYouSettings("not-a-color", null, null);
        assertThat(settings, is(MaterialYouSettings.defaults()));
    }
}
