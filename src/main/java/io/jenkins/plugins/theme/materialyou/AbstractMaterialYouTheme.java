package io.jenkins.plugins.theme.materialyou;

import hudson.PluginWrapper;
import hudson.Util;
import io.jenkins.plugins.thememanager.Theme;
import io.jenkins.plugins.thememanager.ThemeManagerFactory;
import jenkins.model.Jenkins;

/** Base {@link ThemeManagerFactory} for Material You Light and Dark themes. */
public abstract class AbstractMaterialYouTheme extends ThemeManagerFactory {

    private static volatile String cachedVersionHash;

    @Override
    public Theme getTheme() {
        return Theme.builder().withCssUrl(getCssUrl()).build();
    }

    @Override
    public String getCssUrl() {
        MaterialYouSettings settings = MaterialYouSettings.resolveEffective();
        return super.getCssUrl() + "?" + settings.toQueryString() + "&v=" + pluginVersionHash();
    }

    static String pluginVersionHash() {
        String hash = cachedVersionHash;
        if (hash != null) {
            return hash;
        }
        Jenkins jenkins = Jenkins.getInstanceOrNull();
        PluginWrapper plugin = jenkins != null ? jenkins.getPluginManager().getPlugin("material-you-theme") : null;
        String version = plugin != null ? plugin.getVersion() : "dev";
        hash = Util.getDigestOf(version).substring(0, 12);
        cachedVersionHash = hash;
        return hash;
    }
}
