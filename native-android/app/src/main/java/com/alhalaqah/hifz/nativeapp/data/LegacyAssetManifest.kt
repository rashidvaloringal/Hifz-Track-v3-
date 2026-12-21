package com.alhalaqah.hifz.nativeapp.data

/**
 * Exact legacy asset inventory expected to be packaged by the native build.
 * The build workflow validates every QCF page font rather than silently
 * accepting a partial set.
 */
object LegacyAssetManifest {
    const val MADANI_CSV = "qpcv1-35.csv"
    const val INDOPAK_CSV = "indpak-20.csv"
    const val WORDS_CSV = "word.csv"
    const val AUDIO_INDEX_DB = "mishari_alafasy_sura.db"
    const val INDOPAK_FONT = "DigitalKhattIndoPak.otf"
    const val QCF_FONT_DIRECTORY = "fonts/qcf-v1"

    fun qcfFont(page: Int): String {
        require(page in 1..604) { "Mushaf page must be between 1 and 604" }
        return "$QCF_FONT_DIRECTORY/p$page.woff2"
    }
}
