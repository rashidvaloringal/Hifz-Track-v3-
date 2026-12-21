# Hifz Track V3 — Feature preservation audit

This V3 build source retains the original `www/index.html` application rather than replacing it with a reduced demo. The existing application controls found in the source include:

- Quran reader page navigation: previous/next, first page, jump to page.
- Madani / IndoPak Mushaf switching.
- Student selection, add/edit/remove student, student management and class/batch fields.
- Lesson start/end, lesson category management, lesson history.
- Marking tools: underline, highlight, Ghalat/error, Tajweed, select/play, undo, clear page marks.
- Pencil free drawing and pencil eraser, clear page pencil marks.
- Ayah actions: play ayah, start lesson here, end lesson here.
- Progress reports, student/date range filters, report settings, print/save as PDF.
- Institution settings and category settings.
- Audio settings and reciter selection.
- Batch download/sync, backup/export, restore/import, cache clearing.
- PWA install/update/about controls.

## V3 changes included
- Local-first lookup for QCF V1 fonts at `www/fonts/qcf-v1/p1.woff2` through `p604.woff2`.
- Workflow checks that all 604 font files exist before building.
- Capacitor 6 / Java 17 build target with Android `minSdkVersion 24` (Android 7.0).
- SDK package installation avoids the deprecated standalone `tools` package that caused the earlier workflow failure.

## Not yet implemented / must not be assumed complete
- Mishary Alafasy complete audio download manager and persistent shared-storage folder.
- Native Android folder picker / permission persistence for external shared storage.
- Guarantee that app data and every feature works fully offline. Each feature still needs offline testing and any remote calls must be migrated.
- Compatibility verification on the MODIO M19 physical tablet. Build success alone is not device verification.
- The `DigitalKhattQuranic.otf` asset mentioned by the source, which was not present in the inspected repository files.

Do not remove or rewrite original UI modules during later offline work. Extend them, then test every item above.
