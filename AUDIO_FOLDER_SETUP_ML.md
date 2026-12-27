# Offline Quran Audio — സജ്ജീകരണം

## ഫോണിന്റെ സ്റ്റോറേജിൽ ഫോൾഡർ സൃഷ്ടിക്കൽ
1. Android APK ആദ്യമായി തുറക്കുമ്പോൾ ഫോണിലെ സ്റ്റോറേജിൽ ഒരു parent സ്ഥലം തിരഞ്ഞെടുക്കുക (ഉദാ. Internal Storage → Documents).
2. ആ സ്ഥലത്ത് ആപ്പ് സ്വയം `HifzTrack` എന്ന പ്രധാന ഫോൾഡറും അതിനുള്ളിൽ `Audio`, `Backup`, `StudentPhotos`, `Reports`, `Database` എന്നീ ഫോൾഡറുകളും സൃഷ്ടിക്കും.
3. MP3 ഫയലുകൾ File Manager ഉപയോഗിച്ച് `HifzTrack/Audio` ഫോൾഡറിലേക്ക് നേരിട്ട് കോപ്പി ചെയ്യുക.
4. Settings → Audio-ൽ Audio folder ready എന്ന് കാണണം. **Audio-യ്ക്കായി വേറെ ഫോൾഡർ തിരഞ്ഞെടുക്കേണ്ടതില്ല.** ആപ്പ് അതേ HifzTrack ഫോൾഡർ അനുമതി ഉപയോഗിച്ചാണ് Audio വായിക്കുന്നത്.

## പിന്തുണയ്ക്കുന്ന പേരുകൾ
- ഓരോ ആയത്തിനും ഓരോ MP3: `001001.mp3`, `001002.mp3` തുടങ്ങിയവ.
- ഒരു സൂറത്തിന് ഒരു MP3: `001.mp3` മുതൽ `114.mp3` വരെ. ഈ രീതിയിൽ ayah ആരംഭസമയം `www/mishari_alafasy_sura.db`-യിലെ `timings` table-ൽ നിന്ന് എടുക്കുന്നു.

MP3 ഫയലുകൾ `HifzTrack/Audio`-യുടെ നേരിട്ടുള്ള ഉള്ളടക്കത്തിൽ വേണം; nested subfolder-കളിൽ ഇടരുത്.

## പൂർണ്ണമായും Offline പ്രവർത്തനം
- Audio ഫയലുകൾ GitHub-ൽ നിന്നോ ഇന്റർനെറ്റിൽ നിന്നോ ഡൗൺലോഡ് ചെയ്യില്ല.
- MP3 ഫയലുകൾ ഉപയോക്താവ് തന്നെ ഫോണിലെ `HifzTrack/Audio` ഫോൾഡറിലേക്ക് കോപ്പി ചെയ്യണം.
- ആവശ്യമായ MP3 ലഭ്യമല്ലെങ്കിൽ ആപ്പ് അത് അറിയിക്കും; online audio fallback ഇല്ല.
- Audio playback-ന് ഇന്റർനെറ്റ് ആവശ്യമില്ല.

## ഡാറ്റയും വീണ്ടും ഇൻസ്റ്റാൾ ചെയ്യലും
- വിദ്യാർത്ഥികൾ, പാഠങ്ങൾ, മാർക്കുകൾ, എഴുത്തുകൾ, ക്രമീകരണങ്ങൾ എന്നിവ `HifzTrack/Backup/HifzTrack-latest.json` ആയി സ്വയം ബാക്കപ്പ് ചെയ്യും; ഫോട്ടോകൾ `HifzTrack/StudentPhotos`-ൽ സൂക്ഷിക്കും.
- ആപ്പ് വീണ്ടും ഇൻസ്റ്റാൾ ചെയ്താൽ ആദ്യമായി അതേ `HifzTrack` ഫോൾഡർ വീണ്ടും തിരഞ്ഞെടുക്കുക. Android സുരക്ഷാനുമതി വീണ്ടും നൽകണം; തുടർന്ന് പഴയ ബാക്കപ്പ് app restore ചെയ്യും. ഫോൾഡർ പുറത്തുള്ള storage-ൽ തന്നെയായതിനാൽ app uninstall അത് മായ്ക്കില്ല.
- ഫോൾഡർ തിരഞ്ഞെടുക്കൽ റദ്ദാക്കിയാൽ സ്ഥിരമായ backup/restore സജ്ജമാകില്ല; Settings → Data-ൽ നിന്ന് പിന്നീട് സജ്ജീകരിക്കാം.

## ശ്രദ്ധിക്കേണ്ടത്
- MP3 ഫയലുകൾ APK-യിൽ ഉൾപ്പെടുത്തിയിട്ടില്ല; നിങ്ങൾ തന്നെ Audio ഫോൾഡറിലേക്ക് പകർത്തണം.
- SAF folder picker, SD card provider, playback, uninstall/reinstall restore എന്നിവ target Android ഉപകരണത്തിൽ പരീക്ഷിക്കണം.


## Lesson boundary indicators
പാഠത്തിന്റെ ആരംഭ ആയത്തിൽ പച്ച `(` അടയാളവും അവസാന ആയത്തിൽ ചുവപ്പ് `)` അടയാളവും വായനാ സ്ക്രീനിൽ കാണിക്കും. ഈ അടയാളങ്ങൾ visual overlay മാത്രമാണ്; ഖുർആൻ വാചകത്തിൽ മാറ്റം വരുത്തുന്നില്ല.

## Build note
Android APK workflow `native-android/java/com/alhalaqah/hifz/PersistentDataPlugin.java` എന്ന reviewed source തന്നെയാണ് ഉപയോഗിക്കുന്നത്. Build വിജയിച്ചാലും യഥാർത്ഥ ഉപകരണത്തിൽ SAF folder access, MP3 playback, backup/restore എന്നിവ പ്രത്യേകം പരിശോധിക്കണം.
