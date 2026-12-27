# Hifz Track — Settings-first UI refinement

## Direction correction
The earlier broad visual redesign was not the requested direction and has been removed. The app must retain the familiar Quran reader and all controls from `react-native-migration`.

## Current UI changes
- Removed the experimental `redesign.css` visual layer and its stylesheet reference.
- Restored the original dark emerald/gold app palette and Quran reader presentation.
- Kept the existing Mushaf markup, Select, Underline, Highlight, Ghalat, Tajweed, Pencil, Eraser, audio, page navigation, menus and all existing handlers.
- Changed only the Settings presentation: it now opens as a conventional full-screen app section instead of a bottom sheet covering the Mushaf.
- On wide screens, Settings uses a familiar left navigation list and content area. On phones, its existing categories remain horizontally navigable above the content.
- Added a clear Back control to return to the Mushaf.

## Existing settings categories retained
Students, Mushaf Display, Institution, Lesson Categories, Report, Audio, Data & Sync, and About. Existing form controls and save handlers remain in place.

## Feature preservation
No new red/green text column, replacement reader, replacement tool dock, or invented feature has been added. New options should be introduced only as real, testable settings with explicit On/Off controls and should default to Off until verified. Existing options must never be hidden by a redesign.

## Verification
- Java lambda compile error in `OfflineAudioPlugin.java` was fixed by capturing the selected SAF URI in a final local reference. Build #206 succeeded and produced an APK artifact for that earlier commit.
- A later build is required for the full-screen Settings refinements. Phone/device regression checks are still required before declaring feature parity.
- Daily Class Board was not found in the audited source branches; do not claim it exists unless its original source/specification is supplied.
