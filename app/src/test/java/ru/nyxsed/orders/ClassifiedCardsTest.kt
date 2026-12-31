package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.ClassifiedDeck
import ru.nyxsed.orders.model.ClassifiedSessionState
import ru.nyxsed.orders.model.KeywordEntry
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.UnitCatalogEntry
import ru.nyxsed.orders.model.WeaponProfile
import ru.nyxsed.orders.model.matchingUnitsForCard

class ClassifiedCardsTest {

    @Test
    fun deckHasAll20UniqueCardsAndSecureHvt() {
        assertEquals(20, ClassifiedDeck.cards.size)
        assertEquals((1..20).toList(), ClassifiedDeck.cards.map { it.number })
        assertEquals(20, ClassifiedDeck.cards.map { it.id }.distinct().size)
        assertNotNull(ClassifiedDeck.byId(ClassifiedDeck.SECURE_HVT_ID))
        assertTrue(ClassifiedDeck.missions.isNotEmpty())
    }

    @Test
    fun matchesRosterUnitsByTypeCategorySkillEquipWeaponAndLieutenant() {
        val catalog = ArmyCatalog(
            version = "test",
            types = mapOf(1 to "LI", 2 to "MI", 3 to "HI"),
            categories = mapOf(2 to "Line Troops", 4 to "Veteran Troops", 5 to "Elite Troops"),
            chars = emptyMap(),
            skills = mapOf(
                26 to KeywordEntry("Chain of Command", ""),
                49 to KeywordEntry("Engineer", ""),
                53 to KeywordEntry("Doctor", ""),
                59 to KeywordEntry("Forward Observer", ""),
                65 to KeywordEntry("Sensor", ""),
                211 to KeywordEntry("NCO", ""),
                1000 to KeywordEntry("Hacker", "")
            ),
            equips = mapOf(
                100 to KeywordEntry("Hacking Device", ""),
                114 to KeywordEntry("Multispectral Visor L1", "")
            ),
            ammo = emptyMap(),
            weaponProps = emptyMap(),
            weapons = mapOf(
                17 to listOf(
                    WeaponProfile(17, "D-Charges", "WEAPON", "1", "6", "ARM/2", "3", "AP+Exp", "", emptyList(), emptyList())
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
                    stats = "MOV 4-4 · W 1",
                    skillIds = listOf(1000),
                    charIds = emptyList(),
                    equipIds = listOf(100),
                    weaponIds = emptyList()
                ),
                "2-1-1" to UnitCatalogEntry(
                    key = "2-1-1",
                    unitName = "Clockmaker",
                    optionName = "Engineer",
                    points = 18,
                    swc = "0",
                    typeName = "LI",
                    categoryName = "Support Troops",
                    stats = "MOV 4-4 · W 1",
                    skillIds = listOf(49),
                    charIds = emptyList(),
                    equipIds = emptyList(),
                    weaponIds = listOf(17)
                ),
                "3-1-1" to UnitCatalogEntry(
                    key = "3-1-1",
                    unitName = "Riot Grrl",
                    optionName = "Spitfire",
                    points = 33,
                    swc = "1.5",
                    typeName = "HI",
                    categoryName = "Veteran Troops",
                    stats = "MOV 4-4 · W 2",
                    skillIds = emptyList(),
                    charIds = emptyList(),
                    equipIds = listOf(114),
                    weaponIds = emptyList()
                ),
                "4-1-1" to UnitCatalogEntry(
                    key = "4-1-1",
                    unitName = "Moderators",
                    optionName = "Lieutenant",
                    points = 9,
                    swc = "0",
                    typeName = "LI",
                    categoryName = "Line Troops",
                    stats = "MOV 4-4 · W 1",
                    skillIds = emptyList(),
                    charIds = emptyList(),
                    equipIds = emptyList(),
                    weaponIds = emptyList()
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
                RosterUnit(id = 2, groupIndex = 0, unitId = 2, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1), isUnconscious = true),
                RosterUnit(id = 3, groupIndex = 1, unitId = 3, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1)),
                RosterUnit(id = 4, groupIndex = 0, unitId = 4, profileGroupId = 1, optionId = 1, orders = OrderCounts(regular = 1, lieutenant = 1))
            )
        )

        // #1 HVT: Follow Up -> MI or HI -> Riot Grrl
        val followUp = matchingUnitsForCard(ClassifiedDeck.byId("hvt_follow_up")!!, roster, catalog)
        assertEquals(listOf(3), followUp.map { it.unit.id })
        assertEquals(listOf("HI"), followUp.first().matchedBy)

        // #7 Sabotage -> D-Charges -> Clockmaker (marked inactive because unconscious)
        val sabotage = matchingUnitsForCard(ClassifiedDeck.byId("sabotage")!!, roster, catalog)
        assertEquals(listOf(2), sabotage.map { it.unit.id })
        assertFalse(sabotage.first().isActive)
        assertEquals(listOf("D-Charges"), sabotage.first().matchedBy)

        // #14 Data Scan -> Hacker -> Interventor
        val dataScan = matchingUnitsForCard(ClassifiedDeck.byId("data_scan")!!, roster, catalog)
        assertEquals(listOf(1), dataScan.map { it.unit.id })

        // #15 HVT: Designation -> FO or Hacking Device -> Interventor
        val designation = matchingUnitsForCard(ClassifiedDeck.byId("hvt_designation")!!, roster, catalog)
        assertEquals(listOf(1), designation.map { it.unit.id })
        assertEquals(listOf("Hacking Device"), designation.first().matchedBy)

        // #3 HVT: Identity Check -> MSV L1 -> Riot Grrl
        val idCheck = matchingUnitsForCard(ClassifiedDeck.byId("hvt_identity_check")!!, roster, catalog)
        assertEquals(listOf(3), idCheck.map { it.unit.id })

        // #20 HVT: Assassination -> Lieutenant (via RosterUnit.isLieutenant) -> Moderators
        val assassination = matchingUnitsForCard(ClassifiedDeck.byId("hvt_assassination")!!, roster, catalog)
        assertEquals(listOf(4), assassination.map { it.unit.id })
        assertEquals(listOf("Lieutenant"), assassination.first().matchedBy)

        // #17 Predator -> Any Trooper -> all 4 units, active first
        val predator = matchingUnitsForCard(ClassifiedDeck.byId("predator")!!, roster, catalog)
        assertEquals(4, predator.size)
        assertFalse(predator.last().isActive)
    }

    @Test
    fun appStateSerializesAndDeserializesClassifiedSession() {
        val original = AppState.createInitialState().copy(
            classifieds = ClassifiedSessionState(
                selectedMissionId = "akial_interference",
                selectedCardIds = listOf("data_scan", "sabotage"),
                completedCardIds = setOf("data_scan"),
                discardedCardIds = listOf("mapping"),
                pendingOfferIds = listOf("predator", "vigilance"),
                privateCardIds = setOf("data_scan")
            )
        )
        val restored = AppState.fromJson(original.toJson())
        assertNotNull(restored)
        assertEquals(original.classifieds, restored!!.classifieds)
    }
}
