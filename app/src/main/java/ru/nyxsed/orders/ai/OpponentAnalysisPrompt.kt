package ru.nyxsed.orders.ai

import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyImportPlan
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.MissionDefinition
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.RosterUnit

data class PromptRoster(
    val key: String,
    val name: String,
    val composition: String
)

data class OpponentAnalysisInput(
    val language: String,
    val mission: MissionDefinition,
    val lockedChoiceId: String? = null,
    val myRosters: List<PromptRoster>,
    /** Decoded roster text or the player's free-form description; blank when nothing was given. */
    val opponentText: String = "",
    /** `true` when [opponentText] was decoded from an Infinity Army code. */
    val opponentIsDecodedRoster: Boolean = false,
    val wishes: String = ""
)

data class OpponentAnalysisPrompt(
    val system: String,
    val user: String
) {
    val manualText: String
        get() = system.trim() + "\n\n" + user.trim()
}

object OpponentAnalysisPromptBuilder {

    fun build(input: OpponentAnalysisInput): OpponentAnalysisPrompt {
        val ru = input.language == "ru"
        val multiple = input.myRosters.size > 1
        val task = when {
            multiple && ru -> """
                Проанализируй мои ростеры, выбранную миссию и данные об оппоненте. Порекомендуй, какой ростер выбрать для этой миссии против этого оппонента, и объясни выбор. Сравни рассматриваемые ростеры между собой. Затем дай стратегию по миссии с учётом оппонента и перечисли, на что обращать внимание.
            """.trimIndent()
            multiple -> """
                Analyse my rosters, the selected mission and the opponent information. Recommend which roster to pick for this mission against this opponent and explain why. Compare the rosters with each other. Then give a mission strategy that takes the opponent into account and list what to pay attention to.
            """.trimIndent()
            ru -> """
                Проанализируй мой ростер, выбранную миссию и данные об оппоненте. Дай советы по игре этим ростером в этой миссии против этого оппонента: стратегию по миссии с учётом оппонента и на что обращать внимание.
            """.trimIndent()
            else -> """
                Analyse my roster, the selected mission and the opponent information. Give advice on playing this roster in this mission against this opponent: a mission strategy that takes the opponent into account and what to pay attention to.
            """.trimIndent()
        }

        val system = if (ru) {
            buildString {
                appendLine("Ты — опытный игрок и тактик Infinity (N5, ITS Season 17). Ты помогаешь подготовиться к конкретной миссии против конкретного оппонента.")
                appendLine()
                appendLine("Задача:")
                appendLine(task)
                appendLine()
                appendLine("Правила:")
                appendLine("- Опирайся только на приведённые ростеры и правила миссии; не выдумывай юнитов, оружие и правила, которых нет в данных.")
                appendLine("- Если ростер оппонента не указан, неполный или получен из описания/фото, прямо скажи об этом в \"assumptions\" и \"warnings\" и дай советы с учётом предположений.")
                appendLine("- Если к сообщению приложено фото ростера оппонента — прочитай состав с изображения и учитывай его. Если фото нечитаемо, скажи об этом.")
                appendLine("- Если у тебя есть доступ к веб-поиску, обязательно используй его, чтобы проверить актуальные правила Infinity N5 / ITS Season 17, профили юнитов, оружие и распространённые тактики. В \"sources\" указывай только страницы, которые реально открыл (title и полный URL). Если веб-поиска нет — не выдумывай источники, оставь \"sources\" пустым и укажи это в \"warnings\".")
                appendLine("- Будь конкретным: называй юнитов, оружие, миссии и цели из предоставленных данных.")
                appendLine("- Не приводи пошаговые рассуждения; давай проверяемые выводы и короткие объяснения.")
            }
        } else {
            buildString {
                appendLine("You are an experienced Infinity player and tactician (N5, ITS Season 17). You help prepare for a specific mission against a specific opponent.")
                appendLine()
                appendLine("Task:")
                appendLine(task)
                appendLine()
                appendLine("Rules:")
                appendLine("- Use only the provided rosters and mission rules; never invent units, weapons or rules that are not in the data.")
                appendLine("- If the opponent roster is missing, incomplete or comes from a description/photo, say so explicitly in \"assumptions\" and \"warnings\" and give advice under those assumptions.")
                appendLine("- If a photo of the opponent roster is attached to the message, read the list from the image and use it. If the photo is unreadable, say so.")
                appendLine("- If you have access to web search, use it to verify current Infinity N5 / ITS Season 17 rules, unit profiles, weapons and common tactics. List in \"sources\" only pages you actually opened (title and full URL). If web search is unavailable, do not invent sources: leave \"sources\" empty and say so in \"warnings\".")
                appendLine("- Be specific: name units, weapons, missions and objectives from the provided data.")
                appendLine("- Do not include step-by-step reasoning; give checkable conclusions and short explanations.")
            }
        }.trim()

        val user = buildString {
            if (ru) {
                appendLine("=== МИССИЯ ===")
                appendLine(missionSection(input.mission, input.lockedChoiceId, ru = true))
                appendLine()
                appendLine("=== МОИ РОСТЕРЫ (выбрано: ${input.myRosters.size}) ===")
                input.myRosters.forEachIndexed { index, roster ->
                    appendLine("--- Ростер ${index + 1}: ${roster.name} ---")
                    appendLine(roster.composition.trim())
                    appendLine()
                }
                appendLine("=== ОППОНЕНТ ===")
                appendLine(opponentSection(input.opponentText, input.opponentIsDecodedRoster, ru = true))
                if (input.wishes.isNotBlank()) {
                    appendLine()
                    appendLine("=== ПОЖЕЛАНИЯ ИГРОКА ===")
                    appendLine(input.wishes.trim())
                }
                appendLine()
                appendLine("=== ФОРМАТ ОТВЕТА ===")
                appendLine("Верни ровно один JSON-объект, соответствующий JSON Schema ниже (можно обернуть его в ```json блок). Не добавляй текст вне JSON.")
                appendLine("Установи \"schemaVersion\" равным ${MATCH_ANALYSIS_SCHEMA_VERSION}.")
                appendLine("Пиши тексты в полях JSON на русском языке; названия юнитов, оружия и терминов можно оставлять как в оригинале. Имена свойств JSON и значения перечислений не меняй.")
                appendLine("В \"rosterChoice.recommendedRoster\" и \"rosterChoice.candidates[].rosterName\" используй точные названия ростеров из раздела «МОИ РОСТЕРЫ».")
                appendLine()
                appendLine("JSON Schema:")
                appendLine(MatchAnalysisSchema.pretty())
            } else {
                appendLine("=== MISSION ===")
                appendLine(missionSection(input.mission, input.lockedChoiceId, ru = false))
                appendLine()
                appendLine("=== MY ROSTERS (selected: ${input.myRosters.size}) ===")
                input.myRosters.forEachIndexed { index, roster ->
                    appendLine("--- Roster ${index + 1}: ${roster.name} ---")
                    appendLine(roster.composition.trim())
                    appendLine()
                }
                appendLine("=== OPPONENT ===")
                appendLine(opponentSection(input.opponentText, input.opponentIsDecodedRoster, ru = false))
                if (input.wishes.isNotBlank()) {
                    appendLine()
                    appendLine("=== PLAYER WISHES ===")
                    appendLine(input.wishes.trim())
                }
                appendLine()
                appendLine("=== ANSWER FORMAT ===")
                appendLine("Return exactly one JSON object that conforms to the JSON Schema below (you may wrap it in a ```json code block). Do not add text outside the JSON.")
                appendLine("Set \"schemaVersion\" to ${MATCH_ANALYSIS_SCHEMA_VERSION}.")
                appendLine("Write the texts inside JSON fields in English; keep unit and weapon names in their original form. Do not change JSON property names or enum values.")
                appendLine("In \"rosterChoice.recommendedRoster\" and \"rosterChoice.candidates[].rosterName\" use the exact roster names from the MY ROSTERS section.")
                appendLine()
                appendLine("JSON Schema:")
                appendLine(MatchAnalysisSchema.pretty())
            }
        }.trim()

        return OpponentAnalysisPrompt(system = system, user = user)
    }

