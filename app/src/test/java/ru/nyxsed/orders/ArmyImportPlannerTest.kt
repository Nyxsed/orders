package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.ArmyCodeData
import ru.nyxsed.orders.model.ArmyCodeParser
import ru.nyxsed.orders.model.ArmyCombatGroup
import ru.nyxsed.orders.model.ArmyImportPlanner
import ru.nyxsed.orders.model.ArmyMember
import ru.nyxsed.orders.model.ArmyOrdersTable
import ru.nyxsed.orders.model.GroupLayout
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.OrderType
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Base64

class ArmyImportPlannerTest {

    private fun member(unitId: Int, groupId: Int = 1, optionId: Int = 1) =
        ArmyMember(slotIndex = 0, unitId = unitId, groupId = groupId, optionId = optionId)

    @Test
    fun ordersTableParsesEntriesAndDistinguishesZeroOrders() {
        val table = ArmyOrdersTable.fromLines(
            listOf(
                "# comment",
                "[501]",
                "534-1-3 1,0,0,0,2",
                "399-2-1 0,0,0,0,0",
                "777-1-1 1,0,0,0,0",
                "[602]",
                "504-1-4 1,0,1,0,0",
                "777-1-1 0,1,0,0,0"
            ).asSequence()
        )

        assertEquals(OrderCounts(regular = 1, lieutenant = 2), table.ordersFor(501, member(534, 1, 3)))
        assertEquals(OrderCounts(), table.ordersFor(501, member(399, 2, 1)))
        assertEquals(OrderCounts(regular = 1, impetuous = 1), table.ordersFor(602, member(504, 1, 4)))
        // Sectorial entry wins; if missing, a globally unambiguous value is used.
        assertEquals(OrderCounts(regular = 1, impetuous = 1), table.ordersFor(501, member(504, 1, 4)))
        assertNull(table.ordersFor(999, member(12345, 1, 1)))
        assertEquals(OrderCounts(regular = 1, lieutenant = 2), table.ordersFor(999, member(534, 1, 3)))
        // Conflicting sectorial values must not leak into unrelated sectorials.
        assertEquals(OrderCounts(regular = 1), table.ordersFor(501, member(777, 1, 1)))
        assertEquals(OrderCounts(irregular = 1), table.ordersFor(602, member(777, 1, 1)))
        assertNull(table.ordersFor(999, member(777, 1, 1)))
    }

