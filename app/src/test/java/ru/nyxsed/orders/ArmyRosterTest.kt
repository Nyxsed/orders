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
import ru.nyxsed.orders.model.FireteamType
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.OrderType
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.RosterMechanicKind
import ru.nyxsed.orders.model.RosterStateAction
import ru.nyxsed.orders.model.changeRosterUnitState
import ru.nyxsed.orders.model.changeRosterWounds
import ru.nyxsed.orders.model.moveRosterUnitToGroup
import ru.nyxsed.orders.model.setRosterMechanicRoll
import ru.nyxsed.orders.model.syncRosterOrders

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
        state.groups[groupIndex].orders.count { it.type == type && it.isAvailableForPool }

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
    fun unconsciousBlocksOrdersGreySpentAndRecoveryRestoresThem() {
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

        val down = spentState.changeRosterUnitState(1, RosterStateAction.TOGGLE_UNCONSCIOUS)
        val downUnit = down.roster!!.units.first { it.id == 1 }
        assertTrue(downUnit.isUnconscious)
        assertFalse(downUnit.isActive)
        assertEquals(1, available(down, 0, OrderType.REGULAR))
        assertEquals(0, available(down, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, available(down, 1, OrderType.IRREGULAR))
        assertEquals(2, blocked(down, 0).size)
        // Blocked orders stay active (not auto-spent); an already spent order remains spent.
        assertTrue(blocked(down, 0).any { it.type == OrderType.REGULAR && it.isSpent })
        assertTrue(blocked(down, 0).any { it.type == OrderType.TACTICAL_AWARENESS && !it.isSpent })
        assertTrue(blocked(down, 0).all { it.sourceUnitId == 1 })
        assertEquals(1, down.groups[0].orders.count { !it.isBlocked })

        val revived = down.changeRosterUnitState(1, RosterStateAction.TOGGLE_UNCONSCIOUS)
        val unit = revived.roster!!.units.first { it.id == 1 }
        assertFalse(unit.isUnconscious)
        assertTrue(unit.isActive)
        assertEquals(2, available(revived, 0, OrderType.REGULAR))
        assertEquals(1, available(revived, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, available(revived, 1, OrderType.IRREGULAR))
        assertTrue(blocked(revived, 0).isEmpty())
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
    fun clearingFlagsOnUnconsciousUnitRestoresOrders() {
        val down = importedState().changeRosterUnitState(3, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertEquals(0, available(down, 1, OrderType.IRREGULAR))
        assertEquals(1, blocked(down, 1).size)
        val cleared = down.changeRosterUnitState(3, RosterStateAction.CLEAR)
        assertTrue(cleared.roster!!.units.first { it.id == 3 }.isActive)
        assertEquals(1, available(cleared, 1, OrderType.IRREGULAR))
        assertEquals(0, blocked(cleared, 1).size)
    }

    @Test
    fun lieutenantLossEnablesLossOfLtAndTurnsOtherRegularsIrregular() {
        val state = lieutenantState()
        assertEquals(1, available(state, 0, OrderType.LIEUTENANT))
        assertEquals(2, available(state, 0, OrderType.REGULAR))
        assertFalse(state.isLossOfLt)

        val down = state.changeRosterUnitState(1, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertTrue(down.isLossOfLt)
        assertEquals(2, blocked(down, 0).size)
        assertTrue(blocked(down, 0).all { !it.isSpent })
        assertEquals(0, available(down, 0, OrderType.LIEUTENANT))
        assertEquals(0, available(down, 0, OrderType.REGULAR))
        assertEquals(1, available(down, 0, OrderType.IRREGULAR))
        assertEquals(1, available(down, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(2, available(down, 1, OrderType.IRREGULAR))
    }

    @Test
    fun appointingNewLieutenantCancelsLossOfLtAndMovesLtOrder() {
        val state = lieutenantState().changeRosterUnitState(1, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertTrue(state.isLossOfLt)

        val appointed = state.changeRosterUnitState(2, RosterStateAction.APPOINT_LIEUTENANT)
        assertFalse(appointed.isLossOfLt)
        val newLt = appointed.roster!!.units.first { it.id == 2 }
        val oldLt = appointed.roster!!.units.first { it.id == 1 }
        assertTrue(newLt.isLieutenant)
        assertFalse(oldLt.isLieutenant)
        assertTrue(oldLt.isUnconscious)
        assertEquals(1, available(appointed, 0, OrderType.LIEUTENANT))
        // New Lt is active: its base Regular order is Regular again, no more LoL conversion.
        assertEquals(1, available(appointed, 0, OrderType.REGULAR))
        assertEquals(0, available(appointed, 0, OrderType.IRREGULAR))
        assertEquals(1, available(appointed, 0, OrderType.TACTICAL_AWARENESS))
        // Old Lt's own Regular order remains blocked grey and it lost its Lt order.
        assertEquals(1, blocked(appointed, 0).size)
        assertTrue(blocked(appointed, 0).all { it.sourceUnitId == 1 })
    }

    @Test
    fun tacticalAwarenessOrderIsBlockedWhenItsOwnerGoesDown() {
        val state = lieutenantState()
        val down = state.changeRosterUnitState(2, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertTrue(blocked(down, 0).any { it.type == OrderType.TACTICAL_AWARENESS })
        assertEquals(0, available(down, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, available(down, 0, OrderType.REGULAR))
    }

    @Test
    fun rosterStateRoundTripsThroughJson() {
        val state = lieutenantState()
            .changeRosterUnitState(1, RosterStateAction.TOGGLE_UNCONSCIOUS)
            .changeRosterUnitState(2, RosterStateAction.TOGGLE_ISOLATED)
        val restored = AppState.fromJson(state.toJson())
        assertNotNull(restored)
        restored!!
        assertTrue(restored.isLossOfLt)
        assertEquals(3, restored.roster!!.units.size)
        val blockedOrders = restored.groups[0].orders.filter { it.isBlocked }
        assertEquals(2, blockedOrders.size)
        assertTrue(blockedOrders.all { !it.isSpent })
        val unit2 = restored.roster!!.units.first { it.id == 2 }
        assertTrue(unit2.isIsolated)
        assertEquals("code", restored.roster!!.sourceCode)
        assertTrue(restored.groups[0].orders.any { it.type == OrderType.TACTICAL_AWARENESS && !it.isBlocked })
        assertEquals(2, restored.groups[1].orders.count { it.type == OrderType.IRREGULAR && !it.isBlocked })
    }

    @Test
    fun offTableDeploymentFrameDisappearsAfterDeploying() {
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
            offTableLookup = { it.unitId == 2 },
            lookup = { OrderCounts(regular = 1) }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val hiddenUnit = state.roster!!.units.first { it.unitId == 2 }
        assertTrue(state.groups[0].orders.first { it.sourceUnitId == hiddenUnit.id }.isSpecialFrame)
        assertFalse(state.groups[0].orders.first { it.sourceUnitId != hiddenUnit.id }.isSpecialFrame)
        // Off-table order is its own order and excluded from available pool counters.
        assertEquals(1, available(state, 0, OrderType.REGULAR))
        assertFalse(state.groups[0].orders.first { it.sourceUnitId == hiddenUnit.id }.isAvailableForPool)

        val deployed = state.changeRosterUnitState(hiddenUnit.id, RosterStateAction.TOGGLE_DEPLOYED)
        assertTrue(deployed.roster!!.units.first { it.unitId == 2 }.isDeployed)
        assertFalse(deployed.groups[0].orders.any { it.isSpecialFrame })
        assertTrue(deployed.groups[0].orders.all { !it.isBlocked && !it.isSpent })
        assertEquals(2, available(deployed, 0, OrderType.REGULAR))
    }

    @Test
    fun hiddenOrAirborneLieutenantStartsInLossOfLtUntilDeployed() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "Hidden Lt",
            maxPoints = 300,
            groups = listOf(ArmyCombatGroup(1, false, listOf(member(1), member(2))))
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            offTableLookup = { it.unitId == 1 },
            lookup = { m ->
                if (m.unitId == 1) OrderCounts(regular = 1, lieutenant = 1)
                else OrderCounts(regular = 1)
            }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        assertTrue(state.isLossOfLt)
        val lt = state.roster!!.units.first { it.unitId == 1 }
        assertTrue(lt.isOffTable)
        assertTrue(state.groups[0].orders.first { it.sourceUnitId == lt.id }.isSpecialFrame)

        val deployed = state.changeRosterUnitState(lt.id, RosterStateAction.TOGGLE_DEPLOYED)
        assertFalse(deployed.isLossOfLt)
        val deployedLt = deployed.roster!!.units.first { it.unitId == 1 }
        assertFalse(deployedLt.isOffTable)
        assertFalse(deployed.groups[0].orders.any { it.isSpecialFrame })
        assertEquals(1, available(deployed, 0, OrderType.LIEUTENANT))
        assertEquals(2, available(deployed, 0, OrderType.REGULAR))
    }

    @Test
    fun ncoReplacesLieutenantOrderWithTacticalOrderAndUsesIt() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "NCO test",
            maxPoints = 300,
            groups = listOf(
                ArmyCombatGroup(1, false, listOf(member(1), member(2))),
                ArmyCombatGroup(2, false, listOf(member(3)))
            )
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            ncoLookup = { it.unitId == 2 },
            lookup = { m ->
                when (m.unitId) {
                    1 -> OrderCounts(regular = 1, lieutenant = 1)
                    else -> OrderCounts(regular = 1)
                }
            }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val ltUnit = state.roster!!.units.first { it.unitId == 1 }
        val ncoUnit = state.roster!!.units.first { it.unitId == 2 }
        assertTrue(ncoUnit.hasNco)
        // Lt keeps its Regular order but loses the blue Lt order; NCO gets a purple Tactical order instead.
        assertEquals(0, available(state, 0, OrderType.LIEUTENANT))
        assertEquals(2, available(state, 0, OrderType.REGULAR))
        assertEquals(1, available(state, 0, OrderType.TACTICAL_AWARENESS))
        val tactical = state.groups[0].orders.first { it.type == OrderType.TACTICAL_AWARENESS }
        assertEquals(ncoUnit.id, tactical.sourceUnitId)
        assertEquals(1, state.groups[1].orders.size)

        // Isolated NCO cannot use/replace Lt orders -> Lt order returns.
        val isolatedNco = state.changeRosterUnitState(ncoUnit.id, RosterStateAction.TOGGLE_ISOLATED)
        assertEquals(0, available(isolatedNco, 0, OrderType.TACTICAL_AWARENESS))
        assertEquals(1, available(isolatedNco, 0, OrderType.LIEUTENANT))
        assertEquals(ltUnit.id, isolatedNco.groups[0].orders.first { it.type == OrderType.LIEUTENANT }.sourceUnitId)

        // Clearing NCO restores the transfer.
        val restored = isolatedNco.changeRosterUnitState(ncoUnit.id, RosterStateAction.CLEAR)
        assertEquals(0, available(restored, 0, OrderType.LIEUTENANT))
        assertEquals(1, available(restored, 0, OrderType.TACTICAL_AWARENESS))
    }

    @Test
    fun chainOfCommandAutoAppointsNewLieutenantWhenOldLtIsLost() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "CoC test",
            maxPoints = 300,
            groups = listOf(
                ArmyCombatGroup(1, false, listOf(member(1), member(2))),
                ArmyCombatGroup(2, false, listOf(member(3)))
            )
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            chainOfCommandLookup = { it.unitId == 2 },
            lookup = { m ->
                when (m.unitId) {
                    1 -> OrderCounts(regular = 1, lieutenant = 1)
                    else -> OrderCounts(regular = 1)
                }
            }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val oldLt = state.roster!!.units.first { it.unitId == 1 }
        val cocUnit = state.roster!!.units.first { it.unitId == 2 }
        assertTrue(cocUnit.hasChainOfCommand)

        val down = state.changeRosterUnitState(oldLt.id, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertFalse(down.isLossOfLt)
        val newLt = down.roster!!.units.first { it.id == cocUnit.id }
        val oldLtAfter = down.roster!!.units.first { it.id == oldLt.id }
        assertTrue(newLt.isLieutenant)
        assertFalse(oldLtAfter.isLieutenant)
        assertEquals(1, available(down, 0, OrderType.LIEUTENANT))
        assertEquals(newLt.id, down.groups[0].orders.first { it.type == OrderType.LIEUTENANT }.sourceUnitId)
        // Other regular orders did not become Irregular because LoL was avoided.
        assertEquals(0, available(down, 1, OrderType.IRREGULAR))
        assertEquals(1, available(down, 1, OrderType.REGULAR))
        assertTrue(blocked(down, 0).all { it.sourceUnitId == oldLt.id })
    }

    @Test
    fun chainOfCommandDoesNotTriggerWhileUnavailable() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "CoC isolated",
            maxPoints = 300,
            groups = listOf(
                ArmyCombatGroup(1, false, listOf(member(1), member(2))),
                ArmyCombatGroup(2, false, listOf(member(3)))
            )
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            chainOfCommandLookup = { it.unitId == 2 },
            lookup = { m ->
                if (m.unitId == 1) OrderCounts(regular = 1, lieutenant = 1)
                else OrderCounts(regular = 1)
            }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val isolated = state.changeRosterUnitState(2, RosterStateAction.TOGGLE_ISOLATED)
        assertFalse(isolated.isLossOfLt)
        val down = isolated.changeRosterUnitState(1, RosterStateAction.TOGGLE_UNCONSCIOUS)
        assertTrue(down.isLossOfLt)
        assertFalse(down.roster!!.units.first { it.unitId == 2 }.isLieutenant)
        assertEquals(0, available(down, 0, OrderType.LIEUTENANT))
        // Group 2 Regular becomes Irregular under Loss of LT.
        assertEquals(0, available(down, 1, OrderType.REGULAR))
        assertEquals(1, available(down, 1, OrderType.IRREGULAR))
    }

    @Test
    fun movingUnitBetweenGroupsMovesItsOrdersAndKeepsSpentState() {
        val state = importedState()
        val unit1 = state.roster!!.units.first { it.id == 1 }
        val orderId = state.groups[0].orders.first { it.sourceUnitId == unit1.id }.id
        val withSpent = state.copy(
            groups = state.groups.mapIndexed { index, group ->
                if (index == 0) group.copy(orders = group.orders.map {
                    if (it.id == orderId) it.copy(isSpent = true) else it
                }) else group
            }
        )

        val moved = withSpent.moveRosterUnitToGroup(unit1.id, 1)
        assertEquals(1, moved.roster!!.units.first { it.id == unit1.id }.groupIndex)
        // Regrouping spends one Command Token from the Orders tab (initial state has 1 pre-spent token).
        val initialSpent = state.commandTokens.count { it.isSpent }
        assertEquals(initialSpent + 1, moved.commandTokens.count { it.isSpent })
        // Unit 1's Regular + Tactical orders are now in group 2, group 1 has only unit 2.
        assertEquals(1, moved.groups[0].orders.size)
        assertEquals(2, moved.groups[0].orders.single().sourceUnitId)
        assertEquals(2, moved.groups[1].orders.count { it.sourceUnitId == unit1.id })
        assertTrue(moved.groups[1].orders.first { it.id == orderId }.isSpent)
        // Move back spends another token.
        val back = moved.moveRosterUnitToGroup(unit1.id, 0)
        assertEquals(3, back.groups[0].orders.size)
        assertTrue(back.groups[1].orders.any { it.type == OrderType.IRREGULAR })
        assertEquals(initialSpent + 2, back.commandTokens.count { it.isSpent })

        // Without available Command Tokens regrouping is blocked.
        val noTokens = state.copy(
            commandTokens = state.commandTokens.map { it.copy(isSpent = true) }
        )
        assertEquals(noTokens, noTokens.moveRosterUnitToGroup(unit1.id, 1))
    }

    @Test
    fun revivingAtZeroWoundsWithOutOfActionButtonAddsOneWound() {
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
            woundsLookup = { 2 },
            lookup = { OrderCounts(regular = 1) }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val unit = state.roster!!.units.single()
        val down = state.changeRosterWounds(unit.id, -2)
        assertTrue(down.roster!!.units.single().isUnconscious)
        assertEquals(0, down.roster!!.units.single().currentWounds)
        val revived = down.changeRosterUnitState(unit.id, RosterStateAction.TOGGLE_UNCONSCIOUS)
        val restored = revived.roster!!.units.single()
        assertFalse(restored.isUnconscious)
        assertEquals(1, restored.currentWounds)
        assertFalse(blocked(revived, 0).any { it.sourceUnitId == unit.id })
    }

    @Test
    fun woundsAutoUnconsciousAndHealingRevivesUnlessNwi() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "Wounds",
            maxPoints = 300,
            groups = listOf(ArmyCombatGroup(1, false, listOf(member(1), member(2))))
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            woundsLookup = { 2 },
            lookup = { OrderCounts(regular = 1) }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val unit1 = state.roster!!.units.first { it.id == 1 }
        val unit2 = state.roster!!.units.first { it.id == 2 }
        assertEquals(2, unit1.maxWounds)

        val oneWound = state.changeRosterWounds(unit1.id, -1)
        assertTrue(oneWound.roster!!.units.first { it.id == 1 }.isActive)
        val zeroWounds = oneWound.changeRosterWounds(unit1.id, -1)
        val down = zeroWounds.roster!!.units.first { it.id == 1 }
        assertEquals(0, down.currentWounds)
        assertTrue(down.isUnconscious)
        assertTrue(blocked(zeroWounds, 0).any { it.sourceUnitId == unit1.id })
        val healed = zeroWounds.changeRosterWounds(unit1.id, 1)
        assertTrue(healed.roster!!.units.first { it.id == 1 }.isActive)

        // NWI prevents auto-unconscious at 0 wounds.
        val nwiState = state.changeRosterUnitState(unit2.id, RosterStateAction.TOGGLE_NWI)
        val nwiDown = nwiState.changeRosterWounds(unit2.id, -2)
        val nwiUnit = nwiDown.roster!!.units.first { it.id == 2 }
        assertEquals(0, nwiUnit.currentWounds)
        assertFalse(nwiUnit.isUnconscious)
        assertFalse(blocked(nwiDown, 0).any { it.sourceUnitId == unit2.id })
    }

    @Test
    fun nwiDoggedUnitAutoEntersStateAtZeroWoundsAndFallsWhenToggledOff() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "NWI/Dogged",
            maxPoints = 300,
            groups = listOf(ArmyCombatGroup(1, false, listOf(member(1), member(2))))
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            nwiDoggedLookup = { it.unitId == 1 },
            lookup = { OrderCounts(regular = 1) }
        )
        val state = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val nwiId = state.roster!!.units.first { it.unitId == 1 }.id
        val plainId = state.roster!!.units.first { it.unitId == 2 }.id
        assertTrue(state.roster!!.units.first { it.id == nwiId }.hasNwiOrDogged)
        assertFalse(state.roster!!.units.first { it.id == plainId }.hasNwiOrDogged)

        val nwiZero = state.changeRosterWounds(nwiId, -1)
        val nwiUnit = nwiZero.roster!!.units.first { it.id == nwiId }
        assertEquals(0, nwiUnit.currentWounds)
        assertTrue(nwiUnit.isNwi)
        assertFalse(nwiUnit.isUnconscious)
        assertTrue(nwiUnit.isActive)
        assertFalse(blocked(nwiZero, 0).any { it.sourceUnitId == nwiId })

        // Toggling NWI/Dogged off at 0 wounds triggers Out of action and blocks orders.
        val fallen = nwiZero.changeRosterUnitState(nwiId, RosterStateAction.TOGGLE_NWI)
        val fallenUnit = fallen.roster!!.units.first { it.id == nwiId }
        assertFalse(fallenUnit.isNwi)
        assertTrue(fallenUnit.isUnconscious)
        assertTrue(blocked(fallen, 0).any { it.sourceUnitId == nwiId })

        // Unit without NWI/Dogged still falls to Out of action at 0 wounds.
        val plainZero = state.changeRosterWounds(plainId, -1)
        assertTrue(plainZero.roster!!.units.first { it.id == plainId }.isUnconscious)
    }

    @Test
    fun ftMasterInFireteamTurnsMembersIrregularOrdersRegular() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "FT Master",
            maxPoints = 300,
            groups = listOf(ArmyCombatGroup(1, false, listOf(member(1), member(2), member(3))))
        )
        val plan = ArmyImportPlanner.plan(
            data = data,
            sourceCode = "code",
            ftMasterLookup = { it.unitId == 1 },
            ftMasterTargetsLookup = { if (it.unitId == 1) listOf("OTHER") else emptyList() },
            lookup = { OrderCounts(irregular = 1) }
        )
        val imported = ArmyImportPlanner.buildState(plan, AppState.createInitialState())
        val units = imported.roster!!.units
        val master = units.first { it.unitId == 1 }
        val ally = units.first { it.unitId == 2 }
        val outsider = units.first { it.unitId == 3 }
        assertTrue(master.hasFtMaster)
        assertEquals(listOf("OTHER"), master.ftMasterTargets)
        assertTrue(imported.groups[0].orders.all { it.type == OrderType.IRREGULAR })

        val team = RosterFireteam(1, FireteamType.DUO, "Team", 0, master.id, listOf(master.id, ally.id))
        val synced = imported.copy(
            roster = imported.roster!!.copy(fireteams = listOf(team))
        ).syncRosterOrders()

        assertTrue(synced.groups[0].orders.filter { it.sourceUnitId == master.id }.all { it.type == OrderType.REGULAR })
        assertTrue(synced.groups[0].orders.filter { it.sourceUnitId == ally.id }.all { it.type == OrderType.REGULAR })
        assertTrue(synced.groups[0].orders.filter { it.sourceUnitId == outsider.id }.all { it.type == OrderType.IRREGULAR })
    }

    @Test
    fun mechanicRollsPersistAndRoundTrip() {
        val state = importedState()
        val unitId = state.roster!!.units.first().id
        val updated = state
            .setRosterMechanicRoll(unitId, RosterMechanicKind.BOOTY, 13)
            .setRosterMechanicRoll(unitId, RosterMechanicKind.METACHEMISTRY, 17)
        val restored = AppState.fromJson(updated.toJson())!!
        val unit = restored.roster!!.units.first { it.id == unitId }
        assertEquals(13, unit.bootyRoll)
        assertEquals(17, unit.metachemistryRoll)
        val cleared = restored.setRosterMechanicRoll(unitId, RosterMechanicKind.BOOTY, null)
        assertEquals(null, cleared.roster!!.units.first { it.id == unitId }.bootyRoll)
    }
}
