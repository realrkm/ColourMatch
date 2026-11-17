# ColourMatch

**Digital Spectrophotometer, Paint Matcher & Interior Design Studio for Android**

ColourMatch turns your Android camera into a portable color-matching and interior design studio. Point your camera at any physical surface—paint chips, fabric, wood, or walls—to capture calibrated HEX, RGB, HSL, CMYK, and CIELAB ($L^*a^*b^*$) values, match them perceptually against popular paint catalogs using **CIEDE2000 ($\Delta E_{00}$)**, preview lighting/sheen conditions, recolor room walls offline, and export studio-ready palettes.

---

## Features

- **Live Camera Spectrophotometer (`Scan`)**
  - Real-time CameraX `ImageAnalysis` sampling a 16×16 center reticle in YUV\_420\_888 → RGB.
  - **White-Paper / Gray-Card Calibration**: Compute per-channel RGB gain factors under current ambient lighting, with a live `Calibrated` badge and one-tap reset.
  - **Torch & Freeze Controls**: Toggle flashlight for consistent illumination or freeze a reading to inspect details.
- **Perceptual Paint Matching (`Catalog`)**
  - Bundled offline catalog of **120 curated paint colors** across **Sherwin-Williams**, **Benjamin Moore**, **Behr**, **RAL Classic**, and **Standard** palettes (`app/src/main/assets/paint_catalog.json`).
  - Ranked matching via full **CIEDE2000 ($\Delta E_{00}$)** perceptual color difference (`Exact Match`, `Very Close`, `Close Match`, `Approximate`).
  - Search by color name, brand code, or `#HEX` with brand filter chips.
- **Color Detail, Harmonies & Lighting Simulator**
  - Tap-to-copy **HEX, RGB, HSL, CMYK, and CIELAB** readouts.
  - **Lighting & Sheen Simulator**: Preview any swatch under **Warm 2700K**, **Neutral 4000K**, and **Daylight 6500K** across **Matte**, **Eggshell**, **Satin**, and **Semi-Gloss** finishes.
  - **Color Harmony Generator**: Complementary, Analogous, Triadic, Split-Complementary, Monochromatic, and **60-30-10 Room Rule** palettes.
- **Offline Room Wall Visualizer (`Visualizer`)**
  - Ships with a built-in architectural sample room so you can test wall recoloring immediately, plus Gallery photo import and Camera capture.
  - On-device edge-aware region flood-fill + luminance-preserving CIELAB blending (`WallVisualizerEngine`) keeps natural wall shadows and highlights intact.
  - Undo stack, Reset, **Hold-to-Compare**, Edge Tolerance slider, and PNG sharing.
- **Room Mood Boards & Studio Exports (`Boards`)**
  - 100% offline local-first persistence via **Room** (`mood_boards` & `saved_swatches` tables).
  - Export any swatch, harmony, or mood board as a **PNG Palette Card**, **PDF Spec Sheet**, or **Adobe Swatch Exchange (`.ase`)** file.
- **Color-Neutral Studio UI**
  - Custom Studio Dark (`#0E1014`) and Studio Light (`#F7F8FA`) themes with **Material You dynamic color disabled** so UI tinting never skews color perception.
- **In-App Use Cases & Studio Presets Modal**
  - Accessible via the **Use Cases** pill in the studio bar, providing 6 ready-to-apply interior design presets with one-tap **Preview Wall** and **Save Board** actions.

---

## Ideal Use Cases & Studio Presets

ColourMatch ships with 6 curated workflows built directly into the **Use Cases & Presets** modal:

1. **Organic Living Room (60-30-10)** — *Room Palette*
   - Balance `60%` warm greige walls (`SW 7029 Agreeable Gray · #D1CBC1`), `30%` muted sage (`SW 6204 Sea Salt · #9CAFA9`), and `10%` terracotta accent (`SW 7701 Cavern Clay · #AA6F59`).
2. **North-Facing Room Warmth Check** — *Lighting Check*
   - Counteract cool northern daylight by comparing `SW 7008 Alabaster` (`#EDEAE0`) and `BM OC-45 Swiss Coffee` (`#EAE6DC`) across **2700K / 4000K / 6500K** and **Matte / Eggshell** sheen before purchasing paint.