    @Test
    fun plannerAddsSpecialOrdersAndFallsBackForUnknownMembers() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = " ",
            maxPoints = 300,
            groups = listOf(
                ArmyCombatGroup(
                    number = 1,
                    isReinforcement = false,
                    members = listOf(
                        member(1),
                        member(2),
                        member(3),
                        member(99)
                    )
                )
            )
        )
        val lookup = mapOf(
            member(1) to OrderCounts(regular = 1, tactical = 1),
            member(2) to OrderCounts(irregular = 1, impetuous = 1),
            member(3) to OrderCounts(regular = 1, lieutenant = 2)
        )

        val plan = ArmyImportPlanner.plan(data) { lookup[it] }

        assertNull(plan.armyName)
        assertEquals(1, plan.groups.size)
        assertEquals(1, plan.unknownMembers)
        val group = plan.groups.single()
        assertEquals(OrderCounts(regular = 3, irregular = 1, impetuous = 1, tactical = 1, lieutenant = 2), group.counts)
        assertEquals(
            listOf(
                OrderType.REGULAR, OrderType.REGULAR, OrderType.REGULAR,
                OrderType.IRREGULAR,
                OrderType.IMPETUOUS,
                OrderType.TACTICAL_AWARENESS,
                OrderType.LIEUTENANT, OrderType.LIEUTENANT
            ),
            group.orderTypes
        )
        assertEquals(8, plan.totalOrders)
    }

    @Test
    fun plannerSkipsReinforcementsAndKeepsAtMostTwoCombatGroups() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = "Test",
            maxPoints = 300,
            groups = listOf(
                ArmyCombatGroup(1, isReinforcement = false, members = listOf(member(1))),
                ArmyCombatGroup(2, isReinforcement = false, members = listOf(member(2))),
                ArmyCombatGroup(3, isReinforcement = false, members = listOf(member(3))),
                ArmyCombatGroup(4, isReinforcement = true, members = listOf(member(4)))
            )
        )

        val plan = ArmyImportPlanner.plan(data) { OrderCounts(regular = 1) }

        assertEquals(2, plan.groups.size)
        assertEquals(2, plan.totalOrders)
        assertEquals("Test", plan.armyName)
    }

    @Test
    fun plannerFailsWhenOnlyReinforcementsPresent() {
        val data = ArmyCodeData(
            sectorialId = 501,
            sectorialName = "nomads",
            armyName = null,
            maxPoints = 300,
            groups = listOf(ArmyCombatGroup(1, isReinforcement = true, members = listOf(member(1))))
        )
        try {
            ArmyImportPlanner.plan(data) { OrderCounts(regular = 1) }
            throw AssertionError("Expected failure")
        } catch (_: Exception) {
            // expected
        }
    }

    @Test
    fun buildStateReplacesOrdersResetsGameAndKeepsLayout() {
        val plan = ArmyImportPlanner.plan(
            ArmyCodeData(
                sectorialId = 501,
                sectorialName = "nomads",
                armyName = "Test",
                maxPoints = 300,
                groups = listOf(
                    ArmyCombatGroup(1, false, listOf(member(1))),
                    ArmyCombatGroup(2, false, listOf(member(2)))
                )
            )
        ) { m ->
            if (m.unitId == 1) OrderCounts(regular = 1, tactical = 1) else OrderCounts(irregular = 1)
        }

        val current = AppState.createInitialState().copy(
            layout = GroupLayout.HORIZONTAL,
            victoryPoints = 7,
            isLossOfLt = true
        )
        val result = ArmyImportPlanner.buildState(plan, current)

        assertEquals(GroupLayout.HORIZONTAL, result.layout)
        assertEquals(0, result.victoryPoints)
        assertFalse(result.isLossOfLt)
        assertEquals(AppState.initialCommandTokens(), result.commandTokens)
        assertEquals(2, result.groups.size)
        assertEquals(
            listOf(OrderType.REGULAR, OrderType.TACTICAL_AWARENESS),
            result.groups[0].orders.map { it.type }
        )
        assertEquals(listOf(OrderType.IRREGULAR), result.groups[1].orders.map { it.type })
        assertTrue(result.groups.flatMap { it.orders }.none { it.isSpent })
        assertEquals(listOf(1, 2, 3), result.groups.flatMap { it.orders }.map { it.id })
        assertEquals(4, result.nextOrderId)
    }

    @Test
    fun realArmyCodeWithBundledOrdersTableCreatesExpectedOrders() {
        val asset = listOf(
            File("src/main/assets/army_orders.txt"),
            File("app/src/main/assets/army_orders.txt")
        ).firstOrNull { it.isFile } ?: throw AssertionError("army_orders.txt not found")

        val table = ArmyOrdersTable.fromLines(
            asset.readLines(StandardCharsets.UTF_8).asSequence()
        )
        // Morat 300 list: Kornak (Regular + 2 LT orders) and two Daturazi (Regular + Impetuous).
        val code = "gloFbW9yYXQNTW9yYXQgV2luIDMwMIEsAgEACQGCFgEDAAKCEgEEAAOGJwEBAASGJAEBAAWGJQEBAAaCBgEDAAeB%2BAEEAAiB%2BAEGAAmCBwECAAIABgGB8QEHAAKCFAEBAAOCFAEBAASB%2FwEBAAWB%2FgEBAAYyAQEA"
        val data = ArmyCodeParser.parse(code)
        val plan = ArmyImportPlanner.plan(data) { table.ordersFor(data.sectorialId, it) }

        assertEquals(0, plan.unknownMembers)
        assertEquals(2, plan.groups.size)
        assertEquals(
            OrderCounts(regular = 9, impetuous = 2, lieutenant = 2),
            plan.groups[0].counts
        )
        assertEquals(OrderCounts(regular = 5, irregular = 1), plan.groups[1].counts)
        assertEquals(19, plan.totalOrders)

        // Synthetic code with a Tactical Awareness unit (Switchr FTO, 1848-1-1) and zero-order Jackbot.
        val synthetic = encodeArmy(
            sectorialId = 503,
            sectorialName = "bakunin",
            armyName = "TA test",
            maxPoints = 150,
            groups = listOf(
                listOf(1848 to (1 to 1), 1564 to (2 to 1)),
                listOf(1564 to (1 to 2))
            )
        )
        val syntheticData = ArmyCodeParser.parse(synthetic)
        val syntheticPlan = ArmyImportPlanner.plan(syntheticData) {
            table.ordersFor(syntheticData.sectorialId, it)
        }
        assertEquals(OrderCounts(regular = 1, tactical = 1), syntheticPlan.groups[0].counts)
        assertEquals(OrderCounts(regular = 1), syntheticPlan.groups[1].counts)
    }

    private fun encodeArmy(
        sectorialId: Int,
        sectorialName: String,
        armyName: String?,
        maxPoints: Int,
        groups: List<List<Pair<Int, Pair<Int, Int>>>>
    ): String {
        val out = java.io.ByteArrayOutputStream()
        fun writeInt(value: Int) {
            if (value <= 127) {
                out.write(value)
            } else {
                out.write(0x80 or (value shr 8))
                out.write(value and 0xFF)
            }
        }
        fun writeString(value: String) {
            val bytes = value.toByteArray(StandardCharsets.UTF_8)
            writeInt(bytes.size)
            out.write(bytes)
        }
        writeInt(sectorialId)
        writeString(sectorialName)
        if (armyName == null) writeInt(0) else writeString(armyName)
        writeInt(maxPoints)
        writeInt(groups.size)
        groups.forEachIndexed { index, members ->
            writeInt(index + 1) // group number
            writeInt(1) // version with reinforcements flag
            writeInt(0) // not a reinforcement group
            writeInt(members.size)
            members.forEach { (unitId, groupOption) ->
                val (groupId, optionId) = groupOption
                writeInt(0) // slot index
                writeInt(unitId)
                writeInt(groupId)
                writeInt(optionId)
                writeInt(0) // classic spec-ops flag
                writeInt(0) // N5 modifiers flag
            }
        }
        return Base64.getEncoder().encodeToString(out.toByteArray())
    }
}
