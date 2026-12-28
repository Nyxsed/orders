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

    private fun count(state: AppState, groupIndex: Int, type: OrderType): Int =
        state.groups[groupIndex].orders.count { it.type == type }

    @Test
    fun importBuildsRosterWithOrderCounts() {
        val state = importedState()
        val roster = state.roster
        assertNotNull(roster)
        assertEquals("Test", roster!!.armyName)
        assertEquals(3, roster.units.size)
        assertEquals(listOf(0, 0, 1), roster.units.map { it.groupIndex })
        assertEquals(2, count(state, 0, OrderType.REGULAR))
        assertEquals(1, count(state, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, count(state, 1, OrderType.IRREGULAR))
        assertTrue(state.groups.flatMap { it.orders }.all { !it.isSpent })
    }

    @Test
    fun killAndResurrectAdjustOrdersOnlyInThatGroup() {
        val state = importedState()
        // Mark one regular order as spent to verify spent orders are preserved.
        val firstRegular = state.groups[0].orders.first { it.type == OrderType.REGULAR }
        val spentState = state.copy(
            groups = state.groups.mapIndexed { index, group ->
                if (index == 0) {
                    group.copy(orders = group.orders.map {
                        if (it.id == firstRegular.id) it.copy(isSpent = true) else it
                    })
                } else group
            }
        )

        val killed = spentState.changeRosterUnitState(1, RosterStateAction.KILL)
        val killedRoster = killed.roster!!
        assertTrue(killedRoster.units.first { it.id == 1 }.isDead)
        assertFalse(killedRoster.units.first { it.id == 1 }.isActive)
        assertEquals(1, count(killed, 0, OrderType.REGULAR))
        assertEquals(0, count(killed, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, count(killed, 1, OrderType.IRREGULAR))
        assertTrue(killed.groups[0].orders.single { it.type == OrderType.REGULAR }.isSpent)

        val resurrected = killed.changeRosterUnitState(1, RosterStateAction.RESURRECT)
        val unit = resurrected.roster!!.units.first { it.id == 1 }
        assertFalse(unit.isDead)
        assertTrue(unit.isActive)
        assertEquals(2, count(resurrected, 0, OrderType.REGULAR))
        assertEquals(1, count(resurrected, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, count(resurrected, 1, OrderType.IRREGULAR))
    }

    @Test
    fun statesIsolatedUnconsciousNwiAndClear() {
        val state = importedState()

        val isolated = state.changeRosterUnitState(2, RosterStateAction.TOGGLE_ISOLATED)
        assertTrue(isolated.roster!!.units.first { it.id == 2 }.isActive)
        assertTrue(isolated.roster!!.units.first { it.id == 2 }.isIsolated)
        assertEquals(1, count(isolated, 0, OrderType.REGULAR))
        assertEquals(1, count(isolated, 0, OrderType.IRREGULAR))

        val nwi = state.changeRosterUnitState(2, RosterStateAction.TOGGLE_NWI)
        assertTrue(nwi.roster!!.units.first { it.id == 2 }.isNwi)
        assertTrue(nwi.roster!!.units.first { it.id == 2 }.isActive)
        assertEquals(2, count(nwi, 0, OrderType.REGULAR))
        assertEquals(0, count(nwi, 0, OrderType.IRREGULAR))

        val unconscious = isolated.changeRosterUnitState(2, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertFalse(unconscious.roster!!.units.first { it.id == 2 }.isActive)
        assertEquals(1, count(unconscious, 0, OrderType.REGULAR))
        assertEquals(0, count(unconscious, 0, OrderType.IRREGULAR))

        val cleared = unconscious.changeRosterUnitState(2, RosterStateAction.CLEAR)
        val unit = cleared.roster!!.units.first { it.id == 2 }
        assertTrue(unit.isActive)
        assertFalse(unit.isIsolated)
        assertFalse(unit.isUnconscious)
        assertFalse(unit.isNwi)
        assertEquals(2, count(cleared, 0, OrderType.REGULAR))
        assertEquals(0, count(cleared, 0, OrderType.IRREGULAR))
    }

    @Test
    fun clearingFlagsOnDeadUnitDoesNotRestoreOrdersUntilResurrect() {
        val dead = importedState().changeRosterUnitState(3, RosterStateAction.KILL)
        assertEquals(0, count(dead, 1, OrderType.IRREGULAR))
        val cleared = dead.changeRosterUnitState(3, RosterStateAction.CLEAR)
        assertTrue(cleared.roster!!.units.first { it.id == 3 }.isActive)
        assertEquals(1, count(cleared, 1, OrderType.IRREGULAR))
    }
}
