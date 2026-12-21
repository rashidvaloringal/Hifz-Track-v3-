package com.alhalaqah.hifz.nativeapp.audio

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/** Persisted SAF folder for user-managed offline reciter MP3 files (Android 7+). */
class OfflineAudioLibrary(private val context: Context) {
    companion object {
        private const val PREFS = "hifz_audio_library"
        private const val TREE_URI = "audio_tree_uri"
    }

    fun rememberFolder(uri: Uri, takeFlags: Int) {
        val flags = takeFlags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        context.contentResolver.takePersistableUriPermission(uri, flags)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(TREE_URI, uri.toString()).apply()
    }

    fun folder(): DocumentFile? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(TREE_URI, null) ?: return null
        return DocumentFile.fromTreeUri(context, Uri.parse(raw))
    }

    fun findAyah(reciterFolder: String, surah: Int, ayah: Int): Uri? {
        val root = folder() ?: return null
        val reciter = root.findFile(reciterFolder) ?: root
        val filename = "%03d%03d.mp3".format(surah, ayah)
        return reciter.findFile(filename)?.takeIf { it.isFile }?.uri
    }

    fun ensureReciterFolder(name: String): Uri? {
        val root = folder() ?: return null
        return (root.findFile(name) ?: root.createDirectory(name))?.uri
    }

    fun clearRememberedFolder() {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(TREE_URI).apply()
    }
}
