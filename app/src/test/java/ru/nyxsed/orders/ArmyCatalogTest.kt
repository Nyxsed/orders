package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyMember
import java.io.File
import java.nio.charset.StandardCharsets

class ArmyCatalogTest {

    @Test
    fun parsesCatalogSections() {
        val catalog = ArmyCatalog.fromLines(
            listOf(
                "# version=1.2.3",
                "[types]",
                "1|LI",
                "[categories]",
                "2|Line Troops",
                "[skills]",
                "10|Mimetism|Short description|https://wiki/Mimetism|Краткое описание",
                "[chars]",
                "3|Regular|Order pool|",
                "[weapons]",
                "5|Combi Rifle|WEAPON|3|7|ARM|1|N||40:+3;80:-3|Suppressive Fire;CC",
                "[weapon_props]",
                "CC|Close combat only",
                "[unit_skill_extras]",
                "100-1-2|10|-3",
                "[unit_weapon_extras]",
                "100-1-2|5|+1B~PS=5",
                "[units]",
                "100-1-2|Trooper|Rifle|25|0.5|1|2|MOV 4-4 · ARM 1|10|3||5"
            ).asSequence()
        )

        assertEquals("1.2.3", catalog.version)
        val unit = catalog.unit(ArmyMember(0, 100, 1, 2))
        assertNotNull(unit)
        assertEquals("Trooper", unit!!.unitName)
        assertEquals("Rifle", unit.optionName)
        assertEquals("Trooper — Rifle", unit.displayName)
        assertEquals(25, unit.points)
        assertEquals("LI", unit.typeName)
        assertEquals("Line Troops", unit.categoryName)
        assertEquals(listOf(10), unit.skillIds)
        assertEquals(listOf(3), unit.charIds)
        assertEquals(listOf(5), unit.weaponIds)
        assertEquals(mapOf(10 to listOf("-3")), unit.skillExtras)
        assertEquals(mapOf(5 to listOf("+1B", "PS=5")), unit.weaponExtras)
        assertEquals("Mimetism(-3)", catalog.skillDisplayName(unit, 10))

        assertEquals("Mimetism", catalog.skills[10]?.name)
        assertEquals("https://wiki/Mimetism", catalog.skills[10]?.wiki)
        val weapon = catalog.weapons[5]!!.single()
        assertEquals("Combi Rifle", weapon.name)
        assertEquals("40:+3", "40:${weapon.range[0].modifier}")
        assertEquals(listOf("Suppressive Fire", "CC"), weapon.properties)
        assertEquals("Close combat only", catalog.weaponProp("cc")?.description)
        assertEquals("Short description", catalog.skills[10]?.description)
        assertEquals("Краткое описание", catalog.skills[10]?.descriptionFor("ru"))
        assertEquals("Short description", catalog.skills[10]?.descriptionFor("en"))
    }

    @Test
    fun parsesMultipleWeaponProfiles() {
        val catalog = ArmyCatalog.fromLines(
            listOf(
                "# version=1",
                "[weapons]",
                "30|Feuerbach|WEAPON|2|6|ARM/2|1|N|Burst Mode|20:-3;40:0|Anti-materiel",
                "30|Feuerbach|WEAPON|1|6|ARM|1|N|Explosive Mode|20:-3;40:0|Anti-materiel"
            ).asSequence()
        )
        val profiles = catalog.weapons[30]!!
        assertEquals(2, profiles.size)
        assertEquals("Burst Mode", profiles[0].mode)
        assertEquals("Explosive Mode", profiles[1].mode)
        assertEquals("2", profiles[0].burst)
        assertEquals("1", profiles[1].burst)
    }

    @Test
    fun bundledCatalogContainsUnitsWeaponsAndDescriptions() {
        val asset = listOf(
            File("src/main/assets/army_catalog.txt"),
            File("app/src/main/assets/army_catalog.txt")
        ).firstOrNull { it.isFile } ?: throw AssertionError("army_catalog.txt not found")
        val catalog = ArmyCatalog.fromLines(
            asset.readLines(StandardCharsets.UTF_8).asSequence()
        )

        assertTrue(catalog.version.isNotBlank())
        assertTrue(catalog.units.size > 3000)
        assertTrue(catalog.weapons.size > 100)

        val zero = catalog.unit(401, 1, 1)
        assertNotNull(zero)
        assertEquals("ZEROS", zero!!.unitName)
        assertEquals("ZERO", zero.optionName)
        assertEquals(19, zero.points)
        assertTrue(zero.weaponIds.contains(33))
        assertTrue(zero.skillIds.contains(28))
        assertTrue(zero.charIds.contains(1))

        val combiRifle = catalog.weapons[33]!!.single()
        assertEquals("Combi Rifle", combiRifle.name)
        assertEquals("3", combiRifle.burst)
        assertEquals("7", combiRifle.damage)
        assertTrue(combiRifle.range.isNotEmpty())
        assertTrue(combiRifle.properties.contains("Suppressive Fire"))

        assertTrue(catalog.skills[28]?.description?.isNotBlank() == true)
        assertTrue(catalog.chars[1]?.description?.isNotBlank() == true)
        assertTrue(catalog.weaponProp("CC")?.description?.isNotBlank() == true)
    }
}
