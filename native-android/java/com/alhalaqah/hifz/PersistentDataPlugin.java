package com.alhalaqah.hifz;

import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.database.Cursor;
import android.util.Base64;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

@CapacitorPlugin(name = "PersistentData")
public class PersistentDataPlugin extends Plugin {
    private static final String PREFS = "hifz_persistent_storage";
    private static final String TREE = "tree_uri";

    @PluginMethod
    public void chooseFolder(PluginCall call) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(call, intent, "folderResult");
    }

    @ActivityCallback
    private void folderResult(PluginCall call, androidx.activity.result.ActivityResult result) {
        if (result == null || result.getResultCode() != android.app.Activity.RESULT_OK || result.getData() == null || result.getData().getData() == null) {
            JSObject out = new JSObject(); out.put("selected", false); call.resolve(out); return;
        }
        Uri selected = result.getData().getData();
        int flags = result.getData().getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            getContext().getContentResolver().takePersistableUriPermission(selected, flags);
            boolean alreadyHifzTrack = "HifzTrack".equalsIgnoreCase(displayName(selected));
            Uri legacyBackup = alreadyHifzTrack ? null : findChild(selected, "HifzTrack-latest.json");
            Uri root = alreadyHifzTrack ? selected : asTreeUri(ensureFolder(selected, "HifzTrack"));
            Uri audio = ensureFolder(root, "Audio");
            Uri backup = ensureFolder(root, "Backup");
            if (legacyBackup != null && findChild(backup, "HifzTrack-latest.json") == null) {
                try (InputStream in = getContext().getContentResolver().openInputStream(legacyBackup);
                     ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                    if (in != null) {
                        byte[] buffer = new byte[8192]; int n;
                        while ((n = in.read(buffer)) != -1) bytes.write(buffer, 0, n);
                        writeChild(backup, "HifzTrack-latest.json", "application/json", bytes.toByteArray());
                    }
                }
            }
            ensureFolder(root, "StudentPhotos");
            ensureFolder(root, "Reports");
            ensureFolder(root, "Database");
            getContext().getSharedPreferences(PREFS, 0).edit().putString(TREE, root.toString()).apply();
            JSObject out = new JSObject();
            out.put("selected", true); out.put("uri", root.toString()); out.put("audioUri", audio.toString());
            out.put("foldersCreated", true); call.resolve(out);
        } catch (Exception e) { call.reject("Could not create HifzTrack folders: " + e.getMessage(), e); }
    }

    @PluginMethod
    public void saveBackup(PluginCall call) {
        try {
            Uri tree = savedTree();
            if (tree == null) { call.reject("Select the permanent backup folder first."); return; }
            String json = call.getString("json");
            if (json == null || json.isEmpty()) { call.reject("Backup data is empty."); return; }
            Uri backupFolder = ensureFolder(tree, "Backup");
            writeChild(backupFolder, "HifzTrack-latest.json", "application/json", json.getBytes(StandardCharsets.UTF_8));
            JSONArray photos = new JSONArray(call.getString("photos", "[]"));
            Uri photoFolder = ensureFolder(tree, "StudentPhotos");
            java.util.HashSet<String> keep = new java.util.HashSet<>();
            for (int i = 0; i < photos.length(); i++) {
                JSONObject photo = photos.getJSONObject(i);
                String name = photo.optString("name", "");
                String data = photo.optString("dataUrl", "");
                int comma = data.indexOf(',');
                if (name.isEmpty() || comma < 0) continue;
                keep.add(name);
                byte[] bytes = Base64.decode(data.substring(comma + 1), Base64.DEFAULT);
                String mime = data.startsWith("data:image/png") ? "image/png" : "image/jpeg";
                writeChild(photoFolder, name, mime, bytes);
            }
            prunePhotos(photoFolder, keep);
            JSObject out = new JSObject(); out.put("saved", true); out.put("photoCount", photos.length()); call.resolve(out);
        } catch (Exception e) { call.reject("Permanent backup failed: " + e.getMessage(), e); }
    }

    @PluginMethod
    public void readLatestBackup(PluginCall call) {
        try {
            Uri tree = savedTree();
            if (tree == null) { JSObject out = new JSObject(); out.put("found", false); call.resolve(out); return; }
            Uri backupFolder = ensureFolder(tree, "Backup");
            Uri file = findChild(backupFolder, "HifzTrack-latest.json");
            if (file == null) file = findChild(tree, "HifzTrack-latest.json"); // legacy backup location
            if (file == null) { JSObject out = new JSObject(); out.put("found", false); call.resolve(out); return; }
            try (InputStream in = getContext().getContentResolver().openInputStream(file); ByteArrayOutputStream outBytes = new ByteArrayOutputStream()) {
                if (in == null) throw new IllegalStateException("Cannot open backup file.");
                byte[] buffer = new byte[8192]; int n;
                while ((n = in.read(buffer)) != -1) outBytes.write(buffer, 0, n);
                JSObject out = new JSObject(); out.put("found", true); out.put("json", new String(outBytes.toByteArray(), StandardCharsets.UTF_8)); call.resolve(out);
            }
        } catch (Exception e) { call.reject("Could not read permanent backup: " + e.getMessage(), e); }
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        Uri root = savedTree();
        JSObject out = new JSObject();
        try {
            if (root != null) {
                if (!"HifzTrack".equalsIgnoreCase(displayName(root))) {
                    Uri legacyBackup = findChild(root, "HifzTrack-latest.json");
                    root = asTreeUri(ensureFolder(root, "HifzTrack"));
                    Uri backup = ensureFolder(root, "Backup");
                    if (legacyBackup != null && findChild(backup, "HifzTrack-latest.json") == null) {
                        try (InputStream in = getContext().getContentResolver().openInputStream(legacyBackup);
                             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                            if (in != null) {
                                byte[] buffer = new byte[8192]; int n;
                                while ((n = in.read(buffer)) != -1) bytes.write(buffer, 0, n);
                                writeChild(backup, "HifzTrack-latest.json", "application/json", bytes.toByteArray());
                            }
                        }
                    }
                    getContext().getSharedPreferences(PREFS, 0).edit().putString(TREE, root.toString()).apply();
                }
                Uri audio = ensureFolder(root, "Audio");
                ensureFolder(root, "Backup");
                ensureFolder(root, "StudentPhotos");
                ensureFolder(root, "Reports");
                ensureFolder(root, "Database");
                out.put("configured", true);
                out.put("rootUri", root.toString());
                out.put("audioUri", audio.toString());
                out.put("foldersCreated", true);
            } else {
                out.put("configured", false); out.put("rootUri", ""); out.put("audioUri", "");
            }
        } catch (Exception e) {
            out.put("configured", false); out.put("rootUri", ""); out.put("audioUri", "");
            out.put("error", e.getMessage() == null ? "Storage folder unavailable" : e.getMessage());
        }
        call.resolve(out);
    }

    private Uri savedTree() {
        String value = getContext().getSharedPreferences(PREFS, 0).getString(TREE, null);
        return value == null ? null : Uri.parse(value);
    }

    private Uri asTreeUri(Uri uri) {
        Uri document = asDocumentUri(uri);
        return DocumentsContract.buildTreeDocumentUri(document.getAuthority(), DocumentsContract.getTreeDocumentId(document));
    }

    private String displayName(Uri tree) {
        try {
            Uri doc = asDocumentUri(tree);
            try (Cursor c = getContext().getContentResolver().query(doc, new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) return c.getString(0);
            }
        } catch (Exception ignored) {}
        return "";
    }

    private Uri asDocumentUri(Uri uri) {
        if (uri == null) throw new IllegalArgumentException("Storage folder URI is missing.");
        String documentId = DocumentsContract.isDocumentUri(getContext(), uri)
            ? DocumentsContract.getDocumentId(uri)
            : DocumentsContract.getTreeDocumentId(uri);
        return DocumentsContract.buildDocumentUriUsingTree(uri, documentId);
    }

    private Uri ensureFolder(Uri parent, String name) throws Exception {
        Uri parentDocument = asDocumentUri(parent);
        Uri existing = findChild(parentDocument, name);
        if (existing != null) {
            String mimeType = null;
            try (Cursor cursor = getContext().getContentResolver().query(
                    existing, new String[]{DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) mimeType = cursor.getString(0);
            }
            if (!DocumentsContract.Document.MIME_TYPE_DIR.equals(mimeType)) {
                throw new IllegalStateException(
                    name + " already exists in the selected storage location but is not a folder. Rename or move that item, then try again.");
            }
            return existing;
        }
        Uri created = DocumentsContract.createDocument(
            getContext().getContentResolver(), parentDocument,
            DocumentsContract.Document.MIME_TYPE_DIR, name);
        if (created == null) throw new IllegalStateException("Could not create folder " + name);
        return created;
    }

    private Uri findChild(Uri parent, String name) {
        try {
            Uri parentDocument = asDocumentUri(parent);
            Uri tree = asTreeUri(parent);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parentDocument));
            String[] projection = { DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME };
            try (Cursor cursor = getContext().getContentResolver().query(children, projection, null, null, null)) {
                if (cursor != null) while (cursor.moveToNext()) {
                    if (name.equals(cursor.getString(1))) return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0));
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void prunePhotos(Uri folder, java.util.Set<String> keep) {
        try {
            Uri parentDocument = asDocumentUri(folder);
            Uri tree = asTreeUri(folder);
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parentDocument));
            String[] projection = { DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME };
            try (Cursor cursor = getContext().getContentResolver().query(children, projection, null, null, null)) {
                if (cursor != null) while (cursor.moveToNext()) {
                    String name = cursor.getString(1);
                    if (name != null && !keep.contains(name)) {
                        Uri stale = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0));
                        DocumentsContract.deleteDocument(getContext().getContentResolver(), stale);
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private void writeChild(Uri parent, String name, String mime, byte[] bytes) throws Exception {
        Uri parentDocument = asDocumentUri(parent);
        Uri file = findChild(parentDocument, name);
        if (file == null) file = DocumentsContract.createDocument(getContext().getContentResolver(), parentDocument, mime, name);
        if (file == null) throw new IllegalStateException("Could not create " + name + " in the selected folder. Check that the folder allows file creation.");
        try (OutputStream out = getContext().getContentResolver().openOutputStream(file, "wt")) {
            if (out == null) throw new IllegalStateException("Could not write " + name);
            out.write(bytes); out.flush();
        }
    }
}
