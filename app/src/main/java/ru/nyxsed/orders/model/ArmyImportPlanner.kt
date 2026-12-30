package ru.nyxsed.orders.model

data class ArmyImportGroup(
    val counts: OrderCounts,
    val orderTypes: List<OrderType>,
    val units: List<RosterUnit>
)

data class ArmyImportPlan(
    val sourceCode: String,
    val armyName: String?,
    val sectorialId: Int,
    val sectorialName: String,
    val maxPoints: Int,
    val groups: List<ArmyImportGroup>,
    /** Troopers missing from the offline orders table (counted as one Regular order each). */
    val unknownMembers: Int
) {
    val totalOrders: Int get() = groups.sumOf { it.orderTypes.size }
}

object ArmyImportPlanner {
    /** The app currently has two combat groups; reinforcements are not imported. */
    const val MAX_GROUPS = 2

    fun plan(
        data: ArmyCodeData,
        sourceCode: String = "",
        woundsLookup: (ArmyMember) -> Int = { 1 },
        offTableLookup: (ArmyMember) -> Boolean = { false },
        ncoLookup: (ArmyMember) -> Boolean = { false },
        chainOfCommandLookup: (ArmyMember) -> Boolean = { false },
        fireteamRestrictionLookup: (ArmyMember) -> Boolean = { false },
        nwiDoggedLookup: (ArmyMember) -> Boolean = { false },
        ftMasterLookup: (ArmyMember) -> Boolean = { false },
        ftMasterTargetsLookup: (ArmyMember) -> List<String> = { emptyList() },
        lookup: (ArmyMember) -> OrderCounts?
    ): ArmyImportPlan {
        val groupsToImport = data.groups
            .filter { !it.isReinforcement }
            .take(MAX_GROUPS)
        if (groupsToImport.isEmpty()) {
            throw ArmyCodeParseException("Army code has no combat groups to import")
        }

        var unknownMembers = 0
        var nextRosterUnitId = 1
        val groups = groupsToImport.mapIndexed { groupIndex, group ->
            var counts = OrderCounts()
            val units = group.members.map { member ->
                val memberOrders = lookup(member)
                val orders = if (memberOrders == null) {
                    unknownMembers++
                    OrderCounts(regular = 1)
                } else {
                    memberOrders
                }
                counts += orders
                val maxWounds = woundsLookup(member).coerceAtLeast(1)
                RosterUnit(
                    id = nextRosterUnitId++,
                    groupIndex = groupIndex,
                    unitId = member.unitId,
                    profileGroupId = member.groupId,
                    optionId = member.optionId,
                    orders = orders,
                    maxWounds = maxWounds,
                    currentWounds = maxWounds,
                    isOffTableDeployment = offTableLookup(member),
                    hasNco = ncoLookup(member),
                    hasChainOfCommand = chainOfCommandLookup(member),
                    hasFireteamRestriction = fireteamRestrictionLookup(member),
                    hasNwiOrDogged = nwiDoggedLookup(member),
                    hasFtMaster = ftMasterLookup(member),
                    ftMasterTargets = ftMasterTargetsLookup(member)
                )
            }
            ArmyImportGroup(counts = counts, orderTypes = counts.toOrderTypes(), units = units)
        }

        return ArmyImportPlan(
            sourceCode = sourceCode.trim(),
            armyName = data.armyName?.trim()?.takeIf { it.isNotEmpty() },
            sectorialId = data.sectorialId,
            sectorialName = data.sectorialName,
            maxPoints = data.maxPoints,
            groups = groups,
            unknownMembers = unknownMembers
        )
    }

    /** Replaces orders with an imported army and resets per-game state, keeping layout. */
    fun buildState(plan: ArmyImportPlan, current: AppState): AppState {
        val groups = List(MAX_GROUPS) { index ->
            OrderGroup(id = index + 1, orders = emptyList())
        }
        val roster = ArmyRoster(
            armyName = plan.armyName,
            sectorialId = plan.sectorialId,
            sectorialName = plan.sectorialName,
            maxPoints = plan.maxPoints,
            units = plan.groups.flatMap { it.units },
            sourceCode = plan.sourceCode.trim()
        )
    val initialLossOfLt = roster.units.any { it.isLieutenant && it.isUnavailable }
        return current.copy(
            groups = groups,
            commandTokens = AppState.initialCommandTokens(),
            nextOrderId = 1,
            isLossOfLt = initialLossOfLt,
            victoryPoints = 0,
            speedballTokens = AppState.initialSpeedballTokens(),
            convertedFromRegularIds = emptySet(),
            lostLieutenantGroupId = null,
            lostLieutenantOrders = emptyList(),
            roster = roster
        ).syncRosterOrders()
    }
}
