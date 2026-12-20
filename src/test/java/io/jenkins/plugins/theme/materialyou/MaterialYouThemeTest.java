package io.jenkins.plugins.theme.materialyou;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;

import hudson.model.User;
import hudson.security.ACL;
import hudson.security.ACLContext;
import io.jenkins.plugins.thememanager.ThemeManagerPageDecorator;
import org.htmlunit.Page;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class MaterialYouThemeTest {

    @Test
    void lightAndDarkThemesAppearAndServeDynamicCss(JenkinsRule j) throws Exception {
        MaterialYouGlobalConfiguration global = MaterialYouGlobalConfiguration.get();
        assertThat(global, is(notNullValue()));
        global.setSeedColor("#1E88E5");
        global.setScheme(MaterialYouScheme.VIBRANT);
        global.setContrast(MaterialYouContrast.MEDIUM);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage appearancePage = wc.goTo("manage/appearance/");
            assertThat(
                    appearancePage.querySelector(".app-theme-picker__picker[data-theme='material-you-light']"),
                    is(notNullValue()));
            assertThat(
                    appearancePage.querySelector(".app-theme-picker__picker[data-theme='material-you-dark']"),
                    is(notNullValue()));

            HtmlPage homePage = wc.goTo("");
            HtmlElement lightLink =
                    homePage.querySelector("link[rel='stylesheet'][href*='/theme-material-you/light.css']");
            HtmlElement darkLink =
                    homePage.querySelector("link[rel='stylesheet'][href*='/theme-material-you/dark.css']");
            assertThat(lightLink, is(notNullValue()));
            assertThat(darkLink, is(notNullValue()));

            String lightHref = lightLink.getAttribute("href");
            assertThat(
                    lightHref,
                    matchesPattern(".*/theme-material-you/light\\.css\\?c=1E88E5&s=VIBRANT&k=MEDIUM&v=[0-9a-f]{12}"));

            Page lightCss = wc.getPage(homePage.getFullyQualifiedUrl(lightHref));
            assertThat(lightCss.getWebResponse().getStatusCode(), is(200));
            assertThat(lightCss.getWebResponse().getContentType(), is("text/css"));
            assertThat(lightCss.getWebResponse().getResponseHeaderValue("Cache-Control"), containsString("immutable"));
            assertThat(lightCss.getWebResponse().getContentAsString(), containsString("color-scheme: light;"));

            Page darkCss = wc.getPage(homePage.getFullyQualifiedUrl(darkLink.getAttribute("href")));
            assertThat(darkCss.getWebResponse().getStatusCode(), is(200));
            assertThat(darkCss.getWebResponse().getContentAsString(), containsString("color-scheme: dark;"));
        }
    }

    @Test
    void perUserOverrideRespectsDisableUserThemesFlag(JenkinsRule j) throws Exception {
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());

        MaterialYouGlobalConfiguration global = MaterialYouGlobalConfiguration.get();
        assertThat(global, is(notNullValue()));
        global.setSeedColor("#6750A4");
        global.setScheme(MaterialYouScheme.TONAL_SPOT);
        global.setContrast(MaterialYouContrast.STANDARD);

        User alice = User.getById("alice", true);
        MaterialYouUserProperty userProp = new MaterialYouUserProperty();
        userProp.setCustomThemeEnabled(true);
        userProp.setSeedColor("#00897B");
        userProp.setScheme(MaterialYouScheme.EXPRESSIVE);
        userProp.setContrast(MaterialYouContrast.HIGH);
        alice.addProperty(userProp);
        alice.save();

        ThemeManagerPageDecorator.get().setDisableUserThemes(false);
        try (ACLContext ignored = ACL.as(alice)) {
            MaterialYouSettings effective = MaterialYouSettings.resolveEffective();
            assertThat(effective.seedColor(), is("#00897B"));
            assertThat(effective.scheme(), is(MaterialYouScheme.EXPRESSIVE));
            assertThat(effective.contrast(), is(MaterialYouContrast.HIGH));
        }

        ThemeManagerPageDecorator.get().setDisableUserThemes(true);
        try (ACLContext ignored = ACL.as(alice)) {
            MaterialYouSettings effective = MaterialYouSettings.resolveEffective();
            assertThat(effective.seedColor(), is("#6750A4"));
            assertThat(effective.scheme(), is(MaterialYouScheme.TONAL_SPOT));
            assertThat(effective.contrast(), is(MaterialYouContrast.STANDARD));
        }
    }

    @Test
    void previewEndpointAndErrorHandling(JenkinsRule j) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            Page preview = wc.goTo("theme-material-you/preview.json?c=4CAF50&s=FIDELITY&k=HIGH", "application/json");
            assertThat(preview.getWebResponse().getStatusCode(), is(200));
            String body = preview.getWebResponse().getContentAsString();
            assertThat(body, containsString("\"seedColor\":\"#4CAF50\""));
            assertThat(body, containsString("\"light\""));
            assertThat(body, containsString("\"dark\""));

            wc.assertFails("theme-material-you/nonexistent.css", 404);
            wc.assertFails("theme-material-you/light.css?c=not-hex", 400);
            wc.assertFails("theme-material-you/light.css?s=INVALID_SCHEME", 400);
            wc.assertFails("theme-material-you/light.css?k=INVALID_CONTRAST", 400);
        }
    }
}
