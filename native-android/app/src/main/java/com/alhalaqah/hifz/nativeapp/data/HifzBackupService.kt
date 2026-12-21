package com.alhalaqah.hifz.nativeapp.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

/**
 * Legacy-compatible user-data backup. Static Quran CSV/font assets are intentionally
 * not duplicated; they ship in the APK. Restore validates the whole envelope before
 * opening a transaction, then replaces user data atomically.
 */
class HifzBackupService(private val context: Context, private val db: HifzDatabase) {
    private val dao = db.dao()

    suspend fun export(uri: Uri) {
        val root = JSONObject()
            .put("app", "Al-Halaqah")
            .put("version", 3)
            .put("nativeVersion", 1)
            .put("exportedAt", System.currentTimeMillis())
        root.put("settings", JSONObject(dao.getSettings()?.valueJson ?: "{}"))
        root.put("students", JSONArray().apply {
            dao.allStudents().forEach { s ->
                put(JSONObject().put("id",s.id).put("roll",s.roll).put("name",s.name)
                    .put("className",s.className).put("notes",s.notes).put("mushafId",s.mushafId)
                    .put("defaultCategoryId",s.defaultCategoryId).put("createdAt",s.createdAt))
            }
        })
        root.put("assignments", JSONArray().apply {
            dao.allAssignments().forEach { put(JSONObject().put("id",it.id).put("studentId",it.studentId)
                .put("mushafId",it.mushafId).put("primary",it.primary)) }
        })
        root.put("page_states", JSONArray().apply {
            dao.allPageStates().forEach { put(JSONObject().put("id",it.id).put("studentId",it.studentId)
                .put("mushafId",it.mushafId).put("page",it.page)) }
        })
        root.put("lessons", JSONArray().apply {
            dao.allLessons().forEach { l ->
                put(JSONObject().put("id",l.id).put("studentId",l.studentId).put("mushafId",l.mushafId)
                    .put("categoryId",l.categoryId).put("categoryName",l.categoryName).put("categoryLabel",l.categoryLabel)
                    .put("lessonDate",l.lessonDate).put("fromSurah",l.fromSurah).put("fromAyah",l.fromAyah)
                    .put("fromPage",l.fromPage).put("toSurah",l.toSurah).put("toAyah",l.toAyah)
                    .put("toPage",l.toPage).put("startedAt",l.startedAt).put("endedAt",l.endedAt).put("createdAt",l.createdAt))
            }
        })
        root.put("marks", JSONArray().apply {
            dao.allMarks().forEach { m ->
                put(JSONObject().put("id",m.id).put("studentId",m.studentId).put("mushafId",m.mushafId)
                    .put("page",m.page).put("wordNumberAll",m.wordNumberAll).put("verseKey",m.verseKey)
                    .put("type",m.type).put("lessonId",m.lessonId).put("createdAt",m.createdAt).put("updatedAt",m.updatedAt))
            }
        })
        root.put("drawings", JSONArray().apply {
            dao.allDrawings().forEach { d ->
                put(JSONObject().put("id",d.id).put("side",d.side).put("studentId",d.studentId)
                    .put("mushafId",d.mushafId).put("page",d.page).put("erase",d.erase)
                    .put("color",d.color).put("width",d.width).put("points",JSONArray(d.pointsJson))
                    .put("createdAt",d.createdAt))
            }
        })
        context.contentResolver.openOutputStream(uri, "wt")!!.use {
            it.write(root.toString(2).toByteArray(Charsets.UTF_8))
        }
    }

