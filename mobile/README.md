# SpamShield Mobile (Android)

Android companion app for SpamShield AI. It explains *why* a text looks like spam, lets you
convene the "jury of 10" models, and teaches users to spot scams with a swipe game.

Kotlin, Jetpack Compose (Material 2), Retrofit. No SMS or contacts permission; messages arrive via
the share sheet, text-selection menu, or paste.

## Requirements (works with Android Studio Bumblebee 2021.1.1)

- Android Studio Bumblebee (2021.1.1) or newer. It bundles JDK 11, which is what this project uses.
- Android SDK Platform 32 and Build-Tools 30.0.3 (Android Studio offers to install them).
- Versions used: Android Gradle Plugin 7.1.3, Gradle 7.4.2, Kotlin 1.6.10, Compose 1.1.1.

## Open it in Android Studio

1. **File > Open** and choose this `mobile` folder (do not use "New Project").
2. If asked about the Gradle JDK, choose the embedded JDK (11). Let Gradle sync finish.
3. Create an emulator if you do not have one (API 23 or newer) and press Run on the `app` configuration.

## Run it with a backend

1. Start the backend on your computer:
   ```powershell
   cd backend
   python ..\mobile\tools\run_local_backend.py   # serves http://0.0.0.0:8417
   ```
2. The emulator reaches your computer at `http://10.0.2.2:8417/api/v1/` (the default,
   set in `gradle.properties` as `spamshieldApiUrl`).
3. On a real phone or against a deployed site, open the **About** tab, enter the server URL, and tap
   **Test connection**.

No server at hand? Turn on **Offline demo mode** in the About tab. The app answers from
`assets/demo_cache.json` (24 real backend answers) and falls back to a clearly labelled on-device
approximation for anything else.

## Command-line build

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jre"   # JDK 11 (or any JDK 11 to 17)
.\gradlew.bat assembleDebug
```

If the project lives in OneDrive and Gradle fails with "Unable to delete directory", build outside it:
`.\gradlew.bat assembleDebug "-Pspamshield.buildRoot=C:/Users/<you>/AppData/Local/spamshield-mobile-build"`.
Copying the `mobile` folder out of OneDrive also works.

## Regenerate things

- Demo cache (needs the backend virtualenv): `python mobile\tools\generate_demo_cache.py`, run from `backend`.
- Report, diagram and slides: `python mobile\docs\build_docs.py` (needs `python-docx`, `python-pptx`, `matplotlib`).
  Output goes to `mobile/docs/`.

## Layout

- `app/src/main/java/com/spamshield/mobile/data`: API client, repository (live, then demo cache, then on-device), models.
- `.../ui/scan`: Scan tab and verdict card. `.../ui/game`: Spot the Scam. `.../ui/about`: About and connection settings.
- `.../ui/components`: risk gauge, marked-up message, flag chips (custom FlowRow), evidence bars.
