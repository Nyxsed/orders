package ru.nyxsed.orders

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyDataBuilder
import ru.nyxsed.orders.model.ArmyDataUpdater
import ru.nyxsed.orders.model.ArmyMember
import ru.nyxsed.orders.model.ArmyOrdersTable
import ru.nyxsed.orders.model.KeywordEntry
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.assignmentFor

class ArmyDataBuilderTest {

    private val metadataJson = JSONObject(
        """
        {
          "skills": [{"id": 28, "name": "Mimetism", "wiki": "https://wiki/Mimetism"}],
          "equips": [{"id": 114, "name": "Visor", "wiki": "https://wiki/Visor"}],
          "ammunitions": [{"id": 2, "name": "N"}],
          "weapons": [
            {
              "id": 33, "type": "WEAPON", "name": "Combi Rifle",
              "burst": "3", "damage": "7", "saving": "ARM", "savingNum": "1",
              "ammunition": 2, "properties": ["Suppressive Fire"],
              "distance": {"short": {"max": 40, "mod": "+3"}, "max": {"max": 120, "mod": "-6"}}
            }
          ]
        }
        """.trimIndent()
    )

    private val sectorialJson = JSONObject(
        """
        {
          "version": "2.0.0",
          "filters": {
            "type": [{"id": 6, "name": "SK"}],
            "category": [{"id": 3, "name": "Spec. Trained Troops"}],
            "chars": [{"id": 1, "name": "Cube", "wiki": "https://wiki/Cube"}],
            "extras": [
              {"id": 6, "name": "-3", "type": "TEXT"},
              {"id": 8, "name": "+1B", "type": "TEXT"},
              {"id": 22, "name": "+10", "type": "DISTANCE"}
            ]
          },
          "units": [
            {
              "id": 401, "name": "ZEROS", "slug": "zeros",
              "profileGroups": [
                {
                  "id": 1, "category": 3,
                  "profiles": [
                    {
                      "id": 1, "name": "ZEROS", "type": 6, "move": [10, 10],
                      "cc": 15, "bs": 11, "ph": 12, "wip": 13, "arm": 0, "bts": 0, "w": 1,
                      "skills": [{"id": 28, "extra": [6]}], "chars": [1], "equip": [], "weapons": []
                    }
                  ],
                  "options": [
                    {
                      "id": 1, "name": "ZERO", "points": 19, "swc": "0",
                      "orders": [{"type": "REGULAR", "total": 1}, {"type": "TACTICAL", "total": 1}],
                      "skills": [], "chars": [], "equip": [], "weapons": [{"id": 33, "extra": [8, 22]}]
                    }
                  ]
                }
              ],
              "options": []
            },
            {
              "id": 402, "name": "CAPTAIN", "slug": "captain",
              "profileGroups": [
                {
                  "id": 1, "category": 10,
                  "profiles": [
                    {
                      "id": 1, "name": "CAPTAIN", "type": 1, "move": [10, 10],
                      "cc": 14, "bs": 12, "ph": 11, "wip": 14, "arm": 1, "bts": 0, "w": 2,
                      "skills": [], "chars": [1], "equip": [], "weapons": []
                    }
                  ],
                  "options": [
                    {
                      "id": 3, "name": "CAPTAIN", "points": 30, "swc": "0.5",
                      "orders": [{"type": "REGULAR", "total": 1}, {"type": "LIEUTENANT", "total": 2}],
                      "skills": [], "chars": [], "equip": [], "weapons": []
                    }
                  ]
                }
              ],
              "options": []
            }
          ],
          "fireteamChart": {
            "spec": {"CORE": 1, "HARIS": 1, "DUO": 256},
            "teams": [
              {
                "name": "Test Fireteams",
                "type": ["CORE", "HARIS", "DUO"],
                "units": [
                  {"slug": "zeros", "name": "ZEROS", "min": 0, "max": 5, "required": true, "comment": ""},
                  {"slug": "captain", "name": "CAPTAIN", "min": 0, "max": 1, "required": false, "comment": "FTO"}
                ]
              },
              {
                "name": "Wildcards",
                "type": [],
                "units": [
                  {"slug": "captain", "name": "CAPTAIN", "min": 0, "max": 1, "required": false, "comment": "FTO"}
                ]
              }
            ]
          }
        }
        """.trimIndent()
    )

