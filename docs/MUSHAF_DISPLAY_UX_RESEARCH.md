# Mushaf readability & usability — research-based proposal

## User's clarified priorities

1. Keep the current top control bar concept and its important controls.
2. Student name, lesson date, lesson/category selector must remain immediately visible and quick to change.
3. Everything else may be regrouped, provided all existing functions remain easy to find.
4. Add a complete Mushaf text display settings area, including manual sizing and a reliable Auto mode.
5. This is still a proposal; do not change app behavior/code until the user approves.

## 1. Recommended main reader layout

### Phone
Keep the current header hierarchy. Do not move the three frequent context selectors into a hidden menu:

- Top row: menu + app identity + previous/page/next.
- Context row: **Student** | **Date** | **Lesson/category**. Keep all three visible; use compact labelled pills/controls with adequate touch areas. If width is very narrow, allow the context row to wrap into two tidy lines rather than hiding one selector.
- Middle: Mushaf reading surface, receiving the largest possible remaining height.
- Bottom reader dock: Marking tool, Eraser, Pencil, Audio, More.
- Settings/report/history/student management remain in More/drawer destinations, not in the reading header.

### Tablet
Keep the same student/date/lesson context visible at the top. On landscape, give Mushaf the majority of width and use a slim navigation rail or a More side panel for secondary destinations. Do not let the sidebar reduce the Mushaf page to a narrow column. On portrait, use the phone-like header and bottom dock.

## 2. Mushaf settings — proposed control panel

Add **Settings → Mushaf Display** (a dedicated section, not mixed into audio/report settings).

### A. Text size
- Auto (recommended default).
- Manual slider with visible value/step.
- Minus and plus buttons for fine adjustment.
- Reset to Auto.
- Preview changes immediately in the reader; Save/Apply only if needed by the existing settings persistence model.

### B. Page fitting
- Auto Fit: fit page to available reading area while keeping its page aspect and readable text.
- Fit Width.
- Fit Height.
- Actual/Default size.
- Optional page margin control: Compact / Normal / Spacious.
- Optional horizontal/vertical page spacing only if the current page rendering supports it without affecting word hit-testing.

### C. Text and line appearance
- Line spacing: Compact / Normal / Relaxed (only if compatible with current page layout).
- Page brightness/paper tone: retain current visual identity; optionally offer existing theme choices if already supported.
- Keep Arabic script/font selection tied to the selected Mushaf (Madani / Indo-Pak). Do not substitute fonts or alter Quran text.
- Preserve page headers, footers, Surah/Juz labels, page numbers, word-level click targets, marks and pencil overlays.

### D. Reading layout mode
- **Original Mushaf page**: preserve the exact existing 15-line/page and 604/610 page mapping. This is the default and must remain available.
- **Large-text reading mode**: optional separate mode for users who need much larger text. It may reflow and therefore must clearly state that it does not preserve printed Mushaf page breaks. It must never silently replace the original page mode.
- If large-text mode cannot preserve the app's current word/ayah marking coordinates and lesson boundaries, do not ship it until those interactions are fully supported. It may be safer to defer this optional mode and initially deliver font scaling inside the original page geometry only.

## 3. How Auto should work (not just a percentage based on screen width)

The Auto algorithm should measure the actual reader container after subtracting:
- status/browser safe areas,
- top header and student/date/lesson context row,
- bottom tool dock,
- page margins and page header/footer,
- any visible navigation rail or split panel.

Then it should:
1. Read the actual available width and height of the Mushaf page container.
2. Detect portrait/landscape and the available content area (not only the physical device model or screen resolution).
3. Calculate a candidate Arabic font size that fits the page's actual line geometry and maximum line width.
4. Check all lines for clipping/overflow and preserve required line boundaries.
5. Keep line spacing and page proportions balanced; do not stretch Arabic glyphs to fill space.
6. Recalculate when the app resizes, rotates, the window changes, the browser bars appear/disappear, or the reader chrome changes.
7. Apply safe minimum/maximum bounds. If the desired larger size cannot fit all lines, show a clear indication that the original page cannot grow further without changing layout; do not silently crop text.
8. Keep user manual selection persistent. If the user chooses Auto, Auto recalculates for each current usable viewport. If the user chooses Manual, do not override it on rotation; only ensure it remains within safe bounds.
9. Debounce resize calculations and avoid rerendering the entire page unnecessarily.

