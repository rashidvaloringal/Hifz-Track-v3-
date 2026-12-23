# Al-Halaqah — Native Android / Offline status

## Source and build
The application UI remains based on the existing `www/index.html`. Capacitor 6 packages the local `www` directory; no remote `server.url` is configured. The GitHub Actions workflow builds the APK and copies the native Java plugins into the generated Android project.

## Bundled Quran fonts
All 604 QCF V1 page fonts are stored at `www/fonts/qcf-v1/p1.woff2` through `p604.woff2`. The workflow verifies every file before building. The reader loads each page font from this local folder; it no longer needs the Quran font CDN as a fallback. A full 604/604 set is required.

## Native plugins
- `ImmersiveModePlugin`: native immersive fullscreen.
- `PersistentDataPlugin`: Android Storage Access Framework folder selection, JSON backup and student-photo persistence.
- `ReportPrinterPlugin`: generates a PDF and opens Android's document picker to save it.
- `OfflineAudioPlugin`: selects a folder and plays ayah-named or surah-named MP3 files. Surah audio seeking uses `www/mishari_alafasy_sura.db`.

## Offline audio requirements
Audio files are not bundled in this repository. Select a folder from Settings → Audio → Offline Audio Folder. Supported names:
- Per ayah: `001001.mp3`, `001002.mp3`, etc.
- Per surah: `001.mp3` through `114.mp3`.

The current plugin searches the selected folder's immediate children only. Keep MP3s directly in that folder, not nested subfolders. If no local file is available, the web player may attempt the existing EveryAyah online source; that fallback is not offline.

## What offline means here
QCF Quran page fonts are bundled. Quran CSV data and the main app are local assets/IndexedDB. Google Fonts CSS remains an optional online typography source; system fonts are used when unavailable. Audio requires the user's own MP3 files for offline playback. Therefore, do not describe every feature as fully offline until airplane-mode testing has been completed.

## Build and test
The workflow runs on pushes to `native-offline-integration`, `integration-mainline`, and `main`. For this development task, only `native-offline-integration` should be used. Build success confirms source compilation and packaging, not physical-device compatibility.

Test on the target Android tablet:
1. Install and open; inspect all 604 Madani pages and Indo-Pak pages.
2. Test fullscreen enter/exit.
3. Select an audio folder and play known ayah/surah files, including after app restart.
4. Save a PDF report.
5. Select a persistent backup folder; backup, close, reopen, and restore.
6. Enable airplane mode, force-stop, relaunch, and verify Quran reading, data persistence and local audio.
7. Confirm all required flows on the actual Android version/device.