3. **Dramatic Accent Wall & Crisp Trim** — *Wall Preview*
   - Tap a wall in the Visualizer with `BM HC-154 Hale Navy` (`#3E4A59`) paired against `BM OC-65 Chantilly Lace` (`#F5F6F2`) trim and use **Hold-to-Compare** to evaluate contrast.
4. **Fabric, Rug & Sofa Color Match** — *Camera Match*
   - Calibrate white balance on a sheet of paper, point the camera reticle at upholstery, rugs, or wood flooring, freeze the reading, and pull the closest **CIEDE2000** paint matches.
5. **Kitchen Cabinetry & Linen Balance** — *Wall Preview*
   - Preview `SW 9130 Evergreen Fog` (`#8D968A`) cabinetry with `SW 7005 Pure White` (`#EFEFE9`) walls and `SW 7069 Iron Ore` (`#434341`) hardware.
6. **Designer & Contractor Spec Handoff** — *Client Handoff*
   - Generate a structured Room Mood Board (`SW 7036 Accessible Beige`, `SW 7048 Urbane Bronze`, `SW 6244 Naval`) and export as a **PNG palette card**, **PDF spec sheet**, or **Adobe `.ASE` swatch file**.

---

## Tech Stack & Architecture

- **Language & UI**: Kotlin 2.0, Jetpack Compose, Material 3, Navigation Compose
- **DI & Persistence**: Hilt, Room (with KSP)
- **Camera & Media**: CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`), Accompanist Permissions
- **Serialization & Testing**: `kotlinx.serialization`, JUnit 4, Google Truth, Coroutines Test
- **SDK Targets**: `minSdk 26` (Android 8.0+) · `compileSdk 35` · `targetSdk 35`

```
app/src/main/java/com/colourmatch/app/
├── core/
│   ├── color/          # ColorConverter, DeltaE (CIEDE2000), HarmonyGenerator, WallVisualizerEngine
│   └── export/         # PaletteExporter (PNG, PDF, Adobe .ASE) & FileProvider sharing
├── data/
│   ├── catalog/        # PaintCatalogRepository (loads assets/paint_catalog.json)
│   ├── local/          # Room database, DAOs, MoodBoardRepository
│   └── model/          # PaintSwatch, PaintMatch
├── di/                 # Hilt DataModule
└── ui/
    ├── boards/         # BoardsScreen & BoardsViewModel
    ├── catalog/        # CatalogScreen & CatalogViewModel
    ├── components/     # ColorDetailBottomSheet, ColorSwatchCard, DeltaEBadge
    ├── navigation/     # ColourMatchNavHost (4-tab Studio navigation)
    ├── scan/           # ScanScreen & ScanViewModel (CameraX spectrophotometer)
    ├── theme/          # Color-neutral Studio Dark/Light theme & monospace type
    └── visualizer/     # VisualizerScreen & VisualizerViewModel
```

---

## Building & Running Tests

### Prerequisites
- **JDK 17** (`JAVA_HOME` pointing to JDK 17)
- **Android SDK 35** configured in `local.properties` (`sdk.dir=...`)

### Commands (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

### Commands (macOS / Linux)
```bash
export JAVA_HOME=/path/to/jdk-17
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

The debug APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

---

## Agent Skills (`.agents/skills/`)

This repository includes dedicated skills in [`.agents/skills/`](.agents/skills/) for AI coding agents maintaining or extending ColourMatch:

| Skill | Purpose |
| :--- | :--- |
| [`colourmatch-color-engine`](.agents/skills/colourmatch-color-engine/SKILL.md) | Rules and mathematical invariants for CIELAB, CIEDE2000, white-balance calibration, harmonies, and `WallVisualizerEngine`. |
| [`colourmatch-ui-studio`](.agents/skills/colourmatch-ui-studio/SKILL.md) | Guidelines for preserving the color-neutral Studio theme (no dynamic color), `ColorDetailBottomSheet`, and Compose screens. |
| [`colourmatch-build-verify`](.agents/skills/colourmatch-build-verify/SKILL.md) | Build, JDK 17, KSP/Room, and unit-test verification checklist before committing changes. |
