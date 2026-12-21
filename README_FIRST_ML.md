# Hifz-Track-v3 — ആദ്യം വായിക്കുക

ഇത് പുതിയ `Hifz-Track-v3` GitHub repository-ക്കുള്ള source/build package ആണ്.
പഴയ repository മാറ്റേണ്ടതില്ല. ZIP Extract ചെയ്ത് ഉള്ളിലെ ഫയലുകളും ഫോൾഡറുകളും
repository root-ലേക്ക് upload ചെയ്യുക.

## ഫോണ്ടുകൾ ചേർക്കുക
604 QCF Hafs V1 WOFF2 ഫയലുകളുള്ള ZIP-നെ repository root-ൽ കൃത്യമായി
`qcf-v1-fonts.zip` എന്ന പേരിൽ upload ചെയ്യുക. GitHub Actions build സമയത്ത് അത്
`www/fonts/qcf-v1/p1.woff2` … `p604.woff2` ആയി വേർതിരിച്ച് പരിശോധിക്കും.
604 ഫയലുകളും ഇല്ലെങ്കിൽ build പരാജയപ്പെടും.

## Mishary Alafasy
ഡാറ്റാബേസ്: `www/data/mishari_alafasy_sura.db` (യഥാർത്ഥ പേര് നിലനിർത്തി).
MP3 ഫയലുകൾ ഈ repository-യിൽ ഇല്ല. നിർദ്ദേശിച്ച ഫോണിലെ ഫോൾഡർ:
`Hifz-Track-v3/Audio/Mishary-Alafasy/`.

## Startup
ആദ്യമായി Quran CSV data തയ്യാറാക്കുമ്പോൾ മാത്രം setup screen കാണും.
പിന്നീട് app നേരിട്ട് തുറക്കും; ശേഷിക്കുന്ന fonts online ലഭ്യമെങ്കിൽ background-ൽ തയ്യാറാകും.
നഷ്ടപ്പെട്ട fonts അടുത്ത online launch-ൽ വീണ്ടും ശ്രമിക്കും.

## Build
GitHub → Actions → Build Hifz Track V3 Android APK → Run workflow.
വിജയിച്ചാൽ workflow artifact-ൽ debug APK ലഭിക്കും.

## നിലവിലെ പരിധികൾ
- ഇത് source package ആണ്; compiled APK അല്ല.
- 604 font binaries വേറിട്ട് `qcf-v1-fonts.zip` ആയി upload ചെയ്യണം.
- Mishary MP3 shared-storage folder സ്വയം സൃഷ്ടിക്കൽ, Android 7-ൽ permission നിലനിർത്തൽ,
  MP3 scan/playback എന്നിവയ്ക്കുള്ള native SAF integration ഇനിയും പൂർത്തിയാക്കിയിട്ടില്ല.
- പഴയ app-ലെ features source-ൽ നിലനിൽക്കുന്നു; എല്ലാം offline പ്രവർത്തിക്കുന്നു എന്ന് device test ചെയ്തിട്ടില്ല.
- Android 7.0 (API 24) physical device test നിർബന്ധമാണ്.
