package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.FireteamChart
import ru.nyxsed.orders.model.FireteamIssue
import ru.nyxsed.orders.model.FireteamTable
import ru.nyxsed.orders.model.FireteamType
import ru.nyxsed.orders.model.FireteamUnitRow
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.assignmentFor
import ru.nyxsed.orders.model.sanitizeFireteams
import ru.nyxsed.orders.model.validateFireteam
import java.io.File
import java.nio.charset.StandardCharsets

class FireteamTest {

    private fun unitLine(id: Int, slug: String): String =
        "$id-1-1|UNIT $id|OPT $id|10|0|1|1|MOV 4-4 · W 1|||1||$slug"

    private val catalog = ArmyCatalog.fromLines(
        listOf(
            "# version=1",
            "[types]",
            "1|LI",
            "[categories]",
            "1|Line",
            "[units]",
            unitLine(1, "alpha"),
            unitLine(2, "beta"),
            unitLine(3, "gamma"),
            unitLine(4, "wild"),
            unitLine(5, "outsider"),
            "[fireteam_limits]",
            "501|CORE=1;HARIS=1;DUO=2",
            "[fireteam_tables]",
            "501|Core Table|CORE,HARIS,DUO|alpha~ALPHA~0~3~1~0;beta~BETA~0~1~0~0;gamma~GAMMA~0~1~0~0",
            "501|Duo Table|DUO|alpha~ALPHA~0~2~0~0;beta~BETA~0~1~0~0",
            "501|Wildcards||wild~WILD~0~1~0~0"
        ).asSequence()
    )

    private fun roster(vararg units: RosterUnit, fireteams: List<RosterFireteam> = emptyList()): ArmyRoster =
        ArmyRoster(
            armyName = "Test",
            sectorialId = 501,
            sectorialName = "test",
            maxPoints = 300,
            units = units.toList(),
            fireteams = fireteams
        )

    private fun unit(
        id: Int,
        unitId: Int,
        groupIndex: Int = 0,
        isolated: Boolean = false,
        offTable: Boolean = false,
        restricted: Boolean = false
    ): RosterUnit = RosterUnit(
        id = id,
        groupIndex = groupIndex,
        unitId = unitId,
        profileGroupId = 1,
        optionId = 1,
        orders = OrderCounts(regular = 1),
        isIsolated = isolated,
        isOffTableDeployment = offTable,
        hasFireteamRestriction = restricted
    )

    private fun chart(): FireteamChart = catalog.fireteamCharts.getValue(501)
    private fun table(name: String): FireteamTable =
        chart().regularTables().first { it.name == name }

    private fun issues(
        r: ArmyRoster,
        type: FireteamType,
        table: FireteamTable,
        ids: List<Int>,
        ignore: Int? = null
    ) = validateFireteam(r, chart(), table, type, ids, catalog, ignore).issues

    @Test
    fun parsesFireteamChartFromCatalogLines() {
        val c = chart()
        assertEquals(1, c.limit(FireteamType.CORE))
        assertEquals(1, c.limit(FireteamType.HARIS))
        assertEquals(2, c.limit(FireteamType.DUO))
        val tables = c.regularTables()
        assertEquals(2, tables.size)
        assertEquals("Core Table", tables[0].name)
        assertEquals(setOf(FireteamType.CORE, FireteamType.HARIS, FireteamType.DUO), tables[0].types)
        assertEquals("wild", c.wildcardRowsFor("Core Table").single().slug)
        assertEquals("wild", c.wildcardRowsFor("Duo Table").single().slug)
    }

    @Test
    fun validatesCoreHarisDuoAndWildcard() {
        val r = roster(
            unit(1, 1),
            unit(2, 1),
            unit(3, 1),
            unit(4, 2),
            unit(5, 4),
            unit(6, 3)
        )
        val core = table("Core Table")
        assertTrue(validateFireteam(r, chart(), core, FireteamType.CORE, listOf(1, 2, 3), catalog).valid)
        assertTrue(validateFireteam(r, chart(), core, FireteamType.CORE, listOf(1, 2, 4), catalog).valid)
        assertTrue(validateFireteam(r, chart(), core, FireteamType.CORE, listOf(1, 4, 5), catalog).valid)
        // HARIS is exactly 3; DUO is exactly 2.
        assertTrue(issues(r, FireteamType.HARIS, core, listOf(1, 2, 4)).none { it is FireteamIssue.MissingRequired })
        assertTrue(issues(r, FireteamType.HARIS, core, listOf(4, 5, 6)).any { it is FireteamIssue.MissingRequired })
        val duoTable = table("Duo Table")
        assertTrue(validateFireteam(r, chart(), duoTable, FireteamType.DUO, listOf(1, 2), catalog).valid)
        assertTrue(validateFireteam(r, chart(), duoTable, FireteamType.DUO, listOf(2, 4), catalog).valid)
        assertTrue(issues(r, FireteamType.DUO, core, listOf(4, 5)).any { it is FireteamIssue.MissingRequired })
    }

