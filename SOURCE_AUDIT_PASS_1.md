# Source Audit — Verified Findings (Pass 1)

Branch: `native-rebuild`
Inspected source: `www/index.html` (repository version on this branch)
Status: partial source audit; this is not a Native implementation or completion claim.

## 1. Verified application identity and UI

- Document title: `Al-Halaqah — Hifz Quran`.
- Main UI is RTL for Arabic content, with dark emerald/gold chrome and paper-colored Mushaf sheets.
- Reader shell contains two Mushaf sheet containers (right and left), each with header, 15-line content grid, pencil canvas overlay, and footer.
- At portrait/narrow viewport the left sheet is hidden and the right sheet fills the available width. Fullscreen hides the top bar and dock.
- Main top bar: drawer, previous page, page indicator/jump, next page, fullscreen, student selector and lesson-category selector.
- Bottom dock: marking-tool selector, eraser, pencil, audio, more menu.
- Menus include marking tools, student switching/management, lesson category selection, report/history, undo/clear marks, clear pencil, institution/report settings, batch download/sync and about.
- Drawer includes first page, go to page, switch Mushaf, students, institution, categories, report settings, audio settings, lesson history, batch sync, backup, restore and about.
- Settings tabs: Students, Institution, Categories, Report, Audio, Data, About.
- Dialogs include student add/edit, lesson end record, lesson start, lesson history; report screen has student/range/custom dates and Save as PDF.

## 2. Verified Quran configuration and data ingestion

- Madani configuration: id `madani`, label `Madinah 1405H`, 604 pages, source `./qpcv1-35.csv`.
- IndoPak configuration: id `indopak`, label `Indo-Pak Qudratullah`, 610 pages, source `./indpak-20.csv`.
- CSV layout ingestion reads page, line, type, centered flag, start and end fields into `page_lines`.
- Word ingestion maps CSV columns into `id`, `surah`, `ayah`, `uthmani`, `indopak`, `dk_indopak`, and `qpc_v1`.
- Page-specific QCF font lookup uses `www/fonts/qcf-v1/p{page}.woff2` first, then IndexedDB font cache, then remote Quran Foundation font URL, and finally a fallback font.
- Source also references `DigitalKhattQuranic.otf` as “DigitalKhatt Old Madina”; the file's presence and actual use need further verification.
- IndoPak font CSS references `DigitalKhattIndoPak.otf`.

## 3. Verified IndexedDB schema

Database name: `AlHalaqah_Pro_v3`, version 2.

Object stores created by the inspected upgrade handler:
- `page_lines`: compound key `[mushaf,page,line]`; index `mp` on `[mushaf,page]`.
- `words`: key `id`.
- `fonts`: key `name`.
- `students`: key `id`.
- `assignments`: key `id`.
- `page_states`: key `id`.
- `lessons`: key `id`.
- `marks`: key `id`.
- `drawings`: key `id`; index `spm` on `[studentId,mushafId,page]`.
- `settings`: key `id`.
- `meta`: key `key`.

Settings are stored in the `settings` store under id `app`, with a `value` object. Default settings observed:
- Institution: name, runBy, address, phone, teacher, department.
- Reader: defaultMushaf, defaultPage.
- Lesson: start mode and end mode.
- Categories: `sabaq` / سبق / New Lesson; `juz` / جزء سبق / Juz; `amokhta` / أموخته سبق / Old Lesson.
- Report: title, date format, teacher signature.
- Audio: reciter and enabled flag.

The complete record field shapes, delete semantics, indexes, backup serialization and restore behavior are still being audited before Room schema is finalized.

## 4. Verified audio options and unresolved requirements

The visible Audio Settings list includes:
- `Alafasy_128kbps` — Mishary Alafasy
- `Husary_128kbps` — Mahmoud Khalil Al-Husary
- `Minshawy_Murattal_128kbps` — Al-Minshawi (Murattal)
- `Abdul_Basit_Murattal_192kbps` — Abdul Basit
- `Ghamadi_40kbps` — Saad Al-Ghamdi

The About panel text says “6 reciters”, but the inspected selector currently exposes five options. This discrepancy must be resolved by inspecting the complete audio implementation and historical assets; do not invent a sixth reciter.
The source database filename is `mishari_alafasy_sura.db`. Its schema and actual MP3 naming convention still require direct inspection. MP3 collection is not confirmed in the inspected repository inventory.

## 5. Native migration implications

- Do not treat the IndexedDB store names as the final Room schema without inspecting every read/write call and backup path.
- Preserve the 604-page Madani and 610-page IndoPak configurations independently.
- Preserve the two-sheet landscape spread and single-sheet portrait behavior.
- Preserve source data line membership; do not reflow Arabic text as ordinary paragraphs.
- Keep all five currently visible reciter choices unless source inspection proves additional supported options.
- Preserve the exact settings defaults and categories during migration.
- Native feature parity remains NOT STARTED until implemented and tested.
