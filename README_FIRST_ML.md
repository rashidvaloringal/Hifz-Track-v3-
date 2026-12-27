# Hifz-Track-v3 — ആദ്യം വായിക്കുക

ഇത് Al-Halaqah / Hifz Track V3-ന്റെ Android build source ആണ്. യഥാർത്ഥ app UIയും പ്രവർത്തനങ്ങളും `www/index.html`-ലാണ്.

## ഖുർആൻ ഡാറ്റയും ഫോണ്ടുകളും

Quran CSV ഡാറ്റയും 604 QCF V1 പേജ് ഫോണ്ടുകളും ഇതിനകം repository-യിൽ ഉൾപ്പെടുത്തിയിട്ടുണ്ട്:

- `www/qpcv1-35.csv`
- `www/indpak-20.csv`
- `www/word.csv`
- `www/fonts/qcf-v1/p1.woff2` മുതൽ `p604.woff2` വരെ
- Indo-Pak font: `www/DigitalKhattIndoPak.otf`

പ്രത്യേകമായി `qcf-v1-fonts.zip` upload ചെയ്യേണ്ടതില്ല. GitHub Actions build എല്ലാ 604 font ഫയലുകളും പരിശോധിച്ച ശേഷമാണ് തുടരുന്നത്.

## Android APK നിർമ്മിക്കൽ

GitHub → Actions → **Build Hifz Track V3 Lite APK** → Run workflow.

ഈ workflow:
- യഥാർത്ഥ `www/index.html` JavaScript syntax പരിശോധിക്കുന്നു.
- Capacitor Android project സൃഷ്ടിക്കുകയും web assets sync ചെയ്യുകയും ചെയ്യുന്നു.
- Immersive mode, permanent backup, native PDF എന്നിവയ്ക്കുള്ള native plugins ചേർക്കുന്നു.
- App ID, version, launcher icon, release signing certificate എന്നിവ പരിശോധിക്കുന്നു.
- വിജയിച്ചാൽ `Hifz-Track-v3-Lite-v3.1.0.apk` artifact നൽകുന്നു.

APK ലഭിക്കാൻ വിജയിച്ച **Build Hifz Track V3 Lite APK** run തുറന്ന് Artifacts ഭാഗത്ത് നിന്ന് ഡൗൺലോഡ് ചെയ്യുക. Minimal/debug APK ഉപയോഗിക്കരുത്; അതിൽ ഈ native integrations ഇല്ല.

## ശ്രദ്ധിക്കേണ്ട കാര്യങ്ങൾ

- App ID: `com.alhalaqah.hifz`
- Minimum Android: API 24 (Android 7.0)
- Release APK സ്ഥിരമായ signing key ഉപയോഗിച്ചാണ് ഒപ്പിടുന്നത്. ഭാവിയിലെ updates-നും അതേ key ആവശ്യമാണ്.
- Permanent external backup ഉപയോഗിക്കാൻ app-ൽ folder access അനുവദിക്കണം.
- Recitation MP3-കളുടെ പൂർണ്ണ offline library repository-യിൽ ഇല്ല.
- CI build വിജയിച്ചതുകൊണ്ട് മാത്രം MODIO M19-ൽ എല്ലാ features-ഉം ശരിയായി പ്രവർത്തിക്കുന്നു എന്ന് ഉറപ്പില്ല. Install ചെയ്ത് student data, marks, pencil, PDF, backup/restore, Madani/Indo-Pak rendering, airplane mode എന്നിവ പരിശോധിക്കുക.

കൂടുതൽ വിശദാംശങ്ങൾ: `ANDROID_OFFLINE_BUILD.md`.