Important distinction: a larger screen does not always mean font should grow based on width alone. On a short tablet window, the 15 lines may be height-constrained. Auto must use both width and height.

## 4. Important Mushaf-specific constraint

The app currently supports Madani 1405H (604 pages) and Indo-Pak Qudratullah (610 pages), with page-specific QPC fonts and fixed page-line data. The original Mushaf view is a paginated page reproduction, not ordinary flowing text. Therefore:
- Do not apply generic CSS font scaling blindly.
- Do not use viewport width alone (e.g. vw) as the font-size formula.
- Do not change page/line data, page breaks, font files or word coordinates as part of a simple UI layout change.
- First measure the existing font metrics, page dimensions, line heights, page headers/footers, and hit-testing coordinate transforms for both Mushaf modes.
- Test dense pages and sparse pages, longest lines, Surah headings, basmala, marks and pencil overlays.
- If a larger font makes the fixed printed page layout impossible, keep Original Mushaf mode intact and offer a separate reflow mode only after interaction parity is proven.

Quran Foundation's rendering documentation distinguishes physical Mushaf page layout from larger-text/reflow layouts; this supports treating those as separate modes rather than assuming arbitrary scaling preserves page fidelity. See references below.

## 5. Interaction and accessibility rules

- All frequent controls should be comfortably tappable; target roughly 44 CSS px touch areas where practical.
- Keep Student, Date, Lesson visible without opening a drawer.
- Use labels as well as icons; do not rely on icon-only buttons for key controls.
- Ensure Malayalam and Arabic labels are not clipped.
- Preserve keyboard/focus access and browser text zoom.
- Use bounded responsive sizing (e.g. clamp with relative units), not raw vw-only font sizes.
- Prefer layout decisions based on available component/container size and window class; account for width first, then height and orientation.
- Do not force portrait-only behavior.

## 6. Research basis

- Android Developers, **Adapt layouts**: use window width classes; support reflow/reveal/presentation changes; avoid portrait-only; constrain content and allow bottom sheets to become side sheets on larger screens.
  https://developer.android.com/design/ui/mobile/guides/layout-and-content/adapt-layout
- Chrome for Developers, **Responsive design**: use container queries and dynamic viewport units; use bounded responsive typography and avoid vw-only sizing.
  https://developer.chrome.com/docs/modern-web-guidance/guides/css/responsive-design
- MDN, **CSS clamp()**: bound responsive text sizes and preserve the ability to resize text.
  https://developer.mozilla.org/en-US/docs/Web/CSS/Reference/Values/clamp
- Quran Foundation, **Integrating Quran Font Rendering** and **Page Layout API Guide**: distinguish script types and physical Mushaf page layout; larger text can require a separate reflow layout.
  https://api-docs.quran.foundation/docs/tutorials/fonts/font-rendering/
  https://api-docs.quran.foundation/docs/tutorials/fonts/page-layout/

## 7. Recommended first implementation scope after approval

Phase 1:
- Keep Student / Date / Lesson in the top bar.
- Reorganize secondary controls only.
- Add Mushaf Display settings: Auto / Manual, +/- and slider, Reset, Fit Width / Fit Height / Auto Fit.
- Keep original Mushaf page fidelity and all marking/ayah interactions.
- Auto fit to actual available container width AND height.
- Test both Mushaf modes, phone portrait, tablet portrait and tablet landscape.

Phase 2 (only if Phase 1 is stable and user wants it):
- Evaluate separate Large Text / Reflow reading mode.
- Validate audio, ayah selection, marking, lesson start/end and progress tracking in that mode before release.

**No application source code has been modified by this research proposal.**