    private fun opponentSection(text: String, isDecodedRoster: Boolean, ru: Boolean): String {
        val trimmed = text.trim()
        return when {
            trimmed.isEmpty() && ru -> {
                "Ростер оппонента не указан. Если к этому сообщению приложено фото ростера оппонента — прочитай состав с изображения и учитывай его; если фото нет — дай общие советы по миссии и явно отметь в \"assumptions\", что конкретные угрозы оппонента неизвестны."
            }
            trimmed.isEmpty() -> {
                "The opponent roster is not provided. If a photo of the opponent roster is attached to this message, read the list from the image and use it; if there is no photo, give general mission advice and explicitly note in \"assumptions\" that the opponent's specific threats are unknown."
            }
            isDecodedRoster && ru -> {
                "Ростер оппонента (разобран из кода Infinity Army):\n$trimmed\n\nЕсли к сообщению приложено фото ростера оппонента — также прочитай его с изображения и учитывай."
            }
            isDecodedRoster -> {
                "Opponent roster (decoded from an Infinity Army code):\n$trimmed\n\nIf a photo of the opponent roster is attached to the message, also read it from the image and use it."
            }
            ru -> {
                "Описание оппонента со слов игрока (это неполные сведения, а не полный ростер):\n$trimmed\n\nНе выдумывай юнитов и правила, которых нет в описании; укажи предположения в \"assumptions\". Если к сообщению приложено фото ростера оппонента — также прочитай его с изображения и учитывай."
            }
            else -> {
                "Opponent description in the player's own words (incomplete information, not a full roster):\n$trimmed\n\nDo not invent units or rules that are not in the description; state assumptions in \"assumptions\". If a photo of the opponent roster is attached to the message, also read it from the image and use it."
            }
        }
    }

