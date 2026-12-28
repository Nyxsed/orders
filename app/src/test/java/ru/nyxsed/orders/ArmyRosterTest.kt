package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.ArmyCodeData
import ru.nyxsed.orders.model.ArmyCombatGroup
import ru.nyxsed.orders.model.ArmyImportPlanner
import ru.nyxsed.orders.model.ArmyMember
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.OrderType
import ru.nyxsed.orders.model.RosterStateAction
import ru.nyxsed.orders.model.changeRosterUnitState
import ru.nyxsed.orders.model.changeRosterWounds

class ArmyRosterTest {

    private fun member(unitId: Int) = ArmyMember(0, unitId, 1, 1)

    private fun importedState(): AppState {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "Test",
            maxPoints = 300,
            groups = listOf(
                ArmyCombatGroup(1, false, listOf(member(1), member(2))),
                ArmyCombatGroup(2, false, listOf(member(3)))
            )
        )
        val plan = ArmyImportPlanner.plan(data, sourceCode = "code") { m ->
            when (m.unitId) {
                1 -> OrderCounts(regular = 1, tactical = 1)
                2 -> OrderCounts(regular = 1)
                else -> OrderCounts(irregular = 1)
            }
        }
        return ArmyImportPlanner.buildState(plan, AppState.createInitialState())
    }

    private fun lieutenantState(): AppState {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "Lt test",
            maxPoints = 300,
            groups = listOf(
                ArmyCombatGroup(1, false, listOf(member(1), member(2))),
                ArmyCombatGroup(2, false, listOf(member(3)))
            )
        )
        val plan = ArmyImportPlanner.plan(data, sourceCode = "code") { m ->
            when (m.unitId) {
                1 -> OrderCounts(regular = 1, lieutenant = 1)
                2 -> OrderCounts(regular = 1, tactical = 1)
                else -> OrderCounts(regular = 1, irregular = 1)
            }
        }
        return ArmyImportPlanner.buildState(plan, AppState.createInitialState())
    }

    private fun available(state: AppState, groupIndex: Int, type: OrderType): Int =
        state.groups[groupIndex].orders.count { it.type == type && !it.isBlocked }

    private fun blocked(state: AppState, groupIndex: Int): List<ru.nyxsed.orders.model.Order> =
        state.groups[groupIndex].orders.filter { it.isBlocked }

    @Test
    fun importBuildsRosterWithOrderCounts() {
        val state = importedState()
        val roster = state.roster
        assertNotNull(roster)
        assertEquals("Test", roster!!.armyName)
        assertEquals(3, roster.units.size)
        assertEquals(listOf(0, 0, 1), roster.units.map { it.groupIndex })
        assertEquals(2, available(state, 0, OrderType.REGULAR))
        assertEquals(1, available(state, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, available(state, 1, OrderType.IRREGULAR))
        assertTrue(state.groups.flatMap { it.orders }.all { !it.isSpent })
        assertTrue(state.groups.flatMap { it.orders }.all { it.sourceUnitId != null })
    }

    @Test
    fun killBlocksOrdersGreySpentAndResurrectRestoresThem() {
        val state = importedState()
        val spentState = state.copy(
            groups = state.groups.mapIndexed { index, group ->
                if (index == 0) {
                    val targetId = group.orders.first { it.type == OrderType.REGULAR && it.sourceUnitId == 1 }.id
                    group.copy(orders = group.orders.map {
                        if (it.id == targetId) it.copy(isSpent = true) else it
                    })
                } else group
            }
        )

        val killed = spentState.changeRosterUnitState(1, RosterStateAction.KILL)
        val killedUnit = killed.roster!!.units.first { it.id == 1 }
        assertTrue(killedUnit.isDead)
        assertFalse(killedUnit.isActive)
        assertEquals(1, available(killed, 0, OrderType.REGULAR))
        assertEquals(0, available(killed, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, available(killed, 1, OrderType.IRREGULAR))
        assertEquals(2, blocked(killed, 0).size)
        assertTrue(blocked(killed, 0).all { it.isSpent })
        assertTrue(blocked(killed, 0).all { it.sourceUnitId == 1 })
        // Orders of other models are still clickable/available.
        assertEquals(1, killed.groups[0].orders.count { !it.isBlocked })

        val resurrected = killed.changeRosterUnitState(1, RosterStateAction.RESURRECT)
        val unit = resurrected.roster!!.units.first { it.id == 1 }
        assertFalse(unit.isDead)
        assertTrue(unit.isActive)
        assertEquals(2, available(resurrected, 0, OrderType.REGULAR))
        assertEquals(1, available(resurrected, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, available(resurrected, 1, OrderType.IRREGULAR))
        assertTrue(blocked(resurrected, 0).isEmpty())
    }

    @Test
    fun statesIsolatedUnconsciousNwiAndClear() {
        val state = importedState()

        val isolated = state.changeRosterUnitState(2, RosterStateAction.TOGGLE_ISOLATED)
        assertTrue(isolated.roster!!.units.first { it.id == 2 }.isActive)
        assertTrue(isolated.roster!!.units.first { it.id == 2 }.isIsolated)
        assertEquals(1, available(isolated, 0, OrderType.REGULAR))
        assertEquals(1, available(isolated, 0, OrderType.IRREGULAR))
        assertEquals(0, blocked(isolated, 0).size)

        val nwi = state.changeRosterUnitState(2, RosterStateAction.TOGGLE_NWI)
        assertTrue(nwi.roster!!.units.first { it.id == 2 }.isNwi)
        assertTrue(nwi.roster!!.units.first { it.id == 2 }.isActive)
        assertEquals(2, available(nwi, 0, OrderType.REGULAR))
        assertEquals(0, available(nwi, 0, OrderType.IRREGULAR))

        val unconscious = isolated.changeRosterUnitState(2, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertFalse(unconscious.roster!!.units.first { it.id == 2 }.isActive)
        assertEquals(1, available(unconscious, 0, OrderType.REGULAR))
        assertEquals(0, available(unconscious, 0, OrderType.IRREGULAR))
        assertEquals(1, blocked(unconscious, 0).size)

        val cleared = unconscious.changeRosterUnitState(2, RosterStateAction.CLEAR)
        val unit = cleared.roster!!.units.first { it.id == 2 }
        assertTrue(unit.isActive)
        assertFalse(unit.isIsolated)
        assertFalse(unit.isUnconscious)
        assertFalse(unit.isNwi)
        assertEquals(2, available(cleared, 0, OrderType.REGULAR))
        assertEquals(0, available(cleared, 0, OrderType.IRREGULAR))
        assertEquals(0, blocked(cleared, 0).size)
    }

    @Test
    fun clearingFlagsOnDeadUnitRestoresOrders() {
        val dead = importedState().changeRosterUnitState(3, RosterStateAction.KILL)
        assertEquals(0, available(dead, 1, OrderType.IRREGULAR))
        assertEquals(1, blocked(dead, 1).size)
        val cleared = dead.changeRosterUnitState(3, RosterStateAction.CLEAR)
        assertTrue(cleared.roster!!.units.first { it.id == 3 }.isActive)
        assertEquals(1, available(cleared, 1, OrderType.IRREGULAR))
        assertEquals(0, blocked(cleared, 1).size)
    }

    @Test
    fun lieutenantDeathEnablesLossOfLtAndTurnsOtherRegularsIrregular() {
        val state = lieutenantState()
        assertEquals(1, available(state, 0, OrderType.LIEUTENANT))
        assertEquals(2, available(state, 0, OrderType.REGULAR))
        assertFalse(state.isLossOfLt)

        val killed = state.changeRosterUnitState(1, RosterStateAction.KILL)
        assertTrue(killed.isLossOfLt)
        // Lieutenant's own orders are blocked grey and spent (Regular + Lieutenant).
        assertEquals(2, blocked(killed, 0).size)
        assertTrue(blocked(killed, 0).all { it.isSpent })
        assertEquals(0, available(killed, 0, OrderType.LIEUTENANT))
        // Other unit's Regular becomes Irregular, Tactical remains.
        assertEquals(0, available(killed, 0, OrderType.REGULAR))
        assertEquals(1, available(killed, 0, OrderType.IRREGULAR))
        assertEquals(1, available(killed, 0, OrderType.TACTICAL_AWARENESS))
        // Group 2: regular + irregular both become Irregular.
        assertEquals(2, available(killed, 1, OrderType.IRREGULAR))
    }

    @Test
    fun tacticalAwarenessOrderIsBlockedWhenItsOwnerDies() {
        val state = lieutenantState()
        val dead = state.changeRosterUnitState(2, RosterStateAction.KILL)
        assertTrue(blocked(dead, 0).any { it.type == OrderType.TACTICAL_AWARENESS })
        assertEquals(0, available(dead, 0, OrderType.TACTICAL_AWARENESS))
        // Other tactical-free units remain available.
        assertEquals(1, available(dead, 0, OrderType.REGULAR))
    }

    @Test
    fun rosterStateRoundTripsThroughJson() {
        val state = lieutenantState()
            .changeRosterUnitState(1, RosterStateAction.KILL)
            .changeRosterWounds(2, -1)
            .changeRosterUnitState(2, RosterStateAction.TOGGLE_ISOLATED)
        val restored = AppState.fromJson(state.toJson())
        assertNotNull(restored)
        restored!!
        assertTrue(restored.isLossOfLt)
        assertEquals(3, restored.roster!!.units.size)
        val blockedOrders = restored.groups[0].orders.filter { it.isBlocked }
        assertEquals(2, blockedOrders.size)
        assertTrue(blockedOrders.all { it.isSpent })
        val unit2 = restored.roster!!.units.first { it.id == 2 }
        assertTrue(unit2.isIsolated)
        assertEquals(0, unit2.currentWounds)
        assertTrue(restored.groups[0].orders.any { it.type == OrderType.TACTICAL_AWARENESS && !it.isBlocked })
        // Group 2 regular+irregular orders became Irregular due to Loss of LT.
        assertEquals(2, restored.groups[1].orders.count { it.type == OrderType.IRREGULAR && !it.isBlocked })
    }

    @Test
    fun offTableDeploymentFlagsOrdersWithSpecialFrame() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "Hidden",
            maxPoints = 300,
            groups = listOf(ArmyCombatGroup(1, false, listOf(member(1), member(2))))
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            lookup = { OrderCounts(regular = 1) },
            offTableLookup = { it.unitId == 2 }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val orders = state.groups[0].orders
        assertEquals(2, orders.size)
        val normal = orders.first { it.sourceUnitId == 1 }
        val offTable = orders.first { it.sourceUnitId == 2 }
        assertFalse(normal.isSpecialFrame)
        assertTrue(offTable.isSpecialFrame)
        assertFalse(offTable.isBlocked)
        assertFalse(offTable.isSpent)
    }

    @Test
    fun woundsCounterClampsAndPersistsInRoster() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "Wounds",
            maxPoints = 300,
            groups = listOf(ArmyCombatGroup(1, false, listOf(member(1))))
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            lookup = { OrderCounts(regular = 1) },
            woundsLookup = { 3 }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val unit = state.roster!!.units.single()
        assertEquals(3, unit.maxWounds)
        assertEquals(3, unit.currentWounds)

        val damaged = state.changeRosterWounds(unit.id, -2)
        assertEquals(1, damaged.roster!!.units.single().currentWounds)
        val over = damaged.changeRosterWounds(unit.id, -5)
        assertEquals(0, over.roster!!.units.single().currentWounds)
        val healed = over.changeRosterWounds(unit.id, 10)
        assertEquals(3, healed.roster!!.units.single().currentWounds)
    }
}
