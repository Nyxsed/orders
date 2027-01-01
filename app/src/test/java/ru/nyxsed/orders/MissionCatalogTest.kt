package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.KeywordEntry
import ru.nyxsed.orders.model.MapMarkerType
import ru.nyxsed.orders.model.MissionCatalog
import ru.nyxsed.orders.model.MissionSessionState
import ru.nyxsed.orders.model.MissionUnitRole
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.SavedArmy
import ru.nyxsed.orders.model.UnitCatalogEntry
import ru.nyxsed.orders.model.WeaponProfile
import ru.nyxsed.orders.model.matchingUnitsForMissionRole
import ru.nyxsed.orders.model.rankSavedArmiesForMission

class MissionCatalogTest {

    @Test
    fun catalogContainsAll20ItsSeason17ScenariosAndChoices() {
        assertEquals(20, MissionCatalog.missions.size)
        assertEquals(15, MissionCatalog.itsScenarios.size)
        assertEquals(5, MissionCatalog.directActionScenarios.size)
        assertEquals(20, MissionCatalog.missions.map { it.id }.distinct().size)
        assertTrue(MissionCatalog.missions.all { it.officialUrl.startsWith("https://experience.corvusbelli.com/en/game-content/") })
        assertEquals(20, MissionCatalog.missions.map { it.officialUrl }.distinct().size)

        val corporate = MissionCatalog.byId("corporate_appropriation")
        assertNotNull(corporate)
        assertEquals(2, corporate!!.classifiedCount)

        val lastLaunch = MissionCatalog.byId("last_launch")
        assertNotNull(lastLaunch)
        assertEquals(
            listOf("DOWNLOAD ID", "SWAP ID", "EXTRACT IDENTIFIED TROOPER"),
            lastLaunch!!.uniqueSkills.map { it.name }
        )

        val superiority = MissionCatalog.byId("superiority")
        assertNotNull(superiority)
        assertTrue(superiority!!.specialRulesEn.any { it.contains("Initiative order") })
        assertTrue(superiority.specialRulesEn.any { it.contains("Dominant Key Ops") })

        val doubleBind = MissionCatalog.byId("double_bind")
        assertNotNull(doubleBind)
        assertEquals(listOf("encryption", "sabotage", "secure_vector"), doubleBind!!.choices.map { it.id })
        assertEquals(listOf("ACTIVATE ANTENNA", "ACTIVATE ANTENNA (DESTROYED)"), doubleBind.uniqueSkills.map { it.name })
        assertEquals(MissionUnitRole.SPECIALIST_TROOPS, doubleBind.uniqueSkills[0].requiredRole)
        assertEquals(MissionUnitRole.HACKER, doubleBind.uniqueSkills[1].requiredRole)

        // Data-Harvest: 3 Tech-Coffins on centerline, NO ZO markers on map, 3 scenario skills
        val dataHarvest = MissionCatalog.byId("data_harvest")!!
        assertEquals(3, dataHarvest.mapSpec.markers.count { it.type == MapMarkerType.TECH_COFFIN })
        assertEquals(0, dataHarvest.mapSpec.markers.count { it.type == MapMarkerType.ZONE })
        assertEquals(3, dataHarvest.uniqueSkills.size)
        assertEquals(MissionUnitRole.ENGINEER_HACKER_DEACTIVATOR, dataHarvest.uniqueSkills[2].requiredRole)

        // The Dig: 3 Consoles along diagonal + 2 scenario skills
        val theDig = MissionCatalog.byId("the_dig")!!
        assertEquals(3, theDig.mapSpec.markers.count { it.type == MapMarkerType.CONSOLE })
        assertEquals(2, theDig.uniqueSkills.size)

        // Neutralization: 2 Tech Boxes + 4 Neutralizing Antennas + 4 Neutralization Areas
        val neutralization = MissionCatalog.byId("neutralization")!!
        assertEquals(2, neutralization.mapSpec.markers.count { it.type == MapMarkerType.TECH_COFFIN })
        assertEquals(4, neutralization.mapSpec.markers.count { it.type == MapMarkerType.ANTENNA })
        assertEquals(4, neutralization.mapSpec.markers.count { it.type == MapMarkerType.ZONE })

        val criticalIntervention = MissionCatalog.byId("critical_intervention")
        assertNotNull(criticalIntervention)
        assertEquals(listOf("attacker", "defender"), criticalIntervention!!.choices.map { it.id })
    }

