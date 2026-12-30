package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.RangeBand
import ru.nyxsed.orders.model.RangeColumnGroup
import ru.nyxsed.orders.model.WeaponProfile
import ru.nyxsed.orders.model.isCcWeapon
import ru.nyxsed.orders.model.rangeColumnGroups
import ru.nyxsed.orders.model.weaponDisplayName
import ru.nyxsed.orders.model.weaponDisplayStats
import ru.nyxsed.orders.model.weaponTraitNames

class WeaponMechanicsTest {

    private val catalog = ArmyCatalog.fromLines(
        listOf(
            "# version=1",
            "[weapons]",
            "30|Feuerbach|WEAPON|2|6|ARM/2|2|AP+DA|Burst Mode|20:-3;40:0;80:+3;120:0|Anti-materiel",
            "30|Feuerbach|WEAPON|1|6|ARM|3|Exp|Explosive Mode|20:-3;40:0;80:+3;120:0|Anti-materiel",
            "33|Combi Rifle|WEAPON|3|7|ARM|1|N||40:+3;80:-3;120:-6|Suppressive Fire",
            "5|CC Weapon|WEAPON|1|8|ARM|1|N|||CC",
            "131|Discover|SKILL|-|-||-|||20:+3;80:0;120:-3;240:-6|[***]"
        ).asSequence()
    )

    private val feuerbachBurst = catalog.weapons[30]!![0]
    private val feuerbachExplosive = catalog.weapons[30]!![1]
    private val combi = catalog.weapons[33]!![0]
    private val ccWeapon = catalog.weapons[5]!![0]
    private val discover = catalog.weapons[131]!![0]

    @Test
    fun formatsNamesTraitsAndSeparatePsSrStats() {
        assertEquals("Feuerbach [Burst]", weaponDisplayName(feuerbachBurst))
        assertEquals("Feuerbach [Explosive]", weaponDisplayName(feuerbachExplosive))
        assertEquals("Combi Rifle", weaponDisplayName(combi))
        assertEquals(listOf("Anti-materiel"), weaponTraitNames(feuerbachBurst))
        assertTrue(weaponTraitNames(ccWeapon).isEmpty())
        assertTrue(weaponTraitNames(discover).isEmpty())
        assertTrue(isCcWeapon(ccWeapon))
        assertFalse(isCcWeapon(combi))

        val burst = weaponDisplayStats(feuerbachBurst)
        assertEquals("2", burst.burst)
        assertEquals("6", burst.ps)
        assertEquals("2d ≤ 6 + ARM/2", burst.sr)
        val explosive = weaponDisplayStats(feuerbachExplosive)
        assertEquals("1", explosive.burst)
        assertEquals("6", explosive.ps)
        assertEquals("3d ≤ 6 + ARM", explosive.sr)
        val cc = weaponDisplayStats(ccWeapon)
        assertEquals("8", cc.ps)
        assertEquals("1d ≤ 8 + ARM", cc.sr)
        val disc = weaponDisplayStats(discover)
        assertEquals("-", disc.ps)
        assertEquals("-", disc.sr)
    }

    @Test
    fun mapsRangeBandsToFixedDistanceColumns() {
        val stats = weaponDisplayStats(feuerbachBurst)
        assertEquals(listOf("-3", "0", "+3", "+3", "0", "0", null), stats.rangeModifiers)

        val ccStats = weaponDisplayStats(ccWeapon)
        assertEquals(List(7) { null }, ccStats.rangeModifiers)

        val discoverStats = weaponDisplayStats(discover)
        assertEquals(listOf("+3", "0", "0", "0", "-3", "-3", "-6"), discoverStats.rangeModifiers)
    }

    @Test
    fun hidesUnusedRangeColumnsAndMergesIdenticalAdjacentColumns() {
        val pistol = WeaponProfile(
            id = 100, name = "Pistol", type = "WEAPON", burst = "2", damage = "9",
            saving = "ARM", savingNum = "1", ammo = "N", mode = "",
            range = listOf(RangeBand(20, "+3"), RangeBand(40, "0"), RangeBand(60, "-6")),
            properties = emptyList()
        )
        val feuerbachProfiles = listOf(feuerbachBurst, feuerbachExplosive)
        val stats = (feuerbachProfiles + listOf(pistol, discover)).map(::weaponDisplayStats)
        // 96" is present because of Discover; 40" and 48" are equal for all rows and merge;
        // 24" and 32" differ because Pistol has no 32" band (null vs -6).
        val groups = rangeColumnGroups(stats, hasCcWeapon = false)
        assertEquals(
            listOf(0 to 0, 1 to 1, 2 to 2, 3 to 3, 4 to 5, 6 to 6),
            groups.map { it.startIndex to it.endIndex }
        )

        val withoutDiscover = (feuerbachProfiles + listOf(pistol)).map(::weaponDisplayStats)
        val groupsWithout96 = rangeColumnGroups(withoutDiscover, hasCcWeapon = true)
        assertEquals(
            listOf(0 to 0, 1 to 1, 2 to 2, 3 to 3, 4 to 5),
            groupsWithout96.map { it.startIndex to it.endIndex }
        )

        val ccOnly = listOf(weaponDisplayStats(ccWeapon))
        assertEquals(listOf(RangeColumnGroup(-1, -1)), rangeColumnGroups(ccOnly, hasCcWeapon = true))
        assertTrue(rangeColumnGroups(ccOnly, hasCcWeapon = false).isEmpty())
    }
}
