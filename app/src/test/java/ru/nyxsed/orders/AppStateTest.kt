package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.Order
import ru.nyxsed.orders.model.OrderGroup
import ru.nyxsed.orders.model.OrderType

class AppStateTest {

    private var nextId = 1

    private fun orders(type: OrderType, count: Int) =
        List(count) { Order(id = nextId++, type = type) }

    private fun state(group1: List<Order>, group2: List<Order> = emptyList(), lossOfLt: Boolean = false) =
        AppState.createInitialState().copy(
            groups = listOf(OrderGroup(1, group1), OrderGroup(2, group2)),
            isLossOfLt = lossOfLt
        )

    @Test
    fun regularAndIrregular_shareLimitOfTenPerGroup() {
        val s = state(orders(OrderType.REGULAR, 6) + orders(OrderType.IRREGULAR, 4))
        assertFalse(s.canAddOrder(1, OrderType.REGULAR))
        assertFalse(s.canAddOrder(1, OrderType.IRREGULAR))
        assertTrue(s.canAddOrder(2, OrderType.REGULAR))
    }

    @Test
    fun regularAndIrregular_limitedToFifteenTotal() {
        val s = state(orders(OrderType.REGULAR, 10), orders(OrderType.IRREGULAR, 5))
        assertFalse(s.canAddOrder(2, OrderType.REGULAR))
        assertFalse(s.canAddOrder(2, OrderType.IRREGULAR))
    }

    @Test
    fun impetuousTacticalAndLieutenant_ignoreTrooperLimit() {
        val s = state(orders(OrderType.REGULAR, 10), orders(OrderType.IRREGULAR, 5))
        assertTrue(s.canAddOrder(1, OrderType.IMPETUOUS))
        assertTrue(s.canAddOrder(1, OrderType.TACTICAL_AWARENESS))
        assertTrue(s.canAddOrder(1, OrderType.LIEUTENANT))
    }

    @Test
    fun extraOrders_doNotConsumeTrooperLimit() {
        val s = state(
            orders(OrderType.REGULAR, 9) +
                orders(OrderType.IMPETUOUS, 3) +
                orders(OrderType.TACTICAL_AWARENESS, 2) +
                orders(OrderType.LIEUTENANT, 1)
        )
        assertTrue(s.canAddOrder(1, OrderType.REGULAR))
    }

    @Test
    fun lieutenant_limitedToTwoPerGroup() {
        val s = state(orders(OrderType.LIEUTENANT, 2))
        assertFalse(s.canAddOrder(1, OrderType.LIEUTENANT))
    }

    @Test
    fun lossOfLt_blocksRegularAndLieutenantOnly() {
        val s = state(emptyList(), lossOfLt = true)
        assertFalse(s.canAddOrder(1, OrderType.REGULAR))
        assertFalse(s.canAddOrder(1, OrderType.LIEUTENANT))
        assertTrue(s.canAddOrder(1, OrderType.IRREGULAR))
    }

    @Test
    fun initialCommandTokens_fourAvailableOneSpent() {
        val tokens = AppState.initialCommandTokens()
        assertEquals(AppState.MAX_COMMAND_TOKENS, tokens.size)
        assertEquals(4, tokens.count { !it.isSpent })
    }
}
