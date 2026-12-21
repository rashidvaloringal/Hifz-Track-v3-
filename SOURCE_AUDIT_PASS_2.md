# Source Audit — Verified Findings (Pass 2)

Branch: `native-rebuild`
Inspected: remaining `www/index.html` JavaScript, plus CSV headers/sample records.
Status: source audit still in progress. Findings below are source-derived and must be considered in Native acceptance tests.

## 1. Student records and behavior

Student records are written with these observed fields:
- `id`, `roll`, `name`, `className`, `notes`, `mushafId`, `defaultCategoryId`, `createdAt`.

A student can have one primary Mushaf and one optional second Mushaf. Assignment records use:
- `id`, `studentId`, `mushafId`, `primary`.

The selected student ID is also stored in localStorage under `alh_student`. The last page is saved in `page_states` by student and Mushaf.

Delete behavior in the inspected implementation deletes the student and related assignments, page_states, lessons, marks and drawings for that student. Native migration must preserve this behavior unless the user explicitly approves a change.

## 2. Lesson data and behavior

Lesson records observed in saveStart/saveEnd:
- `id`, `studentId`, `mushafId`, `categoryId`, `categoryName`, `categoryLabel`, `lessonDate`
- `fromSurah`, `fromAyah`, `fromPage`
- `toSurah`, `toAyah`, `toPage`
- `startedAt`, `endedAt`, `createdAt`.

Start lesson writes an open record. End lesson writes a record with end boundary. The source code's current saveEnd path uses the existing `State.currentLessonId` if available, but sets `startedAt:null` when writing the completed record. This behavior should be preserved only if intentional; it may be a source logic defect requiring a parity decision, not silent correction.

Lesson history is filtered to the current student and sorted newest date first.

## 3. Marks and pencil records

Mark record fields observed:
- `id`, `studentId`, `mushafId`, `page`, `wordNumberAll`, `verseKey`, `type`, `lessonId`, `createdAt` and sometimes `updatedAt`.

Mark types: underline, highlight, ghalat, tajweed. Eraser removes a word's mark. Undo uses an in-memory undo stack; source inspection indicates this stack is not persisted across app restart.

Pencil drawing records observed:
- `id`, `side`, `studentId`, `mushafId`, `page`, `erase`, `color`, `width`, `points`, `createdAt`.
- Drawing points are stored as canvas-relative x/y coordinates.
- Pencil drawing supports pointer input, including touch and stylus.
- Pencil clear currently filters the current page and current page + 1, then removes matching student/Mushaf records. This needs a precise parity test because the behavior differs from the mark clear-page scope.

## 4. Audio source behavior

- Audio playback builds EveryAyah URLs from the selected reciter folder and a six-digit surah/ayah filename.
- Visible reciter choices: Alafasy, Husary, Minshawi Murattal, Abdul Basit Murattal and Ghamadi.
- The audio dock toggle only changes the `audio.enabled` setting and UI state. Individual ayah playback still uses remote URL streaming.
- No offline MP3 folder read/playback implementation is present in this inspected JavaScript.
- `mishari_alafasy_sura.db` has not yet been inspected at schema level. It must not be assumed to be a complete audio library.

## 5. Report and PDF behavior — important defects / gaps

- Report filters include All Students (combined), All Students (separate PDFs), a single student, current month, current week, custom dates and all records.
- Report body groups lesson entries by date and category.
- Summary counts include lessons, unique student/Mushaf/page combinations, Ghalat marks and Tajweed marks.
- In the inspected implementation, Ghalat/Tajweed summary counts are calculated from all marks for the selected student(s), not restricted to the report date range. Native implementation must match only if this is confirmed as intended; otherwise flag as a source defect and agree correction.
- The All Students combined report has no individual student sections; its identity block says “All Students”.
- The separate-PDF path iterates student IDs and invokes the Android `ReportPrinter.print` plugin once per student. This is a sequence of print invocations/dialogs, not verified direct batch creation of one saved PDF file per student.
- The inspected source text contains a malformed statement in the native print path: `const result = const styles = ...`. This is a JavaScript syntax error in that branch of the code and requires a source correction before relying on that print path. Do not copy it into Native.
- If the Android printer plugin is absent, the source falls back to browser `window.print()`, which does not provide guaranteed direct PDF file creation.

## 6. Data backup / restore

Backup JSON envelope observed:
- `app: "Al-Halaqah"`, `version: 3`, `exportedAt`, `settings`, `students`, `assignments`, `page_states`, `lessons`, `marks`, `drawings`.

The source backup does not include Quran page_lines, words, fonts, or meta stores. Restore merges settings into defaults and clears/replaces each listed user-data store when the corresponding array exists. Restore currently does not validate a formal schema/version before modifying stores and does not visibly create a recovery backup first. Native restore should validate and protect current data while remaining able to import this legacy JSON format.

## 7. CSV column findings

- `qpcv1-35.csv` header: `page,line,type,is_centered,range_start,range_end`.
- `word.csv` header includes: `surah_number,ayah_number,word_number,word_number_all,uthmani,nastaleeq,indopak,dk_indopak,qpc_v1,dk_v2,dk_v1,qpc_hafs,is_ayah_marker`.
- The inspected JavaScript maps `word_number_all` to the primary word ID, `dk_indopak` to `dk_indopak`, and `qpc_v1` to the QCF glyph text.
- The inspected source ingestion parser splits CSV rows on commas and strips quote characters rather than using a full CSV parser. This is a migration risk because Arabic text fields may contain commas or escaped quotes; validate complete files before implementing a robust parser.

## 8. Open audit tasks

- Inspect all existing service-worker/cache behavior and network requests.
- Inspect the complete `indpak-20.csv` schema and both CSV row/page/range integrity.
- Inspect `mishari_alafasy_sura.db` SQLite schema and exact expected MP3 names.
- Confirm presence and necessity of the missing `DigitalKhattQuranic.otf`.
- Inventory every app control and event handler, including any behavior beyond the sections already read.
- Determine source defects vs behavior to preserve, and record explicit parity decisions.
- Implement Native only after the relevant data contracts are verified.
