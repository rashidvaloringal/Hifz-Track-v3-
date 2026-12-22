# Hifz Track — വ്യക്തമായ Screen Layout പദ്ധതി (എല്ലാ നിലവിലെ ഓപ്ഷനുകളോടും കൂടി)

**Branch:** `ui-ux-reorganization`  
**പരിശോധിച്ച source:** `www/index.html` on `ui-ux-reorganization`  
**നിയമം:** നിലവിലുള്ള feature, button, option, data field, handler ഒന്നും ഒഴിവാക്കുകയോ പ്രവർത്തനം മാറ്റുകയോ ചെയ്യില്ല. താഴെ പറയുന്നത് സ്ഥാനം/ഗ്രൂപ്പിംഗ് നിർദേശം മാത്രമാണ്. ഈ രേഖയ്ക്ക് ശേഷം implementation നടത്താൻ user approval ആവശ്യമാണ്.

---

## A. Phone Layout — പ്രധാന സ്ക്രീൻ

```text
┌──────────────────────────────────────┐
│ ☰   Al-Halaqah       ◀  PAGE  ▶      │
│                                      │
│  📅 Lesson Date   👤 Student   سبق ▼ │
├──────────────────────────────────────┤
│                                      │
│                                      │
│             MUSHAF PAGE              │
│      Arabic text — reading area      │
│      15 lines; existing page style   │
│                                      │
│                                      │
├──────────────────────────────────────┤
│ [Mark ▼] [Eraser] [Pencil] [Audio] [⋮]│
├──────────────────────────────────────┤
│  Mushaf   Students   Lessons   More  │
└──────────────────────────────────────┘
```

**Top bar-ൽ നിലനിർത്തേണ്ടത്**
- ☰ Drawer.
- Previous page / page number (tap ചെയ്ത് Go to Page) / Next page.
- Lesson date picker.
- Fullscreen.
- Student selector.
- Lesson category selector.

**Mushaf reading area**
- നിലവിലുള്ള Madani 1405H 604-page / Indo-Pak Qudratullah 610-page തിരഞ്ഞെടുപ്പ്.
- Surah/Juz header, Mushaf page number, 15-line layout, നിലവിലെ പേജ് അലങ്കാരം.
- Ayah/word tap interaction.
- Phone-ൽ നിലവിലെ Arabic text size അനാവശ്യമായി മാറ്റരുത്.

**Bottom tool dock**
- Marking tool dropdown.
- Eraser.
- Pencil.
- Audio.
- More actions.

**Primary navigation**
- Mushaf: നിലവിലെ പേജിലേക്ക് മടങ്ങുക.
- Students: വിദ്യാർത്ഥി ലിസ്റ്റ്/മാനേജ്മെന്റ്.
- Lessons: lesson start/history.
- More: reports, settings, data, institution, about. (Phone-ൽ സ്ക്രീൻ സ്ഥലം ലാഭിക്കാൻ നാല് ഇനങ്ങൾ; Report-ന് More-ൽ വ്യക്തമായ shortcut. ആവശ്യമെങ്കിൽ അഞ്ച് ഇനമായി Reports വേർതിരിക്കാം.)

## B. Tablet Landscape Layout

```text
┌────────────┬──────────────────────────────────────────────────────────┐
│ 📖 Hifz    │  ◀ Previous   PAGE / Go to   Next ▶    Fullscreen       │
│            ├──────────────────────────────────────────────────────────┤
│ Mushaf     │  Date: [date]   Student: [select]   Lesson: [category]  │
│ Students   ├──────────────────────────────────────────────────────────┤
│ Lessons    │                                                          │
│ Reports    │                 MUSHAF READING AREA                      │
│ More       │          Large, legible Arabic page                      │
│            │          Maintain 15-line page geometry                  │
│            │                                                          │
│            ├──────────────────────────────────────────────────────────┤
│            │ Mark ▼  Eraser  Pencil  Audio  More actions              │
└────────────┴──────────────────────────────────────────────────────────┘
```

Tablet-ൽ ഇടത് navigation rail സ്ഥിരമായി കാണിക്കാം; Mushaf-ന് പരമാവധി വീതി നൽകും. Landscape, portrait രണ്ടും പ്രത്യേകം പരിശോധിക്കണം. Portrait-ൽ rail ചുരുക്കുകയോ overlay ആക്കുകയോ ചെയ്യാം. 604/610 page assets, Arabic font metrics, line spacing എന്നിവ യഥാർത്ഥ device-ൽ പരിശോധിച്ചശേഷമേ final size നിശ്ചയിക്കൂ.

## C. Marking Tools — എല്ലാം ഒരേ Tool Menu-ൽ

1. Underline
2. Highlight
3. Ghalat (Error)
4. Tajweed
5. Pencil (Free Draw)
6. Pencil Eraser
7. Select (Play / Lesson)
8. Eraser (dock-ൽ നിലവിലുള്ള direct action)

**Page actions (More / Page Actions)**
- Undo Last Mark
- Clear Page Marks
- Clear Page Pencil

