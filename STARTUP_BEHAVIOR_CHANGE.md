# Startup behavior change

- Existing Quran data: hide splash immediately.
- Retry missing QCF page fonts quietly in the background when online.
- First-time CSV ingestion: show setup only while core data is prepared, then open the app.
- Missing fonts retry on later online launches.

This source-level change still needs Android 7.0 WebView testing.
