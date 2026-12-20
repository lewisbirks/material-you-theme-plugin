package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.User;
import hudson.model.UserProperty;
import hudson.model.UserPropertyDescriptor;
import hudson.model.userproperty.UserPropertyCategory;
import hudson.util.FormValidation;
import hudson.util.ListBoxModel;
import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import org.kohsuke.stapler.DataBoundConstructor;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.QueryParameter;

/** Per-user Material You palette override shown under User -> Appearance. */
public class MaterialYouUserProperty extends UserProperty {

    private boolean customThemeEnabled;
    private String seedColor;
    private MaterialYouScheme scheme;
    private MaterialYouContrast contrast;

    @DataBoundConstructor
    public MaterialYouUserProperty() {}

    public boolean isCustomThemeEnabled() {
        return customThemeEnabled;
    }

    @DataBoundSetter
    public void setCustomThemeEnabled(boolean customThemeEnabled) {
        this.customThemeEnabled = customThemeEnabled;
    }

    @NonNull
    public String getSeedColor() {
        if (seedColor != null && MaterialYouSettings.isValidHex(seedColor)) {
            return MaterialYouSettings.normalizeHexOrDefault(seedColor);
        }
        MaterialYouGlobalConfiguration global = MaterialYouGlobalConfiguration.get();
        return global != null ? global.getSeedColor() : MaterialYouSettings.DEFAULT_SEED_COLOR;
    }

    @DataBoundSetter
    public void setSeedColor(@CheckForNull String seedColor) {
        this.seedColor = MaterialYouSettings.normalizeHexOrNull(seedColor);
    }

    @NonNull
    public MaterialYouScheme getScheme() {
        if (scheme != null) {
            return scheme;
        }
        MaterialYouGlobalConfiguration global = MaterialYouGlobalConfiguration.get();
        return global != null ? global.getScheme() : MaterialYouSettings.DEFAULT_SCHEME;
    }

    @DataBoundSetter
    public void setScheme(@CheckForNull MaterialYouScheme scheme) {
        this.scheme = scheme;
    }

    @NonNull
    public MaterialYouContrast getContrast() {
        if (contrast != null) {
            return contrast;
        }
        MaterialYouGlobalConfiguration global = MaterialYouGlobalConfiguration.get();
        return global != null ? global.getContrast() : MaterialYouSettings.DEFAULT_CONTRAST;
    }

    @DataBoundSetter
    public void setContrast(@CheckForNull MaterialYouContrast contrast) {
        this.contrast = contrast;
    }

    @NonNull
    public MaterialYouSettings toSettings() {
        return new MaterialYouSettings(getSeedColor(), getScheme(), getContrast());
    }

    @Extension(ordinal = ThemeManagerPageDecorator.THEME_ORDINAL - 1)
    public static class DescriptorImpl extends UserPropertyDescriptor {

        @Override
        public boolean isEnabled() {
            ThemeManagerPageDecorator decorator = ThemeManagerPageDecorator.get();
            return decorator == null || !decorator.isDisableUserThemes();
        }

        @NonNull
        @Override
        public String getDisplayName() {
            return "Material You Theme";
        }

        @Override
        public UserProperty newInstance(User user) {
            return new MaterialYouUserProperty();
        }

        @NonNull
        @Override
        public UserPropertyCategory getUserPropertyCategory() {
            return UserPropertyCategory.get(UserPropertyCategory.Appearance.class);
        }

        public FormValidation doCheckSeedColor(@QueryParameter String value) {
            if (!MaterialYouSettings.isValidHex(value)) {
                return FormValidation.error("Enter a valid 6-digit hex colour such as #6750A4.");
            }
            return FormValidation.ok();
        }

        public ListBoxModel doFillSchemeItems() {
            ListBoxModel items = new ListBoxModel();
            for (MaterialYouScheme variant : MaterialYouScheme.values()) {
                items.add(variant.getDisplayName(), variant.name());
            }
            return items;
        }

        public ListBoxModel doFillContrastItems() {
            ListBoxModel items = new ListBoxModel();
            for (MaterialYouContrast level : MaterialYouContrast.values()) {
                items.add(level.getDisplayName(), level.name());
            }
            return items;
        }
    }
}