    private fun missionSection(mission: MissionDefinition, lockedChoiceId: String?, ru: Boolean): String {
        val lang = if (ru) "ru" else "en"
        return buildString {
            appendLine("${if (ru) "Название" else "Name"}: ${mission.name}")
            val summary = mission.summary(lang).trim()
            if (summary.isNotEmpty()) appendLine("${if (ru) "Кратко" else "Summary"}: $summary")
            val deployment = mission.deployment(lang).trim()
            if (deployment.isNotEmpty()) appendLine("${if (ru) "Деплой" else "Deployment"}: $deployment")
            val hvts = mission.hvts(lang).trim()
            if (hvts.isNotEmpty()) appendLine("${if (ru) "HVT" else "HVTs"}: $hvts")
            val classified = mission.toItsMission().summary(lang).trim()
            if (classified.isNotEmpty()) {
                appendLine("${if (ru) "Classified" else "Classified objectives"}: $classified")
            }
            val objectives = mission.objectives(lang).filter { it.isNotBlank() }
            if (objectives.isNotEmpty()) {
                appendLine("${if (ru) "Цели (Objectives)" else "Objectives"}:")
                objectives.forEach { appendLine("- $it") }
            }
            val rules = mission.specialRules(lang).filter { it.isNotBlank() }
            if (rules.isNotEmpty()) {
                appendLine("${if (ru) "Особые правила" else "Special rules"}:")
                rules.forEach { appendLine("- $it") }
            }
            val skills = mission.uniqueSkills
            if (skills.isNotEmpty()) {
                appendLine("${if (ru) "Сценарные навыки" else "Scenario skills"}:")
                skills.forEach { skill ->
                    appendLine("- ${skill.name}: ${skill.requirements(lang)} -> ${skill.effects(lang)}")
                }
            }
            val choices = mission.choices
            if (choices.isNotEmpty()) {
                val locked = choices.firstOrNull { it.id == lockedChoiceId }
                if (locked != null) {
                    appendLine("${if (ru) "Выбранный вариант миссии" else "Locked mission choice"}: ${locked.title(lang)} — ${locked.subtitle(lang)}")
                    locked.objectives(lang).forEach { appendLine("  * $it") }
                } else {
                    val prompt = mission.choicePrompt(lang)?.trim()
                    if (!prompt.isNullOrEmpty()) {
                        appendLine("${if (ru) "Выбор варианта миссии" else "Mission choice"}: $prompt")
                    }
                    choices.forEach { choice ->
                        appendLine("- ${choice.title(lang)} — ${choice.subtitle(lang)}")
                        choice.objectives(lang).forEach { appendLine("  * $it") }
                    }
                    appendLine(
                        if (ru) "Вариант миссии ещё не выбран: учти все варианты или явно укажи, какой вариант выгоднее."
                        else "The mission choice is not locked: consider all options or state which option is better."
                    )
                }
            }
        }.trim()
    }
}

object RosterPromptFormatter {

    private fun label(ru: Boolean, ruText: String, enText: String): String = if (ru) ruText else enText

    fun formatRoster(roster: ArmyRoster, catalog: ArmyCatalog?, language: String): String {
        val groups = (0 until 2).mapNotNull { groupIndex ->
            val units = roster.units.filter { it.groupIndex == groupIndex }
            if (units.isEmpty()) null else groupIndex to units
        }
        return format(
            armyName = roster.armyName?.takeIf { it.isNotBlank() } ?: roster.sectorialName,
            sectorialName = roster.sectorialName,
            maxPoints = roster.maxPoints,
            groups = groups,
            fireteams = roster.fireteams,
            catalog = catalog,
            language = language
        )
    }

    fun formatPlan(
        plan: ArmyImportPlan,
        catalog: ArmyCatalog?,
        language: String,
        fireteams: List<RosterFireteam> = emptyList()
    ): String {
        val groups = plan.groups.mapIndexed { index, group -> index to group.units }
        return format(
            armyName = plan.armyName?.takeIf { it.isNotBlank() } ?: plan.sectorialName,
            sectorialName = plan.sectorialName,
            maxPoints = plan.maxPoints,
            groups = groups,
            fireteams = fireteams,
            catalog = catalog,
            language = language
        )
    }