    @Test
    fun buildsCatalogAndOrdersFromApiJson() {
        val existing = ArmyCatalog.fromLines(
            listOf(
                "# version=1.0.0",
                "[skills]",
                "28|Mimetism|Existing description|https://wiki/Mimetism|Существующее описание",
                "[chars]",
                "1|Cube|Existing cube description|",
                "[weapon_props]",
                "Suppressive Fire|Existing prop description"
            ).asSequence()
        )
        val builder = ArmyDataBuilder(existing)
        builder.addSectorial(501, sectorialJson)
        val bundle = builder.build(metadataJson, "2.0.0")

        val catalog = ArmyCatalog.fromLines(bundle.catalogText.lineSequence())
        assertEquals("2.0.0", catalog.version)
        val zero = catalog.unit(401, 1, 1)
        assertNotNull(zero)
        assertEquals("ZEROS", zero!!.unitName)
        assertEquals("ZERO", zero.optionName)
        assertEquals(19, zero.points)
        assertEquals("SK", zero.typeName)
        assertEquals("Spec. Trained Troops", zero.categoryName)
        assertEquals(listOf(33), zero.weaponIds)
        assertEquals(listOf(28), zero.skillIds)
        assertEquals(mapOf(28 to listOf("-3")), zero.skillExtras)
        assertEquals(mapOf(33 to listOf("+1B", "+4\"")), zero.weaponExtras)
        assertEquals(listOf(1), zero.charIds)
        assertTrue(zero.stats.contains("MOV 10-10"))

        val weapon = catalog.weapons[33]!!.single()
        assertEquals("Combi Rifle", weapon.name)
        assertEquals("3", weapon.burst)
        assertEquals("7", weapon.damage)
        assertEquals("N", weapon.ammo)
        assertEquals(listOf("Suppressive Fire"), weapon.properties)
        assertEquals(listOf("40:+3", "120:-6"), weapon.range.map { "${it.maxCm}:${it.modifier}" })

        // Descriptions from the previous catalog survive an update; new metadata names are used.
        assertEquals("Existing description", catalog.skills[28]?.description)
        assertEquals("Существующее описание", catalog.skills[28]?.descriptionRu)
        assertEquals("Mimetism", catalog.skills[28]?.name)
        assertEquals("Existing cube description", catalog.chars[1]?.description)
        assertEquals("Existing prop description", catalog.weaponProp("Suppressive Fire")?.description)

        val orders = ArmyOrdersTable.fromLines(bundle.ordersText.lineSequence())
        assertEquals(
            OrderCounts(regular = 1, tactical = 1),
            orders.ordersFor(501, ArmyMember(0, 401, 1, 1))
        )
        assertEquals(
            OrderCounts(regular = 1, lieutenant = 2),
            orders.ordersFor(501, ArmyMember(0, 402, 1, 3))
        )
        assertTrue(catalog.equips[114]?.name == "Visor")

        // Fireteam chart and unit slugs are included for on-device data updates.
        assertEquals("zeros", catalog.unit(401, 1, 1)!!.unitSlug)
        val chart = catalog.fireteamCharts.getValue(501)
        assertEquals(1, chart.limit(ru.nyxsed.orders.model.FireteamType.CORE))
        assertEquals(256, chart.limit(ru.nyxsed.orders.model.FireteamType.DUO))
        val table = chart.regularTables().single()
        assertEquals("Test Fireteams", table.name)
        assertEquals(2, table.rows.size)
        assertEquals("FTO", table.rows[1].comment)
        val wildcards = chart.wildcardRowsFor(table.name)
        assertEquals(1, wildcards.size)
        assertTrue(wildcards.single().isFto)
        val zeroProfile = catalog.unit(401, 1, 1)!!
        assertNotNull(chart.assignmentFor(zeroProfile, table))
    }

    @Test
    fun versionsCompareNumerically() {
        assertTrue(ArmyDataUpdater.compareVersions("7.26351.310", "7.26351.309") > 0)
        assertTrue(ArmyDataUpdater.compareVersions("7.26351.309", "7.26351.309") == 0)
        assertTrue(ArmyDataUpdater.compareVersions("7.26351.9", "7.26351.10") < 0)
    }
}
