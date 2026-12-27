# Hifz Track — UI Redesign V2

## Branch safety
- New isolated branch: `ui-redesign-v2`
- Base: `react-native-migration`
- The source branch is not modified. This branch is not merged automatically.

## Redesign approach
This is a progressive, feature-preserving redesign. The first stage introduces a new visual system around the current Quran-first workspace rather than replacing the runtime in one risky step.

- Refreshed emerald / warm-gold visual language, layered surfaces and translucent app chrome.
- Clearer top navigation for page, Surah, Juz, date, student and lesson context.
- Redesigned tool dock with stronger active states and touch targets.
- More legible settings, management panels, dialogs, menus and feedback surfaces.
- Responsive layouts for phones, tablets, landscape and desktop.
- Safe-area support, keyboard focus visibility and reduced-motion handling.
- Quran page paper, Arabic fonts, Mushaf layout and lesson-boundary overlays remain intact.

## Technology choices
- React 18 + TypeScript + Vite remain the application shell and build pipeline.
- Capacitor 6 remains the native Android bridge; existing SAF, audio, PDF and fullscreen plugins are retained.
- UI refresh uses modern CSS capabilities: design tokens, logical spacing, backdrop-filter, dvh, safe-area environment variables, :focus-visible, @supports, and prefers-reduced-motion.
- No additional runtime dependency is introduced in this first stage. This avoids increasing APK size or destabilizing offline startup before feature parity is tested.

## Feature-preservation contract
The redesign stylesheet is additive. It does not remove or rename legacy DOM IDs, inline event handlers, JavaScript globals, IndexedDB stores, service-worker assets, CSV data, local Quran fonts, or native plugin APIs.

Existing capabilities to regression-test:
- Madani and Indo-Pak Mushaf reading, page / Surah / Juz navigation, zoom and fullscreen.
- Student add/edit/delete, student photos, multiple students and student switching.
- Lesson categories, start/end ayah boundaries, date selection, lesson history and lesson recording.
- Underline, highlight, Ghalat, Tajweed, selection, pencil, eraser, undo and clear-page actions.
- Local offline MP3 playback, reciter selection and HifzTrack/Audio folder setup.
- Progress reports, PDF generation, institution and report settings.
- IndexedDB persistence, backup, restore, persistent SAF folders and student photo storage.
- Quran data batch download / sync, PWA install/update behavior and offline startup.

## Known gap carried forward
The previous audit found no Daily Class Board implementation in `react-native-migration` or `main`. It is not possible to claim it has been preserved or recreate its original behavior without the original source, screenshot or requirements. This redesign does not silently invent it.

## Verification status
- Source-level edits: committed on `ui-redesign-v2`.
- Build and browser/device regression tests: pending.
- The visual refresh is not a full React Native rewrite. It deliberately preserves the existing feature runtime while the new presentation layer is validated.
- Do not merge until build, phone/tablet layout, audio, storage, backup/restore, PDF, fullscreen and offline regression checks pass.
