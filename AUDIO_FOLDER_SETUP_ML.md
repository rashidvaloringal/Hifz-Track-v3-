# Offline Quran Audio — സജ്ജീകരണം

## ഫോൾഡർ സ്വയം സൃഷ്ടിക്കൽ
1. Android APK ആദ്യമായി തുറക്കുമ്പോൾ ഒരു parent folder തിരഞ്ഞെടുക്കാൻ Android ചോദിക്കും (ഉദാ. Internal Storage → Documents).
2. ആ സ്ഥാനത്ത് app സ്വയം `HifzTrack` എന്ന ഫോൾഡറും അതിനുള്ളിൽ `Audio`, `Backup`, `StudentPhotos`, `Reports`, `Database` എന്നീ ഫോൾഡറുകളും സൃഷ്ടിക്കും.
3. MP3 ഫയലുകൾ `HifzTrack/Audio` ഫോൾഡറിലേക്ക് നേരിട്ട് പകർത്തുക.
4. Settings → Audio-ൽ Audio folder ready എന്ന് കാണണം. വേറെ Audio ഫോൾഡർ തിരഞ്ഞെടുക്കേണ്ടതില്ല.

## പിന്തുണയ്ക്കുന്ന പേരുകൾ
- ഓരോ ആയത്തിനും ഓരോ MP3: `001001.mp3`, `001002.mp3` തുടങ്ങിയവ.
- ഒരു സൂറത്തിന് ഒരു MP3: `001.mp3` മുതൽ `114.mp3` വരെ. ഈ രീതിയിൽ ayah ആരംഭസമയം `www/mishari_alafasy_sura.db`-യിലെ `timings` table-ൽ നിന്ന് എടുക്കുന്നു.

MP3 ഫയലുകൾ `HifzTrack/Audio`-യുടെ നേരിട്ടുള്ള ഉള്ളടക്കത്തിൽ വേണം; nested subfolder-കളിൽ ഇടരുത്.

## ഡാറ്റയും വീണ്ടും ഇൻസ്റ്റാൾ ചെയ്യലും
- വിദ്യാർത്ഥികൾ, പാഠങ്ങൾ, മാർക്കുകൾ, എഴുത്തുകൾ, ക്രമീകരണങ്ങൾ എന്നിവ `HifzTrack/Backup/HifzTrack-latest.json` ആയി സ്വയം ബാക്കപ്പ് ചെയ്യും; ഫോട്ടോകൾ `HifzTrack/StudentPhotos`-ൽ സൂക്ഷിക്കും.
- ആപ്പ് വീണ്ടും ഇൻസ്റ്റാൾ ചെയ്താൽ ആദ്യമായി അതേ `HifzTrack` ഫോൾഡർ വീണ്ടും തിരഞ്ഞെടുക്കുക. Android സുരക്ഷാനുമതി വീണ്ടും നൽകണം; തുടർന്ന് പഴയ ബാക്കപ്പ് app restore ചെയ്യും. ഫോൾഡർ പുറത്തുള്ള storage-ൽ തന്നെയായതിനാൽ app uninstall അത് മായ്ക്കില്ല.
- ഫോൾഡർ തിരഞ്ഞെടുക്കൽ റദ്ദാക്കിയാൽ സ്ഥിരമായ backup/restore സജ്ജമാകില്ല; Settings → Data-ൽ നിന്ന് പിന്നീട് സജ്ജീകരിക്കാം.

## ശ്രദ്ധിക്കേണ്ടത്
- MP3 ഫയലുകൾ APK-യിൽ ഉൾപ്പെടുത്തിയിട്ടില്ല; നിങ്ങൾ തന്നെ Audio ഫോൾഡറിലേക്ക് പകർത്തണം.
- Local MP3 കിട്ടിയില്ലെങ്കിൽ app online audio fallback ശ്രമിക്കാം. airplane mode-ൽ പ്രവർത്തിക്കാൻ ആവശ്യമായ MP3 ഫയലുകൾ ഉണ്ടായിരിക്കണം.
- SAF folder picker, SD card provider, playback, uninstall/reinstall restore എന്നിവ target Android ഉപകരണത്തിൽ പരീക്ഷിക്കണം.