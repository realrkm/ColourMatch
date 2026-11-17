---
name: colourmatch-color-engine
description: Guidelines and mathematical invariants for maintaining and extending ColourMatch's color science engine (CIELAB, CIEDE2000, white-balance calibration, harmonies, lighting/sheen simulation, and WallVisualizerEngine).
---

# ColourMatch Color Engine Skill

Use this skill whenever modifying files in `app/src/main/java/com/colourmatch/app/core/color/` or `app/src/test/java/com/colourmatch/app/core/color/`.

## Architecture & Key Files
- `ColorModels.kt`: Immutable value types (`RgbColor`, `HslColor`, `CmykColor`, `LabColor`, `WhiteBalanceCalibration`, `LightingPreset`, `PaintSheen`, `HarmonyType`, `HarmonyPalette`).
- `ColorConverter.kt`: sRGB ↔ Linear RGB ↔ CIE XYZ (D65) ↔ CIELAB conversions, HEX/HSL/CMYK conversions, white-balance gain calibration, Kelvin/sheen simulation, and relative luminance.
- `DeltaE.kt`: Full CIEDE2000 (`ciede2000(lab1, lab2)`) implementation and `matchQualityLabel`.
- `HarmonyGenerator.kt`: Generates `COMPLEMENTARY`, `ANALOGOUS`, `TRIADIC`, `SPLIT_COMPLEMENTARY`, `MONOCHROMATIC`, and `ROOM_60_30_10` palettes.
- `WallVisualizerEngine.kt`: On-device edge-aware 4-connected BFS region growing + luminance-preserving Lab blending.

## Invariants & Rules
1. **D65 White Point**: All `rgbToLab` / `labToRgb` conversions use the CIE D65 reference white (`Xn = 0.95047, Yn = 1.00000, Zn = 1.08883`). Do not mix D50 and D65 without chromatic adaptation.
2. **CIEDE2000 Accuracy**: Any change to `DeltaE.ciede2000` MUST continue to pass `DeltaETest` (Sharma, Wu, Dalal 2005 reference pairs within `0.0005`, symmetry, and identity `0.0`).
3. **Off-Main-Thread Execution**: `WallVisualizerEngine.recolorWall` operates on full bitmaps (`ARGB_8888`) and MUST only be called from `Dispatchers.Default` (never on the Compose UI thread).
4. **Unit Tests**: Always run `.\gradlew.bat :app:testDebugUnitTest --tests "com.colourmatch.app.core.color.*"` after editing any color engine file.
