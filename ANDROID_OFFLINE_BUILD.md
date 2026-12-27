# Al-Halaqah — Native Android / Offline status

## Source and build
The application UI remains based on the existing `www/index.html`. Capacitor 6 packages the local `www` directory; no remote `server.url` is configured. The GitHub Actions workflow builds the APK and copies the reviewed native Java plugin sources into the generated Android project.

## Bundled Quran fonts
All 604 QCF V1 page fonts are stored at `www/fonts/qcf-v1/p1.woff2` through `p604.woff2`. The workflow verifies every file before building.

## Native storage and plugins
- `PersistentDataPlugin`: on first launch asks the user to choose a parent folder once, then creates `HifzTrack/Audio`, `Backup`, `StudentPhotos`, `Reports`, and `Database` automatically.
- Student records, lessons, marks, drawings, settings and photos are backed up outside the app sandbox. The latest JSON backup is in `HifzTrack/Backup`.
- `OfflineAudioPlugin` uses the automatically created `HifzTrack/Audio` folder through the same persisted SAF grant; MP3s should be copied directly there. The plugin reports playback success only after MediaPlayer prepares and starts the file.
- `ImmersiveModePlugin` supports fullscreen. The Select (Play / Lesson) control, dock, and page controls remain visible in fullscreen.
- `ReportPrinterPlugin` generates a PDF and opens Android's document picker to save it.

## Reinstall and data recovery
Android removes the app's private data and its SAF permission when an app is uninstalled, but it does not normally delete the user-selected public `HifzTrack` folder. After reinstall, select the same `HifzTrack` folder again when prompted so Android can grant access and the app can restore the latest backup. Do not promise silent restore before that permission is granted.

## Offline audio requirements
Audio files are not bundled in this repository. Copy supported names directly into `HifzTrack/Audio`:
- Per ayah: `001001.mp3`, `001002.mp3`, etc.
- Per surah: `001.mp3` through `114.mp3` (Mishary Alafasy timing database).
- Optional reciter-specific per-ayah names: `Alafasy_128kbps_001001.mp3`, `Husary_128kbps_001001.mp3`, etc. The selected reciter-prefixed file is tried first, then the generic filename. Other reciters should use per-ayah files because the bundled surah timing data is Alafasy-specific.

## Build and test
Build success confirms source compilation and packaging, not physical-device compatibility. Test folder creation, backup, uninstall/reinstall restore, audio, fullscreen selection controls, PDF and airplane-mode operation on the target Android device.

## Implementation status
- The workflow must use the reviewed `native-android/PersistentDataPlugin.java` source; it must not generate a separate older implementation inline.
- Lesson boundaries display `(` before the first word of the start ayah and `)` after the final word of the end ayah. These are reader overlays, not changes to Quran text.
- The app still uses the legacy JavaScript UI runtime inside the React migration shell; full React conversion remains unfinished.
- The Daily Class Board is not present in this source branch and is not claimed as implemented.
