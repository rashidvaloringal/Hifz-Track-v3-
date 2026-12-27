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
    public void chooseFolder(PluginCall call) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(call, intent, "audioFolderResult");
    }

    @ActivityCallback
    private void audioFolderResult(PluginCall call, androidx.activity.result.ActivityResult result) {
        if (result == null || result.getResultCode() != android.app.Activity.RESULT_OK
                || result.getData() == null || result.getData().getData() == null) {
            JSObject out = new JSObject(); out.put("selected", false); call.resolve(out); return;
        }
        Uri selected = result.getData().getData();
        int flags = result.getData().getFlags()
                & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            getContext().getContentResolver().takePersistableUriPermission(selected, flags);
            setFolderUri(selected);
            JSObject out = new JSObject(); out.put("selected", true); out.put("configured", true);
            out.put("uri", selected.toString()); call.resolve(out);
        } catch (Exception e) {
            call.reject("Could not use the selected Audio folder: " + e.getMessage(), e);
        }
    }

    private Uri setFolderUri(Uri selectedUri) {
        String documentId = DocumentsContract.isDocumentUri(getContext(), selectedUri)
                ? DocumentsContract.getDocumentId(selectedUri)
                : DocumentsContract.getTreeDocumentId(selectedUri);
        Uri audioTreeUri = DocumentsContract.buildTreeDocumentUri(selectedUri.getAuthority(), documentId);
        getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_TREE_URI, audioTreeUri.toString()).apply();
        return audioTreeUri;
    }

    @PluginMethod
    public void setFolder(PluginCall call) {
        String raw = call.getString("uri");
        if (raw == null || raw.isEmpty()) { call.reject("Audio folder URI is missing."); return; }
        try {
            setFolderUri(Uri.parse(raw));
            JSObject out = new JSObject(); out.put("configured", true); call.resolve(out);
        } catch (Exception e) { call.reject("Could not configure the HifzTrack Audio folder: " + e.getMessage(), e); }
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        String raw = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TREE_URI, null);
        JSObject ret = new JSObject(); ret.put("configured", raw != null && !raw.isEmpty()); ret.put("uri", raw == null ? "" : raw); call.resolve(ret);
    }

    @PluginMethod
    public void listAudioFiles(PluginCall call) {
        String raw = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TREE_URI, null);
        if (raw == null || raw.isEmpty()) {
            JSObject out = new JSObject(); out.put("configured", false); out.put("files", new org.json.JSONArray()); call.resolve(out); return;
        }
        org.json.JSONArray files = new org.json.JSONArray();
        try {
            Uri treeUri = Uri.parse(raw);
            String rootId = DocumentsContract.getTreeDocumentId(treeUri);
            String folderId = DocumentsContract.getDocumentId(treeUri);
            Uri rootTree = DocumentsContract.buildTreeDocumentUri(treeUri.getAuthority(), rootId);
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(rootTree, folderId);
            String[] projection = { DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE };
            try (Cursor cursor = getContext().getContentResolver().query(childrenUri, projection, null, null, DocumentsContract.Document.COLUMN_DISPLAY_NAME + " ASC")) {
                if (cursor != null) while (cursor.moveToNext()) {
                    String name = cursor.getString(0);
                    if (name != null && name.toLowerCase(Locale.ROOT).endsWith(".mp3")) files.put(name);
                }
            }
            JSObject out = new JSObject(); out.put("configured", true); out.put("files", files); call.resolve(out);
        } catch (Exception e) {
            call.reject("Could not list MP3 files in HifzTrack/Audio: " + e.getMessage(), e);
        }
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
        try {
            Uri hit = findChildFile(treeUri, ayahFile);
            int seekMs = 0;
            int endMs = -1;
            boolean isSurahFile = false;
            if (hit == null) {
                hit = findChildFile(treeUri, surahFile);
                if (hit != null) {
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
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).setUsage(AudioAttributes.USAGE_MEDIA).build());
            player.setDataSource(pfd.getFileDescriptor());
            final int startMs = Math.max(0, seekMs);
            final int ayahEndMs = endMs;
            final boolean useAyahBoundary = isSurahFile;
            final MediaPlayer preparedPlayer = player;
            player.setOnPreparedListener(mp -> {
                if (player != preparedPlayer) return;
                if (startMs > 0) mp.seekTo(startMs);
                mp.start();
                if (useAyahBoundary) {
                    final int stopAtMs = ayahEndMs > startMs ? ayahEndMs : mp.getDuration();
                    if (stopAtMs > startMs) scheduleAyahStop(preparedPlayer, stopAtMs);
                }
            });
            player.setOnCompletionListener(mp -> { if (player == preparedPlayer) stopPlayer(); });
            player.setOnErrorListener((mp, what, extra) -> { if (player == preparedPlayer) stopPlayer(); return true; });
            player.prepareAsync();
            pfd.close();
            JSObject ret = new JSObject(); ret.put("played", true); ret.put("file", hit.toString()); ret.put("seekMs", startMs); call.resolve(ret);
        } catch (Exception e) {
            JSObject ret = new JSObject(); ret.put("played", false); ret.put("reason", e.getMessage() == null ? "error" : e.getMessage()); call.resolve(ret);
        }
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
    }

    @Override
    protected void handleOnDestroy() {
        stopPlayer();
        if (timingDb != null) { try { timingDb.close(); } catch (Exception ignored) {} timingDb = null; }
        super.handleOnDestroy();
    }
}
