package ru.nyxsed.orders.model

import org.json.JSONArray
import org.json.JSONObject
import ru.nyxsed.orders.R

enum class GroupLayout {
    VERTICAL,
    HORIZONTAL
}

/**
 * @param maxPerGroup максимум приказов этого типа в одной группе.
 * @param countsTowardTrooperLimit приказ входит в общий лимит бойцов
 * (регулярные + нерегулярные: 10 в группе, 15 всего). Импетуозные, Tactical Awareness
 * и лейтенантские приказы в этот лимит не входят.
 */
enum class OrderType(
    val maxPerGroup: Int,
    val iconResId: Int,
    val countsTowardTrooperLimit: Boolean
) {
    REGULAR(AppState.MAX_TROOPER_ORDERS_PER_GROUP, R.drawable.ic_order_regular, true),
    IRREGULAR(AppState.MAX_TROOPER_ORDERS_PER_GROUP, R.drawable.ic_order_irregular, true),
    IMPETUOUS(15, R.drawable.ic_order_impetuous, false),
    TACTICAL_AWARENESS(15, R.drawable.ic_order_tactical, false),
    LIEUTENANT(2, R.drawable.ic_order_lieutenant, false)
}

data class Order(
    val id: Int,
    val type: OrderType,
    val isSpent: Boolean = false,
    /** Идентификатор бойца ростера, которому принадлежит приказ (если ростер загружен). */
    val sourceUnitId: Int? = null,
    /** Номер приказа внутри набора приказов бойца — для сохранения состояния при синхронизации. */
    val slotIndex: Int = 0,
    /** Приказ недоступен (боец мёртв/без сознания): серый и не нажимается. */
    val isBlocked: Boolean = false,
    /** Hidden Deployment / Airborne Deployment: приказ с особой рамкой. */
    val isSpecialFrame: Boolean = false
) {
    /** Доступен ли приказ в счётчиках: заблокированные и off-table «свои» приказы не входят. */
    val isAvailableForPool: Boolean get() = !isBlocked && !isSpecialFrame
}

data class OrderGroup(
    val id: Int,
    val orders: List<Order> = emptyList()
)

data class CommandToken(
    val id: Int,
    val isSpent: Boolean = false
)

data class SpeedballToken(
    val id: Int,
    val isSpent: Boolean = false
)

