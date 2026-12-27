package com.alhalaqah.hifz;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

@CapacitorPlugin(name = "OfflineAudio")
public class OfflineAudioPlugin extends Plugin {
    private static final String PREFS = "hifz_offline_audio_prefs";
    private static final String KEY_TREE_URI = "audio_tree_uri";
    private MediaPlayer player;
    private ParcelFileDescriptor activePfd;
    private SQLiteDatabase timingDb;
    private final Handler playbackHandler = new Handler(Looper.getMainLooper());
    private Runnable ayahStopRunnable;

    @PluginMethod
    public void chooseFolder(PluginCall call) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        startActivityForResult(call, intent, "onFolderPicked");
    }

    @ActivityCallback
    private void onFolderPicked(PluginCall call, androidx.activity.result.ActivityResult result) {
        if (call == null) return;
        if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null || result.getData().getData() == null) {
            JSObject ret = new JSObject(); ret.put("selected", false); call.resolve(ret); return;
        }
        Uri treeUri = result.getData().getData();
        int takeFlags = result.getData().getFlags()
                & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            getContext().getContentResolver().takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
            try { getContext().getContentResolver().takePersistableUriPermission(treeUri, takeFlags); }
            catch (Exception ignored2) {}
        }
        SharedPreferences prefs = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_TREE_URI, treeUri.toString()).apply();
        JSObject ret = new JSObject(); ret.put("selected", true); ret.put("uri", treeUri.toString()); call.resolve(ret);
    }

    @PluginMethod
    public void setFolder(PluginCall call) {
        String raw = call.getString("uri", "");
        if (raw == null || raw.isEmpty()) { call.reject("Audio folder URI is missing."); return; }
        try {
            Uri audioDocument = Uri.parse(raw);
            if (!isAccessibleDirectory(audioDocument)) {
                call.reject("The HifzTrack/Audio folder is not accessible. Re-select the HifzTrack parent folder in Data settings.");
                return;
            }
            // The Audio document URI retains the parent SAF tree context and uses
            // the permission already granted when the HifzTrack parent was selected.
            getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_TREE_URI, raw).apply();
            JSObject out = new JSObject(); out.put("configured", true); out.put("uri", raw); call.resolve(out);
        } catch (Exception e) { call.reject("Could not configure the HifzTrack Audio folder: " + e.getMessage(), e); }
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        String raw = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TREE_URI, null);
        boolean available = false;
        String error = "";
        if (raw != null && !raw.isEmpty()) {
            try { available = isAccessibleDirectory(Uri.parse(raw)); }
            catch (Exception e) { error = e.getMessage() == null ? "Audio folder unavailable" : e.getMessage(); }
        }
        JSObject ret = new JSObject();
        ret.put("configured", available); ret.put("uri", available ? raw : "");
        if (!available) ret.put("error", error.isEmpty() ? "Audio folder permission is unavailable" : error);
        call.resolve(ret);
    }

    @PluginMethod
    public void stop(PluginCall call) {
        stopPlayer();
        JSObject ret = new JSObject(); ret.put("stopped", true); call.resolve(ret);
    }

    @PluginMethod
    public void playAyah(PluginCall call) {
        int surah = call.getInt("surah", 0), ayah = call.getInt("ayah", 0);
        if (surah <= 0 || ayah <= 0) { call.reject("Invalid surah/ayah"); return; }
        String rawUri = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TREE_URI, null);
        if (rawUri == null || rawUri.isEmpty()) {
            JSObject ret = new JSObject(); ret.put("played", false); ret.put("reason", "no_folder"); call.resolve(ret); return;
        }
        Uri treeUri = Uri.parse(rawUri);
        String ayahFile = String.format(Locale.US, "%03d%03d.mp3", surah, ayah);
        String surahFile = String.format(Locale.US, "%03d.mp3", surah);
        String reciter = call.getString("reciter", "");
        try {
            Uri hit = findReciterFile(treeUri, reciter, ayahFile);
            if (hit == null) hit = findChildFile(treeUri, ayahFile);
            int seekMs = 0;
            int endMs = -1;
            boolean isSurahFile = false;
            if (hit == null) {
                hit = findReciterFile(treeUri, reciter, surahFile);
                if (hit == null) hit = findChildFile(treeUri, surahFile);
                if (hit != null) {
                    // The bundled timing database is for Mishary Alafasy. Do not
                    // silently apply those offsets to another reciter's surah recording.
                    if (!"Alafasy_128kbps".equalsIgnoreCase(reciter)) {
                        JSObject ret = new JSObject(); ret.put("played", false);
                        ret.put("reason", "timing_not_supported");
                        call.resolve(ret); return;
                    }
                    isSurahFile = true;
                    seekMs = getAyahTimeMs(surah, ayah);
                    endMs = getNextAyahTimeMs(surah, ayah);
                }
            }
            if (hit == null) { JSObject ret = new JSObject(); ret.put("played", false); ret.put("reason", "not_found"); call.resolve(ret); return; }
            if (isSurahFile && seekMs < 0) {
                JSObject ret = new JSObject(); ret.put("played", false); ret.put("reason", "timing_not_found"); call.resolve(ret); return;
            }
            stopPlayer();
            ContentResolver cr = getContext().getContentResolver();
            ParcelFileDescriptor pfd = cr.openFileDescriptor(hit, "r");
            if (pfd == null) { JSObject ret = new JSObject(); ret.put("played", false); ret.put("reason", "open_failed"); call.resolve(ret); return; }
            activePfd = pfd;
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).setUsage(AudioAttributes.USAGE_MEDIA).build());
            player.setDataSource(pfd.getFileDescriptor());
            final Uri audioUri = hit; // Freeze the selected SAF file for async callbacks.
            final int startMs = Math.max(0, seekMs);
            final int ayahEndMs = endMs;
            final boolean useAyahBoundary = isSurahFile;
            final MediaPlayer preparedPlayer = player;
            player.setOnPreparedListener(mp -> {
                if (player != preparedPlayer) { closeActivePfd(pfd); return; }
                closeActivePfd(pfd);
                try {
                    if (startMs > 0) mp.seekTo(startMs);
                    mp.start();
                    if (useAyahBoundary) {
                        // For the final ayah, the audio file duration is its natural end.
                        final int stopAtMs = ayahEndMs > startMs ? ayahEndMs : mp.getDuration();
                        if (stopAtMs > startMs) scheduleAyahStop(preparedPlayer, stopAtMs);
                    }
                    JSObject ret = new JSObject();
                    ret.put("played", true); ret.put("file", audioUri.toString()); ret.put("seekMs", startMs);
                    call.resolve(ret);
                } catch (Exception playbackError) {
                    stopPlayer();
                    JSObject ret = new JSObject(); ret.put("played", false);
                    ret.put("reason", playbackError.getMessage() == null ? "playback_failed" : playbackError.getMessage());
                    call.resolve(ret);
                }
            });
            player.setOnCompletionListener(mp -> { if (player == preparedPlayer) stopPlayer(); });
            player.setOnErrorListener((mp, what, extra) -> {
                if (player == preparedPlayer) stopPlayer();
                JSObject ret = new JSObject(); ret.put("played", false); ret.put("reason", "media_error_" + what + "_" + extra);
                call.resolve(ret);
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            stopPlayer();
            JSObject ret = new JSObject(); ret.put("played", false); ret.put("reason", e.getMessage() == null ? "error" : e.getMessage()); call.resolve(ret);
        }
    }

    private void closeActivePfd(ParcelFileDescriptor expected) {
        if (expected == null) return;
        try { expected.close(); } catch (Exception ignored) {}
        if (activePfd == expected) activePfd = null;
    }

    private boolean isAccessibleDirectory(Uri uri) {
        try {
            String documentId = DocumentsContract.isDocumentUri(getContext(), uri)
                ? DocumentsContract.getDocumentId(uri)
                : DocumentsContract.getTreeDocumentId(uri);
            Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(uri, documentId);
            try (Cursor cursor = getContext().getContentResolver().query(
                    documentUri, new String[]{DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
                return cursor != null && cursor.moveToFirst()
                    && DocumentsContract.Document.MIME_TYPE_DIR.equals(cursor.getString(0));
            }
        } catch (Exception e) { return false; }
    }

    private Uri findReciterFile(Uri audioDocumentUri, String reciter, String fileName) {
        if (reciter == null || reciter.trim().isEmpty()) return null;
        Uri match = findChildFile(audioDocumentUri, reciter.trim() + "_" + fileName);
        if (match == null) match = findChildFile(audioDocumentUri, reciter.trim() + "-" + fileName);
        return match;
    }

    private Uri findChildFile(Uri audioDocumentUri, String targetName) {
        try {
            String rootId = DocumentsContract.getTreeDocumentId(audioDocumentUri);
            String audioFolderId = DocumentsContract.getDocumentId(audioDocumentUri);
            Uri rootTree = DocumentsContract.buildTreeDocumentUri(audioDocumentUri.getAuthority(), rootId);
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(rootTree, audioFolderId);
            String[] projection = { DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME };
            try (Cursor c = getContext().getContentResolver().query(childrenUri, projection, null, null, null)) {
                if (c != null) while (c.moveToNext()) {
                    String name = c.getString(1);
                    if (name != null && name.equalsIgnoreCase(targetName))
                        return DocumentsContract.buildDocumentUriUsingTree(rootTree, c.getString(0));
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private int getAyahTimeMs(int surah, int ayah) {
        try {
            if (timingDb == null || !timingDb.isOpen()) {
                File out = new File(getContext().getFilesDir(), "mishari_alafasy_sura.db");
                if (!out.exists()) {
                    try (InputStream is = getContext().getAssets().open("public/mishari_alafasy_sura.db"); FileOutputStream fos = new FileOutputStream(out)) {
                        byte[] buf = new byte[8192]; int n; while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
                    }
                }
                timingDb = SQLiteDatabase.openDatabase(out.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
            }
            try (Cursor c = timingDb.rawQuery("SELECT time FROM timings WHERE sura=? AND ayah=?", new String[]{String.valueOf(surah), String.valueOf(ayah)})) {
                if (c.moveToFirst()) return c.getInt(0);
            }
        } catch (Exception ignored) {}
        return -1;
    }

    private int getNextAyahTimeMs(int surah, int ayah) {
        try {
            if (timingDb == null || !timingDb.isOpen()) getAyahTimeMs(surah, ayah);
            if (timingDb == null || !timingDb.isOpen()) return -1;
            try (Cursor c = timingDb.rawQuery(
                    "SELECT time FROM timings WHERE sura=? AND ayah>? ORDER BY ayah ASC LIMIT 1",
                    new String[]{String.valueOf(surah), String.valueOf(ayah)})) {
                if (c.moveToFirst()) return c.getInt(0);
            }
        } catch (Exception ignored) {}
        return -1;
    }

    private void scheduleAyahStop(MediaPlayer target, int stopAtMs) {
        if (ayahStopRunnable != null) playbackHandler.removeCallbacks(ayahStopRunnable);
        ayahStopRunnable = new Runnable() {
            @Override public void run() {
                if (player != target) return;
                try {
                    if (!target.isPlaying()) return;
                    if (target.getCurrentPosition() >= stopAtMs) stopPlayer();
                    else playbackHandler.postDelayed(this, 35);
                } catch (Exception ignored) {
                    if (player == target) stopPlayer();
                }
            }
        };
        playbackHandler.postDelayed(ayahStopRunnable, 35);
    }

    private void stopPlayer() {
        if (ayahStopRunnable != null) {
            playbackHandler.removeCallbacks(ayahStopRunnable);
            ayahStopRunnable = null;
        }
        if (player != null) {
            try { if (player.isPlaying()) player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
        if (activePfd != null) {
            try { activePfd.close(); } catch (Exception ignored) {}
            activePfd = null;
        }
    }

    @Override
    protected void handleOnDestroy() {
        stopPlayer();
        if (timingDb != null) { try { timingDb.close(); } catch (Exception ignored) {} timingDb = null; }
        super.handleOnDestroy();
    }
}
