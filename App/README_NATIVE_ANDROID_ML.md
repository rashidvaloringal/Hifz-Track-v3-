# Al-Halaqah (Hifz Track) — Native Android (Kotlin + Jetpack Compose)

ഇത് നിലവിലുള്ള **Hifz Track v3 (`ui-redesign-v2`)** ആപ്പിന്റെ സമ്പൂർണ്ണ **Native Android (Kotlin + Jetpack Compose + Room)** പതിപ്പാണ്.

## പ്രധാന സവിശേഷതകൾ
- **പഴയ UI & നിറങ്ങൾ അതേപടി**: Emerald/Gold ഡാർക്ക് തീം, `#fdfbf5` പേപ്പർ മുസ്ഹഫ് ഷീറ്റ്, 15 വരികൾ, സ്വർണ്ണ കോർണർ ഡിസൈനുകൾ.
- **രണ്ട് മുസ്ഹഫ് എഡിഷനുകൾ**: Madinah 1405H (604p) & Indo-Pak Qudratullah (610p).
- **വേഗതയേറിയ ഓഫ്‌ലൈൻ ഡാറ്റാബേസ്**: `app/src/main/assets/quran_static.db` (7.77 MB) മുൻകൂട്ടി തയ്യാറാക്കി ഉൾപ്പെടുത്തിയിരിക്കുന്നു (9,046 Madani + 9,131 Indo-Pak ലൈനുകൾ, 83,668 വാക്കുകൾ).
- **മാർക്കിംഗ് & പെൻസിൽ ടൂളുകൾ**: Underline, Highlight, Ghalat, Tajweed, Eraser, Undo, Clear Page, Free-draw Pencil + Eraser.
- **ചുവപ്പ് `[` / `]` പാഠ അതിരുകൾ**: Start/End lesson അടയാളങ്ങൾ.
- **ഓഫ്‌ലൈൻ ഓഡിയോ**: `HifzTrack/Audio` ഫോൾഡർ SAF വഴി റീഡ് ചെയ്യുന്നു; Mishary Alafasy സൂറത്ത് ടൈമിംഗ് DB ഉൾപ്പെടുത്തിയിരിക്കുന്നു.
- **PDF റിപ്പോർട്ട്**: Android `PdfDocument` + `StaticLayout` (മലയാളം, അറബി, ഇംഗ്ലീഷ് എന്നിവ ശരിയായി റെൻഡർ ചെയ്യും).
- **3 ഭാഷകൾ**: English (default), മലയാളം, العربية (RTL).
- **പഴയ ബാക്കപ്പ് പിന്തുണ**: `HifzTrack-latest.json` (schemaVersion 1) നേരിട്ട് റീസ്റ്റോർ ചെയ്യാം.

## GitHub-ൽ പുതിയ ബ്രാഞ്ചിലേക്ക് അപ്‌ലോഡ് ചെയ്ത് APK ഉണ്ടാക്കുന്ന വിധം

1. നിങ്ങളുടെ `Hifz-Track-v3-` റെപ്പോസിറ്ററിയിൽ **`native-android`** എന്ന പേരിൽ പുതിയ ഒരു ബ്രാഞ്ച് ഉണ്ടാക്കുക.
2. ഈ ZIP ഫയലിലെ എല്ലാ ഫയലുകളും (`.github/workflows/build-native-android.yml` ഉൾപ്പെടെ) ആ ബ്രാഞ്ചിലേക്ക് കയറ്റുക (push / upload):
   ```bash
   git checkout -b native-android
   # ZIP എക്സ്ട്രാക്റ്റ് ചെയ്ത് ഫയലുകൾ ഇവിടെ പകർത്തുക
   git add .
   git commit -m "Add Native Android Kotlin + Jetpack Compose app"
   git push -u origin native-android
   ```
3. GitHub-ലെ **Actions** ടാബ് തുറന്നാൽ **`Build Native Android APK`** workflow സ്വയം ഓടും.
4. ആ workflow **തനിയെ**:
   - `main` ബ്രാഞ്ചിലുള്ള **604 QCF V1 ഫോണ്ടുകൾ (`p1.woff2`–`p604.woff2`)** എടുക്കും,
   - അവ Android-ന് ആവശ്യമായ **`.ttf` ഫോർമാറ്റിലേക്ക്** മാറ്റും,
   - UI ഫോണ്ടുകൾ (`Amiri`, `Inter`, `Noto Sans Malayalam`) ചേർക്കും,
   - Unit tests ഓടിച്ച് **Debug APK & Release APK** തയ്യാറാക്കി Artifacts ആയി നൽകും.

## Release Keystore ഉപയോഗിച്ച് സൈൻ ചെയ്യാൻ (ഐച്ഛികം)
GitHub Repository → **Settings → Secrets and variables → Actions**-ൽ താഴെയുള്ള secrets നൽകിയാൽ Release APK നിങ്ങളുടെ സ്വന്തം കീ ഉപയോഗിച്ച് സൈൻ ചെയ്യും:
- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`
