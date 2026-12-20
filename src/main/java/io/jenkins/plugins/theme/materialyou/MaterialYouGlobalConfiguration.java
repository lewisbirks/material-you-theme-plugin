package io.jenkins.plugins.theme.materialyou;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.ExtensionList;
import hudson.util.FormValidation;
import hudson.util.ListBoxModel;
import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import jenkins.appearance.AppearanceCategory;
import jenkins.model.GlobalConfiguration;
import jenkins.model.GlobalConfigurationCategory;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundSetter;
import org.kohsuke.stapler.QueryParameter;

/** Instance-wide Material You palette configuration shown under Manage Jenkins -> Appearance. */
@Extension(ordinal = ThemeManagerPageDecorator.THEME_ORDINAL - 1)
@Symbol("materialYouTheme")
public class MaterialYouGlobalConfiguration extends GlobalConfiguration {

    private String seedColor = MaterialYouSettings.DEFAULT_SEED_COLOR;
    private MaterialYouScheme scheme = MaterialYouSettings.DEFAULT_SCHEME;
    private MaterialYouContrast contrast = MaterialYouSettings.DEFAULT_CONTRAST;

    public MaterialYouGlobalConfiguration() {
        load();
    }

    @CheckForNull
    public static MaterialYouGlobalConfiguration get() {
        return ExtensionList.lookupSingleton(MaterialYouGlobalConfiguration.class);
    }

    @NonNull
    @Override
    public GlobalConfigurationCategory getCategory() {
        return GlobalConfigurationCategory.get(AppearanceCategory.class);
    }

    @NonNull
    public String getSeedColor() {
        return MaterialYouSettings.normalizeHexOrDefault(seedColor);
    }

    @DataBoundSetter
    public void setSeedColor(@CheckForNull String seedColor) {
        this.seedColor = MaterialYouSettings.normalizeHexOrDefault(seedColor);
        save();
    }

    @NonNull
    public MaterialYouScheme getScheme() {
        return scheme != null ? scheme : MaterialYouSettings.DEFAULT_SCHEME;
    }

    @DataBoundSetter
    public void setScheme(@CheckForNull MaterialYouScheme scheme) {
        this.scheme = scheme != null ? scheme : MaterialYouSettings.DEFAULT_SCHEME;
        save();
    }

    @NonNull
    public MaterialYouContrast getContrast() {
        return contrast != null ? contrast : MaterialYouSettings.DEFAULT_CONTRAST;
    }

    @DataBoundSetter
    public void setContrast(@CheckForNull MaterialYouContrast contrast) {
        this.contrast = contrast != null ? contrast : MaterialYouSettings.DEFAULT_CONTRAST;
        save();
    }

    @NonNull
    public MaterialYouSettings toSettings() {
        return new MaterialYouSettings(getSeedColor(), getScheme(), getContrast());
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
