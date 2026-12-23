# Offline Quran Audio — സജ്ജീകരണം

## App-ൽ ഫോൾഡർ തിരഞ്ഞെടുക്കൽ
1. Android APK തുറക്കുക.
2. Settings → Audio തുറക്കുക.
3. **Select offline audio folder** അമർത്തുക.
4. MP3 ഫയലുകൾ ഉള്ള ഫോൾഡർ തിരഞ്ഞെടുക്കുക.
5. Status-ൽ folder configured എന്ന് കാണുന്നുവെന്ന് ഉറപ്പാക്കുക.

## പിന്തുണയ്ക്കുന്ന പേരുകൾ
- ഓരോ ആയത്തിനും ഓരോ MP3: `001001.mp3`, `001002.mp3` തുടങ്ങിയവ.
- ഒരു സൂറത്തിന് ഒരു MP3: `001.mp3` മുതൽ `114.mp3` വരെ. ഈ രീതിയിൽ ayah ആരംഭസമയം `www/mishari_alafasy_sura.db`-യിലെ `timings` table-ൽ നിന്ന് എടുക്കുന്നു.

MP3 ഫയലുകൾ തിരഞ്ഞെടുത്ത ഫോൾഡറിന്റെ നേരിട്ടുള്ള ഉള്ളടക്കത്തിൽ വേണം. ഇപ്പോഴത്തെ plugin nested subfolder-കൾ scan ചെയ്യുന്നില്ല.

## ശ്രദ്ധിക്കേണ്ടത്
- MP3 ഫയലുകൾ APK-യിൽ ഉൾപ്പെടുത്തിയിട്ടില്ല; നിങ്ങൾ തന്നെ ഫോണിലേക്കോ SD card-ലേക്കോ പകർത്തണം.
- Folder permission Android-ൽ persist ചെയ്യാൻ ശ്രമിക്കുന്നു; app restart കഴിഞ്ഞും പ്രവർത്തിക്കുന്നുവെന്ന് ഉപകരണത്തിൽ പരിശോധിക്കുക.
- Local MP3 കിട്ടിയില്ലെങ്കിൽ app നിലവിലുള്ള online audio fallback ശ്രമിക്കാം. അതിനാൽ airplane mode-ൽ audio പ്രവർത്തിക്കണമെങ്കിൽ ആവശ്യമായ MP3 ഫയലുകൾ folder-ൽ ഉണ്ടായിരിക്കണം.
- Android 7+ SAF folder picker, SD card provider compatibility, playback എന്നിവ target device-ൽ പരീക്ഷിച്ചശേഷം മാത്രമേ production-ready എന്ന് പറയാവൂ.
