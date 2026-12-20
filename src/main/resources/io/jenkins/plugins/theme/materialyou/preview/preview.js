(() => {
  const HEX_RE = /^#?([0-9a-fA-F]{6})$/;

  function normalizeHex(val) {
    if (!val) {
      return null;
    }
    const m = HEX_RE.exec(val.trim());
    return m ? "#" + m[1].toUpperCase() : null;
  }

  function applyTokens(card, tokens) {
    if (!card || !tokens) {
      return;
    }
    card.style.setProperty("--my-bg", tokens.background);
    card.style.setProperty("--my-elev2", tokens.elevation2);
    card.style.setProperty("--my-accent", tokens.accent);
    card.style.setProperty("--my-on-accent", tokens.onAccent);
    card.style.setProperty("--my-text", tokens.text);
    card.style.setProperty("--my-text-secondary", tokens.textSecondary);
    card.style.setProperty("--my-border", tokens.border);
    card.style.setProperty("--my-green", tokens.green);
    card.style.setProperty("--my-red", tokens.red);
    card.style.setProperty("--my-orange", tokens.orange);
    card.style.setProperty("--my-blue", tokens.blue);
  }

  function createStylesheetSwapper(cssFile) {
    const initialLink = document.querySelector(
      `link[rel='stylesheet'][href*='/theme-material-you/${cssFile}']`,
    );
    if (!initialLink) {
      return null;
    }

    const originalHref = initialLink.getAttribute("href");
    const parsedInitial = new URL(initialLink.href, window.location.href);
    const versionParam = parsedInitial.searchParams.get("v");
    const basePath = parsedInitial.pathname;

    let activeLink = initialLink;
    let pendingLink = null;
    let swapSeq = 0;

    function swapToHref(nextHref) {
      if (!activeLink || activeLink.getAttribute("href") === nextHref) {
        return;
      }
      if (pendingLink) {
        pendingLink.remove();
        pendingLink = null;
      }

      const seq = ++swapSeq;
      const nextLink = document.createElement("link");
      nextLink.rel = "stylesheet";
      nextLink.type = "text/css";
      nextLink.href = nextHref;
      pendingLink = nextLink;

      nextLink.addEventListener("load", () => {
        if (seq !== swapSeq) {
          nextLink.remove();
          return;
        }
        const previous = activeLink;
        activeLink = nextLink;
        pendingLink = null;
        if (previous && previous !== nextLink) {
          previous.remove();
        }
      });

      nextLink.addEventListener("error", () => {
        if (pendingLink === nextLink) {
          pendingLink = null;
        }
        nextLink.remove();
      });

      activeLink.after(nextLink);
    }

    return {
      update(params) {
        const nextParams = new URLSearchParams(params);
        if (versionParam) {
          nextParams.set("v", versionParam);
        }
        swapToHref(`${basePath}?${nextParams.toString()}`);
      },
      restore() {
        swapToHref(originalHref);
      },
    };
  }

  Behaviour.specify(".my-palette-config", "material-you-palette-config", 0, (root) => {
    const previewUrl = root.dataset.previewUrl;
    const colorPicker = root.querySelector(".my-palette-config__color-picker");
    const hexInput = root.querySelector(".my-palette-config__color-hex");
    const schemeSelect = root.querySelector("select[name$='scheme']");
    const schemeDescription = schemeSelect?.closest(".jenkins-form-item")?.querySelector(".jenkins-form-description");
    const contrastSelect = root.querySelector("select[name$='contrast']");
    const lightCard = root.querySelector("[data-preview-mode='light']");
    const darkCard = root.querySelector("[data-preview-mode='dark']");

    if (!previewUrl || !colorPicker || !hexInput) {
      return;
    }

    const lightSwapper = createStylesheetSwapper("light.css");
    const darkSwapper = createStylesheetSwapper("dark.css");
    const customToggle = document.querySelector("input[type='checkbox'][name$='customThemeEnabled']");

    let timer = null;
    let activeController = null;

    function buildParams() {
      const hex = normalizeHex(hexInput.value) || normalizeHex(colorPicker.value) || "#6750A4";
      return new URLSearchParams({
        c: hex.substring(1),
        s: schemeSelect?.value || "TONAL_SPOT",
        k: contrastSelect?.value || "STANDARD",
      });
    }

    function updatePageStylesheets(params) {
      if (customToggle && !customToggle.checked) {
        lightSwapper?.restore();
        darkSwapper?.restore();
        return;
      }
      lightSwapper?.update(params);
      darkSwapper?.update(params);
    }

    function refreshPreview(applyToPage) {
      activeController?.abort();
      const controller = new AbortController();
      activeController = controller;

      const params = buildParams();
      if (applyToPage) {
        updatePageStylesheets(params);
      }

      fetch(`${previewUrl}?${params.toString()}`, {
        credentials: "same-origin",
        signal: controller.signal,
      })
        .then((resp) => (resp.ok ? resp.json() : null))
        .then((data) => {
          if (!data || controller.signal.aborted) {
            return;
          }
          applyTokens(lightCard, data.light);
          applyTokens(darkCard, data.dark);
        })
        .catch(() => {
          // Ignore aborted or transient network errors during live preview
        });
    }

    function schedulePreview() {
      window.clearTimeout(timer);
      timer = window.setTimeout(() => refreshPreview(true), 80);
    }

    colorPicker.addEventListener("input", () => {
      const normalized = normalizeHex(colorPicker.value);
      if (normalized) {
        hexInput.value = normalized;
        hexInput.dispatchEvent(new Event("change", { bubbles: true }));
        schedulePreview();
      }
    });

    hexInput.addEventListener("input", () => {
      const normalized = normalizeHex(hexInput.value);
      if (normalized) {
        colorPicker.value = normalized;
        schedulePreview();
      }
    });

    function updateSchemeDescription() {
      if (!schemeSelect || !schemeDescription) {
        return;
      }
      const match = root.querySelector(`[data-scheme-description='${schemeSelect.value}']`);
      if (match) {
        schemeDescription.textContent = match.textContent;
      }
    }

    schemeSelect?.addEventListener("change", () => {
      updateSchemeDescription();
      schedulePreview();
    });
    contrastSelect?.addEventListener("change", schedulePreview);
    customToggle?.addEventListener("change", () => updatePageStylesheets(buildParams()));

    const initial = normalizeHex(hexInput.value);
    if (initial) {
      colorPicker.value = initial;
    }
    updateSchemeDescription();
    refreshPreview(false);
  });
})();
