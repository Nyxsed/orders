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
        "Doctor / Paramedic (+1SD to scenario WIP Rolls)",
        "Doctor / Paramedic (+1SD к сценарным броскам WIP)"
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
        "Key Ops eligible (Regular Model on table at end of Deployment, not REM/VH; not Hidden/Marker)",
        "Подходят на Key Ops (Regular-модель на столе в конце деплоя, не REM/VH; не Hidden/Marker)"
    ),
    BAGGAGE(
        "Baggage (+20 pts for Dominance / up to 2 carried items)",
        "Baggage (+20 очк. к доминации / до 2 переносимых предметов)"
    ),
    FORWARD_OBSERVER(
        "Forward Observer (+3 & 2 WIP Rolls to Extract Supply Box)",
        "Forward Observer (+3 и 2 броска WIP на извлечение Supply Box)"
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
    val officialUrl: String,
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

private const val OFFICIAL_MISSION_BASE = "https://experience.corvusbelli.com/en/game-content/"

private const val SPECIALIST_RULE_EN =
    "Specialist Troops: Hackers, Doctors, Engineers, Forward Observers, Paramedics, Chain of Command (not Non-Specialist) and Specialist Operative. Hackers, Doctors and Engineers cannot use Repeaters or Peripheral (Servant) Models for scenario Skills."
private const val SPECIALIST_RULE_RU =
    "Специалисты: Hacker, Doctor, Engineer, Forward Observer, Paramedic, Chain of Command (кроме Non-Specialist) и Specialist Operative. Hacker, Doctor и Engineer не могут использовать Repeaters и Peripheral (Servant) для сценарных навыков."

private const val OPERATIONAL_LEARNING_EN =
    "Operational Learning: after a failed scenario WIP roll, the same Specialist in consecutive Orders on the same Skill and target gets +3 on the 2nd roll and +3 & +1SD on the 3rd+ rolls. Sequence resets on success, a different Skill/target, or an Order spent on another Trooper; only one sequence per Trooper and Skill."
private const val OPERATIONAL_LEARNING_RU =
    "Operational Learning: после проваленного сценарного броска WIP тот же специалист в последовательных приказах по тому же навыку и цели получает +3 на 2-й бросок и +3 и +1SD на 3-й и далее. Серия сбрасывается при успехе, смене навыка/цели или приказе другому бойцу; одновременно ведётся только одна серия на бойца и навык."

private const val DOMINATE_ZO_RULE_EN =
    "Dominate ZO: a Zone of Operations is dominated by the player with more Victory Points inside it. Only Troopers represented by Models or Markers (Camouflaged, Shasvastii-Embryo...), Proxies and Peripheral Troops count; Null troopers, weapons/equipment tokens and fake Holoechoes do not. A Trooper is inside a ZO if more than half its base is inside. Shasvastii count while Unconscious or non-Null; Baggage inside the ZO adds +20 VP while non-Null."
private const val DOMINATE_ZO_RULE_RU =
    "Доминация ZO: зону операций доминирует игрок с большим числом VP внутри неё. Учитываются только бойцы в виде моделей или маркеров (Camouflaged, Shasvastii-Embryo...), а также Proxies и Peripherals; бойцы в Null, жетоны оружия/снаряжения и фальшивые Holoechoes не считаются. Боец внутри ZO, если более половины его базы внутри неё. Shasvastii считаются в Unconscious или любом не-Null состоянии; Baggage внутри ZO даёт +20 VP, пока боец не в Null."

object MissionCatalog {
    /** All 20 official Infinity N5 ITS Season 17 scenarios (15 ITS + 5 Direct Action). */
    val missions: List<MissionDefinition> = listOf(
        MissionDefinition(
            id = "akial_interference",
            officialUrl = OFFICIAL_MISSION_BASE + "11a4927a-4056-4515-8dc6-d9500ba61be5",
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
                "Round 1: each player draws 2 cards, keeps 1 Private (2 OP, secret) and 1 Common (1 OP, public); both Commons are revealed simultaneously.",
                "Rounds 2–3: discard unaccomplished Commons; accomplished Commons are set aside for scoring; each player draws 2 and keeps 1 new Common.",
                "Signal Redundancy: if both revealed Commons have the same name, the first player draws an extra Common Classified.",
                "Private Classified is private information; it cannot be used to Emit Akial Interference and cannot be cancelled by it.",
                "Common Classifieds checked 'during the game' or 'at the end of the game' may be accomplished at the end of any Player Turn; if both players accomplish the same Common in the same Round, both count it. A Common can only be accomplished after it is drawn; shuffle the discard pile if the deck runs out.",
                "4 HVTs per player; each HVT is removed after being used once to accomplish a Classified Objective.",
                "Only accomplished Common Classifieds count for the final score and can be used for Emit Akial Interference.",
                "Secure HVT and Secure Treasure are not used.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Раунд 1: каждый тянет 2 карты — 1 Приватная (2 OP, тайная) и 1 Общая (1 OP, открытая); обе Общие открываются одновременно.",
                "Раунды 2–3: невыполненные Общие сбрасываются, выполненные откладываются для подсчёта; каждый тянет 2 и оставляет 1 новую Общую.",
                "Signal Redundancy: если у обеих открытых Общих одинаковое название, первый игрок тянет дополнительную Общую карту.",
                "Приватная карта — тайная информация; её нельзя использовать для Emit Akial Interference и нельзя отменить этим навыком.",
                "Общие карты с проверкой «в течение игры» или «в конце игры» можно выполнить в конце любого хода игрока; если оба игрока выполнили одну Общую в одном раунде, она засчитывается обоим. Общую можно выполнить только после её вытягивания; если колода закончилась, перемешайте сброс.",
                "По 4 HVT на игрока; каждый HVT убирается после однократного использования для выполнения карты Classified.",
                "Для финального счёта и Emit Akial Interference учитываются только выполненные Общие Classified.",
                "Secure HVT и Secure Treasure не используются.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Emit Akial Interference",
                    requirementsEn = "Specialist Troop in Silhouette contact with Akial Antenna; you have an accomplished Common Classified with one of the required symbols; each Common card can be chosen only once for this Skill; each Specialist can Emit only once per Game Round.",
                    requirementsRu = "Специалист в контакте с антенной Akial; у вас есть выполненная Общая Classified с одним из нужных символов; каждая Общая карта выбирается для навыка только один раз; каждый специалист может применять Emit раз за раунд.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on fail): cancel an enemy-accomplished Common Classified sharing a symbol with one of your accomplished Commons (spending that Common card's use). The enemy no longer has it accomplished; if neither player has it accomplished, discard it.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): отменить выполненную врагом Общую Classified с тем же символом, что у вашей выполненной Общей (эта карта расходуется). Враг больше не считается её выполнившим; если её не выполнил никто, сбросьте её.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "Filter the Signal",
                    requirementsEn = "Specialist Troop in Silhouette contact with Akial Antenna.",
                    requirementsRu = "Специалист в контакте с антенной Akial.",
                    effectsEn = "Short Skill (no Roll): choose a current Common Classified. If any player has accomplished it, set it aside with accomplished cards; if neither has, discard it. Draw a replacement Common from your deck.",
                    effectsRu = "Short Skill (без броска): выбрать текущую Общую Classified. Если кто-то её выполнил — отложить к выполненным; если никто — сбросить. Взять новую Общую карту из своей колоды.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "41bebca7-aed2-49b5-bc7d-c57e91476539",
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
                "Before Deployment, in Initiative order, place 3 Circular Template Areas of Interest (all are Zones of Operations): the first player places 1 regular Area of Interest and the Special Area (announcing it), then the second player places 1 regular Area of Interest. Templates must fit on a surface, be completely outside all Deployment Zones and not overlap another Area of Interest.",
                "Communication Antenna: a Specialist in Silhouette contact activates it with a Short Skill, without a Roll. If an enemy Hacker is inside any Area of Interest, one can declare an ARO to oppose it, turning it into a Face to Face WIP Roll. Repeatable on failure; the opponent can reactivate the Antenna to flip it.",
                "INTELCOM Card (Support and Control): after choosing the first Classified Objective and before the game, privately declare whether that card is your Classified Objective or your INTELCOM Card (roll off; higher roll announces first). At the end of the last Round, in Initiative order, you may add the card's numeric value to your VP in a ZO of your choice where you have at least one Trooper in a non-Null State. The card's mission and value stay private either way.",
                DOMINATE_ZO_RULE_EN,
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "До деплоя, в порядке инициативы, выставьте 3 круглых шаблона Areas of Interest (все — зоны операций): первый игрок ставит 1 обычную зону + Особую (объявив, что она Особая), затем второй — 1 обычную. Шаблоны должны помещаться на поверхности, целиком быть вне зон деплоя и не перекрывать друг друга.",
                "Центральная антенна: специалист в контакте силуэтов активирует её Short Skill без броска. Если любой вражеский Hacker находится внутри какой-либо Area of Interest, он может объявить ARO, и это станет Face to Face броском WIP. При провале можно повторять; противник может переактивировать антенну, перехватив её.",
                "INTELCOM Card (Support and Control): после выбора первой карты Classified и до игры тайно объявите, будет ли эта карта вашей Classified Objective или INTELCOM Card (бросок кубика; больший результат объявляет первым). В конце последнего раунда, в порядке инициативы, можно добавить числовое значение карты к VP в любой ZO, где у вас есть хотя бы один боец не в Null. Содержимое карты и её значение остаются тайными в любом случае.",
                DOMINATE_ZO_RULE_RU,
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Central Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Central Antenna.",
                    requirementsRu = "Специалист в контакте с центральной антенной.",
                    effectsEn = "Short Skill (no Roll): activate the Antenna. If an enemy Hacker is inside any Area of Interest and declares ARO, this is a Face to Face WIP Roll instead. Repeatable on failure; the opponent can reactivate it to flip control.",
                    effectsRu = "Short Skill (без броска): активировать антенну. Если вражеский Hacker внутри Area of Interest объявит ARO, это Face to Face бросок WIP. При провале можно повторять; противник может переактивировать антенну, перехватив контроль.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "6ddda242-17c9-41ad-b432-5ef1c665fd7e",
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
            deploymentEn = "16\" opposite Deployment Zones (48×48\"). Exclusion Zone 4\" on each side of the centerline (2\" at 150 pts) blocks AD / Superior Deployment. 2 Consoles on the centerline: 12\" from table edges at 300–400 pts, 8\" at 200–250 pts, 6\" at 150 pts.",
            deploymentRu = "Зоны деплоя 16\" напротив (48×48\"). Зона исключения по 4\" в обе стороны от центра (2\" в играх на 150 очк.) блокирует AD / Superior Deployment. 2 консоли на центральной линии: в 12\" от краёв стола при 300–400 очк., в 8\" при 200–250, в 6\" при 150.",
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
                "Tracking Beacon: a Specialist in Silhouette contact can relocate it up to 4\" (Short Skill, no Roll, once per Round per Specialist). Its final position must be fully supported (not a vertical surface) and reachable by a path the 40 mm Token can pass; place it at the conclusion of the Order.",
                "Control: at the end of each Game Round, the Tracking Beacon or a Console is Controlled by the only player with at least one Trooper (as a Model, not a Marker) in Silhouette contact with it; enemy Troopers in contact prevent Control, and Null Models do not count.",
                "Activate Console: Specialist in Silhouette contact makes a repeatable Normal WIP Roll; each Specialist can only succeed once per Round. The Tracking Beacon cannot be in Silhouette contact with any Trooper. On success choose Nudge (Beacon up to 2\") or Magnetize (Beacon up to 6\" directly toward table center, never beyond it).",
                "No Quarter: Retreat! rules are not applied. The game ends automatically at the end of Round 3.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Маяк (Tracking Beacon): специалист в контакте силуэтов может сдвинуть его до 4\" (Short Skill, без броска, 1 раз за раунд на специалиста). Итоговая позиция должна быть полностью на поверхности (не вертикальной), к ней должен существовать проходимый для 40-мм жетона путь; маяк ставится в конце приказа.",
                "Контроль: в конце каждого раунда маяк или консоль контролирует единственный игрок, у которого есть хотя бы один боец (модель, не маркер) в контакте силуэтов с объектом; вражеские бойцы в контакте отменяют контроль, модели в Null не считаются.",
                "Активация консоли: специалист в контакте силуэтов делает повторяемый Normal WIP Roll; каждый специалист может успешно активировать консоль только 1 раз за раунд. Маяк не должен быть в контакте силуэтов ни с одним бойцом. При успехе выберите Nudge (маяк до 2\") или Magnetize (до 6\" прямо к центру стола, но не дальше центра).",
                "No Quarter: правила Retreat! не применяются. Игра автоматически заканчивается в конце 3-го раунда.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Relocate the Tracking Beacon",
                    requirementsEn = "Specialist Troop in Silhouette contact with Beacon (once per Round per Specialist).",
                    requirementsRu = "Специалист в контакте с маяком (1 раз за раунд на специалиста).",
                    effectsEn = "Short Skill (no Roll): move Beacon up to 4\" (fully supported, reachable path; final position at end of Order).",
                    effectsRu = "Short Skill (без броска): переместить маяк до 4\" (на опоре, с проходимым путём; итоговая позиция в конце приказа).",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "Activate Console",
                    requirementsEn = "Specialist Troop in Silhouette contact with Console; the Tracking Beacon cannot be in Silhouette contact with any Trooper; once successfully per Round per Specialist.",
                    requirementsRu = "Специалист в контакте с консолью; маяк не должен быть в контакте силуэтов ни с одним бойцом; успешно — 1 раз за раунд на специалиста.",
                    effectsEn = "Normal WIP Roll (repeatable on fail): Nudge (≤2\") or Magnetize (≤6\" toward table center, not past it).",
                    effectsRu = "Normal WIP Roll (повторяемый при провале): Nudge (≤2\") или Magnetize (≤6\" к центру стола, но не дальше него).",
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
            officialUrl = OFFICIAL_MISSION_BASE + "3af94308-817e-457c-85fc-9734f800d252",
            name = "Corporate Appropriation",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 2,
            pointsPerClassified = 1,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "Standard (1 HVT)",
            hvtsRu = "Стандарт (1 HVT)",
            summaryEn = "Capture the enemy Prototype or destroy your own, and loot Panoplies.",
            summaryRu = "Захватите вражеский прототип или уничтожьте свой, а также собирайте снаряжение из Panoply.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). Exclusion Zone 4\" each side of centerline (2\" at 150 pts) blocks AD / Superior Deployment.",
            deploymentRu = "Зоны деплоя 12\" напротив (48×48\"). Зона исключения по 4\" в обе стороны от центра (2\" в играх на 150 очк.) блокирует AD / Superior Deployment.",
            objectivesEn = listOf(
                "End of game: Enemy Prototype Captured — 2 OP.",
                "End of game: Enemy Prototype Captured in your Deployment Zone — +1 OP.",
                "End of game: your Prototype is not Captured by the enemy — 1 OP (only if your Prototype has not been Destroyed).",
                "End of game: your Prototype is Destroyed — 3 OP.",
                "End of game: acquired more weapons or items from Panoplies than adversary — 1 OP.",
                "Classified Objectives (2 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: вражеский прототип захвачен — 2 OP.",
                "В конце игры: вражеский прототип захвачен в вашей зоне деплоя — +1 OP.",
                "В конце игры: ваш прототип не захвачен врагом — 1 OP (только если ваш прототип не уничтожен).",
                "В конце игры: ваш прототип уничтожен — 3 OP.",
                "В конце игры: получено больше оружия или предметов из Panoply, чем у противника — 1 OP.",
                "Карты Classified (2 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "Prototype profile: ARM 6, BTS 6, STR 3; Fixed CC Roll 8, GizmoKit (PH 9). Before Deployment, the second player decides which Prototype belongs to which player; Prototypes stand on the centerline 12\" from the edges (8\" at 200/250 pts, 6\" at 150 pts).",
                "Automated Defense System: any CC Attack against a Prototype triggers a CC reaction automatically rolling 8; it is always a Face to Face Roll and the attacker cannot apply positive MODs to CC. If the 8 succeeds, the attacker suffers a Stun hit (BTS, PS 5; Immunity BTS/Enhanced ignored). Only Anti-materiel CC attacks or D-Charges can damage a Prototype (Destroyed at damage ≥ STR 3); Engineer or GizmoKit can target it. No Attacks against Prototypes in Round 1, except Pick Up Prototype.",
                "Prototype carrying: pick up requires Silhouette contact with an allied Trooper in Normal State carrying an Enemy Prototype, or with an unaccompanied Enemy Prototype Token. Carrier cannot declare Move as the second Basic Short Skill (Baggage is the exception); only Models (not Markers) can carry; the Token stays on the table and in Silhouette contact with the carrier; if the carrier enters or is in any Null State, they drop it; Tokens do not block movement or LoF.",
                "Captured Enemy Prototype: at game end, a Model (not a Marker) carries it, is not in Null State and is not in Silhouette contact with any enemy Model.",
                "Panoplies: in the middle of each DZ front edge. Any Trooper in Silhouette contact spends a Short Skill for a Normal WIP Roll (Booty auto-passes) to gain D-Charges or roll on the Panoply Chart; if a duplicate item is rolled, re-roll on the chart. After one success that Trooper cannot use that Panoply again. A Trooper in contact may also spend a Short Skill to cancel their Unloaded State.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Профиль прототипа: ARM 6, BTS 6, STR 3; фикс. CC 8, GizmoKit (PH 9). До деплоя второй игрок решает, какой прототип кому принадлежит; прототипы стоят на центральной линии в 12\" от краёв (8\" при 200/250 очк., 6\" при 150).",
                "Automated Defense System: любая CC-атака по прототипу вызывает автоматический CC-ответ броском 8; это всегда Face to Face бросок, и атакующий не может применять положительные моды к CC. Если 8 успешен, атакующий получает Stun (BTS, PS 5; Immunity BTS/Enhanced не действует). Повредить прототип можно только CC-оружием с Anti-materiel или D-Charges (уничтожается при уроне ≥ STR 3); целью также могут быть Engineer или GizmoKit. В 1-м раунде атаковать прототипы нельзя, кроме Pick Up Prototype.",
                "Переноска прототипа: подобрать можно в контакте силуэтов с союзным бойцом в Normal State, несущим вражеский прототип, или с бесхозным жетоном вражеского прототипа. Носитель не может объявить Move вторым Basic Short Skill (исключение — Baggage); несут только модели, не маркеры; жетон остаётся на столе и в контакте силуэтов с носителем; при входе/нахождении носителя в Null он роняет прототип; жетоны не блокируют движение и LoF.",
                "Захват вражеского прототипа: в конце игры его несёт модель (не маркер), не в Null и не в контакте силуэтов с вражескими моделями.",
                "Panoply: по центру передней границы каждой DZ. Любой боец в контакте силуэтов тратит Short Skill и делает Normal WIP Roll (Booty автоматически успешен), чтобы получить D-Charges или бросить по таблице Panoply; при выпадении уже имеющегося предмета можно перебросить. После первого успеха этот боец больше не может использовать эту Panoply. Боец в контакте также может тратить Short Skill, чтобы снять свой Unloaded State.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Pick Up Prototype",
                    requirementsEn = "Any Trooper in Silhouette contact with an allied Trooper in Normal State carrying an Enemy Prototype, or with an unaccompanied Enemy Prototype Token.",
                    requirementsRu = "Любой боец в контакте силуэтов с союзником в Normal State, несущим вражеский прототип, или с бесхозным жетоном вражеского прототипа.",
                    effectsEn = "Short Skill (no Roll): pick up and carry the Enemy Prototype, following the Common Rules of Prototypes.",
                    effectsRu = "Short Skill (без броска): подобрать и нести вражеский прототип по общим правилам прототипов."
                ),
                MissionSkillInfo(
                    name = "Use Panoplies",
                    requirementsEn = "Any Trooper in Silhouette contact with Panoply.",
                    requirementsRu = "Любой боец в контакте с Panoply.",
                    effectsEn = "Short Skill: Normal WIP Roll (Booty auto-passes) to gain D-Charges or roll on the Panoply Chart (re-roll duplicates). Once a Trooper succeeds, they cannot use that Panoply again.",
                    effectsRu = "Short Skill: Normal WIP Roll (Booty без броска) — получить D-Charges или бросить по таблице Panoply (повтор имеющегося предмета можно перебросить). После успеха боец больше не может использовать эту Panoply.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "5b283069-90e5-4477-b7a5-c424ef30daa4",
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
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). Attacker takes Turn 1. No deployment in Server Room (Defender may spend 1 Command Token before Deployment to deploy up to 65 pts inside). Attacker's Exclusion Zone covers 4\" each side of centerline (2\" at 150 pts) and blocks AD / Superior Deployment.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). Атакующий ходит первым. Деплой в серверной запрещён (Защитник может до деплоя потратить 1 командный токен, чтобы выставить внутри до 65 очк.). Зона исключения Атакующего — по 4\" в обе стороны от центра (2\" при 150 очк.), блокирует AD / Superior Deployment.",
            objectivesEn = listOf(
                "Classified Objective (1 per player) — 1 OP."
            ),
            objectivesRu = listOf(
                "Карта Classified (1 на игрока) — 1 OP."
            ),
            specialRulesEn = listOf(
                "Server Room: central 8×8\" Zone of Operations with walls of infinite height blocking LoF, 4 Wide Gates (open at start) and 1 Data Console in the center holding 1 Data Pack. No deployment inside the Server Room unless the Defender uses the option below.",
                "Before Deployment, Defender may spend 1 Command Token (in addition to Strategic Uses) to either Activate the Server Room Defense System or ignore the Server Room deployment restriction and deploy up to 65 pts inside (no Superior Deployment Skill needed).",
                "Server Room Defense System: 2 Armed Turrets (MOV —, CC 5, BS 10, PH —, WIP 11, ARM 2, BTS 3, STR 1, S 2; 360° Visor, Total Reaction, Combi Rifle, PARA CC -3). While active, they react with BS/CC Attack to any Order by an active enemy Model (not Marker) in LoF or Silhouette contact.",
                "Inhibitor Antenna: in Defender's half next to an outer corner of the Server Room. A Specialist in Silhouette contact can use it (Short Skill): Attacker may Unlock the Data Console; either player may Activate/Deactivate the Defense System; Normal WIP Roll, repeatable on failure.",
                "Data Pack: Attacker Specialist in Silhouette contact with Data Console rolls Normal WIP-6 (or normal WIP if Console is Unlocked), repeatable; on success place a Data Pack Token. The carrier must remain a Model (not Marker); if the carrier enters Dead State, remove the Data Pack Token.",
                "Killing: Troopers entering Dead State, or in Null State at game end, count as Killed; Troopers not deployed as a Model or Marker at game end also count as Killed.",
                "Kill thresholds scale by game size. Attacker: 40/50/65/75/85/100 enemy AP at 150/200/250/300/350/400 pts. Defender: 75/100/125/150/175/200 enemy AP at 150/200/250/300/350/400 pts.",
                "INTELCOM Card (Support and Control): after choosing the first Classified Objective and before the game, privately declare whether that card is your Classified Objective or INTELCOM Card (roll off; higher announces first). At game end in Initiative order, add the card's numeric value to your VP in a ZO of your choice where you have at least one Trooper in a non-Null State. The card's content stays private either way.",
                DOMINATE_ZO_RULE_EN,
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Серверная: центральная зона 8×8\" (ZO) со стенами бесконечной высоты, блокирующими LoF, 4 широкими воротами (открыты в начале игры) и 1 консолью данных в центре с 1 Data Pack. Деплой внутри запрещён, если Защитник не использует опцию ниже.",
                "До деплоя Защитник может потратить 1 командный токен (сверх Strategic Uses), чтобы либо активировать Defense System, либо игнорировать запрет деплоя в серверной и выставить внутри до 65 очк. (без навыка Superior Deployment).",
                "Server Room Defense System: 2 Armed Turrets (MOV —, CC 5, BS 10, PH —, WIP 11, ARM 2, BTS 3, STR 1, S 2; 360° Visor, Total Reaction, Combi Rifle, PARA CC -3). Пока система активна, они отвечают BS/CC Attack на любой приказ активной вражеской модели (не маркера) в LoF или контакте силуэтов.",
                "Inhibitor Antenna: на половине Защитника у внешнего угла серверной. Специалист в контакте силуэтов использует её (Short Skill): Атакующий может разблокировать Data Console; любой игрок может включить/выключить Defense System; Normal WIP Roll, повторяемый при провале.",
                "Data Pack: специалист Атакующего в контакте с Data Console делает Normal WIP-6 (или обычный WIP, если консоль разблокирована), повторяемо; при успехе положите жетон Data Pack. Носитель обязан оставаться моделью (не маркером); если он входит в Dead State, жетон Data Pack убирается.",
                "Killing: бойцы в Dead State или в Null в конце игры считаются убитыми; невыставленные к концу игры модели/маркеры также считаются убитыми.",
                "Пороги убийств зависят от формата. Атакующий: 40/50/65/75/85/100 очк. врага при 150/200/250/300/350/400 очк. Защитник: 75/100/125/150/175/200 очк. врага при 150/200/250/300/350/400 очк.",
                "INTELCOM Card (Support and Control): после выбора первой карты Classified и до игры тайно объявите, будет ли она Classified Objective или INTELCOM Card (бросок кубика; больший объявляет первым). В конце игры в порядке инициативы добавьте числовое значение карты к VP в любой ZO, где у вас есть хотя бы один боец не в Null. Содержимое карты остаётся тайным в любом случае.",
                DOMINATE_ZO_RULE_RU,
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Use Inhibitor Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Inhibitor Antenna.",
                    requirementsRu = "Специалист в контакте с Inhibitor Antenna.",
                    effectsEn = "Short Skill: choose Unlock Data Console (Attacker only) or Activate/Deactivate Server Room Defense System. Normal WIP Roll, repeatable on failure.",
                    effectsRu = "Short Skill: выбрать разблокировку Data Console (только Атакующий) или вкл/выкл Defense System. Normal WIP Roll, повторяемый при провале.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "Extract Data Pack",
                    requirementsEn = "Attacker Specialist Troop in Silhouette contact with Data Console.",
                    requirementsRu = "Специалист Атакующего в контакте с консолью данных.",
                    effectsEn = "Normal WIP-6 Roll (or Normal WIP if Console is Unlocked), repeatable on failure; on success place a Data Pack Token.",
                    effectsRu = "Normal WIP-6 Roll (или обычный WIP, если консоль разблокирована), повторяемый при провале; при успехе положить жетон Data Pack.",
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
                        "Extract the Data Pack from the Data Console — 2 OP.",
                        "The Trooper that Extracted the Data Pack is not Killed at game end — 1 OP.",
                        "At game end, the Trooper that Extracted the Data Pack is in your Deployment Zone and not in Null State — 2 OP.",
                        "End of game: Dominate the Server Room — 2 OP.",
                        "Kill enough enemy Army Points (75 at 300 pts; scales by game size) — 1 OP."
                    ),
                    objectivesRu = listOf(
                        "Разблокировать консоль данных — 1 OP.",
                        "Извлечь Data Pack из консоли данных — 2 OP.",
                        "Боец, извлёкший Data Pack, не убит в конце игры — 1 OP.",
                        "В конце игры боец, извлёкший Data Pack, находится в вашей зоне деплоя и не в Null — 2 OP.",
                        "В конце игры: доминировать серверную — 2 OP.",
                        "Убить достаточно очков врага (75 при 300 очк.; зависит от формата) — 1 OP."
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
                        "Kill the Trooper that Extracted the Data Pack — 2 OP (only if the Attacker Extracted it).",
                        "End of game: Dominate the Server Room — 3 OP.",
                        "Kill enough enemy Army Points (150 at 300 pts; scales by game size) — 2 OP."
                    ),
                    objectivesRu = listOf(
                        "Не дать разблокировать консоль данных — 1 OP.",
                        "Не дать извлечь Data Pack — 3 OP.",
                        "Убить бойца, извлёкшего Data Pack — 2 OP (только если Атакующий его извлёк).",
                        "В конце игры: доминировать серверную — 3 OP.",
                        "Убить достаточно очков врага (150 при 300 очк.; зависит от формата) — 2 OP."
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
            officialUrl = OFFICIAL_MISSION_BASE + "cb03446d-da08-4367-8eb9-9ddf87c8612f",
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
            deploymentEn = "12\" rear DZ + 4\" central-strip DZ inside opponent's half (up to 75 pts in the central strip). Dead Zones between the Deployment Zones are Exclusion Zones. No deployment in Silhouette contact with the Antennas.",
            deploymentRu = "Тыловая зона деплоя 12\" + полоса 4\" на половине противника (до 75 очк. в центральной полосе). Dead Zones между зонами деплоя являются зонами исключения. Нельзя деплоиться в контакте силуэтов с антеннами.",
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
                "Two Dead Zones between the Deployment Zones are both Zones of Operations and Exclusion Zones: AD and Superior Deployment cannot deploy inside them. With the exception of Impersonation, Special Skills with the Superior Deployment Label cannot be used at all in this scenario.",
                "Two Antennas on the centerline: a Specialist in Silhouette contact makes a repeatable Normal WIP Roll to Activate; the opponent can reactivate it to flip control. Player A/B Tokens mark the active Antenna.",
                DOMINATE_ZO_RULE_EN,
                "No HVT and no Classified Deck: the HVT Model, Secure HVT and Classified Deck rules are not applied.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Две Dead Zones между зонами деплоя одновременно являются зонами операций (ZO) и зонами исключения: внутри них нельзя деплоиться через AD и Superior Deployment. Кроме Impersonation, навыки с меткой Superior Deployment в этой миссии вообще не используются.",
                "Две антенны на центральной линии: специалист в контакте силуэтов делает повторяемый Normal WIP Roll для активации; противник может переактивировать антенну, перехватив её. Активная антенна отмечается жетоном игрока.",
                DOMINATE_ZO_RULE_RU,
                "HVT и колода Classified не используются: правила HVT Model, Secure HVT и Classified Deck не применяются.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Antenna.",
                    requirementsRu = "Специалист в контакте с антенной.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): activate the Antenna; the opponent can reactivate it to flip control.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): активировать антенну; противник может переактивировать её и перехватить контроль.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "a49df943-25d1-4038-b23a-6bde7e57c955",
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
                "End of game: have an Active Data-Harvester in each of your Designated Zones while the adversary has none in theirs — 1 OP.",
                "Classified Objectives (2 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: хотя бы один активный Data-Harvester в зоне внутри деплоя врага — 2 OP.",
                "В конце каждого раунда: активный Data-Harvester в любой целевой зоне на половине врага — 1 OP.",
                "В конце игры: у противника нет активных Data-Harvester в его целевых зонах — 2 OP.",
                "В конце игры: активный Data-Harvester в каждой вашей Designated Zone, при этом у противника в его зонах ни одного — 1 OP.",
                "Карты Classified (2 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "3 Tech-Coffins on the centerline (center and 4\" from left/right edges). Each Tech-Coffin contains 2 Inactive Data-Harvesters.",
                "Before Deployment, each player places 2 Circular Template Designated Zones: one totally inside the enemy Deployment Zone and one outside it but totally inside the enemy half. Templates must fit on a surface. The player who kept Deployment places first.",
                "Common rules: each Model carries max 1 Data-Harvester (Baggage models up to 2); only Models (not Markers) can carry; the Token stays on the table and in Silhouette contact with the carrier; if the carrier enters or is in Null State, they drop it; Tokens do not block movement or LoF. Place an Inactive Data-Harvester totally inside your Designated Zone as a Short Skill, no Roll, to make it Active.",
                "Extract: only Specialist Troops in base contact with a Tech-Coffin make a repeatable Normal WIP Roll; on success place the Data-Harvester Token beside the Trooper. Remove the Tech-Coffin after both are extracted. Pick Up: any Trooper in Silhouette contact with an allied Trooper in Normal State carrying an Inactive Data-Harvester, or with an unclaimed Inactive token, as a Short Skill without a Roll. Neutralize: only Engineer, Hacker or Deactivator in base contact with an Active Data-Harvester makes a repeatable Normal WIP Roll; on success remove it from the table.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "3 Tech-Coffin на центральной линии (в центре и в 4\" от левого/правого краёв). В каждом Tech-Coffin по 2 неактивных Data-Harvester.",
                "До деплоя каждый игрок выставляет 2 круглых шаблона Designated Zones: 1 целиком внутри зоны деплоя врага и 1 вне неё, но целиком на половине врага. Шаблоны должны помещаться на поверхности. Первым ставит игрок, оставивший себе деплой.",
                "Общие правила: модель несёт максимум 1 Data-Harvester (с Baggage — до 2); несут только модели, не маркеры; жетон остаётся на столе в контакте силуэтов с носителем; при входе/нахождении носителя в Null он роняет жетон; жетоны не блокируют движение и LoF. Выложить неактивный Data-Harvester целиком в свою Designated Zone — Short Skill без броска, после чего он становится Active.",
                "Extract: только Specialist Troops в базовом контакте с Tech-Coffin делают повторяемый Normal WIP Roll; при успехе жетон кладётся рядом с бойцом. Когда оба извлечены, Tech-Coffin убирается. Pick Up: любой боец в контакте силуэтов с союзником в Normal State с неактивным Data-Harvester или с бесхозным неактивным жетоном — Short Skill без броска. Neutralize: только Engineer, Hacker или Deactivator в базовом контакте с активным Data-Harvester делает повторяемый Normal WIP Roll; при успехе жетон убирается со стола.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "EXTRACT DATA-HARVESTER",
                    requirementsEn = "Only Specialist Troops in base contact with a Tech-Coffin.",
                    requirementsRu = "Только Specialist Troops в базовом контакте с Tech-Coffin.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): extract 1 Inactive Data-Harvester and place its Token beside the Trooper. Remove Tech-Coffin when both are extracted.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): извлечь 1 неактивный Data-Harvester и положить жетон рядом с бойцом. Когда оба извлечены, Tech-Coffin убирается.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "PICK UP DATA-HARVESTER",
                    requirementsEn = "Any Trooper in Silhouette contact with an allied Trooper in Normal State carrying an Inactive Data-Harvester, or with an unclaimed Inactive Data-Harvester.",
                    requirementsRu = "Любой боец в контакте силуэтов с союзником в Normal State, несущим неактивный Data-Harvester, или с бесхозным неактивным Data-Harvester.",
                    effectsEn = "Short Skill (no Roll): pick up the Inactive Data-Harvester (max 1 per Model; Baggage models up to 2).",
                    effectsRu = "Short Skill (без броска): подобрать неактивный Data-Harvester (макс. 1 на модель; с Baggage — до 2).",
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
            officialUrl = OFFICIAL_MISSION_BASE + "618d6b75-5763-4a60-9cc5-08673586fae0",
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
            deploymentEn = "Opposite Deployment Zones. Exclusion Zone 4\" each side of centerline (2\" at 150 pts) blocks AD / Superior Deployment.",
            deploymentRu = "Противоположные зоны деплоя. Зона исключения по 4\" в обе стороны от центра (2\" при 150 очк.) блокирует AD / Superior Deployment.",
            objectivesEn = listOf(
                "Secondary Objective: Kill more Army Points than the adversary — 2 OP.",
                "Classified Objective (1 per player) — 2 OP."
            ),
            objectivesRu = listOf(
                "Второстепенная цель: убить вражеских моделей на большее число очков — 2 OP.",
                "Карта Classified (1 на игрока) — 2 OP."
            ),
            specialRulesEn = listOf(
                "At the moment the players choose Deployment (before the game), the player who chose Deployment picks 1 of the 3 Main Objective sets (Encryption, Sabotage or Secure Vector); the opponent then picks 1 of the remaining 2.",
                "3 Antennas on the centerline. Profile: ARM 5, BTS 5, STR 3, Fixed CC Roll 8 (Stun PS 5, ignores Immunity BTS/Enhanced), GizmoKit PH 9. Only the Sabotage player can target Antennas as Objectives.",
                "Automated Defense System: any CC Attack against an Antenna triggers an automatic CC reaction roll of 8 (always Face to Face; no positive MODs to the attacker's CC). If the 8 succeeds, the attacker suffers a Stun hit (BTS, PS 5; Immunity BTS/Enhanced ignored).",
                "Damage: only Anti-materiel CC weapons or D-Charges can damage an Antenna; it is Destroyed at damage ≥ STR 3. Only one Antenna can be Destroyed per turn; damage to another Antenna in that turn does not apply. Engineer or GizmoKit can target an Antenna. A Destroyed Activated Antenna still counts as Activated; Hackers can use ACTIVATE ANTENNA (DESTROYED) while totally inside the Zone of Influence of a Destroyed Antenna (repeatable Normal WIP-3).",
                "3 Zones of Influence (Circular Templates centered on each Antenna) are Zones of Operations.",
                "Killing: Troopers entering Dead State, or in Null State at game end, count as Killed; Troopers not deployed as a Model or Marker at game end also count as Killed.",
                DOMINATE_ZO_RULE_EN,
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "В момент выбора деплоя (до игры) игрок, выбравший сторону деплоя, первым выбирает 1 из 3 наборов основных целей (Encryption, Sabotage или Secure Vector); противник выбирает 1 из оставшихся 2.",
                "3 антенны на центральной линии. Профиль: ARM 5, BTS 5, STR 3, фикс. CC 8 (Stun PS 5, игнорирует Immunity BTS/Enhanced), GizmoKit PH 9. Целями-объективами антенны может выбирать только игрок с Sabotage.",
                "Automated Defense System: любая CC-атака по антенне вызывает автоматический CC-ответ броском 8 (всегда Face to Face; положительные моды к CC атакующего не применяются). Если 8 успешен, атакующий получает Stun (BTS, PS 5; Immunity BTS/Enhanced не действует).",
                "Повреждения: повредить антенну можно только CC-оружием с Anti-materiel или D-Charges; она уничтожается при уроне ≥ STR 3. За ход можно уничтожить только 1 антенну; урон другой антенне в этот ход не применяется. Целью также могут быть Engineer или GizmoKit. Уничтоженная активированная антенна остаётся активированной; хакеры могут применять ACTIVATE ANTENNA (DESTROYED), находясь целиком внутри Zone of Influence уничтоженной антенны (повторяемый Normal WIP-3).",
                "3 зоны влияния (круглые шаблоны с центром на каждой антенне) являются зонами операций (ZO).",
                "Killing: бойцы в Dead State или в Null в конце игры считаются убитыми; невыставленные к концу игры модели/маркеры также считаются убитыми.",
                DOMINATE_ZO_RULE_RU,
                SPECIALIST_RULE_RU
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
            officialUrl = OFFICIAL_MISSION_BASE + "f191a25d-e4be-4393-b5bf-10ddbda35aeb",
            name = "Evacuation",
            group = MissionGroup.ITS_SCENARIO,
            classifiedCount = 2,
            pointsPerClassified = 2,
            classifiedSelectionMode = MissionSelectionMode.STANDARD_DRAW_2_KEEP_1,
            allowSecureHvt = true,
            hvtsEn = "2 HVTs per player",
            hvtsRu = "По 2 HVT на игрока",
            summaryEn = "Escort Civilians and enemy HVTs via CivEvac to Extraction Consoles.",
            summaryRu = "Эвакуация гражданских и вражеских HVT через CivEvac и консоли эвакуации.",
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). 4 Civilians (2 per half), 6\" from side edges and 16\" from table edge (12\" at 150 pts); 2 Extraction Consoles on centerline 16\" from edges (12\" at 200/250 pts, 8\" at 150 pts). No deployment in Silhouette contact with a Civilian.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). 4 гражданских (по 2 на половину) в 6\" от боковых краёв и 16\" от края стола (12\" при 150 очк.); 2 консоли эвакуации на центральной линии в 16\" от краёв (12\" при 200/250 очк., 8\" при 150). Нельзя деплоиться в контакте силуэтов с гражданским.",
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
                "Civilians: 4 total, 2 in each half; they cannot be placed on or inside scenery and must be in accessible locations. Each player deploys 2 HVTs following the usual HVT rules.",
                "Activate Extraction Console (cannot be declared in Round 1): Specialist in Silhouette contact with an Extraction Console who is CivEvacing a Civilian or an Enemy HVT makes a repeatable Normal WIP Roll. On success, choose one CivEvaced Civilian or Enemy HVT: it is Extracted and removed from the game table.",
                OPERATIONAL_LEARNING_EN,
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Гражданские: всего 4, по 2 на каждой половине; их нельзя ставить на местность или внутрь неё, только в доступных местах. Каждый игрок выставляет 2 HVT по обычным правилам HVT.",
                "Activate Extraction Console (нельзя объявлять в 1-м раунде): специалист в контакте силуэтов с консолью эвакуации, ведущий гражданского или вражеского HVT, делает повторяемый Normal WIP Roll. При успехе выберите одного эвакуируемого гражданского или вражеского HVT: он считается Extracted и убирается со стола.",
                OPERATIONAL_LEARNING_RU,
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Extraction Console",
                    requirementsEn = "Specialist Troop (Round 2+) in Silhouette contact with Extraction Console while CivEvacing a Civilian or enemy HVT.",
                    requirementsRu = "Специалист (со 2-го раунда) в контакте с консолью эвакуации, ведущий гражданского или вражеского HVT.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): choose one CivEvaced Civilian or Enemy HVT and remove it from the table as Extracted.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): выбрать одного гражданского или вражеского HVT и убрать его со стола как Extracted.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "4fdeacaa-ad46-4d37-aa5b-d5284f452653",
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
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). 1 Beacon in the middle of each DZ front edge; 3 Consoles on centerline (center and 12\" from edges at 300–400 pts, 8\" at 200/250, 6\" at 150). No deployment in Silhouette contact with Beacons or Consoles.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). По 1 маяку по центру передней границы каждой DZ; 3 консоли на центральной линии (в центре и в 12\" от краёв при 300–400 очк., 8\" при 200/250, 6\" при 150). Нельзя деплоиться в контакте силуэтов с маяками или консолями.",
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
                "Beacons: 2 Beacons, one belonging to each player, on the middle of each DZ front edge. The Enemy Beacon is the one on the enemy DZ edge.",
                "Pick Up Beacon: player must have an Activated Console. Any Trooper in Silhouette contact with an allied Trooper in Normal State carrying an Enemy Beacon, or with an Enemy Beacon that has no enemy Trooper in non-Null State in contact with it, may pick it up with a Short Skill, no Roll. Common rules: max 1 Beacon per Model (Baggage up to 2); only Models (not Markers) can carry; the Token always stays on the table and in Silhouette contact with the carrier; if the carrier enters or is in Null State, they drop it; Beacons do not block movement or LoF.",
                "Control Enemy Beacon: at the end of each Game Round, controlled by the only player with at least one Trooper (as a Model, not a Marker) in Silhouette contact with it; enemy Troopers in contact prevent Control; Null Models do not count.",
                "Activate Console: Specialist in Silhouette contact makes a repeatable Normal WIP Roll; the opponent can reactivate it to flip control. Player tokens mark the Activated Console.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Маяки: 2 маяка, по одному у каждого игрока, по центру передней границы его DZ. Enemy Beacon — маяк на границе зоны деплоя противника.",
                "Pick Up Beacon: у игрока должна быть активированная консоль. Любой боец в контакте силуэтов с союзником в Normal State, несущим Enemy Beacon, или с Enemy Beacon, с которым нет в контакте вражеских бойцов не в Null, может подобрать его через Short Skill без броска. Общие правила: максимум 1 маяк на модель (с Baggage — до 2); несут только модели, не маркеры; жетон всегда на столе и в контакте силуэтов с носителем; при входе/нахождении носителя в Null он роняет маяк; маяки не блокируют движение и LoF.",
                "Контроль вражеского маяка: в конце каждого раунда его контролирует единственный игрок, у которого есть хотя бы один боец (модель, не маркер) в контакте силуэтов с маяком; вражеские бойцы в контакте отменяют контроль; модели в Null не считаются.",
                "Активация консоли: специалист в контакте силуэтов делает повторяемый Normal WIP Roll; противник может переактивировать консоль и перехватить контроль. Жетон игрока отмечает активированную консоль.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Console",
                    requirementsEn = "Specialist Troop in Silhouette contact with Console.",
                    requirementsRu = "Специалист в контакте с консолью.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): activate the Console; the opponent can reactivate it to flip control. An Activated Console is required to Pick Up an Enemy Beacon.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): активировать консоль; противник может переактивировать её и перехватить контроль. Активированная консоль нужна для Pick Up вражеского маяка.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.BAGGAGE),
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
            officialUrl = OFFICIAL_MISSION_BASE + "91f63013-7db3-4dc9-b2ee-bc2e93a1de14",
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
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). Central 8×8\" Launching Tower (no deployment inside); 2 ID Scanners on centerline 8\" from table edges (4\" at 150 pts).",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). Центральная башня 8×8\" (деплой внутри запрещён); 2 ID Scanner на центральной линии в 8\" от краёв стола (4\" при 150 очк.).",
            objectivesEn = listOf(
                "End of game: Extracted more Army Points than adversary — 2 OP.",
                "End of game: Extracted more Specialist Troops than adversary — 2 OP.",
                "End of game: Killed more Specialist Troops than adversary — 2 OP.",
                "End of game: Killed the same number of Specialist Troops as adversary — 1 OP.",
                "End of game: Dominate the Launching Tower — 1 OP.",
                "Classified Objectives (3 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "В конце игры: эвакуировано больше очков армии, чем у противника — 2 OP.",
                "В конце игры: эвакуировано больше специалистов, чем у противника — 2 OP.",
                "В конце игры: убито больше специалистов врага — 2 OP.",
                "В конце игры: убито столько же специалистов, сколько у врага — 1 OP.",
                "В конце игры: доминация стартовой башни — 1 OP.",
                "Карты Classified (3 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "ID Scanners (2 on centerline): DOWNLOAD ID — Specialist in Silhouette contact, repeatable Normal WIP Roll; on success place an ID Token beside the Trooper. SWAP ID — any Trooper in Silhouette contact with an Allied Trooper carrying an ID Token, Short Skill no Roll; move the Token to the declaring Trooper.",
                "ID Token rules: a Trooper with an ID Token cannot enter or be in any Marker State; a Trooper can have only one ID Token; if a Trooper with an ID Token enters Dead State, remove the ID Token.",
                "Launching Tower: central 8×8\" Zone of Operations with walls of infinite height blocking LoF and 4 Wide Gates (open at start); the ID Checker stands at its center.",
                "Extract Identified Trooper: Trooper with an ID Token in Silhouette contact with the ID Checker spends a Short Skill (no Roll; cannot be declared in a Coordinated Order). Remove the Trooper and its Peripherals inside the Launching Tower; add the removed Troopers' points to your Extracted Army Points (Open Information). They still count for VP even if they entered Null/Dead during that Order. If the current Lieutenant is Extracted, apply Loss of Lieutenant during the next Tactical Phase.",
                "Killing: Troopers entering Dead State, or in Null State at game end, count as Killed; Troopers not deployed as a Model or Marker at game end also count as Killed. Extracted Troopers never count as Killed.",
                "Baggage: each Extracted Trooper with Baggage adds an extra 20 points to your Extracted Army Points (and also gives the usual +20 VP for Dominating a ZO while non-Null).",
                "No Quarter: Retreat! rules are not applied. The game ends automatically at the end of Round 3.",
                DOMINATE_ZO_RULE_EN,
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "ID Scanner (2 на центральной линии): DOWNLOAD ID — специалист в контакте силуэтов делает повторяемый Normal WIP Roll; при успехе положите ID Token рядом с бойцом. SWAP ID — любой боец в контакте силуэтов с союзником с ID Token, Short Skill без броска; передать жетон объявившему бойцу.",
                "Правила ID Token: боец с ID Token не может входить в состояние маркера и находиться в нём; у бойца может быть только один ID Token; если боец с ID Token входит в Dead State, жетон убирается.",
                "Стартовая башня (Launching Tower): центральная зона 8×8\" (ZO) со стенами бесконечной высоты, блокирующими LoF, и 4 широкими воротами (открыты в начале); в центре стоит ID Checker.",
                "Extract Identified Trooper: боец с ID Token в контакте силуэтов с ID Checker тратит Short Skill (без броска; нельзя в Coordinated Order). Уберите бойца и его Peripherals внутри башни; добавьте очки убранных бойцов к вашим Extracted Army Points (открытая информация). Они учитываются для VP, даже если во время этого приказа вошли в Null/Dead. Если извлечён текущий Lieutenant, в следующую тактическую фазу применяется Loss of Lieutenant.",
                "Killing: бойцы в Dead State или в Null в конце игры считаются убитыми; невыставленные к концу игры модели/маркеры также считаются убитыми. Извлечённые (Extracted) бойцы никогда не считаются убитыми.",
                "Baggage: каждый извлечённый боец с Baggage добавляет +20 очков к вашим Extracted Army Points (и по-прежнему даёт +20 VP за доминацию ZO, пока не в Null).",
                "No Quarter: правила Retreat! не применяются. Игра автоматически заканчивается в конце 3-го раунда.",
                DOMINATE_ZO_RULE_RU,
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "DOWNLOAD ID",
                    requirementsEn = "Only Specialist Troops in Silhouette contact with an ID Scanner.",
                    requirementsRu = "Только Specialist Troops в контакте силуэтов с ID Scanner.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): download an ID; on success place an ID Token beside the Trooper.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): скачать ID; при успехе положить ID Token рядом с бойцом.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "SWAP ID",
                    requirementsEn = "Any Trooper in Silhouette contact with an Allied Trooper carrying an ID Token.",
                    requirementsRu = "Любой боец в контакте силуэтов с союзным бойцом, несущим ID Token.",
                    effectsEn = "Short Skill (no Roll): move the ID Token to the Trooper declaring this Skill.",
                    effectsRu = "Short Skill (без броска): передать ID Token объявившему навык бойцу."
                ),
                MissionSkillInfo(
                    name = "EXTRACT IDENTIFIED TROOPER",
                    requirementsEn = "Trooper with an ID Token in Silhouette contact with the ID Checker; cannot be declared in a Coordinated Order.",
                    requirementsRu = "Боец с ID Token в контакте силуэтов с ID Checker; нельзя объявлять в Coordinated Order.",
                    effectsEn = "Short Skill (no Roll): remove the Trooper and its Peripherals inside the Launching Tower; add their points to your Extracted Army Points. Extracted Troopers still count for VP; if the Lieutenant is Extracted, Loss of Lieutenant applies.",
                    effectsRu = "Short Skill (без броска): убрать бойца и его Peripherals внутри башни; добавить их очки к Extracted Army Points. Извлечённые учитываются для VP; если извлечён Lieutenant — применяется Loss of Lieutenant."
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.BAGGAGE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12,
                centerBoxSizeInches = 8,
                markers = listOf(
                    MapMarker(MapMarkerType.CONSOLE, 24f, 24f),
                    MapMarker(MapMarkerType.TECH_COFFIN, 8f, 24f),
                    MapMarker(MapMarkerType.TECH_COFFIN, 40f, 24f)
                )
            )
        ),
        MissionDefinition(
            id = "neutralization",
            officialUrl = OFFICIAL_MISSION_BASE + "27ef9160-bb5e-40b0-92e8-a7271ad38558",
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
            deploymentEn = "Opposite Deployment Zones. Exclusion Zone 4\" each side of centerline blocks AD / Superior Deployment. No deployment inside Neutralization Areas.",
            deploymentRu = "Противоположные зоны деплоя. Зона исключения по 4\" в обе стороны от центра блокирует AD / Superior Deployment. Деплой внутри Neutralization Areas запрещён.",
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
                "2 Hyperthermal Tech Boxes on the centerline. Extract: only Specialist Troops in base contact with a Box make a repeatable Normal WIP Roll; on success place a Hyperthermal Tech Token beside the Trooper.",
                "Pick Up: any Trooper in Silhouette contact with an allied Trooper in Normal State carrying a Tech, or with an unclaimed Tech, may pick it up with a Short Skill, no Roll, and suffers a Stun hit (BTS, PS 9; Immunity BTS/Enhanced ignored).",
                "Common rules: max 1 Tech per Model (Baggage up to 2); only Models (not Markers) can carry; Models carrying Tech cannot enter Marker State; the Token stays on the table and in Silhouette contact with the carrier; if the carrier enters or is in Null State, they drop it; Tokens do not block movement or LoF.",
                "Neutralization: at the end of an Order or ARO, a carried Tech is Neutralized if the carrier is totally inside a Neutralization Area and not in Null State; remove the Token and keep it to count Neutralized Techs.",
                "4 Neutralizing Antennas on the front edge of the Deployment Zones, each with a Circular Template Neutralization Area. Control: only player with at least one Trooper (Model, not Marker) in Silhouette contact; enemy Troopers in contact prevent Control; Null Models do not count.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "2 ящика Hyperthermal Tech на центральной линии. Extract: только Specialist Troops в базовом контакте с ящиком делают повторяемый Normal WIP Roll; при успехе положите жетон Hyperthermal Tech рядом с бойцом.",
                "Pick Up: любой боец в контакте силуэтов с союзником в Normal State, несущим Tech, или с бесхозным Tech, может подобрать его через Short Skill без броска и получает Stun (BTS, PS 9; Immunity BTS/Enhanced не действует).",
                "Общие правила: максимум 1 Tech на модель (с Baggage — до 2); несут только модели, не маркеры; модели с Tech не могут входить в состояние маркера; жетон остаётся на столе в контакте силуэтов с носителем; при входе/нахождении носителя в Null он роняет жетон; жетоны не блокируют движение и LoF.",
                "Нейтрализация: в конце приказа или ARO переносимый Tech считается нейтрализованным, если носитель целиком внутри Neutralization Area и не в Null; уберите жетон и сохраните его для подсчёта.",
                "4 Neutralizing Antenna на передней границе зон деплоя, вокруг каждой — круглый шаблон Neutralization Area. Контроль: только игрок, у которого есть хотя бы один боец (модель, не маркер) в контакте силуэтов; вражеские бойцы в контакте отменяют контроль; модели в Null не считаются.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "EXTRACT HYPERTHERMAL TECH",
                    requirementsEn = "Only Specialist Troops in base contact with a Hyperthermal Tech Box.",
                    requirementsRu = "Только Specialist Troops в базовом контакте с ящиком Hyperthermal Tech.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): extract a Hyperthermal Tech and place its Token beside the Trooper.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): извлечь Hyperthermal Tech и положить жетон рядом с бойцом.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "PICK UP HYPERTHERMAL TECH",
                    requirementsEn = "Any Trooper in Silhouette contact with an allied Trooper in Normal State carrying a Tech, or with an unclaimed Hyperthermal Tech.",
                    requirementsRu = "Любой боец в контакте силуэтов с союзником в Normal State с Tech или с бесхозным Hyperthermal Tech.",
                    effectsEn = "Short Skill (no Roll): pick up token and suffer a Stun hit (BTS, PS 9; ignores Immunity BTS/Enhanced). Max 1 per Model (Baggage up to 2); cannot enter Marker State; Null drops it; Tokens do not block movement or LoF.",
                    effectsRu = "Short Skill (без броска): подобрать жетон и получить Stun (BTS, PS 9; Immunity BTS/Enhanced не действует). Макс. 1 на модель (с Baggage до 2); нельзя входить в маркер; в Null роняет; жетоны не блокируют движение и LoF.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "5f071262-e950-41d8-acef-09ee3536fcae",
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
                "5 Infected Civilians: the Alpha Infected is placed in the center; before Deployment each player places 2 Infected totally inside the adversary's half, at least 4\" outside the adversary's Deployment Zone and at least 8\" apart, not on or inside scenery, in accessible locations. The player who kept Deployment places first. Max 1 Infected CivEvaced per Trooper.",
                "Stabilization Zones: after placing Infected and before Deployment, each player places 1 Circular Template totally inside their Deployment Zone (must fit on a surface; the player who kept Deployment places first). At the end of each Player Turn, any Infected being CivEvaced and totally inside a Stabilization Zone is Stabilized if the CivEvacing Trooper is also totally inside that Zone; mark it with a Player Token. A Stabilized Infected cannot be Stabilized by the other player, by Skill or Zone.",
                "Stabilize Infected: only Troopers with Doctor, Paramedic or Specialist Operative in Silhouette contact with an Infected or with an allied Trooper CivEvacing one make a repeatable Normal WIP Roll. Scan Infected: those same Skills with an Infected or Stabilized Infected in LoF and ZoC (whether CivEvaced or not) make a repeatable Normal WIP Roll; the other player can also Scan the same Infected, but the same player cannot Scan it twice.",
                "Doctor and Paramedic Bonus: +1SD MOD to WIP Rolls to Stabilize, Scan or perform CivEvac on an Infected.",
                "Secure Infected: at game end, an Infected Stabilized by the player or CivEvaced by one of their Troopers is Secured if its Zone of Control is free of enemy Troopers (Null Troopers do not count).",
                "No Classified Objectives, HVT, Secure HVT or Secure Treasure."
            ),
            specialRulesRu = listOf(
                "5 заражённых гражданских: Альфа-заражённый ставится в центре; до деплоя каждый игрок выставляет 2 заражённых целиком на половине противника, минимум в 4\" от зоны деплоя противника и минимум в 8\" друг от друга, не на местности и не внутри неё, в доступных местах. Первым ставит игрок, оставивший себе деплой. Боец может CivEvac максимум 1 заражённого.",
                "Stabilization Zones: после установки заражённых и до деплоя каждый игрок ставит 1 круглый шаблон целиком внутри своей зоны деплоя (должен помещаться на поверхности; первым ставит игрок, оставивший деплой). В конце каждого хода игрока заражённый, которого CivEvac-ят и который целиком внутри Stabilization Zone, становится Stabilized, если сопровождающий его боец тоже целиком внутри зоны; отметьте жетоном игрока. Stabilized заражённого нельзя стабилизировать противнику — ни навыком, ни зоной.",
                "Stabilize Infected: только бойцы с Doctor, Paramedic или Specialist Operative в контакте силуэтов с заражённым или с союзником, ведущим заражённого, делают повторяемый Normal WIP Roll. Scan Infected: те же навыки с заражённым или Stabilized заражённым в LoF и ZoC (независимо от того, ведут ли его) делают повторяемый Normal WIP Roll; противник может сканировать того же заражённого повторно, но один и тот же игрок не может сканировать его дважды.",
                "Бонус Doctor и Paramedic: +1SD к броскам WIP на Stabilize, Scan и CivEvac заражённых.",
                "Secure Infected: в конце игры заражённый, стабилизированный игроком или сопровождаемый его бойцом, считается Secured, если его зона контроля свободна от вражеских бойцов (бойцы в Null не считаются).",
                "Classified, HVT, Secure HVT и Secure Treasure не используются."
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Stabilize Infected",
                    requirementsEn = "Doctor, Paramedic, or Specialist Operative in Silhouette contact with Infected (or an allied Trooper CivEvacing it).",
                    requirementsRu = "Doctor, Paramedic или Specialist Operative в контакте силуэтов с заражённым (или с союзником, ведущим его).",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): Stabilize the Infected; it cannot be Stabilized by the opponent.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): стабилизировать заражённого; противник не сможет стабилизировать его повторно.",
                    requiredRole = MissionUnitRole.OUTBREAK_SPECIALIST
                ),
                MissionSkillInfo(
                    name = "Scan Infected",
                    requirementsEn = "Doctor, Paramedic, or Specialist Operative with an Infected or Stabilized Infected in LoF and ZoC (whether CivEvaced or not).",
                    requirementsRu = "Doctor, Paramedic или Specialist Operative с заражённым или Stabilized заражённым в LoF и ZoC (независимо от CivEvac).",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): Scan the Infected; each player can Scan it once, and the opponent can also Scan it.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): просканировать заражённого; каждый игрок может сделать это 1 раз, противник тоже может его просканировать.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "d9ac4976-d410-411f-95b9-0262b108c6a1",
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
            deploymentEn = "Opposite corner Deployment Zones (24\" radius on 48×48\"). 3 Tech-Coffins along the diagonal: 1 in the center and 2 at 16\" from the central Coffin (12\" in 250/200-pt games, 8\" in 150-pt games). No deployment in Silhouette contact with a Tech-Coffin.",
            deploymentRu = "Угловые зоны деплоя (радиус 24\" на 48×48\"). 3 Tech-Coffin вдоль диагонали: 1 в центре и 2 на расстоянии 16\" от центрального (12\" при 250/200 очк., 8\" при 150). Нельзя деплоиться в контакте силуэтов с Tech-Coffin.",
            objectivesEn = listOf(
                "End of game: Control a Supply Box — 1 OP each.",
                "End of game: Control more Supply Boxes in your Safe Area than your adversary in theirs — 3 OP.",
                "End of game: Control the same number of Supply Boxes in a Safe Area as the adversary — 1 OP (only if at least 1 Supply Box is Controlled in each Safe Area).",
                "End of game: adversary does not Control any Supply Box in their Safe Area — 2 OP.",
                "Classified Objective (1 per player) — 1 OP."
            ),
            objectivesRu = listOf(
                "В конце игры: контроль Supply Box — 1 OP за каждый.",
                "В конце игры: больше Supply Box в вашей Safe Area, чем у врага в его Safe Area — 3 OP.",
                "В конце игры: столько же Supply Box в Safe Area, сколько у врага — 1 OP (только если хотя бы по 1 Supply Box контролируется в каждой Safe Area).",
                "В конце игры: у противника нет ни одного Supply Box в его Safe Area — 2 OP.",
                "Карта Classified (1 на игрока) — 1 OP."
            ),
            specialRulesEn = listOf(
                "3 Tech-Coffins on the central diagonal: the central Coffin holds 2 Supply Boxes, each other Coffin holds 1. Extract Supply Box: only Specialist Troops in base contact with a Tech-Coffin make a repeatable Normal WIP Roll; on success place a Supply Box Token beside the Trooper. Once all Boxes of a Coffin are extracted (two for the center), remove the Coffin.",
                "Safe Areas: before Deployment each player places 1 Circular Template on a fitting surface, completely outside any Deployment Zone and not overlapping another Safe Area; the player who kept Deployment places first. Any Trooper may deposit a Supply Box in a Safe Area with a Short Skill, no Roll. Picking up a Supply Box that is in a Safe Area requires a Specialist Trooper and a Normal WIP-3 Roll (in particular, stealing from the enemy Safe Area: specialist, Short Skill in Silhouette contact with the alone Token, WIP-3).",
                "Common rules: each Model carries max 1 Supply Box (Baggage up to 2); only Models (not Markers) can carry; the Token always stays on the table, even if the carrier is in Null State. A Supply Box is Controlled at game end by a player with a Model (not Marker) carrying it; that Model cannot be Null or in Silhouette contact with any enemy Model. Supply Boxes in a Safe Area are considered Controlled unless an enemy Specialist Trooper has successfully picked one up.",
                "Pick Up Supply Box: Trooper in Silhouette contact with an allied Trooper in Normal State carrying a Supply Box, or with an alone Supply Box Token; if the Box is in a Safe Area, only a Specialist can pick it up and must pass WIP-3.",
                "Forward Observer Bonus: Troopers with Forward Observer have +3 MOD to WIP Rolls to Extract a Supply Box and can make two WIP Rolls each time they spend a Short Skill to Extract one.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "3 Tech-Coffin на центральной диагонали: в центральном 2 Supply Box, в каждом другом по 1. Extract Supply Box: только Specialist Troops в базовом контакте с Tech-Coffin делают повторяемый Normal WIP Roll; при успехе положите жетон Supply Box рядом с бойцом. Когда все ящики из Coffin извлечены (два из центрального), уберите Coffin.",
                "Safe Areas: до деплоя каждый игрок ставит 1 круглый шаблон на подходящей поверхности, целиком вне зон деплоя и без перекрытия с другой Safe Area; первым ставит игрок, оставивший деплой. Любой боец может положить Supply Box в Safe Area через Short Skill без броска. Подобрать Supply Box, находящийся в Safe Area, может только специалист и только через Normal WIP-3 Roll (в частности, кража из вражеской Safe Area: специалист, Short Skill в контакте силуэтов с одиноким жетоном, WIP-3).",
                "Общие правила: модель несёт максимум 1 Supply Box (с Baggage — до 2); несут только модели, не маркеры; жетон всегда остаётся на столе, даже если носитель в Null. Supply Box контролируется в конце игры игроком, у которого есть модель (не маркер), несущая его; эта модель не в Null и не в контакте силуэтов с вражескими моделями. Supply Box в Safe Area считается контролируемым, пока вражеский специалист успешно не подобрал его.",
                "Pick Up Supply Box: боец в контакте силуэтов с союзником в Normal State с Supply Box или с одиноким жетоном Supply Box; если ящик в Safe Area, подобрать может только специалист и должен пройти WIP-3.",
                "Бонус Forward Observer: бойцы с Forward Observer получают +3 к броскам WIP на извлечение Supply Box и могут делать два броска WIP каждый раз, когда тратят Short Skill на извлечение.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "EXTRACT SUPPLY BOX",
                    requirementsEn = "Only Specialist Troops in base contact with a Tech-Coffin.",
                    requirementsRu = "Только Specialist Troops в базовом контакте с Tech-Coffin.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): extract a Supply Box and place its Token beside the Trooper. Central Coffin has 2 Boxes; remove the Coffin once all its Boxes are extracted.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): извлечь Supply Box и положить жетон рядом с бойцом. В центральном Coffin 2 ящика; уберите Coffin, когда все его ящики извлечены.",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                ),
                MissionSkillInfo(
                    name = "PICK UP SUPPLY BOX",
                    requirementsEn = "Any Trooper in Silhouette contact with an allied Trooper in Normal State carrying a Supply Box, or with an alone Supply Box Token; in a Safe Area only a Specialist Trooper can pick it up.",
                    requirementsRu = "Любой боец в контакте силуэтов с союзником в Normal State с Supply Box или с одиноким жетоном Supply Box; в Safe Area подобрать может только специалист.",
                    effectsEn = "Short Skill (no Roll): pick up the Supply Box in normal cases; if it is in a Safe Area, Specialist must pass a Normal WIP-3 Roll. Max 1 per Model (Baggage up to 2); only Models can carry; Token always stays on the table.",
                    effectsRu = "Short Skill (без броска): подобрать Supply Box в обычном случае; если он в Safe Area — специалист должен пройти Normal WIP-3 Roll. Макс. 1 на модель (с Baggage до 2); несут только модели; жетон всегда остаётся на столе.",
                    requiredRole = MissionUnitRole.BAGGAGE
                )
            ),
            roles = listOf(MissionUnitRole.SPECIALIST_TROOPS, MissionUnitRole.FORWARD_OBSERVER, MissionUnitRole.BAGGAGE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.CORNER_RADIUS,
                dzDepthInches = 24,
                markers = listOf(
                    MapMarker(MapMarkerType.TECH_COFFIN, 24f, 24f),
                    MapMarker(MapMarkerType.TECH_COFFIN, 13f, 35f),
                    MapMarker(MapMarkerType.TECH_COFFIN, 35f, 13f)
                )
            )
        ),
        MissionDefinition(
            id = "the_dig",
            officialUrl = OFFICIAL_MISSION_BASE + "16de25e7-8317-4d7c-8438-bd4284164855",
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
            deploymentEn = "Opposite corner Deployment Zones. Before Deployment each player places 3 Hyperthermal Techs completely outside 8\" of either player's Deployment Zone and 8\" from any other Tech (4\" at 150 pts), not on or inside scenery, in accessible locations; the player who kept Deployment places first. No deployment in Silhouette contact with a Tech or a Console.",
            deploymentRu = "Угловые зоны деплоя. До деплоя каждый игрок выставляет 3 Hyperthermal Tech целиком вне 8\" от зон деплоя обоих игроков и в 8\" от других Tech (4\" при 150 очк.), не на местности и не внутри неё, в доступных местах; первым ставит игрок, оставивший деплой. Нельзя деплоиться в контакте силуэтов с Tech или консолью.",
            objectivesEn = listOf(
                "Neutralize an Analyzed Hyperthermal Tech — 2 OP each (max 6 OP).",
                "End of game: Neutralized at least 1 Hyperthermal Tech in each Game Round — 1 OP.",
                "End of game: more Consoles marked with your Player Token than adversary — 1 OP.",
                "Classified Objectives (2 per player) — 1 OP each."
            ),
            objectivesRu = listOf(
                "Нейтрализовать проанализированный Hyperthermal Tech — 2 OP за каждый (макс. 6 OP).",
                "В конце игры: нейтрализовано минимум по 1 Hyperthermal Tech в каждом раунде — 1 OP.",
                "В конце игры: больше консолей, отмеченных вашим жетоном игрока, чем у противника — 1 OP.",
                "Карты Classified (2 на игрока) — по 1 OP."
            ),
            specialRulesEn = listOf(
                "3 Consoles along the diagonal (center and 16\" from center at 300+ pts, 12\" at 200/250 pts, 8\" at 150 pts). Hyperthermal Techs must be Analyzed before they can be Neutralized.",
                OPERATIONAL_LEARNING_EN,
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "3 консоли вдоль диагонали (в центре и в 16\" от центра при 300+ очк., 12\" при 200/250 очк., 8\" при 150). Hyperthermal Tech нужно сначала проанализировать (Analyze), затем нейтрализовать.",
                OPERATIONAL_LEARNING_RU,
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "ANALYZE HYPERTHERMAL TECH",
                    requirementsEn = "Only Specialist Troops in Silhouette contact with a Console that does not have their own Player Token.",
                    requirementsRu = "Только Specialist Troops в контакте силуэтов с консолью, на которой нет их жетона игрока.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): mark the Console with your Player Token (remove any adversary Token beside it) and Analyze a Hyperthermal Tech. Restriction: if the Active Player has Analyzed or Neutralized fewer than 3 Tech tokens, the adversary chooses any non-Analyzed Hyperthermal Tech on the board to become Analyzed by the Active Player.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): отметить консоль своим жетоном (снять вражеский жетон рядом с ней) и проанализировать Hyperthermal Tech. Ограничение: если активный игрок проанализировал или нейтрализовал менее 3 жетонов Tech, противник выбирает любой непроанализированный Hyperthermal Tech на столе, который становится проанализированным активным игроком.",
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
            officialUrl = OFFICIAL_MISSION_BASE + "9c6c05c2-420e-4264-8a3e-ce9704dd5c98",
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
                "Kill enemy Army Points: lower band — 1 OP, middle band — 3 OP, upper band — 4 OP (bands depend on game size; see rules).",
                "Surviving Army Points: lower band — 1 OP, middle band — 3 OP, upper band — 4 OP (bands depend on game size; see rules).",
                "Kill the enemy Lieutenant — 2 OP."
            ),
            objectivesRu = listOf(
                "Убито очков врага: нижний диапазон — 1 OP, средний — 3 OP, верхний — 4 OP (диапазоны зависят от формата; см. правила).",
                "Выжило ваших очков: нижний диапазон — 1 OP, средний — 3 OP, верхний — 4 OP (диапазоны зависят от формата; см. правила).",
                "Убить вражеского лейтенанта — 2 OP."
            ),
            specialRulesEn = listOf(
                "Kill and Survive bands by game size (lower / middle / upper — 1 / 3 / 4 OP): 150 pts: 40–75 / 76–125 / >125; 200: 50–100 / 101–150 / >150; 250: 65–125 / 126–200 / >200; 300: 75–150 / 151–250 / >250; 350: 85–175 / 176–274 / >275; 400: 100–200 / 201–300 / >300.",
                "Killing: Troopers entering Dead State, or in Null State at game end, count as Killed; Troopers not deployed as a Model or Marker at game end also count as Killed.",
                "No Quarter: Retreat! rules are not applied. The game ends automatically at the end of Round 3.",
                "No Classified Objectives, HVT or Secure HVT: the Classified Deck and HVT rules are not used."
            ),
            specialRulesRu = listOf(
                "Диапазоны Kill и Survive по формату (нижний / средний / верхний — 1 / 3 / 4 OP): 150 очк.: 40–75 / 76–125 / >125; 200: 50–100 / 101–150 / >150; 250: 65–125 / 126–200 / >200; 300: 75–150 / 151–250 / >250; 350: 85–175 / 176–274 / >275; 400: 100–200 / 201–300 / >300.",
                "Killing: бойцы в Dead State или в Null в конце игры считаются убитыми; невыставленные к концу игры модели или маркеры также считаются убитыми.",
                "No Quarter: правила Retreat! не применяются. Игра автоматически заканчивается в конце 3-го раунда.",
                "Classified Objectives, HVT и Secure HVT не используются: колода Classified и правила HVT не применяются."
            ),
            roles = listOf(MissionUnitRole.LIEUTENANT),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 12
            )
        ),
        MissionDefinition(
            id = "battleground",
            officialUrl = OFFICIAL_MISSION_BASE + "aabab491-7d4b-405f-bfc0-1257171e4f0a",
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
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). At the end of the Deployment Phase, in Initiative order, each player declares 1 Key Ops among the models they deployed on the table.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). В конце фазы деплоя, в порядке инициативы, каждый игрок объявляет 1 Key Ops среди выставленных на стол моделей.",
            objectivesEn = listOf(
                "End of game: Dominate nearest Sector — 1 OP.",
                "End of game: Dominate central Sector — 3 OP.",
                "End of game: Dominate farthest Sector — 4 OP.",
                "Kill the enemy Key Ops — 2 OP (alternatively, Threaten the enemy Key Ops at game end — 1 OP)."
            ),
            objectivesRu = listOf(
                "В конце игры: доминировать ближний сектор — 1 OP.",
                "В конце игры: доминировать центральный сектор — 3 OP.",
                "В конце игры: доминировать дальний сектор — 4 OP.",
                "Убить вражеского Key Ops — 2 OP (или в конце игры угрожать вражескому Key Ops — 1 OP)."
            ),
            specialRulesEn = listOf(
                "Key Ops: at the end of the Deployment Phase, in Initiative order, declare which Trooper from your Army List is your Key Ops. It must already be deployed on the game table (not Hidden Deployment or Marker State) and must always remain on the table as a Model, not a Marker. Irregular Troops, REM and VH are not eligible. It gains Dodge (+3) and Tactical Awareness (non-cumulative if already on its profile) and is marked with a Player A/B Token.",
                "Sectors (ZO): when the game finishes, but not before, 3 Sectors are marked out across the full table width, 8\" deep: two are 4\" from the centerline (one on each side) and the central strip is 8\" deep. At 150 pts, Sectors are 4\" deep and placed 2\" from the centerline; the central strip is 4\" deep. Each Sector is a Zone of Operations.",
                "Threaten Key Ops: a Key Ops is Threatened by a player if that player has at least one Trooper (as a Model, not a Marker) in non-Null State inside the Key Ops' Zone of Control.",
                "Killing: Troopers entering Dead State, or in Null State at game end, count as Killed; Troopers not deployed as a Model or Marker at game end also count as Killed.",
                DOMINATE_ZO_RULE_EN,
                "No HVT and no Classified Deck: the HVT Model, Secure HVT and Classified Deck rules are not applied. The game ends after Round 3."
            ),
            specialRulesRu = listOf(
                "Key Ops: в конце фазы деплоя, в порядке инициативы, объявите, какой боец из вашего ростера — ваш Key Ops. Он уже должен быть выставлен на стол (не Hidden Deployment и не состояние маркера) и всегда должен оставаться на столе моделью, а не маркером. Irregular-бойцы, REM и VH не подходят. Он получает Dodge (+3) и Tactical Awareness (не суммируются, если уже есть в профиле) и отмечается жетоном игрока A/B.",
                "Сектора (ZO): когда игра заканчивается (и не раньше), размечаются 3 сектора на всю ширину стола глубиной 8\": два — в 4\" от центральной линии (по одному с каждой стороны), центральная полоса — 8\" глубиной. При 150 очк. сектора глубиной 4\" и в 2\" от центральной линии, центральная полоса — 4\". Каждый сектор является зоной операций.",
                "Threaten Key Ops: Key Ops считается под угрозой (Threatened) для игрока, если у этого игрока есть хотя бы один боец (модель, не маркер) не в Null внутри зоны контроля Key Ops.",
                "Killing: бойцы в Dead State или в Null в конце игры считаются убитыми; невыставленные к концу игры модели или маркеры также считаются убитыми.",
                DOMINATE_ZO_RULE_RU,
                "HVT и колода Classified не используются: правила HVT Model, Secure HVT и Classified Deck не применяются. Игра заканчивается после 3-го раунда."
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
            officialUrl = OFFICIAL_MISSION_BASE + "9a481416-d698-42a7-a787-5ee2708e23c5",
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
            deploymentEn = "16\" opposite Deployment Zones (48×48\"). Lieutenant identity is Open Information and the Lieutenant must be on the table from the start of Round 1 as a Model or Marker; Hidden Deployment is not allowed.",
            deploymentRu = "Зоны деплоя 16\" (48×48\"). Личность лейтенанта — открытая информация; лейтенант должен быть на столе с начала 1-го раунда моделью или маркером; Hidden Deployment запрещён.",
            objectivesEn = listOf(
                "End of game: Kill more Army Points than adversary — 3 OP.",
                "End of game: Kill more Lieutenants than adversary — 3 OP.",
                "End of game: Kill the same number of Lieutenants as adversary — 2 OP (only if at least 1 Lieutenant was killed by you).",
                "Kill the enemy Key Ops — 1 OP.",
                "Kill more enemy Troopers with your Key Ops than adversary does with theirs — 3 OP."
            ),
            objectivesRu = listOf(
                "В конце игры: убить вражеских моделей на большее число очков — 3 OP.",
                "В конце игры: убить больше лейтенантов врага — 3 OP.",
                "В конце игры: убить столько же лейтенантов, сколько враг — 2 OP (только если вы убили хотя бы 1 лейтенанта).",
                "Убить вражеского Key Ops — 1 OP.",
                "Убить вашим Key Ops больше вражеских бойцов, чем Key Ops противника — 3 OP."
            ),
            specialRulesEn = listOf(
                "Reinforced Tactical Link: Loss of Lieutenant does not apply. Lieutenant identity is always Open Information; if the Lieutenant is in a Marker State (Camouflaged, Decoy...) the player must indicate which Marker is the Lieutenant, and with Holoprojector which Markers are Lieutenants. The Lieutenant must be placed on the table at the start of Round 1 as a Model or Marker and cannot be in Hidden Deployment. If the player lacks a Lieutenant during the Tactical Phase of their Active Turn (not deployed, Isolated, or in any Null State: Unconscious, Dead, Sepsitorized...), they must name a new Lieutenant without Order expenditure; the new identity is also Open Information and must be a Model or Marker on the table.",
                "Key Ops: at the end of the Deployment Phase, in Initiative order, declare which Trooper from your Army List is your Key Ops. It must already be deployed on the game table (not Hidden Deployment or Marker State) and must always remain on the table as a Model, not a Marker. Irregular Troops, REM and VH are not eligible. It gains Dodge (+3) and Tactical Awareness (non-cumulative if already on its profile) and is marked with a Player A/B Token.",
                "Killing: Troopers entering Dead State, or in Null State at game end, count as Killed; Troopers not deployed as a Model or Marker at game end also count as Killed. Your Key Ops counts as Killing a target if it causes the target to be in Null State at game end, or causes the loss of one or more Wounds/STR during the Order in which the target enters Dead State. A Lieutenant counts as Killed if they were a Lieutenant at any time during the game and either enter Dead State or are in Null State at game end.",
                "No Quarter: Retreat! rules are not applied. The game ends automatically at the end of Round 3.",
                "No HVT and no Classified Deck: the HVT Model, Secure HVT and Classified Deck rules are not applied."
            ),
            specialRulesRu = listOf(
                "Reinforced Tactical Link: Loss of Lieutenant не применяется. Личность лейтенанта всегда открыта; если Lieutenant в состоянии маркера (Camouflaged, Decoy...), игрок обязан указать, какой маркер — лейтенант, а при Holoprojector — какие маркеры являются лейтенантами. Лейтенант должен быть выставлен на стол в начале 1-го раунда моделью или маркером и не может быть в Hidden Deployment. Если в тактическую фазу своего активного хода у игрока нет лейтенанта (не выставлен, Isolated или в любом Null: Unconscious, Dead, Sepsitorized...), он обязан назвать нового лейтенанта без траты приказов; новая личность тоже открыта и должна быть моделью или маркером на столе.",
                "Key Ops: в конце фазы деплоя, в порядке инициативы, объявите, какой боец из вашего ростера — ваш Key Ops. Он уже должен быть выставлен на стол (не Hidden Deployment и не состояние маркера) и всегда должен оставаться на столе моделью, а не маркером. Irregular-бойцы, REM и VH не подходят. Он получает Dodge (+3) и Tactical Awareness (не суммируются, если уже есть в профиле) и отмечается жетоном игрока A/B.",
                "Killing: бойцы в Dead State или в Null в конце игры считаются убитыми; невыставленные к концу игры модели или маркеры также считаются убитыми. Ваш Key Ops считается убившим цель, если цель в Null в конце игры или если Key Ops нанёс хотя бы 1 рану/STR в тот приказ, когда цель вошла в Dead State. Лейтенант считается убитым, если он был лейтенантом в любой момент игры и либо вошёл в Dead State, либо находится в Null в конце игры.",
                "No Quarter: правила Retreat! не применяются. Игра автоматически заканчивается в конце 3-го раунда.",
                "HVT и колода Classified не используются: правила HVT Model, Secure HVT и Classified Deck не применяются."
            ),
            roles = listOf(MissionUnitRole.LIEUTENANT, MissionUnitRole.KEY_OPS_ELIGIBLE),
            mapSpec = MissionMapSpec(
                layout = DeploymentLayoutType.EDGES,
                dzDepthInches = 16
            )
        ),
        MissionDefinition(
            id = "superiority",
            officialUrl = OFFICIAL_MISSION_BASE + "3f901678-e8b9-4e4e-afa0-39555c3bdb2e",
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
            deploymentEn = "12\" opposite Deployment Zones (48×48\"). 4 Consoles, one in the center of each Quadrant.",
            deploymentRu = "Зоны деплоя 12\" (48×48\"). 4 консоли, по одной в центре каждого квадранта.",
            objectivesEn = listOf(
                "End of each Game Round: Dominate more Quadrants than adversary — 2 OP.",
                "End of game: Hacked Console — 1 OP each (max 3 OP).",
                "End of game: have a Dominant Key Ops (your Key Ops non-Null in a ZO you Dominate) — +1 OP."
            ),
            objectivesRu = listOf(
                "В конце каждого раунда: доминировать больше квадрантов, чем враг — 2 OP.",
                "В конце игры: взломанная консоль — 1 OP за каждую (макс. 3 OP).",
                "В конце игры: иметь доминирующего Key Ops (ваш Key Ops не в Null в ZO, которую вы доминируете) — +1 OP."
            ),
            specialRulesEn = listOf(
                "Quadrants (ZO): at the end of each Game Round, but not before, the table is divided into 4 Quadrants as shown on the map; each Quadrant is a Zone of Operations.",
                "Consoles: 4 Consoles, one in the center of each Quadrant. Hack Console: Specialist in Silhouette contact makes a repeatable Normal WIP Roll. A Hacked Console can be Hacked again by the other player; both players then count it as Hacked. Player A/B Tokens mark Hacked Consoles.",
                "Key Ops: at the end of the Deployment Phase, in Initiative order, declare which Trooper from your Army List is your Key Ops. It must be a model already deployed on the game table (not Hidden Deployment or Marker State) and must always remain on the table as a Model, not a Marker. Irregular Troops, REM and VH are not eligible. It gains Dodge (+3) and Tactical Awareness (non-cumulative if already on its profile), and is marked with a Player A/B Token.",
                "Dominant Key Ops: a player has a Dominant Key Ops if their Key Ops is in any non-Null State inside a Zone of Operations Dominated by that player at the end of the game.",
                OPERATIONAL_LEARNING_EN,
                DOMINATE_ZO_RULE_EN,
                "No HVT and no Classified Deck: the HVT Model, Secure HVT and Classified Deck rules are not applied. The game ends automatically at the end of Round 3; if a player starts their Active Turn in a Retreat! situation, the game ends at the end of that Turn.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Квадранты (ZO): в конце каждого раунда (и не раньше) стол делится на 4 квадранта, как на карте; каждый квадрант — зона операций.",
                "Консоли: 4 консоли, по одной в центре каждого квадранта. Hack Console: специалист в контакте силуэтов делает повторяемый Normal WIP Roll. Взломанную консоль может взломать снова другой игрок; тогда оба считают её взломанной. Жетоны игроков A/B отмечают взломанные консоли.",
                "Key Ops: в конце фазы деплоя, в порядке инициативы, объявите, какой боец из вашего ростера — ваш Key Ops. Он должен быть уже выставлен на стол (не Hidden Deployment и не состояние маркера) и всегда оставаться на столе моделью, а не маркером. Irregular-бойцы, REM и VH не подходят. Он получает Dodge (+3) и Tactical Awareness (не суммируются, если уже есть в профиле) и отмечается жетоном игрока A/B.",
                "Dominant Key Ops: игрок имеет Dominant Key Ops, если его Key Ops находится в любом не-Null состоянии внутри зоны операций, которую этот игрок доминирует, в конце игры.",
                OPERATIONAL_LEARNING_RU,
                DOMINATE_ZO_RULE_RU,
                "HVT и колода Classified не используются: правила HVT Model, Secure HVT и Classified Deck не применяются. Игра автоматически заканчивается в конце 3-го раунда; если игрок начинает активный ход в ситуации Retreat!, игра заканчивается в конце этого хода.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Hack Console",
                    requirementsEn = "Only Specialist Troops in Silhouette contact with a Quadrant Console.",
                    requirementsRu = "Только Specialist Troops в контакте силуэтов с консолью квадранта.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): Hack the Console. The opponent can Hack it again; both players then count it as Hacked (1 OP each, max 3 OP at game end).",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): взломать консоль. Противник может взломать её снова; тогда оба считают её взломанной (по 1 OP, макс. 3 OP в конце игры).",
                    requiredRole = MissionUnitRole.SPECIALIST_TROOPS
                )
            ),
            roles = listOf(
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
            officialUrl = OFFICIAL_MISSION_BASE + "bf606d32-d933-4e1d-a6d9-5f92a9faef85",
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
            deploymentEn = "16\" opposite Deployment Zones (48×48\"; 12\" at 150 pts). 2 Antennas on centerline 12\" from edges at 300–400 pts (8\" at 200/250, 4\" at 150) + 1 Tech-Coffin at center. No deployment in Silhouette contact with the Antennas or Tech-Coffin.",
            deploymentRu = "Зоны деплоя 16\" (48×48\"; 12\" при 150 очк.). 2 антенны на центральной линии в 12\" от краёв при 300–400 очк. (8\" при 200/250, 4\" при 150) + Tech-Coffin в центре. Нельзя деплоиться в контакте силуэтов с антеннами или Tech-Coffin.",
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
                "Communication Antennas: Specialist in Silhouette contact makes a repeatable Normal WIP Roll to Activate; the opponent can reactivate to flip control; Player A/B Tokens mark the active Antenna. Control: only player with at least one Trooper (as a Model, not a Marker) in Silhouette contact; enemy Troopers in contact prevent Control; Null Models do not count.",
                "Tech-Coffin: 1 in the table center; Controlled by the only player with at least one Trooper (as a Model, not a Marker) in Silhouette contact; enemy Troopers in contact prevent Control; Null Models do not count.",
                "Active Lieutenant: at game end, the Lieutenant is Active if not in any Null State (Unconscious, Dead, Sepsitorized...), Isolated State, or any Immobilized State.",
                OPERATIONAL_LEARNING_EN,
                "No Classified Objectives or HVT: the Classified Deck and HVT rules are not applied. The game ends automatically at the end of Round 3; if a player starts their Active Turn in a Retreat! situation, the game ends at the end of that Turn.",
                SPECIALIST_RULE_EN
            ),
            specialRulesRu = listOf(
                "Communication Antennas: специалист в контакте силуэтов делает повторяемый Normal WIP Roll для активации; противник может переактивировать антенну, перехватив контроль; жетоны A/B отмечают активную антенну. Контроль: только игрок, у которого есть хотя бы один боец (модель, не маркер) в контакте силуэтов; вражеские бойцы в контакте отменяют контроль; модели в Null не считаются.",
                "Tech-Coffin: 1 в центре стола; контролируется единственным игроком, у которого есть хотя бы один боец (модель, не маркер) в контакте силуэтов; вражеские бойцы в контакте отменяют контроль; модели в Null не считаются.",
                "Active Lieutenant: в конце игры лейтенант Active, если он не в Null (Unconscious, Dead, Sepsitorized...), не в Isolated и не в любом Immobilized состоянии.",
                OPERATIONAL_LEARNING_RU,
                "Classified Objectives и HVT не используются: колода Classified и правила HVT не применяются. Игра автоматически заканчивается в конце 3-го раунда; если игрок начинает активный ход в ситуации Retreat!, игра заканчивается в конце этого хода.",
                SPECIALIST_RULE_RU
            ),
            uniqueSkills = listOf(
                MissionSkillInfo(
                    name = "Activate Communication Antenna",
                    requirementsEn = "Specialist Troop in Silhouette contact with Communication Antenna.",
                    requirementsRu = "Специалист в контакте с антенной.",
                    effectsEn = "Normal WIP Roll (Short Skill, repeatable on failure): activate Antenna; the opponent can reactivate it to flip control.",
                    effectsRu = "Normal WIP Roll (Short Skill, повторяемый при провале): активировать антенну; враг может переактивировать её и перехватить контроль.",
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
            MissionUnitRole.FORWARD_OBSERVER -> {
                skillNamesWithExtras().forEach { (name, _) ->
                    if (name.equals("Forward Observer", ignoreCase = true) && name !in reasons) {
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
