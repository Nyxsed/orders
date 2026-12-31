package ru.nyxsed.orders.model

import org.json.JSONObject

enum class MissionGroup {
    ITS_SCENARIO,
    DIRECT_ACTION
}

enum class DeploymentLayoutType {
    /** Opposite edge Deployment Zones (depth = 12" or 16" on 48×48" table). */
    EDGES,
    /** Opposite corner quarter-circle Deployment Zones (24" radius on 48×48" table). */
    CORNER_RADIUS,
    /** Crossing Lines: 12" rear DZ + 4" central-strip DZ in opponent's half, Dead Zones in between. */
    CROSSING_LINES
}

enum class MapMarkerType(val shortCode: String, val labelEn: String, val labelRu: String) {
    ANTENNA("A", "Antenna", "Антенна"),
    CONSOLE("C", "Console", "Консоль"),
    BEACON("B", "Beacon", "Маяк"),
    PROTOTYPE("P", "Prototype", "Прототип"),
    PANOPLY("Pn", "Panoply", "Panoply"),
    TECH_COFFIN("TC", "Tech-Coffin", "Tech-Coffin"),
    CIVILIAN("Civ", "Civilian", "Гражд."),
    ALPHA_INFECTED("α", "Alpha Infected", "Альфа"),
    TURRET("T", "Turret", "Турель"),
    ZONE("ZO", "Zone", "Зона");

    fun label(language: String): String = if (language == "ru") labelRu else labelEn
}

enum class MarkerXAnchor {
    /** Scales proportionally with table width (x / 48 * tableWidth). */
    PROPORTIONAL,
    /** Fixed distance in inches from the left edge (x inches). */
    FROM_LEFT,
    /** Fixed distance in inches from the right edge (tableWidth - x inches). */
    FROM_RIGHT,
    /** Fixed offset in inches from horizontal center (tableWidth / 2 + x). */
    FROM_CENTER
}

enum class MarkerYAnchor {
    /** Scales proportionally with table height (y / 48 * tableHeight). */
    PROPORTIONAL,
    /** Placed on the top DZ front edge (y = dzDepth). */
    TOP_DZ_EDGE,
    /** Placed on the bottom DZ front edge (y = tableHeight - dzDepth). */
    BOTTOM_DZ_EDGE,
    /** Placed on the horizontal centerline (y = tableHeight / 2). */
    CENTERLINE
}

/** Coordinates in inches on a standard 300-pt 48×48" table (origin top-left), with optional fixed anchors. */
data class MapMarker(
    val type: MapMarkerType,
    val x: Float,
    val y: Float,
    val xAnchor: MarkerXAnchor = MarkerXAnchor.PROPORTIONAL,
    val yAnchor: MarkerYAnchor = MarkerYAnchor.PROPORTIONAL
)

data class MissionMapSpec(
    val layout: DeploymentLayoutType,
    val dzDepthInches: Int = 12,
    val dzDepth150Inches: Int? = null,
    val exclusionZone: Boolean = false,
    val exclusionZone150Inches: Float = 4f,
    val centerBoxSizeInches: Int = 0,
    val showSectors: Boolean = false,
    val showQuadrants: Boolean = false,
    val diagonalCenterline: Boolean = false,
    val markers: List<MapMarker> = emptyList()
)

/** Unit roles referenced by ITS Season 17 (N5) scenarios. */
enum class MissionUnitRole(val labelEn: String, val labelRu: String) {
    SPECIALIST_TROOPS(
        "Specialist Troops (Hacker, Doctor, Engineer, FO, Paramedic, CoC, Spec. Op.)",
        "Специалисты (Hacker, Doctor, Engineer, FO, Paramedic, CoC, Spec. Op.)"
    ),
    DOCTOR_PARAMEDIC(
        "Doctor / Paramedic (+1 WIP bonus)",
        "Doctor / Paramedic (бонус +1 WIP)"
    ),
    OUTBREAK_SPECIALIST(
        "Doctor, Paramedic, or Specialist Operative",
        "Doctor, Paramedic или Specialist Operative"
    ),
    HACKER(
        "Hackers (preferred for Consoles / Destroyed Antennas)",
        "Хакеры (консоли / уничтоженные антенны)"
    ),
    ENGINEER_HACKER_DEACTIVATOR(
        "Engineer, Hacker, or Deactivator",
        "Engineer, Hacker или Deactivator"
    ),
    ENGINEER_OR_DCHARGES(
        "D-Charges or Anti-materiel CC (Engineer for repair)",
        "D-Charges или Anti-materiel CC (Engineer для ремонта)"
    ),
    BOOTY(
        "Booty (auto-pass Panoply)",
        "Booty (автоуспех на Panoply)"
    ),
    LIEUTENANT(
        "Lieutenant",
        "Лейтенант (Lieutenant)"
    ),
    KEY_OPS_ELIGIBLE(
        "Key Ops eligible (Regular, non-REM, non-VH)",
        "Подходят на Key Ops (Regular, не REM и не VH)"
    ),
    BAGGAGE(
        "Baggage (+20 pts for Dominance)",
        "Baggage (+20 очк. к доминации)"
    );

    fun label(language: String): String = if (language == "ru") labelRu else labelEn
}

data class MissionChoiceOption(
    val id: String,
    val titleEn: String,
    val titleRu: String,
    val subtitleEn: String,
    val subtitleRu: String,
    val objectivesEn: List<String>,
    val objectivesRu: List<String>,
    val extraRoles: List<MissionUnitRole> = emptyList()
) {
    fun title(language: String): String = if (language == "ru") titleRu else titleEn
    fun subtitle(language: String): String = if (language == "ru") subtitleRu else subtitleEn
    fun objectives(language: String): List<String> = if (language == "ru") objectivesRu else objectivesEn
}

data class MissionSkillInfo(
    val name: String,
    val requirementsEn: String,
    val requirementsRu: String,
    val effectsEn: String,
    val effectsRu: String,
    val requiredRole: MissionUnitRole? = null,
    val skillType: String = "Short Skill"
) {
    fun requirements(language: String): String = if (language == "ru") requirementsRu else requirementsEn
    fun effects(language: String): String = if (language == "ru") effectsRu else effectsEn
}

data class MissionDefinition(
    val id: String,
    val name: String,
    val group: MissionGroup,
    val classifiedCount: Int,
    val pointsPerClassified: Int,
    val classifiedSelectionMode: MissionSelectionMode,
    val allowSecureHvt: Boolean,
    val hvtsEn: String,
    val hvtsRu: String,
    val summaryEn: String,
    val summaryRu: String,
    val deploymentEn: String,
    val deploymentRu: String,
    val objectivesEn: List<String>,
    val objectivesRu: List<String>,
    val specialRulesEn: List<String>,
    val specialRulesRu: List<String>,
    val uniqueSkills: List<MissionSkillInfo> = emptyList(),
    val roles: List<MissionUnitRole> = emptyList(),
    val choicePromptEn: String? = null,
    val choicePromptRu: String? = null,
    val choices: List<MissionChoiceOption> = emptyList(),
    val mapSpec: MissionMapSpec = MissionMapSpec(DeploymentLayoutType.EDGES, dzDepthInches = 12)
) {
    fun hvts(language: String): String = if (language == "ru") hvtsRu else hvtsEn
    fun summary(language: String): String = if (language == "ru") summaryRu else summaryEn
    fun deployment(language: String): String = if (language == "ru") deploymentRu else deploymentEn
    fun objectives(language: String): List<String> = if (language == "ru") objectivesRu else objectivesEn
    fun specialRules(language: String): List<String> = if (language == "ru") specialRulesRu else specialRulesEn
    fun choicePrompt(language: String): String? = if (language == "ru") choicePromptRu else choicePromptEn

    fun toItsMission(): ItsMission = ItsMission(
        id = id,
        name = name,
        classifiedCount = classifiedCount,
        pointsPerCard = pointsPerClassified,
        selectionMode = classifiedSelectionMode,
        allowSecureHvt = allowSecureHvt,
        summaryEn = classifiedSummaryEn(),
        summaryRu = classifiedSummaryRu()
    )

    private fun classifiedSummaryEn(): String = when (classifiedSelectionMode) {
        MissionSelectionMode.NO_CLASSIFIEDS -> "No Classified Objectives in this scenario."
        MissionSelectionMode.AKIAL_INTERFERENCE ->
            "Round 1: draw 2, keep 1 Private (2 OP) + 1 Common (1 OP). Rounds 2–3: draw 2, keep 1 Common. No Secure HVT."
        MissionSelectionMode.STANDARD_DRAW_2_KEEP_1 -> {
            val hvt = if (allowSecureHvt) " Secure HVT allowed." else ""
            "$classifiedCount Classified (${pointsPerClassified} OP each). Draw 2, keep 1.$hvt"
        }
    }

    private fun classifiedSummaryRu(): String = when (classifiedSelectionMode) {
        MissionSelectionMode.NO_CLASSIFIEDS -> "Карты Classified в этой миссии не используются."
        MissionSelectionMode.AKIAL_INTERFERENCE ->
            "Раунд 1: тяните 2 — 1 в Приват (2 OP) и 1 в Общие (1 OP). Раунды 2–3: тяните 2, оставьте 1 в Общие. Без Secure HVT."
        MissionSelectionMode.STANDARD_DRAW_2_KEEP_1 -> {
            val hvt = if (allowSecureHvt) " Доступен Secure HVT." else ""
            "Карт Classified: $classifiedCount (по $pointsPerClassified OP). Тяните 2, оставьте 1.$hvt"
        }
    }
}

/**
 * Persisted state of the Mission tab.
 * [selectedMissionId] is shared with the Cards tab.
 */
data class MissionSessionState(
    val selectedMissionId: String? = null,
    /** Locked player choice per mission id (e.g. "double_bind" -> "sabotage"). */
    val lockedChoices: Map<String, String> = emptyMap()
) {
    val isEmpty: Boolean
        get() = selectedMissionId == null && lockedChoices.isEmpty()

    fun lockedChoiceFor(missionId: String): String? = lockedChoices[missionId]
}