Clear actions നിലവിലുള്ള confirmation/behavior അനുസരിച്ച് അതേപടി നിലനിർത്തണം.

## D. Students — സ്ക്രീൻ ലേഔട്ട്

```text
┌──────────────────────────────────────┐
│ Students                    [+ Add]  │
│ Search/filter (only if already supported)│
├──────────────────────────────────────┤
│ Student list                         │
│ [Photo] Name / Roll / Class          │
│         Edit   Delete   Select       │
│ ...                                  │
└──────────────────────────────────────┘
```

നിലവിലുള്ള പ്രവർത്തനങ്ങൾ:
- Switch Student list.
- Add New Student.
- Manage Students.
- Dynamic student select.
- Edit / Delete.
- Student fields: Roll No, Name (required), Class/Batch, Primary Mushaf, Optional Second Mushaf, Student Photo, Remove Photo, Notes.
- Save Student / Cancel.
- Student photo preview; photo backup-ൽ ഉൾപ്പെടുന്ന വിവരം.

## E. Lessons — സ്ക്രീൻ ലേഔട്ട്

```text
┌──────────────────────────────────────┐
│ Lessons                              │
│ [Start Lesson] [Lesson History]      │
├──────────────────────────────────────┤
│ Start Lesson                         │
│ Lesson Category                      │
│ From Surah / From Ayah / From Page   │
│ [Start Lesson] [Cancel]              │
├──────────────────────────────────────┤
│ End Lesson — Record                  │
│ Lesson Category / Mushaf             │
│ From Surah / From Ayah / From Page   │
│ To Surah / To Ayah / To Page         │
│ [Save Lesson] [Cancel]               │
├──────────────────────────────────────┤
│ Lesson History                       │
└──────────────────────────────────────┘
```

- Lesson start/end mode settings നിലനിർത്തണം.
- Ayah-ൽ നിന്ന് Start lesson here / End lesson here നിലവിലുള്ള shortcut നിലനിർത്തണം.
- End Lesson-ൽ last read point auto-fill ചെയ്യുന്ന നിലവിലെ behavior നിലനിർത്തണം.
- Lesson History modal/record display നിലവിലുള്ള രീതിയിൽ ലഭ്യമാക്കണം.

## F. Reports

```text
┌──────────────────────────────────────────────────────┐
│ Reports                                               │
│ Student [select]   Period [select]                    │
│ From [date]  To [date]                [Save as PDF]   │
├──────────────────────────────────────────────────────┤
│                   REPORT PREVIEW                      │
│                 A4 report content                     │
└──────────────────────────────────────────────────────┘
```

നിലവിലുള്ള options:
- Student filter.
- Current Month.
- Current Week.
- Custom Range.
- All Records.
- Custom From date / To date.
- Report preview.
- Save as PDF.
- Back.
- Report settings: Report Title, Date Format (DD-MM-YYYY / YYYY-MM-DD), Teacher Signature (Yes/No).

## G. More — എല്ലാ Settings-ഉം വ്യക്തമായ വിഭാഗങ്ങളായി

More തുറക്കുമ്പോൾ താഴെപ്പറയുന്ന ഗ്രൂപ്പുകൾ കാണിക്കുക. ഓരോ നിലവിലെ option-നും അതിന്റെ നിലവിലെ save/action handler തന്നെ നിലനിർത്തണം.

### G1. Students
- Student Management list.
- Add New Student.
- Student edit/delete/select.

### G2. Institution Information
- Institution Name.
- Run By.
- Address.
- Phone.
- Teacher.
- Department.
- Save Institution.

### G3. Lesson Categories & Behaviour
- നിലവിലുള്ള category list.
- Arabic Name.
- Display Label.
- Add Category.
- Remove Category.
- Lesson Start: Optional / Enabled / Disabled.
- Lesson End: Required (നിലവിലെ ഏക option).
- Save Lesson Settings.

### G4. Report Settings
- Report Title.
- Date Format: DD-MM-YYYY / YYYY-MM-DD.
- Teacher Signature: Yes / No.
- Save Report Settings.

### G5. Audio Settings
- Reciter dropdown:
  - Mishary Alafasy.
  - Mahmoud Khalil Al-Husary.
  - Al-Minshawi (Murattal).
  - Abdul Basit.
  - Saad Al-Ghamdi.
- Save Audio Settings.
- Reader-ൽ നിലവിലുള്ള Audio toggle.

### G6. Quran Data & Storage
- Quran Data — Batch Sync.
- Sync progress bar and status.
- Batch Download.
- Clear Cache.
- QPC Page Fonts (604 pages).
- Font progress bar, count and status.
- Permanent Backup & Restore.
- Select permanent folder.
- Backup now.
- Import.
- Persistent storage status.
- Drawer-ൽ നിലവിലുള്ള Backup, Restore shortcuts-ും നിലനിർത്തുക.

### G7. Application / About
- Application information.
- Al-Halaqah title and version.
- Existing description.
- Dua message.
- Features list:
  - Madani 1405H & Indo-Pak Qudratullah Mushaf.
  - Underline, Highlight, Ghalat, Tajweed, Pencil.
  - Multi-student management.
  - Progress reports / PDF.
  - Audio recitation.
  - Offline/PWA.
  - Backup / Restore.
