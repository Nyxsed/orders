package ru.nyxsed.orders.ai

import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.SavedArmy

const val CURRENT_ROSTER_KEY = "__current_roster__"

data class AnalysisRosterOption(
    val key: String,
    val name: String,
    val sectorialId: Int,
    val sectorialName: String,
    val maxPoints: Int,
    val isCurrent: Boolean
)

fun analysisRosterKey(roster: ArmyRoster?): String =
    roster?.sourceCode?.trim()?.takeIf { it.isNotEmpty() } ?: CURRENT_ROSTER_KEY

fun analysisRosterKey(code: String): String =
    code.trim().takeIf { it.isNotEmpty() } ?: CURRENT_ROSTER_KEY

fun buildAnalysisRosterOptions(
    currentRoster: ArmyRoster?,
    savedArmies: List<SavedArmy>
): List<AnalysisRosterOption> {
    val result = mutableListOf<AnalysisRosterOption>()
    val currentKey = if (currentRoster != null) analysisRosterKey(currentRoster) else null
    if (currentRoster != null) {
        result.add(
            AnalysisRosterOption(
                key = currentKey!!,
                name = currentRoster.armyName?.takeIf { it.isNotBlank() }
                    ?: currentRoster.sectorialName.ifBlank { "Roster" },
                sectorialId = currentRoster.sectorialId,
                sectorialName = currentRoster.sectorialName,
                maxPoints = currentRoster.maxPoints,
                isCurrent = true
            )
        )
    }
    savedArmies.forEach { army ->
        val key = analysisRosterKey(army.code)
        if (key == currentKey) return@forEach
        if (result.any { it.key == key }) return@forEach
        result.add(
            AnalysisRosterOption(
                key = key,
                name = army.name.ifBlank { army.sectorialName.ifBlank { "Roster" } },
                sectorialId = army.sectorialId,
                sectorialName = army.sectorialName,
                maxPoints = army.maxPoints,
                isCurrent = false
            )
        )
    }
    return result
}