data class AppState(
    val groups: List<OrderGroup>,
    val commandTokens: List<CommandToken>,
    val layout: GroupLayout = GroupLayout.VERTICAL,
    val nextOrderId: Int = 1,
    val isLossOfLt: Boolean = false,
    val victoryPoints: Int = 0,
    val speedballTokens: List<SpeedballToken> = emptyList(),
    val convertedFromRegularIds: Set<Int> = emptySet(),
    /** Лейтенантские приказы, снятые при Loss of LT, и группа, в которой они были. */
    val lostLieutenantGroupId: Int? = null,
    val lostLieutenantOrders: List<Order> = emptyList(),
    val roster: ArmyRoster? = null,
    val classifieds: ClassifiedSessionState = ClassifiedSessionState(),
    val mission: MissionSessionState = MissionSessionState()
) {
    fun canAddOrder(groupId: Int, type: OrderType): Boolean {
        val group = groups.firstOrNull { it.id == groupId } ?: return false
        if (isLossOfLt && (type == OrderType.REGULAR || type == OrderType.LIEUTENANT)) return false
        if (group.orders.count { it.type == type } >= type.maxPerGroup) return false
        if (type.countsTowardTrooperLimit) {
            val inGroup = group.orders.count { it.type.countsTowardTrooperLimit }
            val total = groups.sumOf { g -> g.orders.count { it.type.countsTowardTrooperLimit } }
            if (inGroup >= MAX_TROOPER_ORDERS_PER_GROUP || total >= MAX_TROOPER_ORDERS_TOTAL) {
                return false
            }
        }
        return true
    }

    fun toJson(): String {
        val json = JSONObject()
        json.put("layout", layout.ordinal)
        json.put("nextOrderId", nextOrderId)
        json.put("isLossOfLt", isLossOfLt)
        json.put("victoryPoints", victoryPoints)

        val tokensArray = JSONArray()
        commandTokens.forEach { token ->
            val tokenObj = JSONObject()
            tokenObj.put("id", token.id)
            tokenObj.put("isSpent", token.isSpent)
            tokensArray.put(tokenObj)
        }
        json.put("commandTokens", tokensArray)

        val speedballArray = JSONArray()
        speedballTokens.forEach { token ->
            val tokenObj = JSONObject()
            tokenObj.put("id", token.id)
            tokenObj.put("isSpent", token.isSpent)
            speedballArray.put(tokenObj)
        }
        json.put("speedballTokens", speedballArray)

        val convertedArray = JSONArray()
        convertedFromRegularIds.forEach { convertedArray.put(it) }
        json.put("convertedFromRegularIds", convertedArray)

        lostLieutenantGroupId?.let { json.put("lostLieutenantGroupId", it) }
        json.put("lostLieutenantOrders", ordersToJson(lostLieutenantOrders))
        roster?.let { json.put("roster", rosterToJson(it)) }
        if (!classifieds.isEmpty) {
            json.put("classifieds", classifiedStateToJson(classifieds))
        }
        if (!mission.isEmpty) {
            json.put("mission", missionStateToJson(mission))
        }

        val groupsArray = JSONArray()
        groups.forEach { group ->
            val groupObj = JSONObject()
            groupObj.put("id", group.id)
            groupObj.put("orders", ordersToJson(group.orders))
            groupsArray.put(groupObj)
        }
        json.put("groups", groupsArray)

        return json.toString()
    }

    companion object {
        const val MAX_COMMAND_TOKENS = 5
        const val MAX_TROOPER_ORDERS_PER_GROUP = 10
        const val MAX_TROOPER_ORDERS_TOTAL = 15

        fun createInitialState(): AppState {
            return AppState(
                groups = listOf(OrderGroup(id = 1), OrderGroup(id = 2)),
                commandTokens = initialCommandTokens(),
                speedballTokens = initialSpeedballTokens()
            )
        }

        /** 4 доступных жетона и 1 потраченный. */
        fun initialCommandTokens(): List<CommandToken> =
            (1..MAX_COMMAND_TOKENS).map { CommandToken(id = it, isSpent = it > 4) }

        fun initialSpeedballTokens(): List<SpeedballToken> =
            listOf(SpeedballToken(id = 1, isSpent = true))

        private fun ordersToJson(orders: List<Order>): JSONArray {
            val ordersArray = JSONArray()
            orders.forEach { order ->
                val orderObj = JSONObject()
                orderObj.put("id", order.id)
                orderObj.put("type", order.type.ordinal)
                orderObj.put("isSpent", order.isSpent)
                order.sourceUnitId?.let { orderObj.put("sourceUnitId", it) }
                orderObj.put("slotIndex", order.slotIndex)
                orderObj.put("isBlocked", order.isBlocked)
                orderObj.put("isSpecialFrame", order.isSpecialFrame)
                ordersArray.put(orderObj)
            }
            return ordersArray
        }

        private fun ordersFromJson(ordersArray: JSONArray?): List<Order> {
            if (ordersArray == null) return emptyList()
            return (0 until ordersArray.length()).map { j ->
                val orderObj = ordersArray.getJSONObject(j)
                val typeOrdinal = orderObj.optInt("type", 0)
                Order(
                    id = orderObj.optInt("id", j + 1),
                    type = OrderType.entries.getOrElse(typeOrdinal) { OrderType.REGULAR },
                    isSpent = orderObj.optBoolean("isSpent", false),
                    sourceUnitId = if (orderObj.has("sourceUnitId") && !orderObj.isNull("sourceUnitId")) {
                        orderObj.optInt("sourceUnitId")
                    } else {
                        null
                    },
                    slotIndex = orderObj.optInt("slotIndex", 0),
                    isBlocked = orderObj.optBoolean("isBlocked", false),
                    isSpecialFrame = orderObj.optBoolean("isSpecialFrame", false)
                )
            }
        }

        fun fromJson(jsonStr: String): AppState? {
            try {
                val json = JSONObject(jsonStr)
                val layoutOrdinal = json.optInt("layout", GroupLayout.VERTICAL.ordinal)
                val layout = GroupLayout.entries.getOrElse(layoutOrdinal) { GroupLayout.VERTICAL }
                val nextOrderId = json.optInt("nextOrderId", 1)
                val isLossOfLt = json.optBoolean("isLossOfLt", false)
                val victoryPoints = json.optInt("victoryPoints", 0)

                val tokensArray = json.optJSONArray("commandTokens") ?: JSONArray()
                val commandTokens = (0 until tokensArray.length()).map { i ->
                    val tokenObj = tokensArray.getJSONObject(i)
                    CommandToken(
                        id = tokenObj.optInt("id", i + 1),
                        isSpent = tokenObj.optBoolean("isSpent", false)
                    )
                }.take(MAX_COMMAND_TOKENS).ifEmpty { initialCommandTokens() }

                val speedballArray = json.optJSONArray("speedballTokens") ?: JSONArray()
                val speedballTokens = (0 until speedballArray.length()).map { i ->
                    val tokenObj = speedballArray.getJSONObject(i)
                    SpeedballToken(
                        id = tokenObj.optInt("id", i + 1),
                        isSpent = tokenObj.optBoolean("isSpent", true)
                    )
                }.ifEmpty { initialSpeedballTokens() }

                val convertedArray = json.optJSONArray("convertedFromRegularIds") ?: JSONArray()
                val convertedFromRegularIds = (0 until convertedArray.length()).map { i ->
                    convertedArray.getInt(i)
                }.toSet()

                val lostLieutenantGroupId = if (json.has("lostLieutenantGroupId")) {
                    json.getInt("lostLieutenantGroupId")
                } else {
                    null
                }
                val lostLieutenantOrders = ordersFromJson(json.optJSONArray("lostLieutenantOrders"))
                val roster = json.optJSONObject("roster")?.let { rosterFromJson(it) }
                val classifieds = classifiedStateFromJson(json.optJSONObject("classifieds"))
                val mission = missionStateFromJson(json.optJSONObject("mission"))

                val groupsArray = json.optJSONArray("groups") ?: JSONArray()
                val groups = (0 until groupsArray.length()).map { i ->
                    val groupObj = groupsArray.getJSONObject(i)
                    OrderGroup(
                        id = groupObj.optInt("id", i + 1),
                        orders = ordersFromJson(groupObj.optJSONArray("orders"))
                    )
                }.ifEmpty { listOf(OrderGroup(id = 1), OrderGroup(id = 2)) }

                return AppState(
                    groups = groups,
                    commandTokens = commandTokens,
                    layout = layout,
                    nextOrderId = nextOrderId,
                    isLossOfLt = isLossOfLt,
                    victoryPoints = victoryPoints,
                    speedballTokens = speedballTokens,
                    convertedFromRegularIds = convertedFromRegularIds,
                    lostLieutenantGroupId = lostLieutenantGroupId,
                    lostLieutenantOrders = lostLieutenantOrders,
                    roster = roster,
                    classifieds = classifieds,
                    mission = mission
                )
            } catch (_: Exception) {
                return null
            }
        }
    }
}