- Technical:
  - PWA.
  - Service Worker + IndexedDB.
  - Offline information.
- Contact / Feedback text.

## H. Drawer / Quick Actions — പഴയ shortcut ഒന്നും നഷ്ടമാകരുത്

- Current Student information.
- Quran: First Page, Go to Page, Switch Mushaf.
- Management: Students, Institution, Lesson Categories, Report Settings, Audio Settings, Lesson History.
- Data: Batch Download/Sync, Backup, Restore.
- App: About.

Student dropdown: Switch Student, Add New Student, Manage Students.  
Lesson dropdown: select category, Add/Edit Categories.  
Ayah menu: Play this Ayah, Start lesson here, End lesson here.

ഈ shortcuts-നെ പ്രധാന navigation-ൽ ഉൾപ്പെടുത്തിയാലും ആവശ്യമായിടത്ത് വേഗത്തിലുള്ള shortcut നിലനിർത്തണം. ഒരേ പ്രവർത്തനത്തിന് രണ്ടിടത്ത് shortcut ഉണ്ടെന്ന കാരണത്താൽ ഒന്നും ഇല്ലാതാക്കരുത്.

## I. System overlays and status

- Fullscreen exit button.
- PWA update toast + Update.
- PWA install banner + Install + Dismiss.
- Offline badge.
- Toast notifications.
- Student modal.
- Start Lesson modal.
- End Lesson modal.
- Lesson History modal.
- Report screen.
- Splash screen.

ഇവ navigation-ൽ സ്ഥിരം tab ആവേണ്ടതില്ല; നിലവിലുള്ള trigger/context അനുസരിച്ച് പ്രവർത്തിക്കണം.

## J. പരിശോധിച്ച source-ൽ ശ്രദ്ധയിൽപ്പെട്ട കാര്യങ്ങൾ

1. Audio dropdown-ൽ ഇപ്പോൾ അഞ്ച് reciter options കാണുന്നു; About feature text-ൽ “6 reciters” എന്ന് പറയുന്നു. UI പുനഃക്രമീകരിക്കുമ്പോൾ ആറാമത്തെ reciter സ്വമേധയാ സൃഷ്ടിക്കരുത്; യഥാർത്ഥ source/feature behavior പ്രത്യേകം പരിശോധിക്കണം.
2. Lesson End mode dropdown-ൽ ഇപ്പോൾ “Required” എന്നൊരു option മാത്രമാണ്.
3. Settings-ൽ “Application” എന്ന subsection Data pane-ൽ ഉണ്ട്; About pane-ൽ വേറെയും app/features/technical/contact വിവരങ്ങൾ ഉണ്ട്. ഇവയെ More → Application വിഭാഗത്തിൽ വ്യക്തമായി ഗ്രൂപ്പ് ചെയ്യാം; വിവരങ്ങൾ ഒന്നും കളയരുത്.
4. Drawer, More menu, top bar, dock എന്നിവയിൽ ചില shortcuts ആവർത്തിക്കുന്നു. ഇത് feature duplication അല്ല; discoverability shortcuts ആണ്. പുതിയ ലേഔട്ടിൽ അവയുടെ primary home വ്യക്തമാക്കുകയും ആവശ്യമായ shortcut നിലനിർത്തുകയും വേണം.
5. Static HTML scan മാത്രം പോരാ. Dynamic student/category menus, generated history/report contents, JS-generated controls എന്നിവ implementation മുമ്പ് handler-level audit ചെയ്യണം.

## K. പരിശോധനാ മാനദണ്ഡങ്ങൾ

- [ ] ഓരോ പഴയ button-നും പുതിയ സ്ഥാനം രേഖപ്പെടുത്തി.
- [ ] ഓരോ input/select/textarea-യും പുതിയ സ്ഥാനത്ത് ഉൾപ്പെടുത്തി.
- [ ] Dynamic generated controls ഉൾപ്പെടുത്തി.
- [ ] Phone portrait/small width.
- [ ] Tablet portrait.
- [ ] Tablet landscape.
- [ ] Madani, Indo-Pak ഇരുവിധവും.
- [ ] Arabic 15-line page alignment, font sizing, line spacing.
- [ ] Student add/edit/delete/select/photo.
- [ ] Lesson start/end/history.
- [ ] All marks, pencil, erase, undo, clear.
- [ ] Audio and reciter.
- [ ] Report filters and PDF.
- [ ] Batch sync, fonts, cache, backup, restore, permanent folder.
- [ ] PWA install/update/offline.
- [ ] IndexedDB/data schema untouched.
- [ ] Existing JavaScript handlers preserved.
- [ ] No implementation before user approves the proposed visual layout.

**ഇത് ഡിസൈൻ പ്ലാൻ മാത്രമാണ്. ആപ്പിന്റെ പ്രവർത്തന UI/JS ഇതുവരെ മാറ്റിയിട്ടില്ല.**
