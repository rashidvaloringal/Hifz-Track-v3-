# Hifz Track Native — Technical Architecture & Migration Blueprint

Status: Architecture baseline (not a claim that the Native app is implemented)
Target branch: native-rebuild
Primary device: MODIO M19, Android 7.0 / API 24, MediaTek MT6735
Product rule: preserve the existing Hifz Track UI, navigation, wording, workflows, data meaning, and every feature. Replace internals only.

## 1. Non-negotiable product requirements

1. No existing screen, menu, control, action, report field, setting, marking tool, or workflow may be removed.
2. The new app must look and behave like the existing Hifz Track app. UI changes require explicit approval; platform-specific adaptations must preserve the same visual hierarchy and interaction.
3. Keep the existing source intact during migration. This branch documents and builds the Native replacement alongside the current source until parity is proven.
4. Offline-first: Quran data, 604 QCF page fonts, IndoPak resources, student/lesson data, marking, reports, and audio playback must work without a network after setup.
5. Android 7 / API 24 is a hard compatibility floor and the primary physical-device test target.
6. Never claim a feature is complete based only on compilation. Completion requires a feature test and a parity check against the existing app.

## 2. Repository evidence captured

The inspected main branch contains 637 tracked paths at audit time:
- www/index.html (approximately 134.8 KB), the current application shell and JavaScript.
- www/qpcv1-35.csv, www/indpak-20.csv, and www/word.csv.
- www/DigitalKhattIndoPak.otf.
- www/fonts/qcf-v1/p1.woff2 through p604.woff2 (604 files).
- www/mishari_alafasy_sura.db (audio timing/index database; not the MP3 collection).
- www/icon.svg.
- Capacitor configuration and Android build workflow.
- No native app/src Android source tree was present at audit time.

Known source feature groups from the existing source and prior feature inventory:
- Quran page navigation, first/next/previous/jump, Madani/IndoPak selection.
- Student selection and student create/edit/delete, class/batch and notes.
- Lesson start/end, categories, lesson history and lesson range fields.
- Underline, highlight, Ghalat, Tajweed, select/play, undo and clear marks.
- Pencil drawing, pencil eraser and clear drawing.
- Ayah actions: play, start lesson here, end lesson here.
- Reports, student/date filters, report settings, institution settings, print/PDF.
- Audio settings and reciter selection.
- Batch download/sync, backup/export, restore/import, cache clearing, app/about/update controls.

Known gaps that must be implemented or verified:
- Full Mishary Alafasy MP3 set and its exact filenames/manifest.
- Persistent shared-folder selection and Android 7 storage permission behavior.
- Complete offline dependency audit, including external fonts/CDNs/remote requests.
- Full PDF export (not merely invoking Android print UI).
- Device-tested layout and renderer.
- Missing DigitalKhattQuranic.otf referenced by old source, if still required by the Madani/other rendering path.
- Existing local storage schemas and export formats must be inspected before Room migration.

## 3. Target technical stack

- Language: Kotlin.
- UI: Android XML layouts + custom Views (avoid a wholesale visual redesign).
- Quran rendering: custom Canvas/View renderer with precomputed page/line/word layout; use existing page-specific QCF fonts and existing Quran CSV data.
- Database: Room over SQLite, with explicit schema migrations and repositories.
- Async: Kotlin coroutines; keep heavy parsing, PDF creation and backup work off the UI thread.
- Audio: Android MediaPlayer or a compatible API-24-safe playback implementation; choose after checking seek, ayah timing, background behavior and device memory.
- PDF: Android PdfDocument for deterministic direct file creation; do not depend on WebView.print or a print dialog as the only export route.
- File access: Storage Access Framework (SAF) document tree and persisted URI permissions, compatible with Android 7.
- Build: Gradle wrapper pinned to an Android Gradle Plugin / Gradle / JDK combination that supports API 24 runtime and the selected build environment.
- Tests: local JVM tests, instrumentation tests, data migration tests, and physical MODIO M19 tests.