object MissionCatalog {
    /** All 20 official Infinity N5 ITS Season 17 scenarios (15 ITS + 5 Direct Action). */
    val missions: List<MissionDefinition> = listOf(
        MissionDefinition(
            id = "akial_interference",
            name = "Akial Interference",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 4,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.AKIAL_INTERFERENCE,
            allowSecureHvt = false,
            hvtsEn = "4 HVTs per player",
            hvtsRu = "4 HVT на игрока",
            summaryEn = "Battle around the central Akial Antenna using shared Common Classifieds and multiple HVTs.",
            summaryRu = "Бой за центральную антенну Akial с общими картами Classified и 4 HVT у каждого игрока.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). Akial Antenna at table center. Cannot deploy in Silhouette contact with the Antenna or any HVT.",
            deploymentRu = "Зоны деплоя 12\" напротив друг друга (48×48\"). Антенна Akial в центре стола. Нельзя выставляться в контакте с антенной или HVT.",
            objectivesEn = listOf(
                "Accomplish Common Classified Objectives — 1 OP each (max 6 OP).",
                "End of game: accomplished more Classified Objectives than the adversary — 1 OP.",
                "End of game: accomplished at least 1 Classified Objective in each Game Round — 1 OP (even if later cancelled).",
                "Private Classified Objective (1 per player) — 2 OP."
            ),
            objectivesRu = listOf(
                "Выполнение общих карт Classified — 1 OP за каждую (макс. 6 OP).",
                "В конце игры: выполнено больше Classified, чем у противника — 1 OP.",
                "В конце игры: выполнено хотя бы по 1 Classified в каждом раунде — 1 OP (даже если позже отменена).",
                "Приватная карта Classified (1 на игрока) — 2 OP."
            ),
            specialRulesEn = listOf(
                "Round 1: each player draws 2 Classifieds, keeps 1 Private (2 OP) and 1 Common (1 OP, revealed).",
                "Rounds 2 & 3: discard unaccomplished Commons; each player draws 2 and keeps 1 new Common.",
                "4 HVTs per player; each HVT is removed after being used once for a Classified.",
                "Secure HVT and Secure Treasure are not used.",
                "Specialists cannot use Repeaters or Servant Peripherals for scenario Skills."
            ),
            specialRulesRu = listOf(
                "Раунд 1: каждый тянет 2 карты — 1 Приватная (2 OP) и 1 Общая (1 OP, открывается).",
                "Раунды 2–3: невыполненные Общие сбрасываются; каждый тянет 2 и оставляет 1 новую Общую.",
                "По 4 HVT на игрока; каждый HVT убирается после однократного использования для карты.",
                "Secure HVT и Secure Treasure не используются.",
                "Специалисты не могут использовать Repeaters или Servant для сценарных навыков."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Emit Akial Interference",
                    requirementsEn = "Specialist Troop in Silhouette contact with Akial Antenna + accomplished Common Classified with matching symbol.",
                    requirementsRu = "Специалист в контакте с антенной Akial + выполненная Общая карта с тем же символом.",
                    effectsEn = "Normal WIP Roll (Short Skill): cancel opponent's accomplished Common Classified with the same symbol.",
                    effectsRu = "Normal WIP Roll (Short Skill): отменяет выполненную Общую карту противника с тем же символом.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "Filter the Signal",
                    requirementsEn = "Specialist Troop in Silhouette contact with Akial Antenna.",
                    requirementsRu = "Специалист в контакте с антенной Akial.",
                    effectsEn = "Short Skill (no Roll): replace a current Common Classified with a new card from the deck.",
                    effectsRu = "Short Skill (без броска): заменить текущую Общую карту на новую из колоды.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                markers = listOf(MapMarker(MapMarkerType.ANTENNA, 24f, 24f))
            )
        ),
        MissionDefinition(
            id = "area_of_interest",
            name = "Area of Interest",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 1,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Dominate three Areas of Interest (including a Special Area) and control the central Antenna.",
            summaryRu = "Доминация трёх зон интереса (включая особую зону) и контроль центральной антенны.",
            deploymentEn = "Opposite corner Deployment Zones (24\" radius on 48×48\"). No deployment inside Areas of Interest or in contact with the central Antenna.",
            deploymentRu = "Угловые зоны деплоя (радиус 24\" на столе 48×48\"). Нельзя выставляться в зонах интереса или в контакте с антенной.",
            objectivesEn = listOf(
                "End of game: Dominate an Area of Interest — 1 OP each (max 3 OP).",
                "End of each Game Round: Dominate the Special Area of Interest — 1 OP.",
                "End of each Game Round: have an Activated Communication Antenna — 1 OP.",
                "Classified Objective (1 per player) — 1 OP."
            ),
            objectivesRu = listOf(
                "В конце игры: доминировать зону интереса — 1 OP за каждую (макс. 3 OP).",
                "В конце каждого раунда: доминировать Особую зону интереса — 1 OP.",
                "В конце каждого раунда: активирована центральная антенна — 1 OP.",
                "Карта Classified (1 на игрока) — 1 OP."
            ),
            specialRulesEn = listOf(
                "Before deployment, players place 3 Circular Template Areas of Interest outside DZs (first-turn player places 1 regular + the Special Area; second-turn player places 1 regular).",
                "Specialists activate the central Antenna with a WIP Roll; opponent can reactivate to flip it."
            ),
            specialRulesRu = listOf(
                "До деплоя игроки выставляют 3 круглых шаблона зон интереса вне зон деплоя (первый игрок — 1 обычную + Особую; второй — 1 обычную).",
                "Специалисты активируют центральную антенну броском WIP; противник может перехватить её."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Central Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Central Antenna.",
                    requirementsRu = "Специалист в контакте с центральной антенной.",
                    effectsEn = "Normal WIP Roll (Short Skill): Antenna becomes Activated for your side.",
                    effectsRu = "Normal WIP Roll (Short Skill): антенна активируется за вашу сторону.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.CORNER_RADIUS,
                dzDepthInches = 24,
                markers = listOf(MapMarker(MapMarkerType.ANTENNA, 24f, 24f))
            )
        ),
        MissionDefinition(
            id = "b_pong",
            name = "B-Pong",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 2,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Push and control a central Tracking Beacon into enemy territory using Specialists and Consoles.",
            summaryRu = "Перемещайте и контролируйте центральный маяк в сторону половины врага через специалистов и консоли.",
            deploymentEn = "16\" opposite Deployment Zones (48×48\"). 4\" Exclusion Zone on each side of centerline blocks AD / Superior Deployment.",
            deploymentRu = "Зоны деплоя 16\" напротив (48×48\"). Зона исключения 4\" по обе стороны от центра блокирует AD / Superior Deployment.",
            objectivesEn = listOf(
                "End of game: Tracking Beacon totally inside enemy half of the table — 2 OP.",
                "End of each Game Round: Control the Tracking Beacon — 1 OP.",
                "End of each Game Round: Control at least one Console — 1 OP.",
                "Classified Objectives (2 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: маяк полностью на половине стола противника — 2 OP.",
                "В конце каждого раунда: контроль маяка — 1 OP.",
                "В конце каждого раунда: контроль хотя бы одной консоли — 1 OP.",
                "Карты Classified (2 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "Specialists in contact with the Beacon can relocate it up to 4\" (Short Skill, no Roll, once per Round per Specialist).",
                "Specialists in contact with a Console can pass WIP to Nudge (2\") or Magnetize (up to 6\" toward center).",
                "No Retreat rules (No Quarter). Ends at end of Round 3."
            ),
            specialRulesRu = listOf(
                "Специалист в контакте с маяком может сдвинуть его до 4\" (Short Skill, без броска, 1 раз за раунд на специалиста).",
                "Специалист у консоли по броску WIP делает Nudge (до 2\") или Magnetize (до 6\" к центру).",
                "Правила Retreat не действуют (No Quarter). Игра заканчивается после 3-го раунда."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Relocate the Tracking Beacon",
                    requirementsEn = "Specialist Troop in Silhouette contact with Beacon (once per Round per Specialist).",
                    requirementsRu = "Специалист в контакте с маяком (1 раз за раунд на специалиста).",
                    effectsEn = "Short Skill (no Roll): move Beacon up to 4\".",
                    effectsRu = "Short Skill (без броска): переместить маяк до 4\".",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "Activate Console",
                    requirementsEn = "Specialist Troop in contact with Console; no trooper in contact with Beacon.",
                    requirementsRu = "Специалист в контакте с консолью; никто не в контакте с маяком.",
                    effectsEn = "Normal WIP Roll: Nudge (≤2\") or Magnetize (≤6\" toward table center).",
                    effectsRu = "Normal WIP Roll: Nudge (≤2\") или Magnetize (≤6\" к центру стола).",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 16,
                dzDepth150Inches = 12,
                exclusionZone = true,
                exclusionZone150Inches = 2f,
                markers = listOf(
                    MapMarker(MapMarkerType.BEACON, 24f, 24f),
                    MapMarker(MapMarkerType.CONSOLE, 12f, 24f),
                    MapMarker(MapMarkerType.CONSOLE, 36f, 24f)
                )
            )
        ),
        MissionDefinition(
            id = "corporate_appropriation",
            name = "Corporate Appropriation",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 3,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Capture the enemy Prototype or destroy your own, and loot Panoplies.",
            summaryRu = "Захватите вражеский прототип или уничтожьте свой, а также собирайте снаряжение из Panoply.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). 4\" Exclusion Zone on each side of centerline blocks AD / Superior Deployment.",
            deploymentRu = "Зоны деплоя 12\" напротив (48×48\"). Зона исключения 4\" от центра блокирует AD / Superior Deployment.",
            objectivesEn = listOf(
                "End of game: Enemy Prototype Captured — 2 OP.",
                "End of game: Enemy Prototype Captured in your Deployment Zone — +1 OP.",
                "End of game: your Prototype is not Captured (and not Destroyed) — 1 OP.",
                "End of game: your Prototype is Destroyed — 3 OP.",
                "End of game: acquired more items/weapons from Panoplies than adversary — 1 OP.",
                "Classified Objectives (3 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: вражеский прототип захвачен — 2 OP.",
                "В конце игры: вражеский прототип захвачен в вашей зоне деплоя — +1 OP.",
                "В конце игры: ваш прототип не захвачен (и не уничтожен) — 1 OP.",
                "В конце игры: ваш прототип уничтожен — 3 OP.",
                "В конце игры: получено больше предметов из Panoply, чем у противника — 1 OP.",
                "Карты Classified (3 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "Prototypes: ARM 6, BTS 6, STR 3, Fixed CC 8 (Stun PS 5). Damaged only by Anti-materiel CC or D-Charges. No Attacks vs Prototypes in Round 1.",
                "Panoplies in front of each DZ: WIP Roll to gain D-Charges or roll Panoply Chart (Booty passes automatically)."
            ),
            specialRulesRu = listOf(
                "Прототипы: ARM 6, BTS 6, STR 3, фикс. CC 8 (Stun PS 5). Повреждаются только Anti-materiel CC или D-Charges. В 1-м раунде атаковать прототипы нельзя.",
                "Panoply перед зонами деплоя: бросок WIP даёт D-Charges или бросок по таблице Panoply (Booty проходит автоматически)."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Pick Up Prototype",
                    requirementsEn = "Any Trooper in Silhouette contact with Enemy Prototype.",
                    requirementsRu = "Любой боец в контакте с вражеским прототипом.",
                    effectsEn = "Short Skill (no Roll): pick up and carry the Enemy Prototype.",
                    effectsRu = "Short Skill (без броска): подобрать и нести вражеский прототип."
                ),
                MissionSkillInfo(
                    name = "Use Panoplies",
                    requirementsEn = "Any Trooper in Silhouette contact with Panoply.",
                    requirementsRu = "Любой боец в контакте с Panoply.",
                    effectsEn = "Normal WIP Roll (Booty auto-passes): gain D-Charges or Panoply Chart roll.",
                    effectsRu = "Normal WIP Roll (Booty без броска): получить D-Charges или предмет по таблице Panoply.",
                    requiredRole = MissionUnitRole.BOOTY
                )
            ),
            roles = listOf(MissionUnitRole.ENGINEER_OR_DCHARGES, MissionUnitRole.BOOTY),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                exclusionZone = true,
                markers = listOf(
                    MapMarker(MapMarkerType.PROTOTYPE, 12f, 24f),
                    MapMarker(MapMarkerType.PROTOTYPE, 36f, 24f),
                    MapMarker(MapMarkerType.PANOPLY, 24f, 12f),
                    MapMarker(MapMarkerType.PANOPLY, 24f, 36f)
                )
            )
        ),
        MissionDefinition(
            id = "critical_intervention",
            name = "Critical Intervention",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 1,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Asymmetric mission: Attacker extracts the Data Pack from the defended central Server Room.",
            summaryRu = "Асимметричная миссия: Атакующий извлекает Data Pack из защищаемой центральной серверной.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). Attacker takes Turn 1. No deployment in Server Room (unless Defender spends 1 Command Token for up to 65 pts inside).",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). Атакующий ходит первым. Деплой в серверной запрещён (Защитник может потратить 1 командный токен, чтобы выставить внутри до 65 очк.).",
            objectivesEn = listOf(
                "Classified Objective (1 per player) — 1 OP."
            ),
            objectivesRu = listOf(
                "Карта Classified (1 на игрока) — 1 OP."
            ),
            specialRulesEn = listOf(
                "Central 8×8\" Server Room with 4 Gates and Data Console at center.",
                "Defender may spend 1 Command Token to activate the Server Room Defense System (2 Armed Turrets) or deploy up to 65 pts inside.",
                "Attacker Specialists extract the Data Pack at WIP-6 (or WIP if Console is Unlocked via Inhibitor Antenna)."
            ),
            specialRulesRu = listOf(
                "В центре серверная 8×8\" с 4 воротами и консолью данных в центре.",
                "Защитник может потратить 1 командный токен на активацию системы защиты (2 турели) или деплой до 65 очк. внутри.",
                "Специалисты Атакующего извлекают Data Pack с WIP-6 (или обычным WIP, если консоль разблокирована через Inhibitor Antenna)."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Use Inhibitor Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Inhibitor Antenna.",
                    requirementsRu = "Специалист в контакте с Inhibitor Antenna.",
                    effectsEn = "Normal WIP Roll: Unlock Data Console OR Activate/Deactivate Server Room Defense System.",
                    effectsRu = "Normal WIP Roll: разблокировать консоль данных или вкл/выкл систему защиты серверной.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "Extract Data Pack",
                    requirementsEn = "Attacker Specialist Troop in Silhouette contact with Data Console.",
                    requirementsRu = "Специалист Атакующего в контакте с консолью данных.",
                    effectsEn = "Normal WIP-6 Roll (or Normal WIP if Console is Unlocked) to extract the Data Pack.",
                    effectsRu = "Normal WIP-6 Roll (или обычный WIP, если консоль разблокирована) для извлечения Data Pack.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            choicePromptEn = "Choose your side (Attacker or Defender)",
            choicePromptRu = "Выберите вашу сторону (Атакующий или Защитник)",
            choices = listOf(
                MissionChoiceOption(
                    id = "attacker",
                    titleEn = "ATTACKER",
                    titleRu = "АТАКУЮЩИЙ (ATTACKER)",
                    subtitleEn = "First turn · Unlock & extract Data Pack",
                    subtitleRu = "Первый ход · Разблокировать и вынести Data Pack",
                    objectivesEn = listOf(
                        "Unlock the Data Console — 1 OP.",
                        "Extract the Data Pack — 2 OP.",
                        "Extracting Trooper is not Killed at game end — 1 OP.",
                        "Extracting Trooper ends the game inside your DZ — 2 OP.",
                        "End of game: Dominate the Server Room — 2 OP.",
                        "Kill at least 75 enemy Army Points — 1 OP."
                    ),
                    objectivesRu = listOf(
                        "Разблокировать консоль данных — 1 OP.",
                        "Извлечь Data Pack — 2 OP.",
                        "Носитель Data Pack не убит в конце игры — 1 OP.",
                        "Носитель Data Pack в конце игры в вашей зоне деплоя — 2 OP.",
                        "В конце игры: доминировать серверную — 2 OP.",
                        "Убить вражеских моделей минимум на 75 очк. — 1 OP."
                    )
                ),
                MissionChoiceOption(
                    id = "defender",
                    titleEn = "DEFENDER",
                    titleRu = "ЗАЩИТНИК (DEFENDER)",
                    subtitleEn = "Second turn · Protect Server Room & Data Pack",
                    subtitleRu = "Второй ход · Удержать серверную и Data Pack",
                    objectivesEn = listOf(
                        "Prevent the Data Console from being Unlocked — 1 OP.",
                        "Prevent the Data Pack from being Extracted — 3 OP.",
                        "Kill the Extracting Trooper — 2 OP.",
                        "End of game: Dominate the Server Room — 3 OP.",
                        "Kill 150+ enemy Army Points — 2 OP."
                    ),
                    objectivesRu = listOf(
                        "Не дать разблокировать консоль данных — 1 OP.",
                        "Не дать извлечь Data Pack — 3 OP.",
                        "Убить носителя Data Pack — 2 OP.",
                        "В конце игры: доминировать серверную — 3 OP.",
                        "Убить вражеских моделей на 150+ очк. — 2 OP."
                    )
                )
            ),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                exclusionZone = true,
                centerBoxSizeInches = 8,
                markers = listOf(
                    MapMarker(MapMarkerType.CONSOLE, 24f, 24f),
                    MapMarker(MapMarkerType.TURRET, 20f, 20f),
                    MapMarker(MapMarkerType.TURRET, 28f, 28f),
                    MapMarker(MapMarkerType.ANTENNA, 28f, 16f)
                )
            )
        ),
        MissionDefinition(
            id = "crossing_lines",
            name = "Crossing Lines",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 0,
            pointsPerClassified = 0,
            classifiedSelectionMode = MissionSelectionMode.NO_CLASSIFIEDS,
            allowSecureHvt = false,
            hvtsEn = "None",
            hvtsRu = "Нет HVT",
            summaryEn = "Split Deployment Zones with Dead Zones in between; dominate Dead Zones and activate Antennas.",
            summaryRu = "Разделённые зоны деплоя с Dead Zones между ними; доминация зон и активация антенн.",
            deploymentEn = "12\" rear DZ + 4\" central-strip DZ inside opponent's half (up to 75 pts in central strip). Dead Zones are Exclusion Zones.",
            deploymentRu = "Тыловая зона деплоя 12\" + полоса 4\" на половине противника (до 75 очк.). Dead Zones являются зонами исключения.",
            objectivesEn = listOf(
                "End of each Game Round: Dominate a Dead Zone — 1 OP each.",
                "End of game: Dominate both Dead Zones — 2 OP.",
                "End of game: have an Activated Antenna — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце каждого раунда: доминировать Dead Zone — 1 OP за каждую.",
                "В конце игры: доминировать обе Dead Zones — 2 OP.",
                "В конце игры: активированная антенна — 1 OP за каждую."
            ),
            specialRulesEn = listOf(
                "Two Dead Zones act as Zones of Operations and Exclusion Zones.",
                "Two Antennas on centerline; Specialists activate with a WIP Roll."
            ),
            specialRulesRu = listOf(
                "Две Dead Zones считаются зонами операций и зонами исключения.",
                "Две антенны на центральной линии; специалисты активируют их броском WIP."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Antenna.",
                    requirementsRu = "Специалист в контакте с антенной.",
                    effectsEn = "Normal WIP Roll (Short Skill): activate Antenna (opponent can flip it back).",
                    effectsRu = "Normal WIP Roll (Short Skill): активировать антенну (противник может перехватить).",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.BAGGAGE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.CROSSING_LINES,
                dzDepthInches = 12,
                markers = listOf(
                    MapMarker(MapMarkerType.ANTENNA, 12f, 24f),
                    MapMarker(MapMarkerType.ANTENNA, 36f, 24f)
                )
            )
        ),
        MissionDefinition(
            id = "data_harvest",
            name = "Data-Harvest",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 2,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Deploy and keep Active Data-Harvesters in Designated Zones deep in enemy territory.",
            summaryRu = "Активируйте и удерживайте Data-Harvesters в целевых зонах на половине и в зоне деплоя противника.",
            deploymentEn = "Opposite Deployment Zones (scaled by army points). Troopers may not deploy in Silhouette contact with a Tech-Coffin.",
            deploymentRu = "Противоположные зоны деплоя. Нельзя выставляться в контакте силуэтов с Tech-Coffin.",
            objectivesEn = listOf(
                "End of game: at least one Active Data-Harvester in the Designated Zone inside the enemy DZ — 2 OP.",
                "End of each Game Round: Active Data-Harvester in any Designated Zone in enemy half — 1 OP.",
                "End of game: adversary has no Active Data-Harvester in any of their Designated Zones — 2 OP.",
                "End of game: Active Data-Harvester in each Designated Zone while adversary has none — 1 OP.",
                "Classified Objectives (2 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: хотя бы один активный Data-Harvester в зоне внутри деплоя врага — 2 OP.",
                "В конце каждого раунда: активный Data-Harvester в любой целевой зоне на половине врага — 1 OP.",
                "В конце игры: у противника нет активных Data-Harvester в его целевых зонах — 2 OP.",
                "В конце игры: активный Data-Harvester в каждой целевой зоне, пока у врага ни одного — 1 OP.",
                "Карты Classified (2 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "3 Tech-Coffins on the centerline (center and 4\" from left/right edges). Each Tech-Coffin contains 2 Data-Harvesters.",
                "Before deployment, each player places 2 Circular Template Designated Zones (1 inside enemy DZ, 1 outside enemy DZ in enemy half).",
                "Models carry max 1 Data-Harvester (Baggage models can carry up to 2). Place it totally inside your Designated Zone (Short Skill, no Roll) to activate."
            ),
            specialRulesRu = listOf(
                "3 Tech-Coffin на центральной линии (в центре и в 4\" от левого/правого краёв). В каждом Tech-Coffin по 2 Data-Harvester.",
                "До деплоя каждый игрок выставляет 2 круглых шаблона Designated Zones (1 в DZ врага, 1 на половине врага вне DZ).",
                "Модель несёт макс. 1 Data-Harvester (модели с Baggage — до 2). Выложить целиком в свою Designated Zone — Short Skill без броска (становится Active)."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "EXTRACT DATA-HARVESTER",
                    requirementsEn = "Only Specialist Troops in base contact with a Tech-Coffin.",
                    requirementsRu = "Только Specialist Troops в базовом контакте с Tech-Coffin.",
                    effectsEn = "Normal WIP Roll (repeatable): extract 1 Inactive Data-Harvester. Remove Tech-Coffin when both are extracted.",
                    effectsRu = "Normal WIP Roll (повторяемый): извлечь 1 неактивный Data-Harvester. Когда оба извлечены, Tech-Coffin убирается.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "PICK UP DATA-HARVESTER",
                    requirementsEn = "Any Trooper in Silhouette contact with an unclaimed Inactive Data-Harvester or allied carrier.",
                    requirementsRu = "Любой боец в контакте с бесхозным неактивным Data-Harvester или союзником-носителем.",
                    effectsEn = "Short Skill (no Roll): pick up the Inactive Data-Harvester (Baggage models carry up to 2).",
                    effectsRu = "Short Skill (без броска): подобрать неактивный Data-Harvester (модели с Baggage несут до 2).",
                    requiredRole = MissionUnitRole.BAGGAGE
                ),
                MissionSkillInfo(
                    name = "NEUTRALIZE DATA-HARVESTER",
                    requirementsEn = "Only Engineer, Hacker, or Deactivator in base contact with an Active Data-Harvester.",
                    requirementsRu = "Только Engineer, Hacker или Deactivator в базовом контакте с активным Data-Harvester.",
                    effectsEn = "Normal WIP Roll (repeatable): Neutralize and remove the Active Data-Harvester from the table.",
                    effectsRu = "Normal WIP Roll (повторяемый): нейтрализовать и убрать активный Data-Harvester со стола.",
                    requiredRole = MissionUnitRole.ENGINEER_HACKER_DEACTIVATOR
                )
            ),
            roles = listOf(
                MissionUnitRole.SPECIALIST_TROOPS,
                MissionUnitRole.ENGINEER_HACKER_DEACTIVATOR,
                MissionUnitRole.BAGGAGE
            ),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                markers = listOf(
                    MapMarker(MapMarkerType.TECH_COFFIN, 4f, 24f, MarkerXAnchor.FROM_LEFT, MarkerYAnchor.CENTERLINE),
                    MapMarker(MapMarkerType.TECH_COFFIN, 0f, 24f, MarkerXAnchor.FROM_CENTER, MarkerYAnchor.CENTERLINE),
                    MapMarker(MapMarkerType.TECH_COFFIN, 4f, 24f, MarkerXAnchor.FROM_RIGHT, MarkerYAnchor.CENTERLINE)
                )
            )
        ),
        MissionDefinition(
            id = "double_bind",
            name = "Double Bind",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 1,
            pointsPerClassified = 2,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Asymmetric objective draft: choose 1 of 3 Main Objective sets (Encryption, Sabotage, or Secure Vector).",
            summaryRu = "Асимметричный выбор задач: выберите 1 из 3 наборов основных целей (Encryption, Sabotage или Secure Vector).",
            deploymentEn = "Opposite Deployment Zones. 4\" Exclusion Zone on each side of table centerline blocks AD / Superior Deployment.",
            deploymentRu = "Противоположные зоны деплоя. Зона исключения 4\" по обе стороны от центральной линии блокирует AD / Superior Deployment.",
            objectivesEn = listOf(
                "Secondary Objective: Kill more Army Points than the adversary — 2 OP.",
                "Classified Objective (1 per player) — 2 OP."
            ),
            objectivesRu = listOf(
                "Второстепенная цель: убить вражеских моделей на большее число очков — 2 OP.",
                "Карта Classified (1 на игрока) — 2 OP."
            ),
            specialRulesEn = listOf(
                "The player who chose Deployment picks 1 of the 3 Main Objective sets (Encryption, Sabotage, or Secure Vector); the opponent then picks 1 of the remaining 2.",
                "Antennas: ARM 5, BTS 5, STR 3, Fixed CC Roll 8 (Stun PS 5, ignores Immunity BTS/Enhanced), GizmoKit PH 9. Only targeted by Sabotage player using Anti-materiel CC or D-Charges (max 1 destroyed per turn).",
                "A Destroyed Activated Antenna still counts as Activated; Hackers can activate destroyed antennas via ACTIVATE ANTENNA (DESTROYED).",
                "Zones of Influence are Circular Templates centered on each Antenna (Baggage +20 pts, Shasvastii apply)."
            ),
            specialRulesRu = listOf(
                "Игрок, выбравший сторону (Deployment), первым выбирает 1 из 3 наборов целей (Encryption, Sabotage или Secure Vector); противник выбирает 1 из оставшихся 2.",
                "Антенны: ARM 5, BTS 5, STR 3, фикс. CC 8 (Stun PS 5, игнор Immunity BTS/Enhanced), GizmoKit PH 9. Уничтожаются только игроком с Sabotage через Anti-materiel CC или D-Charges (макс. 1 за ход).",
                "Уничтоженная активированная антенна остаётся активированной; хакеры могут активировать уничтоженную антенну через ACTIVATE ANTENNA (DESTROYED).",
                "Зоны влияния — круглые шаблоны вокруг каждой антенны (работают Baggage +20 очк. и Shasvastii)."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "ACTIVATE ANTENNA",
                    requirementsEn = "Only Specialist Troops in Silhouette contact with the Antenna.",
                    requirementsRu = "Только Specialist Troops в контакте силуэтов с антенной.",
                    effectsEn = "Normal WIP Roll (repeatable): Activate the Antenna (opponent can reactivate to flip).",
                    effectsRu = "Normal WIP Roll (повторяемый): активировать антенну (противник может перехватить).",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "ACTIVATE ANTENNA (DESTROYED)",
                    requirementsEn = "Only Hackers totally inside a Zone of Influence whose Antenna has been Destroyed.",
                    requirementsRu = "Только Hacker полностью внутри Zone of Influence уничтоженной антенны.",
                    effectsEn = "Normal WIP-3 Roll (repeatable): Activate the Destroyed Antenna.",
                    effectsRu = "Normal WIP-3 Roll (повторяемый): активировать уничтоженную антенну.",
                    requiredRole = MissionUnitRole.HACKER
                )
            ),
            choicePromptEn = "Choose your Main Objective set",
            choicePromptRu = "Выберите ваш набор основных целей",
            choices = listOf(
                MissionChoiceOption(
                    id = "encryption",
                    titleEn = "ENCRYPTION",
                    titleRu = "ENCRYPTION (Антенны)",
                    subtitleEn = "Activate and hold Communication Antennas each round",
                    subtitleRu = "Активация и удержание антенн каждый раунд",
                    objectivesEn = listOf(
                        "End of each Game Round: have an Activated Antenna — 1 OP.",
                        "End of each Game Round: have 2 or more Activated Antennas — +1 OP (max 2 OP/round)."
                    ),
                    objectivesRu = listOf(
                        "В конце каждого раунда: иметь активированную антенну — 1 OP.",
                        "В конце каждого раунда: иметь 2 и более активированных антенн — +1 OP (макс. 2 OP за раунд)."
                    ),
                    extraRoles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.HACKER)
                ),
                MissionChoiceOption(
                    id = "sabotage",
                    titleEn = "SABOTAGE",
                    titleRu = "SABOTAGE (Уничтожение)",
                    subtitleEn = "Destroy Antennas on the battlefield",
                    subtitleRu = "Уничтожение антенн на столе",
                    objectivesEn = listOf(
                        "End of game: Destroyed Antenna — 2 OP for each Destroyed Antenna."
                    ),
                    objectivesRu = listOf(
                        "В конце игры: уничтоженная антенна — по 2 OP за каждую уничтоженную антенну."
                    ),
                    extraRoles = listOf(MissionUnitRole.ENGINEER_OR_DCHARGES)
                ),
                MissionChoiceOption(
                    id = "secure_vector",
                    titleEn = "SECURE VECTOR",
                    titleRu = "SECURE VECTOR (Контроль зон)",
                    subtitleEn = "Dominate Zones of Influence each round",
                    subtitleRu = "Доминация зон влияния каждый раунд",
                    objectivesEn = listOf(
                        "End of each Game Round: Dominate a Zone of Influence — 1 OP.",
                        "End of each Game Round: Dominate 2 or more Zones of Influence — +1 OP (max 2 OP/round)."
                    ),
                    objectivesRu = listOf(
                        "В конце каждого раунда: доминировать зону влияния — 1 OP.",
                        "В конце каждого раунда: доминировать 2 и более зоны влияния — +1 OP (макс. 2 OP за раунд)."
                    ),
                    extraRoles = listOf(MissionUnitRole.BAGGAGE)
                )
            ),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                exclusionZone = true,
                markers = listOf(
                    MapMarker(MapMarkerType.ANTENNA, 12f, 24f),
                    MapMarker(MapMarkerType.ANTENNA, 24f, 24f),
                    MapMarker(MapMarkerType.ANTENNA, 36f, 24f),
                    MapMarker(MapMarkerType.ZONE, 12f, 24f),
                    MapMarker(MapMarkerType.ZONE, 24f, 24f),
                    MapMarker(MapMarkerType.ZONE, 36f, 24f)
                )
            )
        ),
        MissionDefinition(
            id = "evacuation",
            name = "Evacuation",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 2,
            pointsPerClassified = 2,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Multiple HVTs",
            hvtsRu = "Несколько HVT",
            summaryEn = "Escort Civilians and enemy HVTs via CivEvac to Extraction Consoles.",
            summaryRu = "Эвакуация гражданских и вражеских HVT через CivEvac и консоли эвакуации.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). 4 Civilians (2 per half) and 2 Extraction Consoles on centerline.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). 4 гражданских (по 2 на половину) и 2 консоли эвакуации на центральной линии.",
            objectivesEn = listOf(
                "End of game: Extracted Civilian — 1 OP each.",
                "End of game: Extracted enemy HVT — 1 OP each.",
                "Classified Objectives (2 per player) — 2 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: эвакуированный гражданский — 1 OP за каждого.",
                "В конце игры: эвакуированный вражеский HVT — 1 OP за каждого.",
                "Карты Classified (2 на игрока) — по 2 OP."
            ),
            specialRulesEn = listOf(
                "Starting in Round 2, a Specialist in CivEvac with a Civilian or enemy HVT in contact with an Extraction Console can pass a WIP Roll to Extract them."
            ),
            specialRulesRu = listOf(
                "Начиная со 2-го раунда специалист с CivEvac (гражданский или вражеский HVT) в контакте с консолью эвакуации по броску WIP эвакуирует его."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Extraction Console",
                    requirementsEn = "Specialist Troop (Round 2+) in contact with Extraction Console while CivEvacing a Civilian or enemy HVT.",
                    requirementsRu = "Специалист (с 2-го раунда) в контакте с консолью эвакуации, ведущий гражданского или вражеского HVT.",
                    effectsEn = "Normal WIP Roll (Short Skill): Civilian/HVT is removed from the table as Extracted.",
                    effectsRu = "Normal WIP Roll (Short Skill): гражданский/HVT убирается со стола как эвакуированный.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                markers = listOf(
                    MapMarker(MapMarkerType.CONSOLE, 16f, 24f),
                    MapMarker(MapMarkerType.CONSOLE, 32f, 24f),
                    MapMarker(MapMarkerType.CIVILIAN, 6f, 16f),
                    MapMarker(MapMarkerType.CIVILIAN, 42f, 16f),
                    MapMarker(MapMarkerType.CIVILIAN, 6f, 32f),
                    MapMarker(MapMarkerType.CIVILIAN, 42f, 32f)
                )
            )
        ),
        MissionDefinition(
            id = "hardlock",
            name = "Hardlock",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 1,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Control the enemy Beacon and activate three centerline Consoles.",
            summaryRu = "Контроль вражеского маяка и активация трёх консолей на центральной линии.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). 1 Beacon on each DZ front edge; 3 Consoles on centerline. No deployment in contact with Beacons.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). По 1 маяку на передней границе DZ; 3 консоли на центре. Нельзя деплоиться в контакте с маяками.",
            objectivesEn = listOf(
                "End of each Game Round: Control the Enemy Beacon — 1 OP.",
                "End of game: your Beacon is not Controlled by the enemy — 1 OP.",
                "End of game: more Activated Consoles than adversary — 2 OP.",
                "End of game: Activated Console — 1 OP each.",
                "Classified Objective (1 per player) — 1 OP."
            ),
            objectivesRu = listOf(
                "В конце каждого раунда: контроль вражеского маяка — 1 OP.",
                "В конце игры: ваш маяк не под контролем врага — 1 OP.",
                "В конце игры: больше активированных консолей, чем у врага — 2 OP.",
                "В конце игры: активированная консоль — 1 OP за каждую.",
                "Карта Classified (1 на игрока) — 1 OP."
            ),
            specialRulesEn = listOf(
                "Specialists activate Consoles (WIP Roll) to move/steal Beacons.",
                "Control = sole player with a non-Null Trooper in Silhouette contact."
            ),
            specialRulesRu = listOf(
                "Специалисты активируют консоли (бросок WIP) для перемещения/захвата маяков.",
                "Контроль = единственный игрок с активной моделью (не Null) в контакте силуэтов."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Console",
                    requirementsEn = "Specialist Troop in Silhouette contact with Console.",
                    requirementsRu = "Специалист в контакте с консолью.",
                    effectsEn = "Normal WIP Roll (Short Skill): activate Console and manipulate enemy Beacons.",
                    effectsRu = "Normal WIP Roll (Short Skill): активировать консоль и воздействовать на вражеский маяк.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                markers = listOf(
                    MapMarker(MapMarkerType.CONSOLE, 12f, 24f),
                    MapMarker(MapMarkerType.CONSOLE, 24f, 24f),
                    MapMarker(MapMarkerType.CONSOLE, 36f, 24f),
                    MapMarker(MapMarkerType.BEACON, 24f, 12f),
                    MapMarker(MapMarkerType.BEACON, 24f, 36f)
                )
            )
        ),
        MissionDefinition(
            id = "last_launch",
            name = "Last Launch",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 3,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Evacuate Army Points and Specialists through the central Launching Tower.",
            summaryRu = "Эвакуация очков армии и специалистов через центральную стартовую башню.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). Central 8×8\" Launching Tower (no deployment inside); 2 ID Scanners on centerline.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). Центральная башня 8×8\" (деплой внутри запрещён); 2 ID Scanner на центральной линии.",
            objectivesEn = listOf(
                "End of game: Extracted more Army Points than adversary — 2 OP.",
                "End of game: Extracted more Specialist Troops than adversary — 2 OP.",
                "End of game: Killed more Specialist Troops than adversary — 2 OP (same number = 1 OP).",
                "End of game: Dominate the Launching Tower — 1 OP.",
                "Classified Objectives (3 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: эвакуировано больше очков армии, чем у противника — 2 OP.",
                "В конце игры: эвакуировано больше специалистов, чем у противника — 2 OP.",
                "В конце игры: убито больше специалистов врага — 2 OP (поровну = 1 OP).",
                "В конце игры: доминация стартовой башни — 1 OP.",
                "Карты Classified (3 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "Launching Tower is a Zone of Operations.",
                "Troopers check in at ID Scanners (Short Skill, no Roll) to get Approved, then Evacuate from the Launching Tower."
            ),
            specialRulesRu = listOf(
                "Стартовая башня является зоной операций.",
                "Бойцы проходят ID Scanner (Short Skill, без броска) для допуска, затем эвакуируются из башни."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "ID Scanner Check",
                    requirementsEn = "Any Trooper in Silhouette contact with ID Scanner during Active Turn.",
                    requirementsRu = "Любой боец в контакте с ID Scanner в активный ход.",
                    effectsEn = "Short Skill (no Roll): Approved → can Evacuate; Rejected → Stun.",
                    effectsRu = "Short Skill (без броска): Approved → можно эвакуироваться; Rejected → Stun."
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                centerBoxSizeInches = 8,
                markers = listOf(
                    MapMarker(MapMarkerType.CONSOLE, 24f, 24f),
                    MapMarker(MapMarkerType.ANTENNA, 8f, 24f),
                    MapMarker(MapMarkerType.ANTENNA, 40f, 24f)
                )
            )
        ),
        MissionDefinition(
            id = "neutralization",
            name = "Neutralization",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 1,
            pointsPerClassified = 2,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Extract Hyperthermal Techs from centerline boxes, neutralize them in Antenna areas, and control Neutralizing Antennas.",
            summaryRu = "Извлекайте Hyperthermal Tech из ящиков на центре, нейтрализуйте их в зонах антенн и контролируйте антенны.",
            deploymentEn = "Opposite Deployment Zones. 4\" Exclusion Zone on each side of centerline. No deployment inside Neutralization Areas.",
            deploymentRu = "Противоположные зоны деплоя. Зона исключения 4\" от центра. Деплой внутри Neutralization Areas запрещён.",
            objectivesEn = listOf(
                "End of game: Neutralized Hyperthermal Tech — 1 OP each (max 4 OP).",
                "End of game: Neutralized more Hyperthermal Techs than adversary — 1 OP.",
                "End of game: Control more Neutralizing Antennas than adversary — 3 OP.",
                "Classified Objective (1 per player) — 2 OP."
            ),
            objectivesRu = listOf(
                "В конце игры: нейтрализованный Hyperthermal Tech — 1 OP за каждый (макс. 4 OP).",
                "В конце игры: нейтрализовано больше Hyperthermal Tech, чем у врага — 1 OP.",
                "В конце игры: контроль большего числа Neutralizing Antennas — 3 OP.",
                "Карта Classified (1 на игрока) — 2 OP."
            ),
            specialRulesEn = listOf(
                "2 Hyperthermal Tech Boxes on centerline; Specialists extract Tech tokens with a Normal WIP Roll.",
                "4 Neutralizing Antennas near DZ front edges, each with a Circular Template Neutralization Area.",
                "Carry a Tech totally inside a Neutralization Area (not Null) at end of Order/ARO to Neutralize it."
            ),
            specialRulesRu = listOf(
                "2 ящика Hyperthermal Tech на центральной линии; специалисты извлекают жетоны броском WIP.",
                "4 Neutralizing Antennas у границ DZ, вокруг каждой — круглый шаблон Neutralization Area.",
                "Занесите жетон целиком в Neutralization Area (не в Null) к концу приказа/ARO для нейтрализации."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "EXTRACT HYPERTHERMAL TECH",
                    requirementsEn = "Only Specialist Troops in base contact with a Hyperthermal Tech Box.",
                    requirementsRu = "Только Specialist Troops в базовом контакте с ящиком Hyperthermal Tech.",
                    effectsEn = "Normal WIP Roll (repeatable): pick up a Hyperthermal Tech token.",
                    effectsRu = "Normal WIP Roll (повторяемый): забрать жетон Hyperthermal Tech.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "PICK UP HYPERTHERMAL TECH",
                    requirementsEn = "Any Trooper in Silhouette contact with an unclaimed Hyperthermal Tech or allied carrier.",
                    requirementsRu = "Любой боец в контакте с бесхозным Hyperthermal Tech или союзником-носителем.",
                    effectsEn = "Short Skill (no Roll): pick up token; suffer Stun hit (BTS, PS 9, ignores Immunity BTS/Enhanced). Baggage carries up to 2.",
                    effectsRu = "Short Skill (без броска): подобрать жетон; получает Stun (BTS, PS 9, игнор Immunity BTS/Enhanced). Baggage несёт до 2.",
                    requiredRole = MissionUnitRole.BAGGAGE
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.BAGGAGE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                exclusionZone = true,
                markers = listOf(
                    MapMarker(MapMarkerType.TECH_COFFIN, -4f, 24f, MarkerXAnchor.FROM_CENTER, MarkerYAnchor.CENTERLINE),
                    MapMarker(MapMarkerType.TECH_COFFIN, 4f, 24f, MarkerXAnchor.FROM_CENTER, MarkerYAnchor.CENTERLINE),
                    MapMarker(MapMarkerType.ZONE, 4f, 12f, MarkerXAnchor.FROM_LEFT, MarkerYAnchor.TOP_DZ_EDGE),
                    MapMarker(MapMarkerType.ZONE, 4f, 12f, MarkerXAnchor.FROM_RIGHT, MarkerYAnchor.TOP_DZ_EDGE),
                    MapMarker(MapMarkerType.ZONE, 4f, 36f, MarkerXAnchor.FROM_LEFT, MarkerYAnchor.BOTTOM_DZ_EDGE),
                    MapMarker(MapMarkerType.ZONE, 4f, 36f, MarkerXAnchor.FROM_RIGHT, MarkerYAnchor.BOTTOM_DZ_EDGE),
                    MapMarker(MapMarkerType.ANTENNA, 4f, 12f, MarkerXAnchor.FROM_LEFT, MarkerYAnchor.TOP_DZ_EDGE),
                    MapMarker(MapMarkerType.ANTENNA, 4f, 12f, MarkerXAnchor.FROM_RIGHT, MarkerYAnchor.TOP_DZ_EDGE),
                    MapMarker(MapMarkerType.ANTENNA, 4f, 36f, MarkerXAnchor.FROM_LEFT, MarkerYAnchor.BOTTOM_DZ_EDGE),
                    MapMarker(MapMarkerType.ANTENNA, 4f, 36f, MarkerXAnchor.FROM_RIGHT, MarkerYAnchor.BOTTOM_DZ_EDGE)
                )
            )
        ),
        MissionDefinition(
            id = "outbreak",
            name = "Outbreak",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 0,
            pointsPerClassified = 0,
            classifiedSelectionMode = MissionSelectionMode.NO_CLASSIFIEDS,
            allowSecureHvt = false,
            hvtsEn = "None (5 Infected)",
            hvtsRu = "Нет HVT (5 заражённых)",
            summaryEn = "Scan, Stabilize, CivEvac and Secure Infected Civilians (including the central Alpha Infected).",
            summaryRu = "Сканируйте, стабилизируйте, эвакуируйте и удерживайте заражённых гражданских (включая Альфа-заражённого в центре).",
            deploymentEn = "Opposite corner Deployment Zones (24\" radius on 48×48\"). No deployment in contact with an Infected. Each player places a Stabilization Zone template inside their DZ.",
            deploymentRu = "Угловые зоны деплоя (радиус 24\" на 48×48\"). Нельзя деплоиться в контакте с заражённым. В каждой DZ ставится шаблон зоны стабилизации.",
            objectivesEn = listOf(
                "End of game: Scanned Infected — 1 OP each (max 3 OP).",
                "End of game: Stabilized more Infected than adversary — 2 OP.",
                "End of game: Stabilized the Alpha Infected — 1 OP.",
                "End of game: CivEvacing more Stabilized Infected than adversary — 2 OP.",
                "End of game: CivEvacing the Stabilized Alpha Infected — 1 OP.",
                "End of game: Secured at least 1 Infected — 1 OP."
            ),
            objectivesRu = listOf(
                "В конце игры: просканированный заражённый — 1 OP за каждого (макс. 3 OP).",
                "В конце игры: стабилизировано больше заражённых, чем у врага — 2 OP.",
                "В конце игры: стабилизирован Альфа-заражённый — 1 OP.",
                "В конце игры: CivEvac большего числа стабилизированных заражённых — 2 OP.",
                "В конце игры: CivEvac стабилизированного Альфа-заражённого — 1 OP.",
                "В конце игры: защищён (Secured) хотя бы 1 заражённый — 1 OP."
            ),
            specialRulesEn = listOf(
                "5 Infected Civilians (Alpha at center + 2 placed by each player in opponent's half). Max 1 Infected CivEvaced per Trooper.",
                "Doctors and Paramedics gain +1 WIP (SD MOD) to Stabilize, Scan, or CivEvac Infected.",
                "No Classified Objectives, HVT, Secure HVT, or Secure Treasure."
            ),
            specialRulesRu = listOf(
                "5 заражённых (Альфа в центре + по 2 выставляет каждый игрок на половине врага). Боец может вести максимум 1 заражённого.",
                "Doctor и Paramedic получают +1 WIP (SD MOD) на Stabilize, Scan и CivEvac заражённых.",
                "Classified, HVT, Secure HVT и Secure Treasure не используются."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Stabilize Infected",
                    requirementsEn = "Doctor, Paramedic, or Specialist Operative in Silhouette contact with Infected (or allied CivEvacing one).",
                    requirementsRu = "Doctor, Paramedic или Specialist Operative в контакте с заражённым (или союзником с ним).",
                    effectsEn = "Normal WIP Roll (Short Skill): Stabilize the Infected (cannot be re-stabilized by opponent).",
                    effectsRu = "Normal WIP Roll (Short Skill): стабилизировать заражённого (противник не сможет перехватить).",
                    requiredRole = MissionUnitRole.OUTBREAK_SPECIALIST
                ),
                MissionSkillInfo(
                    name = "Scan Infected",
                    requirementsEn = "Doctor, Paramedic, or Specialist Operative with Infected in LoF and ZoC.",
                    requirementsRu = "Doctor, Paramedic или Specialist Operative с заражённым в LoF и ZoC.",
                    effectsEn = "Normal WIP Roll (Short Skill): Scan the Infected (once per Infected per player).",
                    effectsRu = "Normal WIP Roll (Short Skill): просканировать заражённого (1 раз за каждого).",
                    requiredRole = MissionUnitRole.OUTBREAK_SPECIALIST
                )
            ),
            roles = listOf(MissionUnitRole.DOCTOR_PARAMEDIC, MissionUnitRole.OUTBREAK_SPECIALIST),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.CORNER_RADIUS,
                dzDepthInches = 24,
                diagonalCenterline = true,
                markers = listOf(MapMarker(MapMarkerType.ALPHA_INFECTED, 24f, 24f))
            )
        ),
        MissionDefinition(
            id = "provisioning",
            name = "Provisioning",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 1,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Extract Supply Boxes from three Tech-Coffins and secure them in your Safe Area.",
            summaryRu = "Забирайте Supply Boxes из трёх Tech-Coffins и доставляйте их в вашу безопасную зону.",
            deploymentEn = "Opposite corner Deployment Zones (24\" radius on 48×48\"). 3 Tech-Coffins along the diagonal (1 center, 2 at 16\" from center).",
            deploymentRu = "Угловые зоны деплоя (радиус 24\" на 48×48\"). 3 Tech-Coffin вдоль диагонали (1 в центре, 2 в 16\" от центра).",
            objectivesEn = listOf(
                "End of game: Control a Supply Box — 1 OP each.",
                "End of game: Control more Supply Boxes in your Safe Area than adversary in theirs — 3 OP (same, min 1 = 1 OP).",
                "End of game: adversary does not Control any Supply Boxes in their Safe Area — 2 OP.",
                "Classified Objective (1 per player) — 1 OP."
            ),
            objectivesRu = listOf(
                "В конце игры: контроль Supply Box — 1 OP за каждый.",
                "В конце игры: больше Supply Box в вашей Safe Area, чем у врага — 3 OP (поровну, мин. 1 = 1 OP).",
                "В конце игры: у противника нет Supply Box в его Safe Area — 2 OP.",
                "Карта Classified (1 на игрока) — 1 OP."
            ),
            specialRulesEn = listOf(
                "3 Tech-Coffins hold Supply Boxes; Troopers open them and carry Boxes (Models only; Baggage carries up to 2)."
            ),
            specialRulesRu = listOf(
                "В 3 Tech-Coffins находятся Supply Boxes; бойцы вскрывают их и переносят ящики (только модели; Baggage несёт до 2)."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "OPEN TECH-COFFIN",
                    requirementsEn = "Any Trooper in Silhouette contact with a Tech-Coffin (Specialists roll WIP; non-Specialists roll WIP-3).",
                    requirementsRu = "Любой боец в контакте с Tech-Coffin (специалисты кидают WIP; остальные WIP-3).",
                    effectsEn = "Normal WIP Roll (repeatable): extract and carry the Supply Box.",
                    effectsRu = "Normal WIP Roll (повторяемый): достать и забрать Supply Box.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "PICK UP SUPPLY BOX",
                    requirementsEn = "Any Trooper in Silhouette contact with an unclaimed Supply Box or allied carrier.",
                    requirementsRu = "Любой боец в контакте с бесхозным Supply Box или союзником-носителем.",
                    effectsEn = "Short Skill (no Roll): pick up the Supply Box (Baggage models carry up to 2).",
                    effectsRu = "Short Skill (без броска): подобрать Supply Box (модели с Baggage несут до 2).",
                    requiredRole = MissionUnitRole.BAGGAGE
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.BAGGAGE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.CORNER_RADIUS,
                dzDepthInches = 24,
                markers = listOf(
                    MapMarker(MapMarkerType.TECH_COFFIN, 24f, 24f),
                    MapMarker(MapMarkerType.TECH_COFFIN, 17f, 31f),
                    MapMarker(MapMarkerType.TECH_COFFIN, 31f, 17f)
                )
            )
        ),
        MissionDefinition(
            id = "the_dig",
            name = "The Dig",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 2,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Analyze and Neutralize Hyperthermal Techs placed across the battlefield and control Consoles.",
            summaryRu = "Анализируйте и нейтрализуйте Hyperthermal Tech на столе и контролируйте консоли.",
            deploymentEn = "Opposite corner Deployment Zones. Before deployment each player places 3 Hyperthermal Techs (>8\" from DZs and >8\" apart). No deployment in contact with Techs or Consoles.",
            deploymentRu = "Угловые зоны деплоя. До деплоя каждый выставляет по 3 Hyperthermal Tech (>8\" от DZ и друг от друга). Нельзя деплоиться в контакте с жетонами или консолями.",
            objectivesEn = listOf(
                "Neutralize an Analyzed Hyperthermal Tech — 2 OP each (max 6 OP).",
                "End of game: Neutralized at least 1 Hyperthermal Tech in each Game Round — 1 OP.",
                "End of game: more Consoles marked with your Player Token than adversary — 1 OP.",
                "Classified Objectives (2 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "Нейтрализовать проанализированный Hyperthermal Tech — 2 OP за каждый (макс. 6 OP).",
                "В конце игры: нейтрализовано минимум по 1 Hyperthermal Tech в каждом раунде — 1 OP.",
                "В конце игры: больше консолей под вашим контролем, чем у противника — 1 OP.",
                "Карты Classified (2 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "3 Consoles along the diagonal centerline (center and 16\"/12\"/8\" along diagonal). Hyperthermal Techs must be Analyzed before they can be Neutralized.",
                "Operational Learning: consecutive failed Scenario WIP rolls by the same Specialist on the same target grant +3 (2nd), +3 & +1SD (3rd+)."
            ),
            specialRulesRu = listOf(
                "3 консоли вдоль диагонали (центр и по 16\"/12\"/8\" вдоль диагонали). Hyperthermal Tech нужно сначала проанализировать (Analyze), затем нейтрализовать.",
                "Operational Learning: повторные проваленные сценарные WIP-броски тем же специалистом по той же цели дают +3 (2-й приказ), +3 и +1SD (3-й+)."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "ANALYZE HYPERTHERMAL TECH",
                    requirementsEn = "Only Specialist Troops in Silhouette contact with a Console without their own Player Token.",
                    requirementsRu = "Только Specialist Troops в контакте с консолью без своего жетона.",
                    effectsEn = "Normal WIP Roll (repeatable): mark Console with your Token (removing enemy Token) and Analyze a Hyperthermal Tech.",
                    effectsRu = "Normal WIP Roll (повторяемый): отметить консоль своим жетоном (сняв вражеский) и проанализировать Hyperthermal Tech.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "NEUTRALIZE HYPERTHERMAL TECH",
                    requirementsEn = "Any Trooper in Silhouette contact with an Analyzed Hyperthermal Tech marked with their own Player Token.",
                    requirementsRu = "Любой боец в контакте с проанализированным Hyperthermal Tech со своим жетоном.",
                    effectsEn = "Short Skill (no Roll): Neutralize and remove the Hyperthermal Tech Token from the table.",
                    effectsRu = "Short Skill (без броска): нейтрализовать и убрать жетон Hyperthermal Tech со стола."
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.CORNER_RADIUS,
                dzDepthInches = 24,
                diagonalCenterline = true,
                markers = listOf(
                    MapMarker(MapMarkerType.CONSOLE, 13f, 35f),
                    MapMarker(MapMarkerType.CONSOLE, 24f, 24f),
                    MapMarker(MapMarkerType.CONSOLE, 35f, 13f)
                )
            )
        ),

        // --- Direct Action Scenarios (ITS 17) ---
        MissionDefinition(
            id = "annihilation",
            name = "Annihilation",
            group = MissionGroup.DIRECT_ACTION,
            classifiedCount = 0,
            pointsPerClassified = 0,
            classifiedSelectionMode = MissionSelectionMode.NO_CLASSIFIEDS,
            allowSecureHvt = false,
            hvtsEn = "None",
            hvtsRu = "Нет HVT",
            summaryEn = "Direct Action: pure combat — eliminate enemy Army Points, preserve your own, and kill the enemy Lieutenant.",
            summaryRu = "Direct Action: чистый бой — уничтожайте очки врага, сохраняйте свои и убейте вражеского лейтенанта.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\").",
            deploymentRu = "Зоны деплоя 12\" напротив друг друга (48×48\").",
            objectivesEn = listOf(
                "Kill enemy Army Points: 40–75 pts (1 OP), 76–125 pts (3 OP), 126+ pts (4 OP).",
                "Surviving Army Points: 40–75 pts (1 OP), 76–125 pts (3 OP), 126+ pts (4 OP).",
                "Kill the enemy Lieutenant — 2 OP."
            ),
            objectivesRu = listOf(
                "Убито очков врага: 40–75 (1 OP), 76–125 (3 OP), 126+ (4 OP).",
                "Выжило ваших очков: 40–75 (1 OP), 76–125 (3 OP), 126+ (4 OP).",
                "Убить вражеского лейтенанта — 2 OP."
            ),
            specialRulesEn = listOf(
                "No Classified Objectives, no HVT, no Retreat rules. Game ends at end of Round 3.",
                "Undeployed troopers at game end count as Killed."
            ),
            specialRulesRu = listOf(
                "Без Classified, без HVT и без Retreat. Игра заканчивается в конце 3-го раунда.",
                "Невыставленные к концу игры модели считаются убитыми."
            ),
            roles = listOf(MissionUnitRole.LIEUTENANT),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12
            )
        ),
        MissionDefinition(
            id = "battleground",
            name = "Battleground",
            group = MissionGroup.DIRECT_ACTION,
            classifiedCount = 0,
            pointsPerClassified = 0,
            classifiedSelectionMode = MissionSelectionMode.NO_CLASSIFIEDS,
            allowSecureHvt = false,
            hvtsEn = "None",
            hvtsRu = "Нет HVT",
            summaryEn = "Direct Action: dominate three 8\" Sectors across the battlefield and hunt the enemy Key Ops.",
            summaryRu = "Direct Action: доминируйте три сектора по 8\" и охотьтесь на вражеского Key Ops.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). After deployment, each player nominates 1 Key Ops model on the table.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). После деплоя каждый игрок назначает на столе 1 модель Key Ops.",
            objectivesEn = listOf(
                "End of game: Dominate nearest Sector — 1 OP.",
                "End of game: Dominate central Sector — 3 OP.",
                "End of game: Dominate farthest Sector — 4 OP.",
                "Kill the enemy Key Ops — 2 OP (or Threaten enemy Key Ops at game end — 1 OP)."
            ),
            objectivesRu = listOf(
                "В конце игры: доминировать ближний сектор — 1 OP.",
                "В конце игры: доминировать центральный сектор — 3 OP.",
                "В конце игры: доминировать дальний сектор — 4 OP.",
                "Убить вражеского Key Ops — 2 OP (или угрожать вражескому Key Ops в конце игры — 1 OP)."
            ),
            specialRulesEn = listOf(
                "Key Ops: must be deployed as a Model (no Hidden/Marker), Regular (not Irregular), and not REM or VH. Gains Dodge (+3) and Tactical Awareness.",
                "Baggage and Shasvastii rules apply to Sector dominance."
            ),
            specialRulesRu = listOf(
                "Key Ops: выставляется моделью (не Hidden/Marker), Regular (не Irregular), не REM и не VH. Получает Dodge (+3) и Tactical Awareness.",
                "Для доминации секторов работают правила Baggage и Shasvastii."
            ),
            roles = listOf(MissionUnitRole.KEY_OPS_ELIGIBLE, MissionUnitRole.BAGGAGE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                showSectors = true
            )
        ),
        MissionDefinition(
            id = "cutthroat",
            name = "Cutthroat",
            group = MissionGroup.DIRECT_ACTION,
            classifiedCount = 0,
            pointsPerClassified = 0,
            classifiedSelectionMode = MissionSelectionMode.NO_CLASSIFIEDS,
            allowSecureHvt = false,
            hvtsEn = "None",
            hvtsRu = "Нет HVT",
            summaryEn = "Direct Action: hunt Lieutenants (Open Information, no Loss of LT) and score kills with your Key Ops.",
            summaryRu = "Direct Action: охота на лейтенантов (открытая информация, без Loss of LT) и убийства вашим Key Ops.",
            deploymentEn = "16\" opposite Deployment Zones (48×48\"). Lieutenant is Open Information and cannot be in Hidden Deployment.",
            deploymentRu = "Зоны деплоя 16\" (48×48\"). Лейтенант — открытая информация и не может быть в Hidden Deployment.",
            objectivesEn = listOf(
                "Kill more Army Points than adversary — 3 OP.",
                "Kill more Lieutenants than adversary — 3 OP (same number, min 1 = 2 OP).",
                "Kill the enemy Key Ops — 1 OP.",
                "Kill more enemy Troopers with your Key Ops than adversary with theirs — 3 OP."
            ),
            objectivesRu = listOf(
                "Убить вражеских моделей на большее число очков — 3 OP.",
                "Убить больше лейтенантов врага — 3 OP (поровну, мин. 1 = 2 OP).",
                "Убить вражеского Key Ops — 1 OP.",
                "Убить вашим Key Ops больше врагов, чем Key Ops противника — 3 OP."
            ),
            specialRulesEn = listOf(
                "No Loss of Lieutenant: if you lack a Lieutenant in Tactical Phase, nominate a new one on the table for free (Open Information).",
                "Key Ops: Regular Model (not Irregular, REM, or VH) with Dodge (+3) and Tactical Awareness."
            ),
            specialRulesRu = listOf(
                "Без Loss of Lieutenant: если в тактической фазе нет лейтенанта, бесплатно назначается новый на столе (открытая информация).",
                "Key Ops: Regular модель (не Irregular, не REM, не VH) с Dodge (+3) и Tactical Awareness."
            ),
            roles = listOf(MissionUnitRole.LIEUTENANT, MissionUnitRole.KEY_OPS_ELIGIBLE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 16
            )
        ),
        MissionDefinition(
            id = "superiority",
            name = "Superiority",
            group = MissionGroup.DIRECT_ACTION,
            classifiedCount = 0,
            pointsPerClassified = 0,
            classifiedSelectionMode = MissionSelectionMode.NO_CLASSIFIEDS,
            allowSecureHvt = false,
            hvtsEn = "None",
            hvtsRu = "Нет HVT",
            summaryEn = "Direct Action: dominate Quadrants each round, hack Quadrant Consoles, and hold with your Key Ops.",
            summaryRu = "Direct Action: доминируйте квадранты каждый раунд, взламывайте консоли и удерживайте с Key Ops.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). 4 Consoles (1 per Quadrant).",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). 4 консоли (по 1 в каждом квадранте).",
            objectivesEn = listOf(
                "End of each Game Round: Dominate more Quadrants than adversary — 2 OP.",
                "End of game: Hacked Console — 1 OP each (max 3 OP).",
                "End of game: Dominant Key Ops — +1 OP."
            ),
            objectivesRu = listOf(
                "В конце каждого раунда: доминировать больше квадрантов, чем враг — 2 OP.",
                "В конце игры: взломанная консоль — 1 OP за каждую (макс. 3 OP).",
                "В конце игры: доминирующий Key Ops — +1 OP."
            ),
            specialRulesEn = listOf(
                "4 Quadrants are Zones of Operations (Baggage and Shasvastii apply).",
                "Specialists (Hackers preferred) hack the Quadrant Consoles."
            ),
            specialRulesRu = listOf(
                "4 квадранта являются зонами операций (работают Baggage и Shasvastii).",
                "Специалисты (предпочтительно хакеры) взламывают консоли в квадрантах."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Hack Console",
                    requirementsEn = "Specialist Troop (Hackers preferred) in Silhouette contact with Quadrant Console.",
                    requirementsRu = "Специалист (предпочтительно Hacker) в контакте с консолью квадранта.",
                    effectsEn = "WIP / Hacking Roll: Console is Hacked (1 OP at game end, max 3 OP).",
                    effectsRu = "Бросок WIP / Hacking: консоль взломана (1 OP в конце игры, макс. 3 OP).",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(
                MissionUnitRole.HACKER,
                MissionUnitRole.SPECIALIST_TROOPS,
                MissionUnitRole.KEY_OPS_ELIGIBLE,
                MissionUnitRole.BAGGAGE
            ),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                showQuadrants = true,
                markers = listOf(
                    MapMarker(MapMarkerType.CONSOLE, 12f, 18f),
                    MapMarker(MapMarkerType.CONSOLE, 36f, 18f),
                    MapMarker(MapMarkerType.CONSOLE, 12f, 30f),
                    MapMarker(MapMarkerType.CONSOLE, 36f, 30f)
                )
            )
        ),
        MissionDefinition(
            id = "uplink_center",
            name = "Uplink Center",
            group = MissionGroup.DIRECT_ACTION,
            classifiedCount = 0,
            pointsPerClassified = 0,
            classifiedSelectionMode = MissionSelectionMode.NO_CLASSIFIEDS,
            allowSecureHvt = false,
            hvtsEn = "None",
            hvtsRu = "Нет HVT",
            summaryEn = "Direct Action: activate and control two centerline Antennas, control the central Tech-Coffin, and keep your Lieutenant active.",
            summaryRu = "Direct Action: активируйте и контролируйте две антенны, захватите центральный Tech-Coffin и сохраните лейтенанта.",
            deploymentEn = "16\" opposite Deployment Zones (48×48\"). 2 Antennas on centerline + 1 Tech-Coffin at center. No deployment in contact with objectives.",
            deploymentRu = "Зоны деплоя 16\" (48×48\"). 2 антенны на центре + Tech-Coffin в центре. Нельзя деплоиться в контакте с объектами.",
            objectivesEn = listOf(
                "End of game: Activated Communication Antenna — 2 OP each.",
                "End of game: Controlled Communication Antenna — 1 OP each.",
                "End of game: Control the Tech-Coffin — 3 OP.",
                "End of game: have an Active Lieutenant — 1 OP."
            ),
            objectivesRu = listOf(
                "В конце игры: активированная антенна — 2 OP за каждую.",
                "В конце игры: контролируемая антенна — 1 OP за каждую.",
                "В конце игры: контроль центрального Tech-Coffin — 3 OP.",
                "В конце игры: активный лейтенант — 1 OP."
            ),
            specialRulesEn = listOf(
                "No Classified Objectives or HVT.",
                "Specialists activate Antennas with a Normal WIP Roll."
            ),
            specialRulesRu = listOf(
                "Без карт Classified и HVT.",
                "Специалисты активируют антенны броском Normal WIP Roll."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Communication Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Communication Antenna.",
                    requirementsRu = "Специалист в контакте с антенной.",
                    effectsEn = "Normal WIP Roll (Short Skill): activate Antenna (opponent can reactivate to flip).",
                    effectsRu = "Normal WIP Roll (Short Skill): активировать антенну (враг может перехватить).",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.LIEUTENANT),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 16,
                markers = listOf(
                    MapMarker(MapMarkerType.ANTENNA, 12f, 24f),
                    MapMarker(MapMarkerType.ANTENNA, 36f, 24f),
                    MapMarker(MapMarkerType.TECH_COFFIN, 24f, 24f)
                )
            )
        )
    )

    private val byIdMap: Map<String, MissionDefinition> = missions.associateBy { it.id }

    fun byId(id: String?): MissionDefinition? = id?.let { byIdMap[it] }

    val itsScenarios: List<MissionDefinition> = missions.filter { it.group == MissionGroup.ITS_SCENARIO }
    val directActionScenarios: List<MissionDefinition> = missions.filter { it.group == MissionGroup.DIRECT_ACTION }
}

