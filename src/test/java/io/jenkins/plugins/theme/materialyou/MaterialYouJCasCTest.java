package io.jenkins.plugins.theme.materialyou;

import static io.jenkins.plugins.casc.misc.Util.toStringFromYamlFile;
import static io.jenkins.plugins.casc.misc.Util.toYamlString;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import hudson.ExtensionList;
import io.jenkins.plugins.casc.ConfigurationContext;
import io.jenkins.plugins.casc.ConfiguratorRegistry;
import io.jenkins.plugins.casc.impl.configurators.GlobalConfigurationCategoryConfigurator;
import io.jenkins.plugins.casc.misc.ConfiguredWithCode;
import io.jenkins.plugins.casc.misc.JenkinsConfiguredWithCodeRule;
import io.jenkins.plugins.casc.misc.junit.jupiter.WithJenkinsConfiguredWithCode;
import io.jenkins.plugins.casc.model.CNode;
import io.jenkins.plugins.casc.model.Mapping;
import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import java.util.Objects;
import jenkins.appearance.AppearanceCategory;
import jenkins.model.GlobalConfigurationCategory;
import org.junit.jupiter.api.Test;

@WithJenkinsConfiguredWithCode
class MaterialYouJCasCTest {

    @Test
    @ConfiguredWithCode("ConfigurationAsCode.yml")
    void configuresGlobalSettingsAndThemeSelection(JenkinsConfiguredWithCodeRule j) {
        MaterialYouGlobalConfiguration config = MaterialYouGlobalConfiguration.get();
        assertThat(config, is(notNullValue()));
        assertThat(config.getSeedColor(), is("#0B57D0"));
        assertThat(config.getScheme(), is(MaterialYouScheme.EXPRESSIVE));
        assertThat(config.getContrast(), is(MaterialYouContrast.HIGH));

        ThemeManagerPageDecorator decorator = ThemeManagerPageDecorator.get();
        assertThat(decorator.getTheme().getLight(), instanceOf(MaterialYouLightTheme.class));
        assertThat(decorator.getTheme().getDark(), instanceOf(MaterialYouDarkTheme.class));
    }

    @Test
    @ConfiguredWithCode("ConfigurationAsCode.yml")
    void exportsGlobalConfiguration(JenkinsConfiguredWithCodeRule j) throws Exception {
        ConfigurationContext context = new ConfigurationContext(ConfiguratorRegistry.get());
        GlobalConfigurationCategory category =
                ExtensionList.lookup(AppearanceCategory.class).get(0);
        GlobalConfigurationCategoryConfigurator configurator = new GlobalConfigurationCategoryConfigurator(category);
        Mapping appearance = Objects.requireNonNull(
                        configurator.describe(configurator.getTargetComponent(context), context))
                .asMapping();

        CNode node = appearance.get("materialYouTheme");
        String exported = toYamlString(node);
        String expected = toStringFromYamlFile(this, "ConfigurationAsCodeExport.yml");
        assertThat(exported, is(expected));
    }
}
