# Al-Halaqah — Android APK build and offline status

## Build source

The Android app is built from the original application in `www/index.html` using Capacitor 6. The CI workflow creates the Android project, adds the native plugins used by the app, packages the local web assets, and builds a signed release APK.

- App ID: `com.alhalaqah.hifz`
- Current CI release version: `3.1.0` (versionCode 8)
- Minimum Android SDK: API 24 (Android 7.0)
- Java: 17
- Node.js: 20

## Quran data and fonts

The repository already contains the Quran CSV data and the complete QCF V1 page-font set under `www/fonts/qcf-v1/`.

- Madani layout: `www/qpcv1-35.csv`
- Indo-Pak layout: `www/indpak-20.csv`
- Word registry: `www/word.csv`
- QCF V1 fonts: `p1.woff2` through `p604.woff2`
- Indo-Pak font: `www/DigitalKhattIndoPak.otf`

The build workflow verifies all 604 QCF font files before compiling. They are packaged as local app assets; no separate font ZIP upload or first-run font download should be required for these bundled files.

## Native Android integrations

The release workflow generates and registers native Capacitor plugins for:
- Immersive full-screen mode.
- Persistent backup to a user-selected Android document folder, including student photos.
- Native PDF report generation.

The user must grant folder access before permanent external backups can be written. The app's IndexedDB data remains local to the app installation; clearing app data or uninstalling can remove it. Keep external backups and test restore before relying on them.

## Build and download

Open GitHub Actions and run **Build Hifz Track V3 Lite APK**, or push to `main` / `fix/word-mark-persistence-apk`.

The workflow:
1. Verifies required source files and all 604 fonts.
2. Checks the actual `www/index.html` inline application JavaScript syntax.
3. Generates and syncs the Capacitor Android project.
4. Adds native integrations and verifies launcher icons and app identity.
5. Builds the release APK using the configured permanent signing key.
6. Verifies package ID, version, embedded icon and signing-certificate fingerprint.
7. Uploads `Hifz-Track-v3-Lite-v3.1.0.apk` as a workflow artifact.

Use the artifact from the successful **Build Hifz Track V3 Lite APK** run. Do not install an APK from the separate minimal/debug workflow; that workflow was removed because it did not include all custom native integrations.

## Offline limitations and required device tests

- The 604 QCF page fonts and Quran CSV datasets are packaged locally.
- Google Fonts CSS remains an online preference; system fallbacks are used when unavailable.
- Recitation MP3 audio is not included as a complete offline audio library. Audio playback/download behavior must be tested with the actual network and local audio files.
- Test student records, lessons, marks, pencil drawings, backup and restore, and PDF saving on the target tablet.
- Test page rendering in both Madani and Indo-Pak modes, including representative pages throughout the Mushaf.
- Test airplane mode after a cold app restart.
- Test the generated APK on the target Android 7/9/10 device before classroom use. CI success proves source checks and compilation, not physical-device behavior.

## Release signing

The release APK is signed using the permanent Hifz Track keystore configured in GitHub Actions secrets. The workflow checks the certificate fingerprint before uploading. Preserve that signing key for all future updates; a different key will prevent Android from installing an update over the existing app.
