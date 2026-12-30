package ru.nyxsed.orders.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Builds the compact offline catalog and orders table from the official Corvus Belli API data.
 * Runs on-device when the user updates unit data.
 *
 * Keyword descriptions are not provided by the CB API, so existing descriptions from the bundled
 * catalog are preserved; new keywords fall back to the wiki link / placeholder in the UI.
 */
class ArmyDataBuilder(private val existingCatalog: ArmyCatalog?) {

    private val types = HashMap<Int, String>()
    private val categories = HashMap<Int, String>()
    private val chars = HashMap<Int, Pair<String, String>>()
    private val units = LinkedHashMap<String, String>()
    private val sectorialOrders = LinkedHashMap<Int, HashMap<String, String>>()
    private val fireteamLimitLines = LinkedHashMap<Int, String>()
    private val fireteamTableLines = LinkedHashMap<Int, MutableList<String>>()
    private val extras = HashMap<Int, String>()
    private val unitSkillExtras = LinkedHashMap<String, LinkedHashMap<Int, LinkedHashSet<String>>>()
    private val unitWeaponExtras = LinkedHashMap<String, LinkedHashMap<Int, LinkedHashSet<String>>>()

    fun addSectorial(sectorialId: Int, data: JSONObject) {
        val filters = data.optJSONObject("filters")
        if (filters != null) {
            filters.optJSONArray("type")?.let { array ->
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.intOrNull("id") ?: continue
                    types[id] = sanitize(obj.str("name"))
                }
            }
            filters.optJSONArray("category")?.let { array ->
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.intOrNull("id") ?: continue
                    categories[id] = sanitize(obj.str("name"))
                }
            }
            filters.optJSONArray("chars")?.let { array ->
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.intOrNull("id") ?: continue
                    val name = sanitize(obj.str("name"))
                    val wiki = obj.str("wiki").trim()
                    if (name.isNotEmpty()) chars.putIfAbsent(id, name to wiki)
                }
            }
            filters.optJSONArray("extras")?.let { array ->
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.intOrNull("id") ?: continue
                    extras[id] = formatExtra(obj.str("name"), obj.str("type"))
                }
            }
        }

        val ordersMap = HashMap<String, String>()
        sectorialOrders[sectorialId] = ordersMap

        data.optJSONArray("units")?.let { array ->
            for (i in 0 until array.length()) {
                val unit = array.optJSONObject(i) ?: continue
                addCatalogUnit(unit)
                addOrders(unit, ordersMap)
            }
        }
        data.optJSONArray("reinforcements")?.let { array ->
            for (i in 0 until array.length()) {
                val unit = array.optJSONObject(i) ?: continue
                addCatalogUnit(unit)
            }
        }

        data.optJSONObject("fireteamChart")?.let { chart ->
            chart.optJSONObject("spec")?.let { spec ->
                val limits = listOf("CORE", "HARIS", "DUO").mapNotNull { type ->
                    spec.intOrNull(type)?.let { "$type=$it" }
                }
                if (limits.isNotEmpty()) {
                    fireteamLimitLines[sectorialId] =
                        "$sectorialId|${limits.joinToString(";")}"
                }
            }
            val tableLines = fireteamTableLines.getOrPut(sectorialId) { mutableListOf() }
            chart.optJSONArray("teams")?.let { teams ->
                for (i in 0 until teams.length()) {
                    val team = teams.optJSONObject(i) ?: continue
                    val tableName = sanitize(team.str("name"))
                        .replace(Regex("[;~]+"), " ")
                    val types = mutableListOf<String>()
                    team.optJSONArray("type")?.let { typeArray ->
                        for (t in 0 until typeArray.length()) {
                            val typeName = typeArray.optString(t).trim().uppercase()
                            if (typeName in setOf("CORE", "HARIS", "DUO")) types.add(typeName)
                        }
                    }
                    val rowTexts = mutableListOf<String>()
                    team.optJSONArray("units")?.let { rows ->
                        for (r in 0 until rows.length()) {
                            val row = rows.optJSONObject(r) ?: continue
                            val slug = sanitize(row.str("slug")).replace(Regex("[;~|]+"), " ")
                            val name = sanitize(row.str("name")).replace(Regex("[;~|]+"), " ")
                            val min = row.intOrNull("min") ?: 0
                            val max = row.intOrNull("max") ?: 0
                            val required = if (row.optBoolean("required", false)) 1 else 0
                            val ftoText = "${row.str("name")} ${row.str("comment")}"
                            val isFto = if (Regex("\\bFTO\\b", RegexOption.IGNORE_CASE).containsMatchIn(ftoText)) 1 else 0
                            val comment = sanitize(row.str("comment")).replace(Regex("[;~|]+"), " ")
                            rowTexts.add("$slug~$name~$min~$max~$required~$isFto~$comment")
                        }
                    }
                    tableLines.add("$sectorialId|$tableName|${types.joinToString(",")}|${rowTexts.joinToString(";")}")
                }
            }
        }
    }

    fun build(metadata: JSONObject, version: String): ArmyDataBundle {
        val ammoNames = HashMap<Int, String>()
        metadata.optJSONArray("ammunitions")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.intOrNull("id") ?: continue
                ammoNames[id] = obj.str("name")
            }
        }

        val weaponLines = ArrayList<String>()
        val propNames = sortedSetOf<String>()
        metadata.optJSONArray("weapons")?.let { array ->
            for (i in 0 until array.length()) {
                val w = array.optJSONObject(i) ?: continue
                val id = w.intOrNull("id") ?: continue
                val props = mutableListOf<String>()
                w.optJSONArray("properties")?.let { propsArray ->
                    for (j in 0 until propsArray.length()) {
                        val p = sanitize(propsArray.optString(j))
                        if (p.isNotEmpty()) {
                            props.add(p)
                            propNames.add(p)
                        }
                    }
                }
                val ammoId = w.intOrNull("ammunition")
                val ammoName = ammoId?.let { ammoNames[it] }.orEmpty()
                val rangePart = buildRangeString(w.optJSONObject("distance"))
                val fields = listOf(
                    id.toString(),
                    sanitize(w.str("name")),
                    sanitize(w.str("type")),
                    sanitize(w.str("burst")),
                    sanitize(w.str("damage")),
                    sanitize(w.str("saving")),
                    sanitize(w.str("savingNum")),
                    sanitize(ammoName),
                    sanitize(w.str("mode")),
                    rangePart,
                    props.joinToString(";")
                )
                weaponLines.add(fields.joinToString("|"))
            }
        }

        val skillLines = ArrayList<String>()
        metadata.optJSONArray("skills")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.intOrNull("id") ?: continue
                skillLines.add(keywordLine(id, obj, existingCatalog?.skills))
            }
        }
        val equipLines = ArrayList<String>()
        metadata.optJSONArray("equips")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.intOrNull("id") ?: continue
                equipLines.add(keywordLine(id, obj, existingCatalog?.equips))
            }
        }
        val ammoLines = ArrayList<String>()
        metadata.optJSONArray("ammunitions")?.let { array ->
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.intOrNull("id") ?: continue
                ammoLines.add(keywordLine(id, obj, existingCatalog?.ammo))
            }
        }
        val charLines = chars.keys.sorted().map { id ->
            val (name, wiki) = chars.getValue(id)
            val existing = existingCatalog?.chars?.get(id)
            listOf(
                id.toString(),
                name,
                sanitize(existing?.description.orEmpty()),
                sanitize(wiki),
                sanitize(existing?.descriptionRu.orEmpty())
            ).joinToString("|")
        }
        val propLines = propNames.map { name ->
            val existing = existingCatalog?.weaponProp(name)
            listOf(
                sanitize(name),
                sanitize(existing?.description.orEmpty()),
                sanitize(existing?.descriptionRu.orEmpty())
            ).joinToString("|")
        }

        val catalog = StringBuilder()
        catalog.appendLine("# version=$version")
        catalog.appendLine("[types]")
        types.keys.sorted().forEach { catalog.appendLine("$it|${sanitize(types.getValue(it))}") }
        catalog.appendLine("[categories]")
        categories.keys.sorted().forEach { catalog.appendLine("$it|${sanitize(categories.getValue(it))}") }
        catalog.appendLine("[chars]")
        charLines.forEach { catalog.appendLine(it) }
        catalog.appendLine("[skills]")
        skillLines.forEach { catalog.appendLine(it) }
        catalog.appendLine("[equips]")
        equipLines.forEach { catalog.appendLine(it) }
        catalog.appendLine("[ammo]")
        ammoLines.forEach { catalog.appendLine(it) }
        catalog.appendLine("[weapon_props]")
        propLines.forEach { catalog.appendLine(it) }
        catalog.appendLine("[weapons]")
        weaponLines.forEach { catalog.appendLine(it) }
        catalog.appendLine("[fireteam_limits]")
        fireteamLimitLines.keys.sorted().forEach {
            catalog.appendLine(fireteamLimitLines.getValue(it))
        }
        catalog.appendLine("[fireteam_tables]")
        fireteamTableLines.keys.sorted().forEach { sectorialId ->
            fireteamTableLines.getValue(sectorialId).forEach { catalog.appendLine(it) }
        }
        catalog.appendLine("[unit_skill_extras]")
        unitSkillExtras.keys.sorted().forEach { key ->
            unitSkillExtras.getValue(key).keys.sorted().forEach { skillId ->
                val values = unitSkillExtras.getValue(key).getValue(skillId)
                catalog.appendLine("$key|$skillId|${values.joinToString("~")}")
            }
        }
        catalog.appendLine("[unit_weapon_extras]")
        unitWeaponExtras.keys.sorted().forEach { key ->
            unitWeaponExtras.getValue(key).keys.sorted().forEach { weaponId ->
                val values = unitWeaponExtras.getValue(key).getValue(weaponId)
                catalog.appendLine("$key|$weaponId|${values.joinToString("~")}")
            }
        }
        catalog.appendLine("[units]")
        units.keys.sorted().forEach { catalog.appendLine("$it|${units.getValue(it)}") }

        val orders = StringBuilder()
        orders.appendLine("# version=$version")
        sectorialOrders.keys.sorted().forEach { sectorialId ->
            orders.appendLine("[$sectorialId]")
            val entries = sectorialOrders.getValue(sectorialId)
            entries.keys.sorted().forEach { key ->
                orders.appendLine("$key ${entries.getValue(key)}")
            }
        }

        return ArmyDataBundle(
            version = version,
            catalogText = catalog.toString(),
            ordersText = orders.toString()
        )
    }

    private fun addCatalogUnit(unit: JSONObject) {
        val unitId = unit.intOrNull("id") ?: return
        val unitName = sanitize(unit.str("name"))
        val unitSlug = sanitize(unit.str("slug"))

        unit.optJSONArray("profileGroups")?.let { groups ->
            for (g in 0 until groups.length()) {
                val pg = groups.optJSONObject(g) ?: continue
                val pgId = pg.intOrNull("id") ?: continue
                val profiles = pg.optJSONArray("profiles").toObjectList()
                val categoryId = pg.intOrNull("category")
                pg.optJSONArray("options")?.let { options ->
                    for (o in 0 until options.length()) {
                        val option = options.optJSONObject(o) ?: continue
                        addUnitEntry(unitId, pgId, unitName, unitSlug, option, profiles, categoryId)
                    }
                }
            }
        }

        val firstProfiles = unit.optJSONArray("profileGroups")
            ?.optJSONObject(0)
            ?.optJSONArray("profiles")
            .toObjectList()
        val firstCategory = unit.optJSONArray("profileGroups")
            ?.optJSONObject(0)
            ?.intOrNull("category")

        unit.optJSONArray("options")?.let { options ->
            for (o in 0 until options.length()) {
                val option = options.optJSONObject(o) ?: continue
                addUnitEntry(unitId, 0, unitName, unitSlug, option, firstProfiles, firstCategory)
            }
        }
    }

    private fun addUnitEntry(
        unitId: Int,
        profileGroupId: Int,
        unitName: String,
        unitSlug: String,
        option: JSONObject,
        profiles: List<JSONObject>,
        categoryId: Int?
    ) {
        val optionId = option.intOrNull("id") ?: return
        val key = "$unitId-$profileGroupId-$optionId"
        if (units.containsKey(key)) return

        val primary = profiles.firstOrNull()
        val skillIds = sortedSetOf<Int>()
        val charIds = sortedSetOf<Int>()
        val equipIds = sortedSetOf<Int>()
        val weaponIds = sortedSetOf<Int>()
        val skillExtras = LinkedHashMap<Int, LinkedHashSet<String>>()
        val weaponExtras = LinkedHashMap<Int, LinkedHashSet<String>>()

        fun collectObjectIds(array: JSONArray?, target: MutableSet<Int>) {
            if (array == null) return
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                obj.intOrNull("id")?.let { target.add(it) }
            }
        }

        fun collectExtraIds(array: JSONArray?, target: MutableSet<String>) {
            if (array == null) return
            for (i in 0 until array.length()) {
                val extraId = if (array.isNull(i)) null else array.optInt(i, Int.MIN_VALUE)
                    .takeIf { it != Int.MIN_VALUE }
                val text = extraId?.let { extras[it] }.orEmpty()
                if (text.isNotBlank()) target.add(text)
            }
        }

        fun collectSkillExtras(array: JSONArray?) {
            if (array == null) return
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val skillId = obj.intOrNull("id") ?: continue
                val target = skillExtras.getOrPut(skillId) { LinkedHashSet() }
                collectExtraIds(obj.optJSONArray("extra"), target)
            }
        }

        fun collectWeaponExtras(array: JSONArray?) {
            if (array == null) return
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val weaponId = obj.intOrNull("id") ?: continue
                val target = weaponExtras.getOrPut(weaponId) { LinkedHashSet() }
                collectExtraIds(obj.optJSONArray("extra"), target)
            }
        }

        profiles.forEach { p ->
            collectObjectIds(p.optJSONArray("skills"), skillIds)
            collectObjectIds(p.optJSONArray("equip"), equipIds)
            collectObjectIds(p.optJSONArray("weapons"), weaponIds)
            p.optJSONArray("chars")?.let { array ->
                for (i in 0 until array.length()) {
                    if (!array.isNull(i)) charIds.add(array.optInt(i))
                }
            }
            collectSkillExtras(p.optJSONArray("skills"))
            collectWeaponExtras(p.optJSONArray("weapons"))
        }
        collectObjectIds(option.optJSONArray("skills"), skillIds)
        collectObjectIds(option.optJSONArray("equip"), equipIds)
        collectObjectIds(option.optJSONArray("weapons"), weaponIds)
        option.optJSONArray("chars")?.let { array ->
            for (i in 0 until array.length()) {
                if (!array.isNull(i)) charIds.add(array.optInt(i))
            }
        }
        collectSkillExtras(option.optJSONArray("skills"))
        collectWeaponExtras(option.optJSONArray("weapons"))
        if (skillExtras.any { it.value.isNotEmpty() }) {
            unitSkillExtras[key] = LinkedHashMap(skillExtras.filterValues { it.isNotEmpty() })
        }
        if (weaponExtras.any { it.value.isNotEmpty() }) {
            unitWeaponExtras[key] = LinkedHashMap(weaponExtras.filterValues { it.isNotEmpty() })
        }

        val typeId = primary?.intOrNull("type")
        val stats = primary?.let { buildStats(it) }.orEmpty()
        val fields = listOf(
            unitName,
            sanitize(option.str("name")),
            option.optInt("points", 0).toString(),
            sanitize(option.str("swc")),
            typeId?.toString().orEmpty(),
            categoryId?.toString().orEmpty(),
            sanitize(stats),
            skillIds.joinToString(","),
            charIds.joinToString(","),
            equipIds.joinToString(","),
            weaponIds.joinToString(","),
            unitSlug
        )
        units[key] = fields.joinToString("|")
    }

    private fun addOrders(unit: JSONObject, ordersMap: HashMap<String, String>) {
        val unitId = unit.intOrNull("id") ?: return

        fun addOption(profileGroupId: Int, option: JSONObject) {
            val optionId = option.intOrNull("id") ?: return
            val counts = IntArray(5)
            option.optJSONArray("orders")?.let { orders ->
                for (i in 0 until orders.length()) {
                    val order = orders.optJSONObject(i) ?: continue
                    val index = when (order.str("type")) {
                        "REGULAR" -> 0
                        "IRREGULAR" -> 1
                        "IMPETUOUS" -> 2
                        "TACTICAL" -> 3
                        "LIEUTENANT" -> 4
                        else -> -1
                    }
                    if (index >= 0) counts[index] += order.optInt("total", 0)
                }
            }
            ordersMap["$unitId-$profileGroupId-$optionId"] = counts.joinToString(",")
        }

        unit.optJSONArray("profileGroups")?.let { groups ->
            for (g in 0 until groups.length()) {
                val pg = groups.optJSONObject(g) ?: continue
                val pgId = pg.intOrNull("id") ?: continue
                pg.optJSONArray("options")?.let { options ->
                    for (o in 0 until options.length()) {
                        options.optJSONObject(o)?.let { addOption(pgId, it) }
                    }
                }
            }
        }
        unit.optJSONArray("options")?.let { options ->
            for (o in 0 until options.length()) {
                options.optJSONObject(o)?.let { addOption(0, it) }
            }
        }
    }

    private fun buildStats(profile: JSONObject): String {
        val moveArray = profile.optJSONArray("move")
        val move = if (moveArray != null && moveArray.length() >= 2) {
            "${moveArray.optInt(0)}-${moveArray.optInt(1)}"
        } else {
            "-"
        }
        fun value(name: String): String {
            val v = profile.intOrNull(name)
            return if (v == null || v == -1) "-" else v.toString()
        }
        return "MOV $move · CC ${value("cc")} · BS ${value("bs")} · PH ${value("ph")} · " +
            "WIP ${value("wip")} · ARM ${value("arm")} · BTS ${value("bts")} · W ${value("w")}"
    }

    private fun formatExtra(name: String, type: String): String {
        val clean = sanitize(name).replace('~', ' ').replace(';', ' ')
        if (!type.equals("DISTANCE", ignoreCase = true)) return clean
        val cm = clean.replace("+", "").toDoubleOrNull() ?: return clean
        val inches = cm / 2.5
        val rounded = kotlin.math.round(inches)
        val number = if (kotlin.math.abs(inches - rounded) < 0.01f) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", inches).trimEnd('0').trimEnd('.')
        }
        val prefix = when {
            clean.startsWith("+") -> "+"
            inches > 0 -> "+"
            else -> ""
        }
        return "$prefix$number\""
    }

    private fun buildRangeString(distance: JSONObject?): String {
        if (distance == null) return ""
        val bands = mutableListOf<Pair<Int, String>>()
        val keys = distance.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val band = distance.optJSONObject(key) ?: continue
            val max = band.intOrNull("max") ?: continue
            bands.add(max to band.str("mod"))
        }
        return bands.sortedBy { it.first }.joinToString(";") { (max, mod) ->
            "$max:${sanitize(mod)}"
        }
    }

    private fun keywordLine(
        id: Int,
        obj: JSONObject,
        existing: Map<Int, KeywordEntry>?
    ): String {
        val name = sanitize(obj.str("name"))
        val wiki = obj.str("wiki").trim().ifBlank { existing?.get(id)?.wiki.orEmpty() }
        val description = existing?.get(id)?.description.orEmpty()
        val descriptionRu = existing?.get(id)?.descriptionRu.orEmpty()
        return listOf(
            id.toString(),
            name,
            sanitize(description),
            sanitize(wiki),
            sanitize(descriptionRu)
        ).joinToString("|")
    }

    private fun sanitize(value: String?): String {
        if (value == null) return ""
        return value.replace(Regex("[|\\r\\n]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun JSONObject.str(name: String): String {
        if (!has(name) || isNull(name)) return ""
        return optString(name, "")
    }

    private fun JSONObject.intOrNull(name: String): Int? {
        if (!has(name) || isNull(name)) return null
        val v = optInt(name, Int.MIN_VALUE)
        return if (v == Int.MIN_VALUE) null else v
    }

    private fun JSONArray?.toObjectList(): List<JSONObject> {
        if (this == null) return emptyList()
        val result = ArrayList<JSONObject>(length())
        for (i in 0 until length()) {
            optJSONObject(i)?.let { result.add(it) }
        }
        return result
    }
}