Avoid selecting a library solely because it is the newest. Verify minSdk 24, dependency transitive minSdk, DEX/method count, APK size, ARM ABI, and performance before adoption.

## 4. UI parity strategy

Before coding each screen:
1. Capture the old screen and all visible states.
2. Inventory every control, label, menu item, validation rule, and action.
3. Record the event behavior and data changes.
4. Rebuild the same screen with Android Views and matching dimensions, colors, typography, icons and ordering.
5. Compare old/new screenshots at equivalent viewport sizes.
6. Run interaction tests for every control.
7. Record evidence in the parity matrix.

Do not replace the current UI with generic Material templates if that changes its appearance. Reuse the provided SVG/icon assets where licensing and Android rendering permit.

## 5. Quran renderer specification

### Data contract
- Inspect CSV headers, row counts, page numbers, line numbers, word sequence, surah/ayah identifiers and encoding before implementing.
- Build a validated page index from source data. Do not infer page lines by wrapping Arabic text.
- Verify every page 1–604 and both Madani and IndoPak paths.
- Determine whether QCF font glyph mapping matches the data encoding. Never assume a font file alone is sufficient.
- Confirm whether missing DigitalKhattQuranic.otf is actually required.

### Layout contract
- Keep original Mushaf page geometry and line count/placement.
- Preserve word order and line membership; no automatic reflow across lines.
- Use a page coordinate system and uniform scale-to-fit. Compute available width/height from measured content bounds and device insets.
- Avoid using justify/space-between as a substitute for authentic page word positioning. Use source word positions/line layout data if available; otherwise derive a stable line layout from validated font metrics and compare to canonical reference screenshots.
- Separate page content from overlays (marks, pencil strokes, selection, ayah actions).
- Cache only visible/adjacent pages; cap bitmap/cache memory for MT6735.
- Support portrait, landscape and immersive fullscreen.
- Do not enlarge text by distorting page proportions. Use controlled crop/fit policy agreed from reference pages.

### Required test pages
- Page 1, page 2, page 15, page 255, page 604.
- Pages with surah starts, juz starts, sajdah/ornament markers, long and short lines.
- Test both Mushaf modes, portrait/landscape, fullscreen and non-fullscreen on MODIO M19.

## 6. Database and migration design

Create a data dictionary from the existing IndexedDB/localStorage structures and backup JSON before finalizing Room entities.

Expected logical entities (not final schema until source audit):
- Student
- Lesson
- LessonCategory
- LessonMark / MarkEvent
- PageAnnotation
- PencilStroke
- InstitutionSettings
- AppSettings
- AudioSettings
- BackupMetadata / MigrationLog

Rules:
- Preserve every old field and its meaning; include legacy IDs and migration mapping.
- Use transactions for lesson save, report-related changes and restore.
- Use explicit Room migrations; no destructive fallback.
- Validate imported backups before replacing current data.
- Keep export/backup format backward-compatible where possible.
- Add integrity checks and recovery copy before migration.
- Student delete behavior must match old app (including lesson/history retention or deletion semantics).

## 7. PDF export design

- Generate PDF directly from database/report model using PdfDocument.
- Reproduce the existing report design and every configured field.
- Support one selected student.
- Support All Students as one combined report if the old behavior includes it.
- Add a separate-PDF-per-student mode that writes one file per student without repeatedly requiring a print dialog.
- Save through SAF to a user-selected folder; create predictable, safe filenames.
- Handle page breaks, long names, date ranges, empty reports, Malayalam/Arabic text, font embedding/rendering and A4 margins.
- Show progress, completion count, failures and a way to open/share generated PDFs.
- Test that PDF files are non-empty, openable, contain the expected student identity and report values.

## 8. Audio and persistent shared storage