    private fun format(
        armyName: String,
        sectorialName: String,
        maxPoints: Int,
        groups: List<Pair<Int, List<RosterUnit>>>,
        fireteams: List<RosterFireteam>,
        catalog: ArmyCatalog?,
        language: String
    ): String {
        val ru = language == "ru"
        val unitNamesById = groups.flatMap { it.second }.associate { unit ->
            unit.id to (catalog?.unit(unit.member)?.displayName ?: "Unit #${unit.unitId}")
        }
        return buildString {
            appendLine("${label(ru, "Ростер", "Roster")}: $armyName")
            if (sectorialName.isNotBlank()) appendLine("${label(ru, "Секториал", "Sectorial")}: $sectorialName")
            if (maxPoints > 0) appendLine("${label(ru, "Очки", "Points")}: $maxPoints")
            groups.forEach { (groupIndex, units) ->
                val totalOrders = units.sumOf { it.orders.total }
                appendLine()
                appendLine("${label(ru, "Боевая группа", "Combat group")} ${groupIndex + 1} (${label(ru, "приказов", "orders")}: $totalOrders)")
                units.forEach { unit ->
                    val profile = catalog?.unit(unit.member)
                    val name = profile?.displayName ?: "Unit #${unit.unitId}"
                    val orders = buildString {
                        val parts = mutableListOf<String>()
                        if (unit.orders.regular > 0) parts.add("Regular ${unit.orders.regular}")
                        if (unit.orders.irregular > 0) parts.add("Irregular ${unit.orders.irregular}")
                        if (unit.orders.impetuous > 0) parts.add("Impetuous ${unit.orders.impetuous}")
                        if (unit.orders.tactical > 0) parts.add("Tactical ${unit.orders.tactical}")
                        if (unit.orders.lieutenant > 0) parts.add("LT ${unit.orders.lieutenant}")
                        append(parts.ifEmpty { listOf("no orders") }.joinToString(", "))
                    }
                    append("- $name")
                    if (profile != null) {
                        append(" (${profile.points} ${label(ru, "очк.", "pts")}")
                        if (profile.swc.isNotBlank() && profile.swc != "0") append(", SWC ${profile.swc}")
                        append(")")
                    }
                    appendLine("; ${label(ru, "приказы", "orders")}: $orders")
                    if (profile != null) {
                        val info = mutableListOf<String>()
                        if (profile.typeName.isNotBlank()) info.add(profile.typeName)
                        if (profile.categoryName.isNotBlank()) info.add(profile.categoryName)
                        val chars = profile.charIds.distinct()
                            .mapNotNull { id -> catalog?.chars?.get(id)?.name?.takeIf { it.isNotBlank() } }
                        info.addAll(chars)
                        if (info.isNotEmpty()) {
                            appendLine("  ${label(ru, "тип/категория", "type/category")}: ${info.joinToString(", ")}")
                        }
                        if (profile.stats.isNotBlank()) {
                            appendLine("  stats: ${profile.stats}")
                        }
                        val weapons = profile.weaponIds.distinct()
                            .flatMap { id -> catalog?.weapons?.get(id).orEmpty() }
                            .map { it.name }
                            .filter { it.isNotBlank() }
                            .distinct()
                        if (weapons.isNotEmpty()) {
                            appendLine("  ${label(ru, "оружие", "weapons")}: ${weapons.joinToString(", ")}")
                        }
                        val skills = profile.skillIds.distinct().mapNotNull { id ->
                            catalog?.skills?.get(id)?.let { catalog.skillDisplayName(profile, id) }
                        }.filter { it.isNotBlank() }
                        if (skills.isNotEmpty()) {
                            appendLine("  ${label(ru, "навыки", "skills")}: ${skills.joinToString(", ")}")
                        }
                        val equips = profile.equipIds.distinct().mapNotNull { id ->
                            catalog?.equips?.get(id)?.name?.takeIf { it.isNotBlank() }
                        }
                        if (equips.isNotEmpty()) {
                            appendLine("  ${label(ru, "снаряжение", "equipment")}: ${equips.joinToString(", ")}")
                        }
                    }
                }
            }
            if (fireteams.isNotEmpty()) {
                appendLine()
                appendLine("${label(ru, "Фаертимы", "Fireteams")}:")
                fireteams.forEach { team ->
                    val typeName = team.type.name.lowercase().replaceFirstChar { it.uppercase() }
                    val leader = unitNamesById[team.leaderUnitId] ?: "#${team.leaderUnitId}"
                    val members = team.memberUnitIds.map { id -> unitNamesById[id] ?: "#$id" }
                    appendLine("- $typeName (${team.tableName}; ${label(ru, "лидер", "leader")}: $leader): ${members.joinToString(", ")}")
                }
            }
        }.trim()
    }
}
