# Material You Theme Plugin

Dynamic Material You (Material 3) **Light** and **Dark** themes for Jenkins, generated on the fly from a single seed colour, scheme variant, and contrast level.

![Material You Light and Dark Jenkins Dashboard](docs/dashboard.webp)

## Features

- **Light & Dark themes** — Registers namespaced `Material You Light` and `Material You Dark` themes in the Jenkins Theme Manager picker, with automatic system appearance switching.
- **All 9 Material 3 schemes** — `Tonal Spot`, `Content`, `Fidelity`, `Vibrant`, `Expressive`, `Neutral`, `Monochrome`, `Rainbow`, and `Fruit Salad`.
- **Contrast presets** — `Standard`, `Medium`, and `High`.
- **Harmonized status colours** — Jenkins semantic colours (`red`, `green`, `orange`, `blue`, etc.) are gently harmonised toward your seed hue while remaining recognisable.
- **Instance & per-user configuration** — Configure defaults in **Manage Jenkins → Appearance**, with optional per-user overrides in **User → Appearance** (respecting *Do not allow users to select a different theme*).
- **Live preview** — Changes update the Appearance page, Theme Picker cards, and inline Light/Dark swatches immediately.
- **Configuration as Code (JCasC)** — Full declarative configuration and export support.

## Appearance Configuration

![Material You Theme configuration in Jenkins Appearance](docs/appearance-page.webp)

## Requirements

- Jenkins LTS **2.580.3** or newer (Java 21)
- [Theme Manager Plugin](https://plugins.jenkins.io/theme-manager/)

## Configuration as Code (JCasC)

```yaml
appearance:
  materialYouTheme:
    seedColor: "#0B57D0"
    scheme: EXPRESSIVE
    contrast: HIGH
  themeManager:
    theme:
      light: "materialYouLight"
      dark: "materialYouDark"
```

## Development

```bash
mvn verify                                         # Run tests, SpotBugs, Spotless, and build the .hpi
mvn hpi:run                                        # Launch a local Jenkins instance with the plugin installed
java scripts/SyncMaterialColorUtilities.java       # Sync vendored material-color-utilities sources (Java 25+)
```

## License

This plugin is licensed under the [MIT License](LICENSE).

Includes vendored Java sources from Google's [material-color-utilities](https://github.com/material-foundation/material-color-utilities) under the [Apache License 2.0](LICENSE-APACHE-2.0). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for details.
