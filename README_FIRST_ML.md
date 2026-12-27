# Hifz Track V3 — Native Offline Android branch

ഈ branch: `react-native-migration`

നിലവിലുള്ള `integration-mainline` UI/UX അടിസ്ഥാനമാക്കി Native Android സൗകര്യങ്ങൾ ചേർക്കുന്ന development branch ആണ് ഇത്. `main`, `integration-mainline` മാറ്റേണ്ടതില്ല.

## ആദ്യമായി ആപ്പ് തുറക്കുമ്പോൾ
Android ഒരു parent folder തിരഞ്ഞെടുക്കാൻ ചോദിക്കും (ഉദാ. Internal Storage → Documents). അതിന് ശേഷം app സ്വയം ഈ ഫോൾഡർ ഘടന സൃഷ്ടിക്കും:

```
HifzTrack/
├── Audio/
├── Backup/
├── StudentPhotos/
├── Reports/
└── Database/
```

MP3 ഫയലുകൾ `HifzTrack/Audio`-ലേക്ക് നേരിട്ട് പകർത്തുക. വേറെ audio folder തിരഞ്ഞെടുക്കേണ്ടതില്ല.

## ഡാറ്റ നഷ്ടപ്പെടാതിരിക്കാൻ
വിദ്യാർത്ഥികൾ, assignments, page positions, lessons, marks, drawings, settings എന്നിവ `HifzTrack/Backup/HifzTrack-latest.json` ആയി സ്വയം ബാക്കപ്പ് ചെയ്യും. ഫോട്ടോകൾ `HifzTrack/StudentPhotos`-ൽ സൂക്ഷിക്കും.

App uninstall ചെയ്താലും ഈ public storage folder സാധാരണയായി നിലനിൽക്കും. എന്നാൽ Android സുരക്ഷാ കാരണങ്ങളാൽ reinstall കഴിഞ്ഞ് അതേ `HifzTrack` ഫോൾഡർ വീണ്ടും തിരഞ്ഞെടുക്കണം; permission കിട്ടിയാൽ app backup സ്വയം restore ചെയ്യും. ആദ്യ folder picker റദ്ദാക്കിയാൽ പിന്നീട് Settings → Data വഴി സജ്ജീകരിക്കാം.

## Offline audio file names
- ഓരോ ആയത്തിനും: `001001.mp3`, `001002.mp3` …
- ഓരോ സൂറത്തിനും: `001.mp3` … `114.mp3`

MP3 ഫയലുകൾ APK-യിൽ ഉൾപ്പെടുത്തിയിട്ടില്ല; നിങ്ങൾ Audio ഫോൾഡറിലേക്ക് പകർത്തണം.

## Fullscreen
Fullscreen-ലും Select (Play / Lesson), marking tools, page navigation controls എന്നിവ ലഭ്യമാകും.

## Build / test
GitHub → Actions → **Build Hifz Track V3 Lite APK**. Build വിജയിച്ചതുകൊണ്ട് മാത്രം ഉപകരണത്തിൽ എല്ലാം ശരിയാണെന്ന് ഉറപ്പില്ല. React shell നിലവിൽ legacy JavaScript runtime തന്നെയാണ് mount ചെയ്യുന്നത്; ഇത് പൂർണ്ണ React Native rewrite അല്ല. യഥാർത്ഥ Android ഉപകരണത്തിൽ folder setup, backup/restore, uninstall/reinstall, audio, fullscreen, PDF, airplane mode എന്നിവ പരിശോധിക്കണം.

## നിലവിലെ പരിഹാരങ്ങളുടെ പരിശോധനാ കുറിപ്പ്
Storage, Audio, lesson boundary, build workflow എന്നിവയുടെ കോഡ് ഈ branch-ൽ പുതുക്കിയിട്ടുണ്ട്. Android Actions build വിജയിച്ചാലും താഴെപ്പറയുന്നവ യഥാർത്ഥ ഉപകരണത്തിൽ പരിശോധിച്ച ശേഷമേ പൂർണ്ണമായി സ്ഥിരീകരിക്കൂ: ആദ്യ folder permission, app restart കഴിഞ്ഞുള്ള folder access, per-ayah MP3 playback, per-surah timing, backup/restore, fullscreen, PDF, airplane mode. Daily Class Board എന്ന പ്രത്യേക ഫീച്ചർ നിലവിലെ branch-ലും main branch-ലും കണ്ടെത്തിയിട്ടില്ല; അതിന്റെ പഴയ source/പ്രവർത്തനരീതി ലഭ്യമല്ലാതെ അതിനെ നിലവിലുള്ള ഫീച്ചറായി പുനഃസ്ഥാപിച്ചതായി പറയാനാവില്ല.
