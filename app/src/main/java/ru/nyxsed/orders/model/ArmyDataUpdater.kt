package ru.nyxsed.orders.model

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ArmyDataBundle(
    val version: String,
    val catalogText: String,
    val ordersText: String
)

/**
 * Downloads the current unit data directly from the official Corvus Belli army API
 * and converts it to the app's compact offline catalog/orders tables.
 */
class ArmyDataUpdater(
    private val apiBaseUrl: String = "https://api.corvusbelli.com/army",
    private val latestVersionSectorialId: Int = 501
) {
    fun fetchLatestVersion(): String {
        val json = JSONObject(getText("$apiBaseUrl/units/en/$latestVersionSectorialId"))
        return json.optString("version", "").trim().ifEmpty {
            throw IOException("Corvus Belli API did not return a data version")
        }
    }

    fun downloadBundle(
        existingCatalog: ArmyCatalog? = null,
        onProgress: (loaded: Int, total: Int) -> Unit = { _, _ -> }
    ): ArmyDataBundle {
        val metadata = JSONObject(getText("$apiBaseUrl/infinity/en/metadata"))
        val factionIds = sortedSetOf<Int>()
        val factions = metadata.optJSONArray("factions")
        if (factions != null) {
            for (i in 0 until factions.length()) {
                val obj = factions.optJSONObject(i) ?: continue
                if (obj.has("id") && !obj.isNull("id")) factionIds.add(obj.optInt("id"))
            }
        }
        if (factionIds.isEmpty()) throw IOException("Corvus Belli API returned no factions")

        val builder = ArmyDataBuilder(existingCatalog)
        var maxVersion = ""
        val total = factionIds.size
        onProgress(0, total)
        var loaded = 0
        factionIds.forEach { id ->
            val sectorial = JSONObject(getText("$apiBaseUrl/units/en/$id"))
            val version = sectorial.optString("version", "")
            if (compareVersions(version, maxVersion) > 0) maxVersion = version
            builder.addSectorial(id, sectorial)
            loaded++
            onProgress(loaded, total)
        }
        val version = maxVersion.trim().ifEmpty { fetchLatestVersion() }
        return builder.build(metadata, version)
    }

    private fun getText(urlText: String): String {
        val url = URL(urlText)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 45_000
            requestMethod = "GET"
            setRequestProperty("Origin", "https://infinityuniverse.com")
            setRequestProperty("Referer", "https://infinityuniverse.com/")
            setRequestProperty("User-Agent", "Orders-Infinity-Army-Tracker")
            setRequestProperty("Cache-Control", "no-cache")
        }
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code while loading $urlText")
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DATA_DIR = "army_data"
        const val CATALOG_FILE = "army_catalog.txt"
        const val ORDERS_FILE = "army_orders.txt"
        const val VERSION_FILE = "army_data_version.txt"

        fun compareVersions(a: String, b: String): Int {
            val pa = a.split('.').mapNotNull { it.trim().toIntOrNull() }
            val pb = b.split('.').mapNotNull { it.trim().toIntOrNull() }
            val size = maxOf(pa.size, pb.size)
            for (i in 0 until size) {
                val cmp = (pa.getOrNull(i) ?: 0).compareTo(pb.getOrNull(i) ?: 0)
                if (cmp != 0) return cmp
            }
            return 0
        }
    }
}
