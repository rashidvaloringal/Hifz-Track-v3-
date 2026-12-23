# Hifz Track V3 — Native Offline Android branch

ഈ branch: `native-offline-integration`

നിലവിലുള്ള `integration-mainline` UI/UX അടിസ്ഥാനമാക്കി Native Android സൗകര്യങ്ങൾ ചേർക്കുന്ന സുരക്ഷിത development branch ആണ് ഇത്. `main` അല്ലെങ്കിൽ `integration-mainline` മാറ്റേണ്ടതില്ല.

## ഇതിനകം ഉൾപ്പെടുത്തിയവ
- QCF V1 പേജ് ഫോണ്ടുകൾ: `www/fonts/qcf-v1/p1.woff2` മുതൽ `p604.woff2` വരെ 604/604.
- Capacitor Android project build configuration.
- Native immersive fullscreen support.
- Persistent backup / restore folder support.
- Native PDF report saving.
- Native offline audio folder picker and MP3 playback.
- GitHub Actions workflow-ൽ ഈ branch-ന്റെ APK build trigger.

## Offline audio ഒരുക്കൽ
Android app-ൽ Settings → Audio → Offline Audio Folder വഴി MP3 ഉള്ള ഫോൾഡർ തിരഞ്ഞെടുക്കുക.

പിന്തുണയ്ക്കുന്ന ഫയൽ പേരുകൾ:
- ഓരോ ആയത്തിനും: `001001.mp3`, `001002.mp3` …
- ഓരോ സൂറത്തിനും: `001.mp3` … `114.mp3` (timing database ഉപയോഗിച്ച് ആയത്ത് seek ചെയ്യും)

MP3 ഫയലുകൾ തിരഞ്ഞെടുക്കുന്ന ഫോൾഡറിന്റെ നേരിട്ടുള്ള ഉള്ളടക്കത്തിൽ വേണം; subfolder-കളിൽ വെച്ചാൽ ഇപ്പോഴത്തെ plugin കണ്ടെത്തില്ല. MP3 ഫയലുകൾ ZIP/APK-യിൽ ഉൾപ്പെടുത്തിയിട്ടില്ല.

## Build
GitHub → Actions → **Build Hifz Track V3 Lite APK**. ഈ branch-ൽ commit വന്നാൽ workflow സ്വയം പ്രവർത്തിക്കും. Build വിജയിച്ചാൽ Actions run-ലെ Artifacts ഭാഗത്ത് APK ലഭിക്കും.

## ഇപ്പോഴും device test ആവശ്യമാണ്
- Android ഉപകരണത്തിൽ audio folder permission, playback, background/foreground പെരുമാറ്റം.
- PDF save, backup/restore, fullscreen എന്നിവ യഥാർത്ഥ ഉപകരണത്തിൽ.
- airplane mode-ൽ Quran വായനയും app relaunch-ഉം.
- Google Fonts ലഭ്യമല്ലാത്തപ്പോൾ system font fallback ഉപയോഗിക്കും. QCF Quran page fonts എന്നാൽ APK-യിൽ bundle ചെയ്തവയാണ്.
- MP3 ഫയലുകൾ ഉപയോക്താവ് സ്വന്തം ഫോൾഡറിൽ നൽകണം; അതിനാൽ audio പൂർണമായി offline ആകാൻ അവ ആവശ്യമാണ്.

ഈ branch-ൽ build വിജയിച്ചാലും അത് എല്ലാ ഉപകരണങ്ങളിലും പരിശോധിച്ചുവെന്നതിന് തുല്യമല്ല.
