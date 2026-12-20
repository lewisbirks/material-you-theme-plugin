package io.jenkins.plugins.theme.materialyou;

import hudson.Extension;
import hudson.model.UnprotectedRootAction;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.kohsuke.stapler.StaplerRequest2;
import org.kohsuke.stapler.StaplerResponse2;
import tools.jackson.databind.ObjectMapper;

/**
 * Serves dynamically generated Material You CSS stylesheets and live preview palette JSON under
 * {@code /theme-material-you/}.
 */
@Extension
public class MaterialYouRootAction implements UnprotectedRootAction {

    static final String URL_NAME = "theme-" + AbstractMaterialYouThemeDescriptor.ID;
    static final String PREVIEW_JSON = "preview.json";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public String getIconFileName() {
        return null;
    }

    @Override
    public String getDisplayName() {
        return null;
    }

    @Override
    public String getUrlName() {
        return URL_NAME;
    }

    public void doDynamic(StaplerRequest2 req, StaplerResponse2 rsp) throws IOException {
        String path = req.getRestOfPath();
        if (path.startsWith("/")) {
            path = path.substring(1);
        }

        boolean isLight = MaterialYouLightTheme.CSS.equals(path);
        boolean isDark = MaterialYouDarkTheme.CSS.equals(path);
        boolean isPreview = PREVIEW_JSON.equals(path);

        if (!isLight && !isDark && !isPreview) {
            rsp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        MaterialYouSettings settings = parseSettingsFromRequest(req, rsp);
        if (settings == null) {
            return;
        }

        rsp.setHeader("X-Content-Type-Options", "nosniff");
        boolean hasExplicitParams =
                req.getParameter("c") != null && req.getParameter("s") != null && req.getParameter("k") != null;
        if (hasExplicitParams && req.getParameter("v") != null) {
            rsp.setHeader("Cache-Control", "public, max-age=31536000, immutable");
        } else {
            rsp.setHeader("Cache-Control", "no-cache");
        }

        if (isPreview) {
            rsp.setContentType("application/json; charset=UTF-8");
            byte[] jsonBytes = OBJECT_MAPPER
                    .writeValueAsString(MaterialYouCssGenerator.generatePreviewTokens(settings))
                    .getBytes(StandardCharsets.UTF_8);
            rsp.setContentLength(jsonBytes.length);
            rsp.getOutputStream().write(jsonBytes);
            return;
        }

        rsp.setContentType("text/css; charset=UTF-8");
        byte[] cssBytes = MaterialYouCssGenerator.generateCss(settings, isDark).getBytes(StandardCharsets.UTF_8);
        rsp.setContentLength(cssBytes.length);
        rsp.getOutputStream().write(cssBytes);
    }

    private static MaterialYouSettings parseSettingsFromRequest(StaplerRequest2 req, StaplerResponse2 rsp)
            throws IOException {
        MaterialYouGlobalConfiguration global = MaterialYouGlobalConfiguration.get();
        MaterialYouSettings fallback = global != null ? global.toSettings() : MaterialYouSettings.defaults();

        String rawColor = req.getParameter("c");
        String color;
        if (rawColor == null || rawColor.isBlank()) {
            color = fallback.seedColor();
        } else {
            color = MaterialYouSettings.normalizeHexOrNull(rawColor);
            if (color == null) {
                rsp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid colour parameter");
                return null;
            }
        }

        String rawScheme = req.getParameter("s");
        MaterialYouScheme scheme;
        if (rawScheme == null || rawScheme.isBlank()) {
            scheme = fallback.scheme();
        } else {
            scheme = MaterialYouScheme.parseOrNull(rawScheme);
            if (scheme == null) {
                rsp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid scheme parameter");
                return null;
            }
        }

        String rawContrast = req.getParameter("k");
        MaterialYouContrast contrast;
        if (rawContrast == null || rawContrast.isBlank()) {
            contrast = fallback.contrast();
        } else {
            contrast = MaterialYouContrast.parseOrNull(rawContrast);
            if (contrast == null) {
                rsp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid contrast parameter");
                return null;
            }
        }

        return new MaterialYouSettings(color, scheme, contrast);
    }
}
