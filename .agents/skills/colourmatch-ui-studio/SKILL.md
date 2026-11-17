---
name: colourmatch-ui-studio
description: Design system and Compose UI guidelines for ColourMatch's Color-Neutral Studio theme, shared ColorDetailBottomSheet, CameraX ScanScreen, Visualizer, Catalog, and Boards screens.
---

# ColourMatch Studio UI Skill

Use this skill whenever modifying files in `app/src/main/java/com/colourmatch/app/ui/`.

## Core Design Rules
1. **Never Enable Dynamic Color**: `ColourMatchTheme` (`ui/theme/Theme.kt`) intentionally disables Material You `dynamicColor`. A color-matching app MUST use a color-neutral Studio Dark (`#0E1014`) or Studio Light (`#F7F8FA`) background so system wallpaper tints never bias the user's perception of paint swatches.
2. **Monospace Technical Readouts**: Always render HEX, RGB, HSL, CMYK, CIELAB, and $\Delta E_{00}$ values using `StudioMonoTypography` or `FontFamily.Monospace` for clean tabular alignment.
3. **Shared `ColorDetailBottomSheet`**: Reuse `ui/components/ColorDetailBottomSheet.kt` across `ScanScreen`, `CatalogScreen`, and `BoardsScreen` rather than duplicating harmony/lighting/export sheets.
4. **Adaptive Contrast on Swatches**: When placing text or icons over a color swatch, always check `ColorConverter.isLightColor(rgb)` to choose dark (`#111318`) or light (`#F9FAFB`) foreground ink.
5. **CameraX Lifecycle**: In `ScanScreen`, bind `Preview` and `ImageAnalysis` to `LocalLifecycleOwner.current` and close every `ImageProxy` in a `try/finally` block on a single-thread executor.
