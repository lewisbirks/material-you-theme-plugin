package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import io.jenkins.plugins.thememanager.ThemeManagerFactory;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundConstructor;

/** Material You Dark theme factory. */
public class MaterialYouDarkTheme extends AbstractMaterialYouTheme {

    static final String THEME_KEY = "material-you-dark";
    static final String CSS = "dark.css";

    @DataBoundConstructor
    public MaterialYouDarkTheme() {
        // Stapler
    }

    @Extension
    @Symbol("materialYouDark")
    public static class DescriptorImpl extends AbstractMaterialYouThemeDescriptor {

        @Override
        public String getThemeKey() {
            return THEME_KEY;
        }

        @Override
        public ThemeManagerFactory getInstance() {
            return new MaterialYouDarkTheme();
        }

        @Override
        public String getThemeCssSuffix() {
            return CSS;
        }

        @NonNull
        @Override
        public String getDisplayName() {
            return "Material You Dark";
        }
    }
}