private val SPECIALIST_SKILL_NAMES = setOf(
    "hacker",
    "doctor",
    "engineer",
    "forward observer",
    "paramedic",
    "specialist operative",
    "chain of command"
)

private val OUTBREAK_SPECIALIST_SKILL_NAMES = setOf(
    "doctor",
    "paramedic",
    "specialist operative"
)

/**
 * Returns all troopers in [roster] that fulfill a given [MissionUnitRole],
 * sorted active first, then by combat group.
 */
fun matchingUnitsForMissionRole(
    role: MissionUnitRole,
    roster: ArmyRoster?,
    catalog: ArmyCatalog?
): List<MatchingRosterUnit> {
    if (roster == null || roster.units.isEmpty()) return emptyList()

    return roster.units.mapNotNull { unit ->
        val entry = catalog?.unit(unit.member)
        val displayName = rosterUnitOptionLabel(unit, entry)
        val reasons = mutableListOf<String>()

        fun skillNamesWithExtras(): List<Pair<String, List<String>>> {
            val e = entry ?: return emptyList()
            val cat = catalog ?: return emptyList()
            return e.skillIds.mapNotNull { id ->
                val name = cat.skills[id]?.name ?: return@mapNotNull null
                name to cat.skillExtras(e, id)
            }
        }

        when (role) {
            MissionUnitRole.SPECIALIST_TROOPS -> {
                skillNamesWithExtras().forEach { (name, extras) ->
                    val lower = name.lowercase()
                    if (lower in SPECIALIST_SKILL_NAMES) {
                        val isNonSpecialist = lower == "chain of command" &&
                            extras.any { it.contains("non specialist", ignoreCase = true) }
                        if (!isNonSpecialist && name !in reasons) {
                            reasons.add(name)
                        }
                    }
                }
            }
            MissionUnitRole.DOCTOR_PARAMEDIC -> {
                skillNamesWithExtras().forEach { (name, _) ->
                    val lower = name.lowercase()
                    if ((lower == "doctor" || lower == "paramedic") && name !in reasons) {
                        reasons.add(name)
                    }
                }
            }
            MissionUnitRole.OUTBREAK_SPECIALIST -> {
                skillNamesWithExtras().forEach { (name, _) ->
                    if (name.lowercase() in OUTBREAK_SPECIALIST_SKILL_NAMES && name !in reasons) {
                        reasons.add(name)
                    }
                }
            }
            MissionUnitRole.HACKER -> {
                skillNamesWithExtras().forEach { (name, _) ->
                    if (name.equals("Hacker", ignoreCase = true) && name !in reasons) {
                        reasons.add(name)
                    }
                }
            }
            MissionUnitRole.ENGINEER_HACKER_DEACTIVATOR -> {
                skillNamesWithExtras().forEach { (name, _) ->
                    if ((name.equals("Engineer", ignoreCase = true) || name.equals("Hacker", ignoreCase = true)) &&
                        name !in reasons
                    ) {
                        reasons.add(name)
                    }
                }
                if (entry != null) {
                    entry.equipIds.forEach { id ->
                        val name = catalog.equips[id]?.name ?: return@forEach
                        if (name.equals("Deactivator", ignoreCase = true) && name !in reasons) {
                            reasons.add(name)
                        }
                    }
                }
            }
            MissionUnitRole.ENGINEER_OR_DCHARGES -> {
                skillNamesWithExtras().forEach { (name, _) ->
                    if (name.equals("Engineer", ignoreCase = true) && name !in reasons) {
                        reasons.add(name)
                    }
                }
                if (entry != null) {
                    entry.weaponIds.forEach { weaponId ->
                        val profiles = catalog.weapons[weaponId].orEmpty()
                        val weaponName = profiles.firstOrNull()?.name ?: return@forEach
                        if (weaponName.equals("D-Charges", ignoreCase = true)) {
                            if ("D-Charges" !in reasons) reasons.add("D-Charges")
                        } else if (profiles.any { p ->
                                isCcWeapon(p) &&
                                    p.properties.any { it.equals("Anti-materiel", ignoreCase = true) }
                            }
                        ) {
                            val tag = "$weaponName (Anti-materiel CC)"
                            if (tag !in reasons) reasons.add(tag)
                        }
                    }
                }
            }
            MissionUnitRole.BOOTY -> {
                skillNamesWithExtras().forEach { (name, _) ->
                    if (name.equals("Booty", ignoreCase = true) && name !in reasons) {
                        reasons.add(name)
                    }
                }
            }
            MissionUnitRole.LIEUTENANT -> {
                if (unit.isLieutenant) {
                    reasons.add("Lieutenant")
                } else {
                    skillNamesWithExtras().forEach { (name, _) ->
                        if (name.equals("Lieutenant", ignoreCase = true) && name !in reasons) {
                            reasons.add(name)
                        }
                    }
                }
            }
            MissionUnitRole.KEY_OPS_ELIGIBLE -> {
                // Regular (not Irregular), not REM and not VH.
                val isRegular = unit.orders.regular > 0 && unit.orders.irregular == 0
                val typeUpper = entry?.typeName?.uppercase().orEmpty()
                if (isRegular && typeUpper != "REM" && typeUpper != "VH") {
                    if (typeUpper.isNotEmpty()) reasons.add(typeUpper)
                    else reasons.add("Regular")
                }
            }
            MissionUnitRole.BAGGAGE -> {
                if (entry != null) {
                    entry.equipIds.forEach { id ->
                        val name = catalog.equips[id]?.name ?: return@forEach
                        if (name.equals("Baggage", ignoreCase = true) && name !in reasons) {
                            reasons.add(name)
                        }
                    }
                    skillNamesWithExtras().forEach { (name, _) ->
                        if (name.equals("Baggage", ignoreCase = true) && name !in reasons) {
                            reasons.add(name)
                        }
                    }
                }
            }
        }

        if (reasons.isEmpty()) {
            null
        } else {
            MatchingRosterUnit(
                unit = unit,
                displayName = displayName,
                groupIndex = unit.groupIndex,
                matchedBy = reasons,
                isActive = unit.isActive
            )
        }
    }.sortedWith(compareByDescending<MatchingRosterUnit> { it.isActive }.thenBy { it.groupIndex }.thenBy { it.unit.id })
}

