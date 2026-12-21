package com.alhalaqah.hifz.nativeapp.data

import org.json.JSONObject

/** Default settings mirror the legacy settings envelope and preserve unknown keys. */
class AppSettingsRepository(private val dao: HifzDao) {
    suspend fun read(): JSONObject {
        val saved = dao.getSettings()?.valueJson
        val result = defaultSettings()
        if (!saved.isNullOrBlank()) {
            val old = JSONObject(saved)
            val keys = old.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                result.put(key, old.get(key))
            }
        }
        return result
    }

    suspend fun update(block: (JSONObject) -> Unit) {
        val value = read()
        block(value)
        dao.putSettings(AppSettingsEntity(valueJson = value.toString()))
    }

    private fun defaultSettings() = JSONObject()
        .put("institution", JSONObject()
            .put("name", "").put("runBy", "").put("address", "")
            .put("phone", "").put("teacher", "").put("department", ""))
        .put("reader", JSONObject().put("defaultMushaf", "madani").put("defaultPage", 1))
        .put("lesson", JSONObject().put("startMode", "manual").put("endMode", "manual"))
        .put("categories", org.json.JSONArray()
            .put(JSONObject().put("id", "sabaq").put("name", "سبق").put("label", "New Lesson"))
            .put(JSONObject().put("id", "juz").put("name", "جزء سبق").put("label", "Juz"))
            .put(JSONObject().put("id", "amokhta").put("name", "أموخته سبق").put("label", "Old Lesson")))
        .put("report", JSONObject().put("title", "Hifz Progress Report")
            .put("dateFormat", "yyyy-MM-dd").put("teacherSignature", true))
        .put("audio", JSONObject().put("reciter", "Alafasy_128kbps").put("enabled", true))
}