    @Test
    fun matchesRosterUnitsForMissionRoles() {
        val catalog = ArmyCatalog(
            version = "test",
            types = mapOf(1 to "LI", 5 to "REM", 3 to "HI"),
            categories = emptyMap(),
            chars = emptyMap(),
            skills = mapOf(
                26 to KeywordEntry("Chain of Command", ""),
                49 to KeywordEntry("Engineer", ""),
                53 to KeywordEntry("Doctor", ""),
                1000 to KeywordEntry("Hacker", ""),
                1010 to KeywordEntry("Forward Observer", "")
            ),
            equips = mapOf(
                200 to KeywordEntry("Baggage", "")
            ),
            ammo = emptyMap(),
            weaponProps = emptyMap(),
            weapons = mapOf(
                17 to listOf(
                    WeaponProfile(17, "D-Charges", "WEAPON", "1", "6", "ARM/2", "3", "AP+Exp", "CC Mode", emptyList(), listOf("Anti-materiel", "CC"))
                ),
                99 to listOf(
                    WeaponProfile(99, "Feuerbach", "WEAPON", "2", "14", "ARM", "2", "DA", "Burst Mode", emptyList(), listOf("Anti-materiel"))
                ),
                100 to listOf(
                    WeaponProfile(100, "DA CC Weapon", "WEAPON", "1", "PH", "ARM", "2", "DA", "", emptyList(), listOf("Anti-materiel", "CC"))
                )
            ),
            units = mapOf(
                "1-1-1" to UnitCatalogEntry(
                    key = "1-1-1",
                    unitName = "Interventor",
                    optionName = "Hacker",
                    points = 25,
                    swc = "0.5",
                    typeName = "LI",
                    categoryName = "Line Troops",
                    stats = "W 1",
                    skillIds = listOf(1000, 1010),
                    charIds = emptyList(),
                    equipIds = emptyList(),
                    weaponIds = emptyList()
                ),
                "2-1-1" to UnitCatalogEntry(
                    key = "2-1-1",
                    unitName = "NonSpecCoC",
                    optionName = "CoC",
                    points = 30,
                    swc = "0",
                    typeName = "HI",
                    categoryName = "Elite Troops",
                    stats = "W 2",
                    skillIds = listOf(26),
                    charIds = emptyList(),
                    equipIds = emptyList(),
                    weaponIds = emptyList(),
                    skillExtras = mapOf(26 to listOf("Non Specialist"))
                ),
                "3-1-1" to UnitCatalogEntry(
                    key = "3-1-1",
                    unitName = "Transductor Zond",
                    optionName = "Baggage REM",
                    points = 8,
                    swc = "0",
                    typeName = "REM",
                    categoryName = "Support Troops",
                    stats = "W 1",
                    skillIds = emptyList(),
                    charIds = emptyList(),
                    equipIds = listOf(200),
                    weaponIds = emptyList()
                ),
                "4-1-1" to UnitCatalogEntry(
                    key = "4-1-1",
                    unitName = "Clockmaker",
                    optionName = "Clockmaker (Engineer)",
                    points = 18,
                    swc = "0",
                    typeName = "LI",
                    categoryName = "Support Troops",
                    stats = "W 1",
                    skillIds = listOf(49),
                    charIds = emptyList(),
                    equipIds = emptyList(),
                    weaponIds = listOf(17)
                ),
                "5-1-1" to UnitCatalogEntry(
                    key = "5-1-1",
                    unitName = "Griffin",
                    optionName = "Griffin (Feuerbach)",
                    points = 35,
                    swc = "1.5",
                    typeName = "HI",
                    categoryName = "Veteran Troops",
                    stats = "W 2",
                    skillIds = emptyList(),
                    charIds = emptyList(),
                    equipIds = emptyList(),
                    weaponIds = listOf(99)
                ),
                "6-1-1" to UnitCatalogEntry(
                    key = "6-1-1",
                    unitName = "Knight",
                    optionName = "Knight (DA CC)",
                    points = 32,
                    swc = "0",
                    typeName = "HI",
                    categoryName = "Elite Troops",
                    stats = "W 2",
                    skillIds = emptyList(),
                    charIds = emptyList(),
                    equipIds = emptyList(),
                    weaponIds = listOf(100)
                )
            )
        )

        val roster = ArmyRoster(
            armyName = "Test",
            sectorialId = 503,
            sectorialName = "Bakunin",
            maxPoints = 300,
            units = listOf(
                RosterUnit(id = 1, groupIndex = 0, unitId = 1, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1)),
                RosterUnit(id = 2, groupIndex = 0, unitId = 2, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1, lieutenant = 1)),
                RosterUnit(id = 3, groupIndex = 0, unitId = 3, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1)),
                RosterUnit(id = 4, groupIndex = 1, unitId = 4, profileGroupId = 1, optionId = 1, orders = OrderCounts(irregular = 1)),
                RosterUnit(id = 5, groupIndex = 0, unitId = 5, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1)),
                RosterUnit(id = 6, groupIndex = 0, unitId = 6, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1))
            )
        )

        // Specialists: Interventor (Hacker) + Clockmaker (Engineer); NonSpecCoC is excluded!
        val specs = matchingUnitsForMissionRole(MissionUnitRole.SPECIALIST_TROOPS, roster, catalog)
        assertEquals(listOf(1, 4), specs.map { it.unit.id })
        // Display name uses optionName only, not "unitName — optionName"
        assertEquals("Hacker", specs.first().displayName)
        assertEquals("Clockmaker (Engineer)", specs.last().displayName)

        // Hackers: only Interventor
        val hackers = matchingUnitsForMissionRole(MissionUnitRole.HACKER, roster, catalog)
        assertEquals(listOf(1), hackers.map { it.unit.id })

        // Forward Observer bonus (Provisioning): only Interventor
        val forwardObservers = matchingUnitsForMissionRole(MissionUnitRole.FORWARD_OBSERVER, roster, catalog)
        assertEquals(listOf(1), forwardObservers.map { it.unit.id })

        // Engineer / D-Charges / Anti-materiel CC: Clockmaker (4) and Knight (6), NOT Griffin Feuerbach (5)!
        val sabotage = matchingUnitsForMissionRole(MissionUnitRole.ENGINEER_OR_DCHARGES, roster, catalog)
        assertEquals(listOf(6, 4), sabotage.map { it.unit.id })
        assertTrue(sabotage.first { it.unit.id == 4 }.matchedBy.contains("Engineer"))
        assertTrue(sabotage.first { it.unit.id == 4 }.matchedBy.contains("D-Charges"))
        assertTrue(sabotage.first { it.unit.id == 6 }.matchedBy.contains("DA CC Weapon (Anti-materiel CC)"))

        // Key Ops: Regular + non-REM + non-VH -> 1, 2, 5, 6; excludes REM (3) and Irregular (4)
        val keyOps = matchingUnitsForMissionRole(MissionUnitRole.KEY_OPS_ELIGIBLE, roster, catalog)
        assertEquals(listOf(1, 2, 5, 6), keyOps.map { it.unit.id })

        // Baggage: Transductor Zond (3)
        val baggage = matchingUnitsForMissionRole(MissionUnitRole.BAGGAGE, roster, catalog)
        assertEquals(listOf(3), baggage.map { it.unit.id })

        // Lieutenant: NonSpecCoC (2)
        val lt = matchingUnitsForMissionRole(MissionUnitRole.LIEUTENANT, roster, catalog)
        assertEquals(listOf(2), lt.map { it.unit.id })
    }

    @Test
    fun appStateSerializesMissionSessionAndLockedChoices() {
        val original = AppState.createInitialState().copy(
            mission = MissionSessionState(
                selectedMissionId = "double_bind",
                lockedChoices = mapOf(
                    "double_bind" to "sabotage",
                    "critical_intervention" to "attacker"
                )
            )
        )
        val restored = AppState.fromJson(original.toJson())
        assertNotNull(restored)
        assertEquals(original.mission, restored!!.mission)
    }

    @Test
    fun ranksSavedArmiesBestFitFirstForMissionAndChoice() {
        val catalog = ArmyCatalog(
            version = "test",
            types = mapOf(1 to "LI", 3 to "HI"),
            categories = emptyMap(),
            chars = emptyMap(),
            skills = mapOf(
                49 to KeywordEntry("Engineer", ""),
                1000 to KeywordEntry("Hacker", "")
            ),
            equips = emptyMap(),
            ammo = emptyMap(),
            weaponProps = emptyMap(),
            weapons = mapOf(
                17 to listOf(
                    WeaponProfile(17, "D-Charges", "WEAPON", "1", "6", "ARM/2", "3", "AP+Exp", "CC Mode", emptyList(), listOf("Anti-materiel", "CC"))
                )
            ),
            units = mapOf(
                "1-1-1" to UnitCatalogEntry("1-1-1", "Line", "Rifleman", 10, "0", "LI", "Line Troops", "W 1", emptyList(), emptyList(), emptyList(), emptyList()),
                "2-1-1" to UnitCatalogEntry("2-1-1", "Tech", "Engineer", 18, "0", "LI", "Support Troops", "W 1", listOf(49), emptyList(), emptyList(), listOf(17)),
                "3-1-1" to UnitCatalogEntry("3-1-1", "Cyber", "Hacker", 25, "0.5", "LI", "Line Troops", "W 1", listOf(1000), emptyList(), emptyList(), emptyList())
            )
        )

        val savedNoTools = SavedArmy(1, "No Tools", "c1", 503, "Bakunin", 300, 1000L)
        val savedSabotage = SavedArmy(2, "Sabotage Crew", "c2", 503, "Bakunin", 300, 900L)
        val savedHackers = SavedArmy(3, "Hacker Crew", "c3", 503, "Bakunin", 300, 800L)

        val rosters = mapOf(
            "c1" to ArmyRoster("No Tools", 503, "Bakunin", 300, listOf(
                RosterUnit(1, 0, 1, 1, 1, OrderCounts(regular = 1))
            )),
            "c2" to ArmyRoster("Sabotage Crew", 503, "Bakunin", 300, listOf(
                RosterUnit(1, 0, 2, 1, 1, OrderCounts(regular = 1)),
                RosterUnit(2, 0, 2, 1, 1, OrderCounts(regular = 1))
            )),
            "c3" to ArmyRoster("Hacker Crew", 503, "Bakunin", 300, listOf(
                RosterUnit(1, 0, 3, 1, 1, OrderCounts(regular = 1)),
                RosterUnit(2, 0, 3, 1, 1, OrderCounts(regular = 1)),
                RosterUnit(3, 0, 3, 1, 1, OrderCounts(regular = 1))
            ))
        )

        val doubleBind = MissionCatalog.byId("double_bind")!!

        // Under SABOTAGE choice, Sabotage Crew (2 Engineers/D-Charges) must rank #1!
        val sabotageRank = rankSavedArmiesForMission(
            savedArmies = listOf(savedNoTools, savedSabotage, savedHackers),
            mission = doubleBind,
            lockedChoiceId = "sabotage",
            catalog = catalog,
            rosterLookup = { rosters[it.code] }
        )
        assertEquals("Sabotage Crew", sabotageRank.first().savedArmy.name)

        // Under ENCRYPTION choice, Hacker Crew (3 Specialists) must rank #1!
        val encryptionRank = rankSavedArmiesForMission(
            savedArmies = listOf(savedNoTools, savedSabotage, savedHackers),
            mission = doubleBind,
            lockedChoiceId = "encryption",
            catalog = catalog,
            rosterLookup = { rosters[it.code] }
        )
        assertEquals("Hacker Crew", encryptionRank.first().savedArmy.name)
    }
}
