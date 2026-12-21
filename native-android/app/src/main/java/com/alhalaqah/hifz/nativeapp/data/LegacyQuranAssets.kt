package com.alhalaqah.hifz.nativeapp.data

import android.content.Context
import android.graphics.Typeface
import java.io.InputStreamReader

data class MushafLine(
    val page: Int,
    val line: Int,
    val type: String,
    val centered: Boolean,
    val rangeStart: Int?,
    val rangeEnd: Int?
)

data class QuranWord(
    val surah: Int,
    val ayah: Int,
    val wordNumber: Int,
    val wordNumberAll: Int,
    val uthmani: String,
    val nastaleeq: String,
    val indopak: String,
    val digitalKhattIndopak: String,
    val qpcV1: String,
    val isAyahMarker: Boolean
)

/** Reads the original, packaged legacy Quran data in offline mode. */
class LegacyQuranAssets(private val context: Context) {
    private val root = "legacy/"

    fun readMushafLines(mushafId: String): List<MushafLine> {
        val file = when (mushafId) {
            "madani" -> LegacyAssetManifest.MADANI_CSV
            "indopak" -> LegacyAssetManifest.INDOPAK_CSV
            else -> throw IllegalArgumentException("Unsupported Mushaf: $mushafId")
        }
        return context.assets.open(root + file).use { stream ->
            LegacyCsvReader.read(InputStreamReader(stream, Charsets.UTF_8))
                .drop(1)
                .mapNotNull { row ->
                    if (row.size < 6) return@mapNotNull null
                    MushafLine(
                        page = row[0].toIntOrNull() ?: return@mapNotNull null,
                        line = row[1].toIntOrNull() ?: return@mapNotNull null,
                        type = row[2],
                        centered = row[3] == "1" || row[3].equals("true", true),
                        rangeStart = row[4].toIntOrNull(),
                        rangeEnd = row[5].toIntOrNull()
                    )
                }
        }
    }

    fun readWords(): List<QuranWord> =
        context.assets.open(root + LegacyAssetManifest.WORDS_CSV).use { stream ->
            LegacyCsvReader.read(InputStreamReader(stream, Charsets.UTF_8))
                .drop(1)
                .mapNotNull { row ->
                    if (row.size < 14) return@mapNotNull null
                    QuranWord(
                        surah = row[0].toIntOrNull() ?: return@mapNotNull null,
                        ayah = row[1].toIntOrNull() ?: return@mapNotNull null,
                        wordNumber = row[2].toIntOrNull() ?: return@mapNotNull null,
                        wordNumberAll = row[3].toIntOrNull() ?: return@mapNotNull null,
                        uthmani = row[4],
                        nastaleeq = row[5],
                        indopak = row[6],
                        digitalKhattIndopak = row[7],
                        qpcV1 = row[8],
                        isAyahMarker = row[13] == "1" || row[13].equals("true", true)
                    )
                }
        }

    fun loadPageTypeface(page: Int): Typeface =
        Typeface.createFromAsset(context.assets, root + LegacyAssetManifest.qcfFont(page))

    fun loadIndoPakTypeface(): Typeface =
        Typeface.createFromAsset(context.assets, root + LegacyAssetManifest.INDOPAK_FONT)

    fun openAudioIndexDatabase() =
        context.assets.open(root + LegacyAssetManifest.AUDIO_INDEX_DB)
}
