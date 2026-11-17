---
name: colourmatch-build-verify
description: Build, JDK 17, Room/KSP, and test verification workflow for ColourMatch on Windows, macOS, and Linux.
---

# ColourMatch Build & Verify Skill

Use this skill before committing or pushing any changes to the ColourMatch Android project.

## Environment Requirements
- **JDK 17**: AGP 8.7.3 + Kotlin 2.0.21 + KSP 2.0.21-1.0.28 require JDK 17 (`C:\Program Files\Java\jdk-17` on Windows). Do not run Gradle with JDK 27+.
- **Android SDK**: `compileSdk 35`, `minSdk 26`, `targetSdk 35`. Ensure `local.properties` points to your local Android SDK (`local.properties` is gitignored).

## Verification Commands (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

## Checklist Before Pushing
1. `:app:kspDebugKotlin` and `:app:compileDebugKotlin` succeed with zero errors.
2. `:app:testDebugUnitTest` passes all unit tests (`core.color.*` and `data.*`).
3. `:app:assembleDebug` produces `app/build/outputs/apk/debug/app-debug.apk`.
4. Never commit `local.properties`, `.gradle/`, `build/`, or `.idea/` artifacts.
