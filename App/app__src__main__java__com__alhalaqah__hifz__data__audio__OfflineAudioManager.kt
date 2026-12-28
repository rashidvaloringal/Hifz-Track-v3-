package com.alhalaqah.hifz.data.audio

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

sealed class AudioPlayResult {
    data class Played(val fileUri: String, val seekMs: Int) : AudioPlayResult()
    data class Failed(val reason: String) : AudioPlayResult()
}

/**
 * Native Kotlin port of `OfflineAudioPlugin.java`.
 * Scans `HifzTrack/Audio` directly with zero online fallback.
 * Lookup order:
 *  1) {reciter}_{SSSAAA}.mp3 or {reciter}-{SSSAAA}.mp3
 *  2) {SSSAAA}.mp3
 *  3) {reciter}_{SSS}.mp3 or {reciter}-{SSS}.mp3 (Alafasy only — timing DB is Alafasy-specific)
 *  4) {SSS}.mp3 (Alafasy only)
 */
class OfflineAudioManager(private val context: Context) {
    private var player: MediaPlayer? = null
    private var activePfd: ParcelFileDescriptor? = null
    private var timingDb: SQLiteDatabase? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var stopRunnable: Runnable? = null

    fun playAyah(
        audioFolderUri: Uri?,
        surah: Int,
        ayah: Int,
        reciter: String,
        onResult: (AudioPlayResult) -> Unit
    ) {
        if (surah <= 0 || ayah <= 0) {
            onResult(AudioPlayResult.Failed("invalid_surah_ayah"))
            return
        }
        if (audioFolderUri == null) {
            onResult(AudioPlayResult.Failed("no_folder"))
            return
        }

        val ayahFile = String.format(Locale.US, "%03d%03d.mp3", surah, ayah)
        val surahFile = String.format(Locale.US, "%03d.mp3", surah)

        var hit = findReciterFile(audioFolderUri, reciter, ayahFile)
            ?: findChildFile(audioFolderUri, ayahFile)
        var seekMs = 0
        var endMs = -1
        var isSurahFile = false

        if (hit == null) {
            hit = findReciterFile(audioFolderUri, reciter, surahFile)
                ?: findChildFile(audioFolderUri, surahFile)
            if (hit != null) {
                if (!reciter.equals("Alafasy_128kbps", ignoreCase = true)) {
                    onResult(AudioPlayResult.Failed("timing_not_supported"))
                    return
                }
                isSurahFile = true
                seekMs = getAyahTimeMs(surah, ayah)
                endMs = getNextAyahTimeMs(surah, ayah)
            }
        }

        if (hit == null) {
            onResult(AudioPlayResult.Failed("not_found"))
            return
        }
        if (isSurahFile && seekMs < 0) {
            onResult(AudioPlayResult.Failed("timing_not_found"))
            return
        }

        stop()
        try {
            val pfd = context.contentResolver.openFileDescriptor(hit, "r")
            if (pfd == null) {
                onResult(AudioPlayResult.Failed("open_failed"))
                return
            }
            activePfd = pfd
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(pfd.fileDescriptor)
            val frozenUri = hit
            val startMs = maxOf(0, seekMs)
            val boundaryEndMs = endMs
            val useBoundary = isSurahFile

            mp.setOnPreparedListener { prepared ->
                if (player !== mp) {
                    closePfd(pfd)
                    return@setOnPreparedListener
                }
                closePfd(pfd)
                try {
                    if (startMs > 0) prepared.seekTo(startMs)
                    prepared.start()
                    if (useBoundary) {
                        val stopAt = if (boundaryEndMs > startMs) boundaryEndMs else prepared.duration
                        if (stopAt > startMs) scheduleBoundaryStop(mp, stopAt)
                    }
                    onResult(AudioPlayResult.Played(frozenUri.toString(), startMs))
                } catch (e: Exception) {
                    stop()
                    onResult(AudioPlayResult.Failed(e.message ?: "playback_failed"))
                }
            }
            mp.setOnCompletionListener { if (player === mp) stop() }
            mp.setOnErrorListener { _, what, extra ->
                if (player === mp) stop()
                onResult(AudioPlayResult.Failed("media_error_${what}_${extra}"))
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            stop()
            onResult(AudioPlayResult.Failed(e.message ?: "error"))
        }
    }

    fun stop() {
        stopRunnable?.let { mainHandler.removeCallbacks(it) }
        stopRunnable = null
        player?.let { mp ->
            try { if (mp.isPlaying) mp.stop() } catch (_: Exception) {}
            try { mp.release() } catch (_: Exception) {}
        }
        player = null
        activePfd?.let { try { it.close() } catch (_: Exception) {} }
        activePfd = null
    }

    fun release() {
        stop()
        timingDb?.let { try { it.close() } catch (_: Exception) {} }
        timingDb = null
    }

    private fun closePfd(expected: ParcelFileDescriptor) {
        try { expected.close() } catch (_: Exception) {}
        if (activePfd === expected) activePfd = null
    }

    private fun scheduleBoundaryStop(target: MediaPlayer, stopAtMs: Int) {
        stopRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = object : Runnable {
            override fun run() {
                if (player !== target) return
                try {
                    if (!target.isPlaying) return
                    if (target.currentPosition >= stopAtMs) stop()
                    else mainHandler.postDelayed(this, 35)
                } catch (_: Exception) {
                    if (player === target) stop()
                }
            }
        }
        stopRunnable = r
        mainHandler.postDelayed(r, 35)
    }

    private fun findReciterFile(audioFolderUri: Uri, reciter: String, fileName: String): Uri? {
        if (reciter.isBlank()) return null
        val clean = reciter.trim()
        return findChildFile(audioFolderUri, "${clean}_$fileName")
            ?: findChildFile(audioFolderUri, "$clean-$fileName")
    }

    private fun findChildFile(audioFolderUri: Uri, targetName: String): Uri? {
        return try {
            val rootId = DocumentsContract.getTreeDocumentId(audioFolderUri)
            val folderId = DocumentsContract.getDocumentId(audioFolderUri)
            val rootTree = DocumentsContract.buildTreeDocumentUri(audioFolderUri.authority, rootId)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(rootTree, folderId)
            context.contentResolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(1)
                    if (name != null && name.equals(targetName, ignoreCase = true)) {
                        return DocumentsContract.buildDocumentUriUsingTree(rootTree, c.getString(0))
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun ensureTimingDb(): SQLiteDatabase? {
        timingDb?.let { if (it.isOpen) return it }
        return try {
            val out = File(context.filesDir, "mishari_alafasy_sura.db")
            if (!out.exists()) {
                context.assets.open("mishari_alafasy_sura.db").use { input ->
                    FileOutputStream(out).use { fos -> input.copyTo(fos) }
                }
            }
            SQLiteDatabase.openDatabase(out.absolutePath, null, SQLiteDatabase.OPEN_READONLY).also { timingDb = it }
        } catch (_: Exception) {
            null
        }
    }

    private fun getAyahTimeMs(surah: Int, ayah: Int): Int {
        val db = ensureTimingDb() ?: return -1
        return db.rawQuery(
            "SELECT time FROM timings WHERE sura=? AND ayah=?",
            arrayOf(surah.toString(), ayah.toString())
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else -1 }
    }

    private fun getNextAyahTimeMs(surah: Int, ayah: Int): Int {
        val db = ensureTimingDb() ?: return -1
        return db.rawQuery(
            "SELECT time FROM timings WHERE sura=? AND ayah>? ORDER BY ayah ASC LIMIT 1",
            arrayOf(surah.toString(), ayah.toString())
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else -1 }
    }
}
