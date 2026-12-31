package ru.nyxsed.orders.model

import org.json.JSONArray
import org.json.JSONObject

/** Intelcom symbol printed on N5 Classified Deck cards (used e.g. in Akial Interference). */
enum class IntelcomSymbol(val glyph: String, val labelEn: String, val labelRu: String) {
    CROSS("✚", "Medical", "Медицина"),
    GEAR("⚙", "Tech", "Техника"),
    SPHERE("🌐", "Comms", "Связь"),
    CROSSHAIRS("🎯", "Combat", "Бой")
}

/**
 * Requirements for a trooper to be eligible to accomplish a Classified Objective.
 * A trooper matches if ANY non-empty criterion matches (OR across listed traits),
 * or if [anyTrooper] is true.
 */
data class ClassifiedRequirement(
    val types: Set<String> = emptySet(),
    val categories: Set<String> = emptySet(),
    val skills: Set<String> = emptySet(),
    val equips: Set<String> = emptySet(),
    val weapons: Set<String> = emptySet(),
    val anyTrooper: Boolean = false
)

data class ClassifiedCard(
    val number: Int,
    val id: String,
    val name: String,
    val symbol: IntelcomSymbol?,
    val requirementLabelEn: String,
    val requirementLabelRu: String,
    val targetEn: String,
    val targetRu: String,
    val conditionEn: String,
    val conditionRu: String,
    val textEn: String,
    val textRu: String,
    val requirement: ClassifiedRequirement,
    val isSecureHvt: Boolean = false
) {
    fun requirementLabel(language: String): String =
        if (language == "ru") requirementLabelRu else requirementLabelEn

    fun target(language: String): String =
        if (language == "ru") targetRu else targetEn

    fun condition(language: String): String =
        if (language == "ru") conditionRu else conditionEn

    fun text(language: String): String =
        if (language == "ru") textRu else textEn
}

enum class MissionSelectionMode {
    /** Standard ITS N5: for each Classified Objective, draw 2 cards, keep 1, discard 1. */
    STANDARD_DRAW_2_KEEP_1,
    /** ITS 17 Akial Interference: Round 1 draw 2 -> keep 1 Private (2 OP) & 1 Common (1 OP); R2-3 draw 2 -> 1 Common. */
    AKIAL_INTERFERENCE,
    /** Mission does not use Classified Objectives. */
    NO_CLASSIFIEDS
}

data class ItsMission(
    val id: String,
    val name: String,
    val classifiedCount: Int,
    val pointsPerCard: Int,
    val selectionMode: MissionSelectionMode,
    val allowSecureHvt: Boolean,
    val summaryEn: String,
    val summaryRu: String
) {
    fun summary(language: String): String =
        if (language == "ru") summaryRu else summaryEn
}

data class MatchingRosterUnit(
    val unit: RosterUnit,
    val displayName: String,
    val groupIndex: Int,
    val matchedBy: List<String>,
    val isActive: Boolean
)

/**
 * Persisted state of the Cards / Classified tab.
 */
data class ClassifiedSessionState(
    /** Selected ITS N5 mission id, or null for Manual / Free mode. */
    val selectedMissionId: String? = null,
    /** Active Classified card IDs chosen for the current game. */
    val selectedCardIds: List<String> = emptyList(),
    /** Subset of [selectedCardIds] marked as accomplished. */
    val completedCardIds: Set<String> = emptySet(),
    /** Card IDs already discarded during the current draft (won't be drawn again). */
    val discardedCardIds: List<String> = emptyList(),
    /** Pending 2-card offer waiting for the player to pick one. */
    val pendingOfferIds: List<String> = emptyList(),
    /** Subset of [selectedCardIds] marked as Private (used in Akial Interference). */
    val privateCardIds: Set<String> = emptySet()
) {
    val isEmpty: Boolean
        get() = selectedMissionId == null &&
            selectedCardIds.isEmpty() &&
            completedCardIds.isEmpty() &&
            discardedCardIds.isEmpty() &&
            pendingOfferIds.isEmpty() &&
            privateCardIds.isEmpty()
}

object ClassifiedDeck {
    const val SECURE_HVT_ID = "secure_hvt"

