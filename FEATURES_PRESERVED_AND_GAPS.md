# Hifz Track V3 — Feature and native integration audit

## Existing app retained
The new branch starts from `integration-mainline` and retains its existing `www/index.html`, Quran reader, student management, lesson tracking, marking/drawing tools, reports, settings, IndexedDB data and PWA behavior. The UI was extended only in Audio Settings to expose the native offline audio folder picker.

## Native Android additions
- Immersive fullscreen plugin.
- Persistent backup / restore and student photo storage through Android SAF.
- Native PDF report generation and Android document picker save.
- Offline audio plugin with SAF folder selection and MediaPlayer playback.
- Existing Capacitor app identity: `com.alhalaqah.hifz`.
- Android minimum SDK configured by workflow to API 24.
- QCF V1 page fonts: 604/604 bundled and verified by workflow.

## Offline details
- QCF page fonts load from local `www/fonts/qcf-v1`; the Quran font CDN fallback was removed.
- Audio MP3s are not bundled. User must select a folder containing files named `001001.mp3` or `001.mp3` etc. The current plugin scans direct children only.
- If a local audio file is missing, the existing online EveryAyah fallback may be attempted.
- Google Fonts CSS remains external for preferred UI fonts; system fallback is available offline.
- `www/mishari_alafasy_sura.db` is used by the native audio plugin for per-ayah seeking in surah MP3 files.
- `www/data/quran_offline.db` is not required by the current app and is not checked by the workflow; Quran data continues to use its existing CSV/IndexedDB flow.

## Must be verified on a physical device
- Android SAF permission persistence and SD card provider compatibility.
- Offline audio file discovery and playback after app restart.
- Native PDF save and persistent backup/restore.
- Fullscreen enter/exit.
- Airplane-mode startup and Quran reading.
- Compatibility with the target tablet and Android version.

A successful GitHub Actions APK build is not a substitute for physical-device testing.
