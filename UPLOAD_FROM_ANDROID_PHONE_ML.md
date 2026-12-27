# Android ഫോണിൽ നിന്ന് APK build ചെയ്യാനുള്ള നിർദ്ദേശങ്ങൾ

ഈ repository-യിൽ നിലവിലുള്ള UI നിലനിർത്തിയുള്ള Native Android source ആണ്. APK നേരിട്ട് ZIP-ൽ ഇല്ല; GitHub Actions build ചെയ്യുന്നു.

## ഈ development branch ഉപയോഗിക്കുക
1. GitHub-ൽ `rashidvaloringal/Hifz-Track-v3-` തുറക്കുക.
2. Branch dropdown-ൽ `native-offline-integration` തിരഞ്ഞെടുക്കുക.
3. **Actions** തുറക്കുക.
4. **Build Hifz Track V3 Lite APK** workflow run തുറക്കുക.
5. ഏറ്റവും പുതിയ run വിജയിച്ചാൽ Artifacts ഭാഗത്ത് നിന്ന് APK artifact ZIP ഡൗൺലോഡ് ചെയ്യുക.
6. ZIP extract ചെയ്ത് APK Android tablet-ൽ install ചെയ്യുക.

## ശ്രദ്ധിക്കുക
- ഈ development പ്രവർത്തനങ്ങൾ `native-offline-integration` branch-ൽ മാത്രം നടത്തുക. `main` അല്ലെങ്കിൽ `integration-mainline`-ലേക്ക് മാറ്റങ്ങൾ merge ചെയ്യരുത്.
- QCF V1 604 fonts ഇതിനകം repository-ൽ bundled ആണ്; വേറിട്ട് `qcf-v1-fonts.zip` upload ചെയ്യേണ്ടതില്ല.
- Audio offline ആക്കാൻ MP3 files വേറെ ഫോൾഡറിൽ ചേർത്ത് app Settings → Audio → Select offline audio folder വഴി തിരഞ്ഞെടുക്കണം.
- Build വിജയിച്ചാലും target tablet-ൽ PDF, backup/restore, fullscreen, audio, airplane mode എന്നിവ പരിശോധിക്കണം.