    /** Optional ITS fallback objective (may replace 1 Classified in standard missions). */
    val secureHvt = ClassifiedCard(
        number = 0,
        id = SECURE_HVT_ID,
        name = "Secure HVT",
        symbol = null,
        requirementLabelEn = "Any Trooper",
        requirementLabelRu = "Любой боец",
        targetEn = "Enemy HVT & Own HVT",
        targetRu = "Вражеский и свой HVT",
        conditionEn = "ZoC (end of game)",
        conditionRu = "ZoC (конец игры)",
        textEn = "At the end of the game, have at least one non-Null Trooper inside the Zone of Control of the enemy HVT, and no enemy Troopers inside the Zone of Control of your own HVT.",
        textRu = "В конце игры иметь хотя бы одного бойца (не в Null-состоянии) в ZoC вражеского HVT, при этом в ZoC вашего HVT не должно быть вражеских бойцов.",
        requirement = ClassifiedRequirement(anyTrooper = true),
        isSecureHvt = true
    )

    /** Complete 20-card Infinity N5 / ITS Season 16–17 Classified Deck. */
    val cards: List<ClassifiedCard> = listOf(
        ClassifiedCard(
            number = 1,
            id = "hvt_follow_up",
            name = "HVT: Follow Up",
            symbol = IntelcomSymbol.CROSSHAIRS,
            requirementLabelEn = "MI or HI",
            requirementLabelRu = "MI или HI",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "ZoC (LoF: WIP+3)",
            conditionRu = "ZoC (с LoF: WIP+3)",
            textEn = "An MI or HI Trooper must spend a Short Skill and pass a Normal WIP Roll with the enemy HVT inside their Zone of Control (WIP+3 if they also have LoF to the HVT).",
            textRu = "Боец типа MI или HI должен потратить Short Skill и пройти Normal WIP Roll, когда вражеский HVT находится в его ZoC (WIP+3, если есть LoF на HVT).",
            requirement = ClassifiedRequirement(types = setOf("MI", "HI"))
        ),
        ClassifiedCard(
            number = 2,
            id = "net_undermine",
            name = "Net-Undermine",
            symbol = IntelcomSymbol.SPHERE,
            requirementLabelEn = "Veteran, Elite, Character, or Chain of Command",
            requirementLabelRu = "Veteran, Elite, Character или Chain of Command",
            targetEn = "Enemy table half",
            targetRu = "Половина стола врага",
            conditionEn = "Completely inside",
            conditionRu = "Полностью внутри",
            textEn = "A designated Trooper must spend a Short Skill and pass a Normal WIP Roll while completely inside the enemy's half of the game table.",
            textRu = "Подходящий боец должен потратить Short Skill и пройти Normal WIP Roll, находясь полностью на половине стола противника.",
            requirement = ClassifiedRequirement(
                categories = setOf("Veteran Troops", "Elite Troops", "Character"),
                skills = setOf("Chain of Command")
            )
        ),
        ClassifiedCard(
            number = 3,
            id = "hvt_identity_check",
            name = "HVT: Identity Check",
            symbol = IntelcomSymbol.CROSSHAIRS,
            requirementLabelEn = "Biometric Visor, Multispectral Visor (L1–L3), or Sensor",
            requirementLabelRu = "Biometric Visor, Multispectral Visor (L1–L3) или Sensor",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "ZoC + LoF / Sensor",
            conditionRu = "ZoC + LoF / Sensor",
            textEn = "A Trooper with Biometric Visor or Multispectral Visor (with the enemy HVT in ZoC and LoF), or with Sensor (HVT in Sensor Area), must spend a Short Skill and pass a Normal WIP Roll.",
            textRu = "Боец с Biometric Visor или MSV (вражеский HVT в ZoC и LoF) либо с Sensor (HVT в Sensor Area) должен потратить Short Skill и пройти Normal WIP Roll.",
            requirement = ClassifiedRequirement(
                equips = setOf(
                    "Biometric Visor",
                    "Multispectral Visor L1",
                    "Multispectral Visor L2",
                    "Multispectral Visor L3"
                ),
                skills = setOf("Sensor")
            )
        ),
        ClassifiedCard(
            number = 4,
            id = "capture",
            name = "Capture",
            symbol = IntelcomSymbol.CROSSHAIRS,
            requirementLabelEn = "Veteran, Elite, Character, or Chain of Command",
            requirementLabelRu = "Veteran, Elite, Character или Chain of Command",
            targetEn = "Enemy Trooper (Null / IMM)",
            targetRu = "Вражеский боец (Null / IMM)",
            conditionEn = "Silhouette contact",
            conditionRu = "силуэт. контакт",
            textEn = "At the end of the game, a designated Trooper must be in Silhouette contact with an enemy Trooper in a Null or Immobilized state inside the enemy's half of the table.",
            textRu = "В конце игры подходящий боец должен находиться в контакте силуэтов с вражеским бойцом в состоянии Null или Immobilized на половине стола противника.",
            requirement = ClassifiedRequirement(
                categories = setOf("Veteran Troops", "Elite Troops", "Character"),
                skills = setOf("Chain of Command")
            )
        ),
        ClassifiedCard(
            number = 5,
            id = "hvt_kidnapping",
            name = "HVT: Kidnapping",
            symbol = IntelcomSymbol.CROSSHAIRS,
            requirementLabelEn = "Veteran, Elite, Character, or Chain of Command",
            requirementLabelRu = "Veteran, Elite, Character или Chain of Command",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "CivEvac (end)",
            conditionRu = "CivEvac (конец игры)",
            textEn = "At the end of the game, a designated Trooper must be in the CivEvac state with the enemy HVT model.",
            textRu = "В конце игры подходящий боец должен находиться в состоянии CivEvac с моделью вражеского HVT.",
            requirement = ClassifiedRequirement(
                categories = setOf("Veteran Troops", "Elite Troops", "Character"),
                skills = setOf("Chain of Command")
            )
        ),
        ClassifiedCard(
            number = 6,
            id = "inoculation",
            name = "Inoculation",
            symbol = IntelcomSymbol.CROSS,
            requirementLabelEn = "Doctor or Paramedic",
            requirementLabelRu = "Doctor или Paramedic",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "Silhouette contact",
            conditionRu = "силуэт. контакт",
            textEn = "A Doctor or Paramedic in Silhouette contact with the enemy HVT must spend a Short Skill and pass a Normal WIP+3 Roll (Normal WIP if performed via Peripheral: Servant).",
            textRu = "Doctor или Paramedic в контакте силуэтов с вражеским HVT должен потратить Short Skill и пройти Normal WIP+3 Roll (обычный WIP, если через Peripheral: Servant).",
            requirement = ClassifiedRequirement(skills = setOf("Doctor", "Paramedic"))
        ),
        ClassifiedCard(
            number = 7,
            id = "sabotage",
            name = "Sabotage",
            symbol = IntelcomSymbol.GEAR,
            requirementLabelEn = "D-Charges",
            requirementLabelRu = "D-Charges",
            targetEn = "Scenery in enemy half",
            targetRu = "Террейн на половине врага",
            conditionEn = "Detonate D-Charges",
            conditionRu = "Подрыв D-Charges",
            textEn = "Detonate D-Charges on a Scenery Building or Scenery Item located entirely inside the enemy's half of the game table.",
            textRu = "Подорвать D-Charges на здании или элементе террейна, полностью расположенном на половине стола противника.",
            requirement = ClassifiedRequirement(weapons = setOf("D-Charges"))
        ),
        ClassifiedCard(
            number = 8,
            id = "combat_support",
            name = "Combat Support",
            symbol = IntelcomSymbol.CROSS,
            requirementLabelEn = "Engineer, Doctor, or Paramedic",
            requirementLabelRu = "Engineer, Doctor или Paramedic",
            targetEn = "Allied Trooper",
            targetRu = "Союзный боец",
            conditionEn = "Heal / Repair (no Servant)",
            conditionRu = "Лечение / ремонт (без Servant)",
            textEn = "Successfully heal or repair a friendly Trooper using Doctor, Paramedic/MediKit, or Engineer/GizmoKit (cannot be accomplished using a Peripheral: Servant).",
            textRu = "Успешно вылечить или починить союзного бойца с помощью Doctor, Paramedic/MediKit или Engineer/GizmoKit (нельзя выполнить через Peripheral: Servant).",
            requirement = ClassifiedRequirement(skills = setOf("Engineer", "Doctor", "Paramedic"))
        ),
        ClassifiedCard(
            number = 9,
            id = "hvt_espionage",
            name = "HVT: Espionage",
            symbol = IntelcomSymbol.SPHERE,
            requirementLabelEn = "Hacker",
            requirementLabelRu = "Hacker",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "ZoC / Hacking Area",
            conditionRu = "ZoC / Hacking Area",
            textEn = "A Hacker must spend a Short Skill and pass a Normal WIP-3 Roll with the enemy HVT inside their Zone of Control (or Hacking Area).",
            textRu = "Hacker должен потратить Short Skill и пройти Normal WIP-3 Roll, когда вражеский HVT находится в его ZoC (или Hacking Area).",
            requirement = ClassifiedRequirement(skills = setOf("Hacker"))
        ),
        ClassifiedCard(
            number = 10,
            id = "hvt_reverse_engineering",
            name = "HVT: Reverse Engineering",
            symbol = IntelcomSymbol.GEAR,
            requirementLabelEn = "Engineer",
            requirementLabelRu = "Engineer",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "Silhouette contact",
            conditionRu = "силуэт. контакт",
            textEn = "An Engineer in Silhouette contact with the enemy HVT must spend a Short Skill and pass a Normal WIP+3 Roll (Normal WIP if performed via Peripheral: Servant).",
            textRu = "Engineer в контакте силуэтов с вражеским HVT должен потратить Short Skill и пройти Normal WIP+3 Roll (обычный WIP, если через Peripheral: Servant).",
            requirement = ClassifiedRequirement(skills = setOf("Engineer"))
        ),
        ClassifiedCard(
            number = 11,
            id = "industrial_espionage",
            name = "Industrial Espionage",
            symbol = IntelcomSymbol.GEAR,
            requirementLabelEn = "Engineer, Forward Observer, Veteran, Elite, or Character",
            requirementLabelRu = "Engineer, Forward Observer, Veteran, Elite или Character",
            targetEn = "Enemy HI, REM, TAG, or Engineer",
            targetRu = "Вражеский HI, REM, TAG или Engineer",
            conditionEn = "Silhouette contact",
            conditionRu = "силуэт. контакт",
            textEn = "A designated Trooper in Silhouette contact with an enemy HI, REM, TAG, or Engineer must spend a Short Skill and pass a Normal WIP+3 Roll (may be declared while Engaged; WIP without +3 via Servant).",
            textRu = "Подходящий боец в контакте силуэтов с вражеским HI, REM, TAG или Engineer должен потратить Short Skill и пройти Normal WIP+3 Roll (можно в Engaged; обычный WIP через Servant).",
            requirement = ClassifiedRequirement(
                categories = setOf("Veteran Troops", "Elite Troops", "Character"),
                skills = setOf("Engineer", "Forward Observer")
            )
        ),
        ClassifiedCard(
            number = 12,
            id = "nanoespionage",
            name = "Nanoespionage",
            symbol = IntelcomSymbol.CROSS,
            requirementLabelEn = "Engineer, Doctor, or Paramedic",
            requirementLabelRu = "Engineer, Doctor или Paramedic",
            targetEn = "Enemy Specialist (non-Null)",
            targetRu = "Вражеский специалист (не Null)",
            conditionEn = "Silhouette contact",
            conditionRu = "силуэт. контакт",
            textEn = "A designated Trooper in Silhouette contact (or Engaged) with an enemy non-Null Specialist Troop must spend a Short Skill and pass a Normal WIP Roll.",
            textRu = "Подходящий боец в контакте силуэтов (или в Engaged) с вражеским Specialist Troop (не в Null) должен потратить Short Skill и пройти Normal WIP Roll.",
            requirement = ClassifiedRequirement(skills = setOf("Engineer", "Doctor", "Paramedic"))
        ),
        ClassifiedCard(
            number = 13,
            id = "mapping",
            name = "Mapping",
            symbol = IntelcomSymbol.SPHERE,
            requirementLabelEn = "Forward Observer or Hacker",
            requirementLabelRu = "Forward Observer или Hacker",
            targetEn = "Scenery in enemy DZ",
            targetRu = "Террейн в DZ врага",
            conditionEn = "Silhouette contact",
            conditionRu = "силуэт. контакт",
            textEn = "A Forward Observer or Hacker in Silhouette contact with a Scenery Building or Scenery Item located entirely inside the enemy's Deployment Zone must spend a Short Skill and pass a Normal WIP Roll.",
            textRu = "Forward Observer или Hacker в контакте силуэтов со зданием или элементом террейна, полностью находящимся в зоне деплоя противника, должен потратить Short Skill и пройти Normal WIP Roll.",
            requirement = ClassifiedRequirement(skills = setOf("Forward Observer", "Hacker"))
        ),
        ClassifiedCard(
            number = 14,
            id = "data_scan",
            name = "Data Scan",
            symbol = IntelcomSymbol.SPHERE,
            requirementLabelEn = "Hacker",
            requirementLabelRu = "Hacker",
            targetEn = "Enemy Trooper",
            targetRu = "Вражеский боец",
            conditionEn = "ZoC (WIP-3)",
            conditionRu = "ZoC (WIP-3)",
            textEn = "A Hacker must spend a Short Skill and pass a WIP-3 Comms Attack Roll against any enemy Trooper inside their Zone of Control (the target may declare Reset as an ARO).",
            textRu = "Hacker должен потратить Short Skill и пройти WIP-3 Comms Attack против любого вражеского бойца в своей ZoC (цель может объявить Reset в ARO).",
            requirement = ClassifiedRequirement(skills = setOf("Hacker"))
        ),
        ClassifiedCard(
            number = 15,
            id = "hvt_designation",
            name = "HVT: Designation",
            symbol = IntelcomSymbol.SPHERE,
            requirementLabelEn = "Forward Observer, Hacking Device, or Hacking Device Plus",
            requirementLabelRu = "Forward Observer, Hacking Device или Hacking Device Plus",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "2× FO / Spotlight",
            conditionRu = "2× FO / Spotlight",
            textEn = "Succeed at two Forward Observer or Spotlight Hacking Program Rolls targeting the enemy HVT model.",
            textRu = "Успешно выполнить два броска Forward Observer или хакерской программы Spotlight по вражескому HVT.",
            requirement = ClassifiedRequirement(
                skills = setOf("Forward Observer"),
                equips = setOf("Hacking Device", "Hacking Device Plus")
            )
        ),
        ClassifiedCard(
            number = 16,
            id = "telemetry",
            name = "Telemetry",
            symbol = IntelcomSymbol.SPHERE,
            requirementLabelEn = "Forward Observer, Hacking Device, or Hacking Device Plus",
            requirementLabelRu = "Forward Observer, Hacking Device или Hacking Device Plus",
            targetEn = "Enemy Trooper",
            targetRu = "Вражеский боец",
            conditionEn = "FO / Spotlight",
            conditionRu = "FO / Spotlight",
            textEn = "Succeed at an Attack against an enemy Trooper using Forward Observer or the Spotlight Hacking Program.",
            textRu = "Успешно провести атаку по вражескому бойцу с помощью Forward Observer или хакерской программы Spotlight.",
            requirement = ClassifiedRequirement(
                skills = setOf("Forward Observer"),
                equips = setOf("Hacking Device", "Hacking Device Plus")
            )
        ),
        ClassifiedCard(
            number = 17,
            id = "predator",
            name = "Predator",
            symbol = IntelcomSymbol.CROSSHAIRS,
            requirementLabelEn = "Any Trooper",
            requirementLabelRu = "Любой боец",
            targetEn = "2 Enemy Troopers",
            targetRu = "2 вражеских бойца",
            conditionEn = "CC / Coup de Grâce",
            conditionRu = "CC / Coup de Grâce",
            textEn = "Kill at least two enemy Troopers in Close Combat (or finish off Unconscious enemy Troopers via Coup de Grâce).",
            textRu = "Убить как минимум двух вражеских бойцов в ближнем бою (Close Combat) или добить их через Coup de Grâce.",
            requirement = ClassifiedRequirement(anyTrooper = true)
        ),
        ClassifiedCard(
            number = 18,
            id = "suspected_infiltration",
            name = "Suspected Infiltration",
            symbol = IntelcomSymbol.CROSS,
            requirementLabelEn = "Doctor, Hacker, Veteran, Elite, or Character",
            requirementLabelRu = "Doctor, Hacker, Veteran, Elite или Character",
            targetEn = "Enemy Trooper (not REM / TAG)",
            targetRu = "Вражеский боец (не REM / TAG)",
            conditionEn = "Silhouette contact",
            conditionRu = "силуэт. контакт",
            textEn = "A designated Trooper in Silhouette contact with an enemy Trooper that is not a REM or TAG must spend a Short Skill and pass a Normal WIP+3 Roll (may be declared while Engaged; WIP without +3 via Servant).",
            textRu = "Подходящий боец в контакте силуэтов с вражеским бойцом (не REM и не TAG) должен потратить Short Skill и пройти Normal WIP+3 Roll (можно в Engaged; обычный WIP через Servant).",
            requirement = ClassifiedRequirement(
                categories = setOf("Veteran Troops", "Elite Troops", "Character"),
                skills = setOf("Doctor", "Hacker")
            )
        ),
        ClassifiedCard(
            number = 19,
            id = "vigilance",
            name = "Vigilance",
            symbol = IntelcomSymbol.CROSSHAIRS,
            requirementLabelEn = "MI or HI",
            requirementLabelRu = "MI или HI",
            targetEn = "Enemy Specialist in enemy half",
            targetRu = "Вражеский специалист на своей половине",
            conditionEn = "WIP (LoF: WIP+3)",
            conditionRu = "WIP (с LoF: WIP+3)",
            textEn = "An MI or HI Trooper must spend a Short Skill and pass a Normal WIP Roll targeting an enemy Specialist Troop located inside the enemy's half of the table (WIP+3 if in LoF).",
            textRu = "Боец типа MI или HI должен потратить Short Skill и пройти Normal WIP Roll по вражескому Specialist Troop, находящемуся на половине стола противника (WIP+3 при наличии LoF).",
            requirement = ClassifiedRequirement(types = setOf("MI", "HI"))
        ),
        ClassifiedCard(
            number = 20,
            id = "hvt_assassination",
            name = "HVT: Assassination",
            symbol = IntelcomSymbol.CROSSHAIRS,
            requirementLabelEn = "Lieutenant, NCO, or Chain of Command",
            requirementLabelRu = "Lieutenant, NCO или Chain of Command",
            targetEn = "Enemy HVT",
            targetRu = "Вражеский HVT",
            conditionEn = "ZoC + LoF / Contact",
            conditionRu = "ZoC + LoF / контакт",
            textEn = "A Lieutenant, NCO, or Chain of Command Trooper must spend a Short Skill and pass a Normal WIP Roll with the enemy HVT in LoF and Zone of Control (or WIP+3 in Silhouette contact).",
            textRu = "Боец с Lieutenant, NCO или Chain of Command должен потратить Short Skill и пройти Normal WIP Roll, когда вражеский HVT в его LoF и ZoC (или WIP+3 в контакте силуэтов).",
            requirement = ClassifiedRequirement(skills = setOf("Lieutenant", "NCO", "Chain of Command"))
        )
    )

