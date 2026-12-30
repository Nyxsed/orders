package ru.nyxsed.orders.model

import org.json.JSONArray
import org.json.JSONObject

/** A roster saved by the user (the original army code is enough to restore it). */
data class SavedArmy(
    val id: Long,
    val name: String,
    val code: String,
    val sectorialId: Int = 0,
    val sectorialName: String,
    val maxPoints: Int,
    val savedAt: Long,
    /** Unit and loadout names for full-text search inside the saved list. */
    val unitNames: List<String> = emptyList(),
    /** Fireteams created by the user are stored with the saved list. */
    val fireteams: List<RosterFireteam> = emptyList()
) {
    companion object {
        fun listToJson(armies: List<SavedArmy>): String {
            val array = JSONArray()
            armies.forEach { army ->
                val obj = JSONObject()
                obj.put("id", army.id)
                obj.put("name", army.name)
                obj.put("code", army.code)
                obj.put("sectorialId", army.sectorialId)
                obj.put("sectorialName", army.sectorialName)
                obj.put("maxPoints", army.maxPoints)
                obj.put("savedAt", army.savedAt)
                val namesArray = JSONArray()
                army.unitNames.forEach { namesArray.put(it) }
                obj.put("unitNames", namesArray)
                val teamsArray = JSONArray()
                army.fireteams.forEach { team ->
                    val teamObj = JSONObject()
                    teamObj.put("id", team.id)
                    teamObj.put("type", team.type.name)
                    teamObj.put("tableName", team.tableName)
                    teamObj.put("groupIndex", team.groupIndex)
                    teamObj.put("leaderUnitId", team.leaderUnitId)
                    val membersArray = JSONArray()
                    team.memberUnitIds.forEach { membersArray.put(it) }
                    teamObj.put("memberUnitIds", membersArray)
                    teamsArray.put(teamObj)
                }
                obj.put("fireteams", teamsArray)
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
                    val namesArray = obj.optJSONArray("unitNames")
                    val unitNames = if (namesArray == null) {
                        emptyList()
                    } else {
                        (0 until namesArray.length()).mapNotNull { idx ->
                            namesArray.optString(idx).takeIf { it.isNotBlank() }
                        }
                    }
                    val teamsArray = obj.optJSONArray("fireteams")
                    val fireteams = if (teamsArray == null) {
                        emptyList()
                    } else {
                        (0 until teamsArray.length()).mapNotNull { idx ->
                            val teamObj = teamsArray.optJSONObject(idx) ?: return@mapNotNull null
                            val type = FireteamType.entries.firstOrNull {
                                it.name.equals(teamObj.optString("type"), ignoreCase = true)
                            } ?: return@mapNotNull null
                            val membersArray = teamObj.optJSONArray("memberUnitIds") ?: JSONArray()
                            val members = (0 until membersArray.length()).map { m ->
                                membersArray.optInt(m)
                            }
                            RosterFireteam(
                                id = teamObj.optInt("id", idx + 1),
                                type = type,
                                tableName = teamObj.optString("tableName"),
                                groupIndex = teamObj.optInt("groupIndex", 0),
                                leaderUnitId = teamObj.optInt(
                                    "leaderUnitId",
                                    members.firstOrNull() ?: 0
                                ),
                                memberUnitIds = members
                            )
                        }
                    }
                    SavedArmy(
                        id = obj.optLong("id", i + 1L),
                        name = obj.optString("name"),
                        code = code,
                        sectorialId = obj.optInt("sectorialId", 0),
                        sectorialName = obj.optString("sectorialName"),
                        maxPoints = obj.optInt("maxPoints", 0),
                        savedAt = obj.optLong("savedAt", 0L),
                        unitNames = unitNames,
                        fireteams = fireteams
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