    @Test
    fun enforcesSizeRowLimitsGroupsAndEligibility() {
        val r = roster(
            unit(1, 1),
            unit(2, 1),
            unit(3, 2),
            unit(4, 2),
            unit(5, 5),
            unit(6, 1, groupIndex = 1),
            unit(7, 1, isolated = true),
            unit(8, 1, offTable = true),
            unit(9, 1, restricted = true)
        )
        val duo = table("Duo Table")
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(1)).any { it is FireteamIssue.SizeInvalid })
        assertTrue(issues(r, FireteamType.CORE, table("Core Table"), listOf(1, 2)).any { it is FireteamIssue.SizeInvalid })
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(1, 6)).any { it is FireteamIssue.GroupMismatch })
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(1, 5)).any { it is FireteamIssue.UnitNotAllowed })
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(1, 7)).any { it is FireteamIssue.UnitIneligible })
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(1, 8)).any { it is FireteamIssue.UnitIneligible })
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(1, 9)).any { it is FireteamIssue.UnitIneligible })
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(1, 1)).any { it is FireteamIssue.DuplicateMember })
        // Row max: BETA max 1 and GAMMA max 1.
        assertTrue(issues(r, FireteamType.DUO, duo, listOf(3, 4)).any { it is FireteamIssue.RowOutOfRange })
    }

    @Test
    fun enforcesTypeAllowanceLimitsAndExistingMembership() {
        val duoTable = table("Duo Table")
        val r = roster(unit(1, 1), unit(2, 1), unit(3, 1), unit(4, 1))
        assertTrue(issues(r, FireteamType.CORE, duoTable, listOf(1, 2, 3)).any { it is FireteamIssue.TypeNotAllowed })

        val existingDuos = listOf(
            RosterFireteam(1, FireteamType.DUO, "Duo Table", 0, 1, listOf(1, 2)),
            RosterFireteam(2, FireteamType.DUO, "Duo Table", 0, 3, listOf(3, 4))
        )
        val full = r.copy(fireteams = existingDuos)
        val issues = issues(full, FireteamType.DUO, duoTable, listOf(1, 2))
        assertTrue(issues.any { it is FireteamIssue.LimitReached })
        assertTrue(issues.any { it is FireteamIssue.UnitAlreadyInFireteam })

        // Ignoring the existing team (for an edit-like validation) avoids duplicate/limit errors.
        assertTrue(
            validateFireteam(
                full, chart(), duoTable, FireteamType.DUO, listOf(1, 2), catalog, ignoreFireteamId = 1
            ).valid
        )
    }

    @Test
    fun sanitizeFireteamsDropsMembersAndDisbandsBrokenTeams() {
        val team = RosterFireteam(1, FireteamType.DUO, "Duo Table", 0, 1, listOf(1, 2))
        val r = roster(unit(1, 1), unit(2, 1), unit(3, 1), fireteams = listOf(team))
        assertTrue(sanitizeFireteams(r).fireteams.single().memberUnitIds == listOf(1, 2))

        // Non-leader isolated and fewer than 2 left -> disband.
        val memberDown = sanitizeFireteams(
            r.copy(units = r.units.map { if (it.id == 2) it.copy(isIsolated = true) else it })
        )
        assertTrue(memberDown.fireteams.isEmpty())

        // Leader lost -> disband.
        val leaderDown = sanitizeFireteams(
            r.copy(units = r.units.map { if (it.id == 1) it.copy(isUnconscious = true) else it })
        )
        assertTrue(leaderDown.fireteams.isEmpty())

        // Core team loses one of four -> still valid with 3.
        val core = RosterFireteam(2, FireteamType.CORE, "Core Table", 0, 1, listOf(1, 2, 3, 4))
        val big = roster(unit(1, 1), unit(2, 1), unit(3, 2), unit(4, 4), fireteams = listOf(core))
        val oneDown = sanitizeFireteams(
            big.copy(units = big.units.map { if (it.id == 4) it.copy(isIsolated = true) else it })
        )
        assertEquals(listOf(1, 2, 3), oneDown.fireteams.single().memberUnitIds)
    }

    @Test
    fun bundledCatalogContainsRealFireteamCharts() {
        val asset = listOf(
            File("src/main/assets/army_catalog.txt"),
            File("app/src/main/assets/army_catalog.txt")
        ).firstOrNull { it.isFile } ?: throw AssertionError("army_catalog.txt not found")
        val real = ArmyCatalog.fromLines(asset.readLines(StandardCharsets.UTF_8).asSequence())
        val realChart = real.fireteamCharts[501]
        assertNotNull(realChart)
        assertEquals(1, realChart!!.limit(FireteamType.HARIS))
        assertEquals(2, realChart.limit(FireteamType.DUO))
        val table1 = realChart.regularTables().first { it.name == "Nomads Fireteams I" }
        assertTrue(table1.types.contains(FireteamType.DUO))
        assertTrue(realChart.wildcardRowsFor(table1.name).any { it.slug == "wolfgang-amadeus-wolff" })
        val zeros = real.unit(401, 1, 1)!!
        assertEquals("zeros", zeros.unitSlug)
        val sec = real.units.values.first { it.unitSlug == "securitate" }
        assertEquals("SECURITATE", realChart.assignmentFor(sec, table1)?.first?.name)
    }
}