    private val byIdMap: Map<String, ClassifiedCard> =
        (cards + secureHvt).associateBy { it.id }

    fun byId(id: String): ClassifiedCard? = byIdMap[id]

    /** ITS Season 17 (Infinity N5) missions derived from [MissionCatalog]. */
    val missions: List<ItsMission> by lazy {
        MissionCatalog.missions.map { it.toItsMission() }
    }

    fun missionById(id: String?): ItsMission? = MissionCatalog.byId(id)?.toItsMission()
}

/** Short label for a roster unit: prefers the unit option name, falling back to unit name or ID. */
internal fun rosterUnitOptionLabel(unit: RosterUnit, entry: UnitCatalogEntry?): String =
    entry?.optionName?.takeIf { it.isNotBlank() }
        ?: entry?.unitName?.takeIf { it.isNotBlank() }
        ?: "#${unit.unitId}"

/**
 * Returns all troopers in [roster] eligible to accomplish [card], with the traits that matched.
 * Active troopers are listed first, followed by out-of-action troopers, ordered by combat group.
 */
fun matchingUnitsForCard(
    card: ClassifiedCard,
    roster: ArmyRoster?,
    catalog: ArmyCatalog?
): List<MatchingRosterUnit> {
    if (roster == null || roster.units.isEmpty()) return emptyList()
    val req = card.requirement
    val reqTypes = req.types.map { it.lowercase() }.toSet()
    val reqCategories = req.categories.map { it.lowercase() }.toSet()
    val reqSkills = req.skills.map { it.lowercase() }.toSet()
    val reqEquips = req.equips.map { it.lowercase() }.toSet()
    val reqWeapons = req.weapons.map { it.lowercase() }.toSet()

    return roster.units.mapNotNull { unit ->
        val entry = catalog?.unit(unit.member)
        val displayName = rosterUnitOptionLabel(unit, entry)
        if (req.anyTrooper) {
            return@mapNotNull MatchingRosterUnit(
                unit = unit,
                displayName = displayName,
                groupIndex = unit.groupIndex,
                matchedBy = emptyList(),
                isActive = unit.isActive
            )
        }

        val reasons = mutableListOf<String>()

        if (entry != null) {
            if (reqTypes.isNotEmpty() && entry.typeName.lowercase() in reqTypes) {
                reasons.add(entry.typeName)
            }
            if (reqCategories.isNotEmpty() && entry.categoryName.lowercase() in reqCategories) {
                reasons.add(entry.categoryName)
            }
            if (reqSkills.isNotEmpty()) {
                entry.skillIds.forEach { skillId ->
                    val name = catalog.skills[skillId]?.name ?: return@forEach
                    if (name.lowercase() in reqSkills && name !in reasons) {
                        reasons.add(name)
                    }
                }
            }
            if (reqEquips.isNotEmpty()) {
                entry.equipIds.forEach { equipId ->
                    val name = catalog.equips[equipId]?.name ?: return@forEach
                    if (name.lowercase() in reqEquips && name !in reasons) {
                        reasons.add(name)
                    }
                }
            }
            if (reqWeapons.isNotEmpty()) {
                entry.weaponIds.forEach { weaponId ->
                    val name = catalog.weapons[weaponId]?.firstOrNull()?.name ?: return@forEach
                    if (name.lowercase() in reqWeapons && name !in reasons) {
                        reasons.add(name)
                    }
                }
            }
        }

        // Also honor current Lieutenant status (including appointed LT / Chain of Command handoff).
        if ("lieutenant" in reqSkills && unit.isLieutenant && reasons.none { it.equals("Lieutenant", ignoreCase = true) }) {
            reasons.add("Lieutenant")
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

internal fun classifiedStateToJson(state: ClassifiedSessionState): JSONObject {
    val json = JSONObject()
    state.selectedMissionId?.let { json.put("selectedMissionId", it) }
    json.put("selectedCardIds", JSONArray(state.selectedCardIds))
    json.put("completedCardIds", JSONArray(state.completedCardIds.toList()))
    json.put("discardedCardIds", JSONArray(state.discardedCardIds))
    json.put("pendingOfferIds", JSONArray(state.pendingOfferIds))
    json.put("privateCardIds", JSONArray(state.privateCardIds.toList()))
    return json
}

internal fun classifiedStateFromJson(json: JSONObject?): ClassifiedSessionState {
    if (json == null) return ClassifiedSessionState()
    fun readStringList(key: String): List<String> {
        val arr = json.optJSONArray(key) ?: return emptyList()
        return (0 until arr.length())
            .mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }
    return ClassifiedSessionState(
        selectedMissionId = json.optString("selectedMissionId")
            .takeIf { it.isNotBlank() && it != "null" },
        selectedCardIds = readStringList("selectedCardIds"),
        completedCardIds = readStringList("completedCardIds").toSet(),
        discardedCardIds = readStringList("discardedCardIds"),
        pendingOfferIds = readStringList("pendingOfferIds"),
        privateCardIds = readStringList("privateCardIds").toSet()
    )
}
