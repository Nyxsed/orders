package ru.nyxsed.orders.model

import org.json.JSONArray
import org.json.JSONObject

/** A roster saved by the user (the original army code is enough to restore it). */
data class SavedArmy(
    val id: Long,
    val name: String,
    val code: String,
    val sectorialName: String,
    val maxPoints: Int,
    val savedAt: Long
) {
    companion object {
        fun listToJson(armies: List<SavedArmy>): String {
            val array = JSONArray()
            armies.forEach { army ->
                val obj = JSONObject()
                obj.put("id", army.id)
                obj.put("name", army.name)
                obj.put("code", army.code)
                obj.put("sectorialName", army.sectorialName)
                obj.put("maxPoints", army.maxPoints)
                obj.put("savedAt", army.savedAt)
                array.put(obj)
            }
            return array.toString()
        }

        fun listFromJson(jsonStr: String?): List<SavedArmy> {
            if (jsonStr.isNullOrBlank()) return emptyList()
            return try {
                val array = JSONArray(jsonStr)
                (0 until array.length()).mapNotNull { i ->
                    val obj = array.optJSONObject(i) ?: return@mapNotNull null
                    val code = obj.optString("code")
                    if (code.isBlank()) return@mapNotNull null
                    SavedArmy(
                        id = obj.optLong("id", i + 1L),
                        name = obj.optString("name"),
                        code = code,
                        sectorialName = obj.optString("sectorialName"),
                        maxPoints = obj.optInt("maxPoints", 0),
                        savedAt = obj.optLong("savedAt", 0L)
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