    suspend fun restore(uri: Uri) {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Cannot read backup file")
        require(raw.size <= 64 * 1024 * 1024) { "Backup file is too large" }
        val root = JSONObject(String(raw, Charsets.UTF_8))
        require(root.optString("app") == "Al-Halaqah") { "This is not an Al-Halaqah backup" }
        require(root.optInt("version", -1) in 3..3) { "Unsupported backup version" }
        val students = root.getJSONArray("students")
        val assignments = root.optJSONArray("assignments") ?: JSONArray()
        val pageStates = root.optJSONArray("page_states") ?: JSONArray()
        val lessons = root.optJSONArray("lessons") ?: JSONArray()
        val marks = root.optJSONArray("marks") ?: JSONArray()
        val drawings = root.optJSONArray("drawings") ?: JSONArray()
        require(students.length() <= 100000 && lessons.length() <= 200000 &&
            marks.length() <= 2000000 && drawings.length() <= 2000000) { "Backup record limits exceeded" }

        val studentRows = (0 until students.length()).map { i ->
            val o = students.getJSONObject(i)
            StudentEntity(o.getString("id"),o.optString("roll"),o.getString("name"),o.optString("className"),
                o.optString("notes"),o.optString("mushafId","madani"),o.optString("defaultCategoryId","sabaq"),o.optLong("createdAt"))
        }
        val knownStudents = studentRows.map { it.id }.toSet()
        val assignmentRows = (0 until assignments.length()).map { i -> assignments.getJSONObject(i).let { o ->
            AssignmentEntity(o.getString("id"),o.getString("studentId"),o.getString("mushafId"),o.optBoolean("primary"))
        } }.also { rows -> require(rows.all { it.studentId in knownStudents }) }
        val pageRows = (0 until pageStates.length()).map { i -> pageStates.getJSONObject(i).let { o ->
            PageStateEntity(o.getString("id"),o.getString("studentId"),o.getString("mushafId"),o.getInt("page"))
        } }.also { rows -> require(rows.all { it.studentId in knownStudents && it.page in 1..610 }) }
        val lessonRows = (0 until lessons.length()).map { i -> lessons.getJSONObject(i).let { o ->
            LessonEntity(o.getString("id"),o.getString("studentId"),o.getString("mushafId"),o.getString("categoryId"),
                o.optString("categoryName"),o.optString("categoryLabel"),o.getString("lessonDate"),
                o.nullInt("fromSurah"),o.nullInt("fromAyah"),o.nullInt("fromPage"),o.nullInt("toSurah"),
                o.nullInt("toAyah"),o.nullInt("toPage"),o.nullLong("startedAt"),o.nullLong("endedAt"),o.optLong("createdAt"))
        } }.also { rows -> require(rows.all { it.studentId in knownStudents }) }
        val markRows = (0 until marks.length()).map { i -> marks.getJSONObject(i).let { o ->
            MarkEntity(o.getString("id"),o.getString("studentId"),o.getString("mushafId"),o.getInt("page"),
                o.getInt("wordNumberAll"),o.optString("verseKey"),o.getString("type"),o.optString("lessonId").takeIf { it.isNotBlank() },
                o.optLong("createdAt"),o.nullLong("updatedAt"))
        } }.also { rows -> require(rows.all { it.studentId in knownStudents && it.page in 1..610 }) }
        val drawingRows = (0 until drawings.length()).map { i -> drawings.getJSONObject(i).let { o ->
            val points = o.optJSONArray("points") ?: JSONArray()
            DrawingEntity(o.getString("id"),o.optString("side"),o.getString("studentId"),o.getString("mushafId"),
                o.getInt("page"),o.optBoolean("erase"),o.optInt("color"),o.optDouble("width",3.0).toFloat(),
                points.toString(),o.optLong("createdAt"))
        } }.also { rows -> require(rows.all { it.studentId in knownStudents && it.page in 1..610 }) }

        db.withTransaction {
            dao.clearAssignments(); dao.clearPageStates(); dao.clearLessons()
            dao.clearMarks(); dao.clearDrawings(); dao.clearStudents(); dao.clearSettings()
            dao.putStudents(studentRows)
            if (assignmentRows.isNotEmpty()) dao.putAssignments(assignmentRows)
            if (pageRows.isNotEmpty()) dao.putPageStates(pageRows)
            if (lessonRows.isNotEmpty()) dao.putLessons(lessonRows)
            if (markRows.isNotEmpty()) dao.putMarks(markRows)
            if (drawingRows.isNotEmpty()) dao.putDrawings(drawingRows)
            dao.putSettings(AppSettingsEntity(valueJson = root.optJSONObject("settings")?.toString() ?: "{}"))
        }
    }

    private fun JSONObject.nullInt(key: String): Int? = if (isNull(key) || !has(key)) null else optInt(key)
    private fun JSONObject.nullLong(key: String): Long? = if (isNull(key) || !has(key)) null else optLong(key)
}
