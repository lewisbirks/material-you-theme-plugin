package io.jenkins.plugins.theme.materialyou;

import io.jenkins.plugins.thememanager.ThemeManagerFactoryDescriptor;

/** Shared descriptor metadata for Material You Light and Dark themes. */
public abstract class AbstractMaterialYouThemeDescriptor extends ThemeManagerFactoryDescriptor {

    static final String ID = "material-you";

    @Override
    public String getThemeId() {
        return ID;
    }

    @Override
    public boolean isNamespaced() {
        return true;
    }

    @Override
    public String getIconClassName() {
        return "symbol-material-you plugin-material-you-theme";
    }
}
