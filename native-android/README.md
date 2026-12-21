# Hifz Track — Native Android

A separate Kotlin/Android implementation track. The existing Capacitor project and its build workflow remain untouched.

- Minimum Android: API 24 (Android 7.0).
- Native UI: Android Views; no WebView wrapper.
- Persistence: Room/SQLite.
- Quran renderer: custom native page/line renderer (pending).
- Reports: Android PDF generation (pending).
- Offline Quran data and all 604 page fonts must be packaged and verified before feature-complete release.

The current activity is only a buildable foundation, not a usable replacement APK. Feature parity is tracked in FEATURE_PARITY_MATRIX.md. No feature should be marked complete until implemented and tested.
