# Hifz Track V3 — Feature and native integration audit

## Existing app retained
The new branch starts from `integration-mainline` and retains its existing `www/index.html`, Quran reader, student management, lesson tracking, marking/drawing tools, reports, settings, IndexedDB data and PWA behavior. The UI is still mounted from the legacy runtime inside the React shell. Audio Settings configures the automatically created HifzTrack/Audio folder; no separate audio picker is required.

## Native Android additions
- Immersive fullscreen plugin.
- Persistent backup / restore and student photo storage through Android SAF.
- Native PDF report generation and Android document picker save.
- Offline audio plugin reads MP3 files from the automatically created HifzTrack/Audio folder using the existing persisted SAF tree permission.
- Existing Capacitor app identity: `com.alhalaqah.hifz`.
- Android minimum SDK configured by workflow to API 24.
- QCF V1 page fonts: 604/604 bundled and verified by workflow.

## Offline details
- QCF page fonts load from local `www/fonts/qcf-v1`; the Quran font CDN fallback was removed.
- Audio MP3s are not bundled. User copies files directly into `HifzTrack/Audio`. The plugin scans direct children only and supports generic names such as `001001.mp3` or `001.mp3`, plus reciter-prefixed names such as `Alafasy_128kbps_001001.mp3`.
- The selected reciter-prefixed per-ayah file is preferred; a generic file is the fallback. The bundled timing database is Alafasy-specific, so other reciters should use per-ayah files for accurate ayah boundaries.
- There is no online audio fallback in the native playback path. Missing local files are reported to the user.
- Font packages imported by the Vite app are bundled into the local build. Any runtime data synchronization remains an explicit online operation; it is not an audio fallback.
- `www/mishari_alafasy_sura.db` is packaged as an Android asset and used by the native audio plugin for per-ayah seeking in surah MP3 files. If a timing row for the final ayah has no following row, playback naturally ends at the MP3 duration.
- `www/data/quran_offline.db` is not required by the current app and is not checked by the workflow; Quran data continues to use its existing CSV/IndexedDB flow.

## Must be verified on a physical device
- Android SAF permission persistence and SD card provider compatibility.
- Offline audio file discovery and playback after app restart.
- Native PDF save and persistent backup/restore.
- Fullscreen enter/exit.
- Airplane-mode startup and Quran reading.
- Compatibility with the target tablet and Android version.

A successful GitHub Actions APK build is not a substitute for physical-device testing.


## Current implementation limits / verification notes
- React is currently a migration shell: `www/src/App.tsx` mounts the existing legacy UI and loads `www/legacy-app.js`. This is not yet a full screen-by-screen React rewrite.
- Lesson start/end boundaries are stored in the lesson record. The Quran reader displays green `(` and red `)` boundary markers on the selected ayahs; markers are visual overlays and do not alter Quran text.
- No Daily Class Board implementation is present in this branch or in the repository's main branch as inspected. It cannot be described as a preserved feature until its original behavior and data requirements are supplied.
- The build workflow copies `native-android/java/com/alhalaqah/hifz/PersistentDataPlugin.java` into the generated Android project so the packaged plugin uses the same implementation as the reviewed source.
- A successful build does not verify real SAF provider behavior, actual audio output, timing accuracy, PDF rendering or backup recovery on a device.