/** Effective unit roles for [mission], taking into account a locked choice (if any). */
fun effectiveRolesForMission(
    mission: MissionDefinition,
    lockedChoiceId: String?
): List<MissionUnitRole> {
    val lockedChoice = mission.choices.firstOrNull { it.id == lockedChoiceId }
    val choiceRoles = if (lockedChoice != null) {
        lockedChoice.extraRoles
    } else {
        mission.choices.flatMap { it.extraRoles }
    }
    return (mission.roles + choiceRoles).distinct()
}

data class MissionRosterEvaluation(
    val savedArmy: SavedArmy,
    val roleCounts: List<Pair<MissionUnitRole, Int>>,
    val classifiedCoverage: Int,
    val usesClassifieds: Boolean,
    val decodedSuccessfully: Boolean
) {
    val rolesCovered: Int get() = roleCounts.count { it.second > 0 }
    val totalRoleMatches: Int get() = roleCounts.sumOf { it.second }
    val fitScore: Int
        get() = rolesCovered * 100 + totalRoleMatches * 10 + (if (usesClassifieds) classifiedCoverage else 0)
}

fun evaluateRosterForMission(
    savedArmy: SavedArmy,
    roster: ArmyRoster?,
    mission: MissionDefinition,
    lockedChoiceId: String?,
    catalog: ArmyCatalog?
): MissionRosterEvaluation {
    val roles = effectiveRolesForMission(mission, lockedChoiceId)
    val usesClassifieds = mission.classifiedSelectionMode != MissionSelectionMode.NO_CLASSIFIEDS
    if (roster == null) {
        return MissionRosterEvaluation(
            savedArmy = savedArmy,
            roleCounts = roles.map { it to 0 },
            classifiedCoverage = 0,
            usesClassifieds = usesClassifieds,
            decodedSuccessfully = false
        )
    }
    val roleCounts = roles.map { role ->
        role to matchingUnitsForMissionRole(role, roster, catalog).size
    }
    val classifiedCoverage = if (usesClassifieds) {
        ClassifiedDeck.cards.count { card ->
            matchingUnitsForCard(card, roster, catalog).isNotEmpty()
        }
    } else {
        0
    }
    return MissionRosterEvaluation(
        savedArmy = savedArmy,
        roleCounts = roleCounts,
        classifiedCoverage = classifiedCoverage,
        usesClassifieds = usesClassifieds,
        decodedSuccessfully = true
    )
}

