package com.alhalaqah.hifz.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.alhalaqah.hifz.data.model.PageLine
import com.alhalaqah.hifz.data.model.QuranWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Read-only wrapper around the pre-built `assets/quran_static.db` containing:
 * - page_lines: 9,046 Madani + 9,131 Indo-Pak 15-line layout rows
 * - words: 83,668 indexed words with uthmani, indopak, dk_indopak, qpc_v1, is_ayah_marker
 */
class QuranStaticDatabase(private val context: Context) {
    @Volatile
    private var db: SQLiteDatabase? = null

    private fun open(): SQLiteDatabase {
        db?.let { if (it.isOpen) return it }
        return synchronized(this) {
            db?.let { if (it.isOpen) return it }
            val outFile = File(context.filesDir, DB_NAME)
            if (!outFile.exists() || outFile.length() == 0L) {
                context.assets.open(DB_NAME).use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    }
                }
            }
            SQLiteDatabase.openDatabase(
                outFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            ).also { db = it }
        }
    }

    suspend fun getPageLines(mushaf: String, page: Int): List<PageLine> = withContext(Dispatchers.IO) {
        val result = mutableListOf<PageLine>()
        open().rawQuery(
            "SELECT mushaf, page, line, type, is_centered, range_start, range_end " +
                "FROM page_lines WHERE mushaf = ? AND page = ? ORDER BY line ASC",
            arrayOf(mushaf, page.toString())
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    PageLine(
                        mushaf = c.getString(0),
                        page = c.getInt(1),
                        line = c.getInt(2),
                        type = c.getString(3),
                        isCentered = c.getInt(4) == 1,
                        start = if (c.isNull(5)) null else c.getInt(5),
                        end = if (c.isNull(6)) null else c.getInt(6)
                    )
                )
            }
        }
        result
    }

    suspend fun getWordsRange(startId: Int, endId: Int): List<QuranWord> = withContext(Dispatchers.IO) {
        if (startId > endId) return@withContext emptyList()
        val result = mutableListOf<QuranWord>()
        open().rawQuery(
            "SELECT id, surah, ayah, word_number, uthmani, indopak, dk_indopak, qpc_v1, is_ayah_marker " +
                "FROM words WHERE id BETWEEN ? AND ? ORDER BY id ASC",
            arrayOf(startId.toString(), endId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                result.add(
                    QuranWord(
                        id = c.getInt(0),
                        surah = c.getInt(1),
                        ayah = c.getInt(2),
                        wordNumber = c.getInt(3),
                        uthmani = c.getString(4),
                        indopak = c.getString(5),
                        dkIndopak = c.getString(6),
                        qpcV1 = c.getString(7),
                        isAyahMarker = c.getInt(8) == 1
                    )
                )
            }
        }
        result
    }

    suspend fun findPageForAyah(mushaf: String, surah: Int, ayah: Int): Int = withContext(Dispatchers.IO) {
        var firstWordId = -1
        open().rawQuery(
            "SELECT MIN(id) FROM words WHERE surah = ? AND ayah = ?",
            arrayOf(surah.toString(), ayah.toString())
        ).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) firstWordId = c.getInt(0)
        }
        if (firstWordId <= 0) return@withContext 1
        open().rawQuery(
            "SELECT page FROM page_lines WHERE mushaf = ? AND range_start IS NOT NULL AND range_end IS NOT NULL " +
                "AND ? BETWEEN range_start AND range_end ORDER BY page ASC LIMIT 1",
            arrayOf(mushaf, firstWordId.toString())
        ).use { c ->
            if (c.moveToFirst()) return@withContext c.getInt(0)
        }
        1
    }

    suspend fun reinitializeFromAsset() = withContext(Dispatchers.IO) {
        synchronized(this@QuranStaticDatabase) {
            db?.close()
            db = null
            val outFile = File(context.filesDir, DB_NAME)
            if (outFile.exists()) outFile.delete()
        }
        open()
    }

    fun close() {
        db?.close()
        db = null
    }

    companion object {
        const val DB_NAME = "quran_static.db"
    }
}
