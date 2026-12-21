# Feature Parity Matrix — Hifz Track Native

This is a tracking document. A row is not complete until tested against the old app and on the target device. Initial status is NOT STARTED.

| ID | Existing feature / behavior | Native destination | Status | Evidence / test required |
|---|---|---|---|---|
| QR-01 | Previous / next Quran page | reader | NOT STARTED | page sequence and boundary test |
| QR-02 | First page / jump to page | reader | NOT STARTED | exact page selection |
| QR-03 | Madani Mushaf | reader | NOT STARTED | CSV/font glyph parity |
| QR-04 | IndoPak Mushaf | reader | NOT STARTED | CSV/OTF parity |
| QR-05 | Surah / Juz / page labels | reader | NOT STARTED | compare reference pages |
| QR-06 | Student-specific Mushaf selection | reader/students | NOT STARTED | student preference test |
| QR-07 | Ayah selection / play | reader/audio | NOT STARTED | timing and selection test |
| ST-01 | Student select/add/edit/delete | students | NOT STARTED | CRUD + delete semantics |
| ST-02 | Roll, class, batch, notes | students | NOT STARTED | field-by-field migration |
| LS-01 | Lesson start/end | lessons | NOT STARTED | start/end workflow |
| LS-02 | Lesson category management | lessons | NOT STARTED | CRUD + existing category data |
| LS-03 | Lesson history | lessons | NOT STARTED | history ordering/filtering |
| LS-04 | New lesson / Juz / old lesson fields | lessons | NOT STARTED | exact values and validation |
| MK-01 | Underline / highlight | marking | NOT STARTED | persistence and redraw |
| MK-02 | Ghalat / Tajweed | marking | NOT STARTED | mark type, location, color |
| MK-03 | Select/play, undo, clear marks | marking | NOT STARTED | tool state tests |
| DR-01 | Pencil drawing | drawing | NOT STARTED | touch/stylus behavior |
| DR-02 | Pencil eraser / clear | drawing | NOT STARTED | stroke removal and persistence |
| RP-01 | Progress report | reports | NOT STARTED | totals and detail comparison |
| RP-02 | Student/date filters | reports | NOT STARTED | boundary date tests |
| RP-03 | Report settings / institution fields | reports/settings | NOT STARTED | all configurable fields |
| RP-04 | Single student PDF | reports | NOT STARTED | PDF opens and content verified |
| RP-05 | All students separate PDFs | reports | NOT STARTED | one PDF per student |
| AU-01 | Reciter selection | audio | NOT STARTED | selection persistence |
| AU-02 | Mishary audio timing database | audio | NOT STARTED | inspect DB schema and units |
| AU-03 | Offline MP3 playback | audio/storage | BLOCKED | MP3 collection not present in repo |
| AU-04 | Persistent shared audio folder | storage/audio | NOT STARTED | API 24 SAF test |
| BK-01 | Backup/export | backup | NOT STARTED | legacy format compatibility |
| BK-02 | Restore/import | backup | NOT STARTED | invalid file and rollback tests |
| OF-01 | Batch download/sync | resources | NOT STARTED | offline and retry tests |
| OF-02 | Offline Quran fonts/data | resources | NOT STARTED | 604/604 checksum and page tests |
| UI-01 | Existing menus/drawer/dialogs | ui | NOT STARTED | screenshot + control inventory |
| UI-02 | Fullscreen | ui/reader | NOT STARTED | API 24 immersive mode |
| UI-03 | About/update/cache controls | ui/settings | NOT STARTED | action parity |

## Status definitions
- NOT STARTED: not implemented or not tested.
- IN PROGRESS: implementation underway.
- PASS: behavior verified against old app and target-device test completed.
- FAIL: test did not pass.
- BLOCKED: missing source, assets, permissions, or test device evidence.

## Rule
Do not delete a row. Add rows whenever a newly discovered feature or edge case appears.