- Preserve exact folder naming requested by user: mishari_alafasy_sura (database name) and the chosen MP3 folder name must be confirmed against existing user-provided naming; do not rename source assets.
- Existing database: www/mishari_alafasy_sura.db. Inspect schema and timing units before playback implementation.
- MP3s are not currently present in the repository evidence. Create an audio manifest only after receiving/validating the complete files and filenames.
- Use SAF tree selection on API 24, persist URI permission, and verify folder/file existence.
- Provide folder setup instructions and a repair/reselect path after permission revocation.
- Keep MP3 files in shared user-selected storage so they can remain after app uninstall; explain Android's actual permission/storage behavior.
- Verify surah/ayah timing mapping, seek, pause/resume, next/previous and missing-file handling.

## 9. Offline and resource packaging

- Bundle all 604 QCF fonts in APK assets so they are available immediately after installation.
- Keep IndoPak font and all Quran data bundled.
- Audit all network calls, CDN references, external fonts, remote icons and audio URLs.
- Replace each required runtime network dependency with bundled data or an explicit optional download flow.
- Do not package full MP3 audio in APK unless size/licensing and user choice are explicitly resolved.
- Add startup resource validation and a readable diagnostic screen.
- APK size target is an optimization goal, not permission to remove features or fonts.

## 10. Performance and device compatibility

Primary target: MODIO M19, Android 7.0/API 24, MediaTek MT6735, 10.1-inch class display.

Unknown and must be measured on device: exact resolution, density, RAM, ABI and available storage.

Performance rules:
- No large synchronous work on main thread.
- Avoid full-page bitmap generation for all 604 pages.
- Lazy-load fonts/pages and cap caches.
- Use vector/drawable assets efficiently; avoid oversized images.
- Avoid unnecessary animations and continuous redraw.
- Keep database operations indexed and transactional.
- Check startup time, page-change latency, audio start latency, memory and crash logs.

## 11. Security and reliability

- No secrets or signing keys in Git.
- Release signing credentials only through GitHub Actions secrets.
- Validate all imported files and backup payloads.
- Use atomic writes where possible and retain recovery backup.
- Handle storage permission revocation and missing files.
- Keep crash logs and diagnostic export user-controlled.
- Ensure no network is required for core reading, lesson, marking and report functions.

## 12. Build and release

- Build debug APK for internal testing first.
- Build signed release APK only after feature parity and device tests.
- Keep minSdkVersion 24.
- Verify ABI support on the actual tablet.
- Run lint, unit tests, instrumentation tests and dependency checks.
- Produce SHA-256 checksum and APK size report.
- Do not label release as complete until installation, upgrade, reinstall and offline tests pass.

## 13. Milestones and acceptance criteria

A. Source audit complete:
- Full screen/control inventory.
- Data schema/export inventory.
- All network dependencies listed.
- Quran CSV/font mapping documented.
- Audio DB schema and missing MP3 list documented.

B. UI parity:
- Every screen/control mapped.
- Screenshot comparison passed.
- No removed or renamed controls without approval.

C. Quran reader:
- All pages resolve with correct font/data.
- No reflow or large blank spaces.
- MODIO portrait/landscape/fullscreen tests pass.

D. Data/lessons:
- CRUD, history, marks, pencil, undo, restore and backup parity pass.

E. Reports:
- Single and separate-per-student PDF output validated.

F. Audio:
- Persistent folder, timing, playback and offline tests pass.

G. Release:
- API 24 install and complete offline regression pass.

## 14. Continuous missing-feature checks

For every change:
- Update FEATURE_PARITY_MATRIX.md.
- Update SOURCE_TO_NATIVE_MAPPING.md.
- Run automated source/resource checks.
- Compare feature inventory count against baseline.
- Record test result as NOT STARTED / IN PROGRESS / PASS / FAIL / BLOCKED.
- Never silently mark unknown as PASS.
- Review changes against the original source before merging.
