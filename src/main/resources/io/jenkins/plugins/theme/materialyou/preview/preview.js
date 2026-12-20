(function () {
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

  Behaviour.specify(".my-palette-config", "material-you-palette-config", 0, function (root) {
    const previewUrl = root.dataset.previewUrl;
    const colorPicker = root.querySelector(".my-palette-config__color-picker");
    const hexInput = root.querySelector(".my-palette-config__color-hex");
    const schemeSelect = root.querySelector("select[name$='scheme']");
    const contrastSelect = root.querySelector("select[name$='contrast']");
    const lightCard = root.querySelector("[data-preview-mode='light']");
    const darkCard = root.querySelector("[data-preview-mode='dark']");

    if (!previewUrl || !colorPicker || !hexInput) {
      return;
    }

    let timer = null;
    let activeController = null;

    function refreshPreview() {
      if (activeController) {
        activeController.abort();
      }
      const controller = new AbortController();
      activeController = controller;

      const hex = normalizeHex(hexInput.value) || normalizeHex(colorPicker.value) || "#6750A4";
      const params = new URLSearchParams({
        c: hex.substring(1),
        s: schemeSelect && schemeSelect.value ? schemeSelect.value : "TONAL_SPOT",
        k: contrastSelect && contrastSelect.value ? contrastSelect.value : "STANDARD",
      });

      fetch(previewUrl + "?" + params.toString(), {
        credentials: "same-origin",
        signal: controller.signal,
      })
        .then(function (resp) {
          return resp.ok ? resp.json() : null;
        })
        .then(function (data) {
          if (!data || controller.signal.aborted) {
            return;
          }
          applyTokens(lightCard, data.light);
          applyTokens(darkCard, data.dark);
        })
        .catch(function () {
          // Ignore aborted or transient network errors during live preview
        });
    }

    function schedulePreview() {
      window.clearTimeout(timer);
      timer = window.setTimeout(refreshPreview, 80);
    }

    colorPicker.addEventListener("input", function () {
      const normalized = normalizeHex(colorPicker.value);
      if (normalized) {
        hexInput.value = normalized;
        hexInput.dispatchEvent(new Event("change", { bubbles: true }));
        schedulePreview();
      }
    });

    hexInput.addEventListener("input", function () {
      const normalized = normalizeHex(hexInput.value);
      if (normalized) {
        colorPicker.value = normalized;
        schedulePreview();
      }
    });

    if (schemeSelect) {
      schemeSelect.addEventListener("change", schedulePreview);
    }
    if (contrastSelect) {
      contrastSelect.addEventListener("change", schedulePreview);
    }

    const initial = normalizeHex(hexInput.value);
    if (initial) {
      colorPicker.value = initial;
    }
    refreshPreview();
  });
})();
