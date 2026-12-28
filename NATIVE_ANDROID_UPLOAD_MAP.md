# Native Android upload map

Upload the contents of the extracted `Al-Halaqah-Native-Android` folder into this branch. Do not upload the outer folder itself.

Root:
- settings.gradle.kts
- build.gradle.kts
- gradle.properties
- README_NATIVE_ANDROID_ML.md

Upload the complete app/ folder, preserving all subfolders and filenames.
Also upload scripts/convert_woff2_to_ttf.py and .github/workflows/build-native-android.yml.

Important assets (do not omit):
- app/src/main/assets/quran_static.db
- app/src/main/assets/mishari_alafasy_sura.db
- app/src/main/assets/fonts/DigitalKhattIndoPak.otf
- app/src/main/assets/fonts/qcf-v1/p1.woff2 through p5.woff2

Keep the target branch set to native-android, never main. Keep .gitkeep placeholders until the real files are uploaded.
