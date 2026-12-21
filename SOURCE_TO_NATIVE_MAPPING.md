# Source-to-Native Mapping — Initial Inventory

Status: preliminary. Update this file as each source module is inspected. Do not infer behavior from names alone.

| Existing source area / asset | Native destination | Required inspection |
|---|---|---|
| www/index.html — main shell and UI | app/src/main/res/layout + ui | capture all screens, menus, labels, events |
| Quran reader modules | reader | page indexing, line mapping, navigation, mushaf mode |
| qpcv1-35.csv | assets/quran-data | schema, encoding, row count, page/line/word mapping |
| indpak-20.csv | assets/quran-data | schema, mapping and font compatibility |
| word.csv | assets/quran-data | schema and all consumers |
| www/fonts/qcf-v1/p1..p604.woff2 | assets/fonts/qcf-v1 | font integrity, encoding, per-page lookup |
| DigitalKhattIndoPak.otf | assets/fonts | glyph mapping and license/source |
| DigitalKhattQuranic.otf reference | assets/fonts | file absent in inspected tree; determine if required |
| mishari_alafasy_sura.db | assets/audio-index | SQLite schema, timing units, surah/ayah key |
| Audio reciter and playback logic | audio | reciter options, URL patterns, timing and controls |
| Student management logic | students + Room | fields, IDs, CRUD, delete behavior |
| Lesson logic | lessons + Room | lesson types, start/end, history, validation |
| Marking logic | marking | coordinates, colors, persistence, undo semantics |
| Pencil logic | drawing | stroke model, eraser, undo, page association |
| Report logic and reportPaper | reports | filters, formulas, layout and report settings |
| Institution/settings UI | settings + Room | all fields and defaults |
| Backup/export/import | backup | actual file format, versioning, merge/replace semantics |
| Batch sync/font ingestion | resources | every remote request and retry/error behavior |
| PWA/service worker code | remove only after behavior mapping | identify app update/cache actions and native equivalents |
| www/icon.svg | Android launcher assets | raster/adaptive icon generation and visual comparison |

## Required source audit outputs
1. Complete list of all JavaScript modules/objects and functions.
2. All HTML IDs, buttons, menus, inputs and event handlers.
3. All network URLs and fetch/XHR calls.
4. IndexedDB object stores, keys, indexes and migrations.
5. localStorage keys and settings defaults.
6. CSV schemas and representative data validation.
7. Report formulas and PDF layout specification.
8. Audio database schema and expected MP3 filename manifest.
9. All UI screenshots and state transitions.
