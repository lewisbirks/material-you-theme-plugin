package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import io.jenkins.plugins.thememanager.ThemeManagerFactory;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;

/** Material You Light theme factory. */
public class MaterialYouLightTheme extends AbstractMaterialYouTheme {

    static final String THEME_KEY = "material-you-light";
    static final String CSS = "light.css";

    @DataBoundConstructor
    public MaterialYouLightTheme() {
        // Stapler
    }

    @Extension
    @Symbol("materialYouLight")
    public static class DescriptorImpl extends AbstractMaterialYouThemeDescriptor {

        @Override
        public String getThemeKey() {
            return THEME_KEY;
        }

        @Override
        public ThemeManagerFactory getInstance() {
            return new MaterialYouLightTheme();
        }

        @Override
        public String getThemeCssSuffix() {
            return CSS;
        }

        @NonNull
        @Override
        public String getDisplayName() {
            return "Material You Light";
        }
    }
}