/**
 * Evaluates and ranks [savedArmies] from best-fitting to least-fitting for [mission].
 */
fun rankSavedArmiesForMission(
    savedArmies: List<SavedArmy>,
    mission: MissionDefinition,
    lockedChoiceId: String?,
    catalog: ArmyCatalog?,
    rosterLookup: (SavedArmy) -> ArmyRoster?
): List<MissionRosterEvaluation> {
    return savedArmies.map { army ->
        evaluateRosterForMission(
            savedArmy = army,
            roster = rosterLookup(army),
            mission = mission,
            lockedChoiceId = lockedChoiceId,
            catalog = catalog
        )
    }.sortedWith(
        compareByDescending<MissionRosterEvaluation> { it.decodedSuccessfully }
            .thenByDescending { it.rolesCovered }
            .thenByDescending { it.totalRoleMatches }
            .thenByDescending { if (it.usesClassifieds) it.classifiedCoverage else 0 }
            .thenByDescending { it.savedArmy.savedAt }
    )
}

internal fun missionStateToJson(state: MissionSessionState): JSONObject {
    val json = JSONObject()
    state.selectedMissionId?.let { json.put("selectedMissionId", it) }
    if (state.lockedChoices.isNotEmpty()) {
        val choicesObj = JSONObject()
        state.lockedChoices.forEach { (k, v) -> choicesObj.put(k, v) }
        json.put("lockedChoices", choicesObj)
    }
    return json
}

internal fun missionStateFromJson(json: JSONObject?): MissionSessionState {
    if (json == null) return MissionSessionState()
    val missionId = json.optString("selectedMissionId")
        .takeIf { it.isNotBlank() && it != "null" }
    val choices = mutableMapOf<String, String>()
    val choicesObj = json.optJSONObject("lockedChoices")
    if (choicesObj != null) {
        val keys = choicesObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = choicesObj.optString(k)
            if (k.isNotBlank() && v.isNotBlank()) {
                choices[k] = v
            }
        }
    }
    return MissionSessionState(
        selectedMissionId = missionId,
        lockedChoices = choices
    )
}
