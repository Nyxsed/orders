package ru.nyxsed.orders.ai

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

const val MATCH_ANALYSIS_SCHEMA_VERSION = 1

data class AnalysisBlock(
    val title: String,
    val text: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("title", title)
        put("text", text)
    }
}

data class RosterVerdict(
    val rosterName: String,
    val verdict: String,
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("rosterName", rosterName)
        put("verdict", verdict)
        put("pros", JSONArray(pros))
        put("cons", JSONArray(cons))
    }
}

data class RosterChoice(
    val recommendedRoster: String,
    val reason: String,
    val candidates: List<RosterVerdict> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("recommendedRoster", recommendedRoster)
        put("reason", reason)
        put("candidates", JSONArray().apply { candidates.forEach { put(it.toJson()) } })
    }
}

data class AnalysisSource(
    val title: String,
    val url: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("title", title)
        put("url", url)
    }
}

data class MatchAnalysis(
    val schemaVersion: Int = MATCH_ANALYSIS_SCHEMA_VERSION,
    val summary: String,
    val rosterChoice: RosterChoice,
    val missionStrategy: List<AnalysisBlock> = emptyList(),
    val opponentPlan: List<AnalysisBlock> = emptyList(),
    val attention: List<String> = emptyList(),
    val assumptions: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val sources: List<AnalysisSource> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("summary", summary)
        put("rosterChoice", rosterChoice.toJson())
        put("missionStrategy", JSONArray().apply { missionStrategy.forEach { put(it.toJson()) } })
        put("opponentPlan", JSONArray().apply { opponentPlan.forEach { put(it.toJson()) } })
        put("attention", JSONArray(attention))
        put("assumptions", JSONArray(assumptions))
        put("warnings", JSONArray(warnings))
        put("sources", JSONArray().apply { sources.forEach { put(it.toJson()) } })
    }

    companion object {
        fun legacy(text: String): MatchAnalysis = MatchAnalysis(
            summary = text.trim(),
            rosterChoice = RosterChoice(recommendedRoster = "", reason = "", candidates = emptyList())
        )

        fun fromJson(obj: JSONObject?): MatchAnalysis? {
            if (obj == null) return null
            val summary = obj.optString("summary").trim()
            val choiceObj = obj.optJSONObject("rosterChoice")
            if (summary.isEmpty() && choiceObj == null) return null
            val choice = if (choiceObj != null) {
                RosterChoice(
                    recommendedRoster = choiceObj.optString("recommendedRoster").trim(),
                    reason = choiceObj.optString("reason").trim(),
                    candidates = choiceObj.optJSONArray("candidates").toObjects().mapNotNull { item ->
                        val name = item.optString("rosterName").trim()
                        val verdict = item.optString("verdict").trim()
                        if (name.isEmpty() && verdict.isEmpty()) return@mapNotNull null
                        RosterVerdict(
                            rosterName = name,
                            verdict = verdict,
                            pros = item.optJSONArray("pros").stringList(),
                            cons = item.optJSONArray("cons").stringList()
                        )
                    }
                )
            } else {
                RosterChoice(recommendedRoster = "", reason = "", candidates = emptyList())
            }
            return MatchAnalysis(
                schemaVersion = obj.optInt("schemaVersion", MATCH_ANALYSIS_SCHEMA_VERSION),
                summary = summary,
                rosterChoice = choice,
                missionStrategy = parseBlocks(obj.optJSONArray("missionStrategy")),
                opponentPlan = parseBlocks(obj.optJSONArray("opponentPlan")),
                attention = obj.optJSONArray("attention").stringList(),
                assumptions = obj.optJSONArray("assumptions").stringList(),
                warnings = obj.optJSONArray("warnings").stringList(),
                sources = obj.optJSONArray("sources").toObjects().mapNotNull { item ->
                    val url = item.optString("url").trim()
                    if (url.isEmpty()) return@mapNotNull null
                    AnalysisSource(
                        title = item.optString("title").trim().ifBlank { url },
                        url = url
                    )
                }
            )
        }

        private fun parseBlocks(array: JSONArray?): List<AnalysisBlock> =
            array.toObjects().mapNotNull { item ->
                val title = item.optString("title").trim()
                val text = item.optString("text").trim()
                if (title.isEmpty() && text.isEmpty()) null else AnalysisBlock(title, text)
            }
    }
}

private fun JSONArray?.toObjects(): List<JSONObject> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optJSONObject(it) }
}

private fun JSONArray?.stringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        optString(index).trim().takeIf { it.isNotEmpty() }
    }
}

object MatchAnalysisSchema {
    const val VERSION = MATCH_ANALYSIS_SCHEMA_VERSION

    fun pretty(): String = json().toString(2)

    fun json(): JSONObject = JSONObject().apply {
        put("type", "object")
        put("description", "Analysis of the roster choice and mission plan for Infinity N5.")
        put(
            "properties",
            JSONObject().apply {
                put(
                    "schemaVersion",
                    JSONObject().apply {
                        put("type", "integer")
                        put("enum", JSONArray().put(VERSION))
                        put("description", "Must be $VERSION")
                    }
                )
                put("summary", string("Brief overall verdict, 2-4 sentences", required = true))
                put(
                    "rosterChoice",
                    obj(
                        description = "Which roster to pick and how each selected roster fits",
                        required = listOf("recommendedRoster", "reason", "candidates")
                    ) {
                        put("recommendedRoster", string("Name of the recommended roster; with one roster use its name", required = true))
                        put("reason", string("Why this roster is the right choice for the mission and opponent", required = true))
                        put(
                            "candidates",
                            array(
                                items = obj(
                                    description = "Assessment of one of my selected rosters",
                                    required = listOf("rosterName", "verdict", "pros", "cons")
                                ) {
                                    put("rosterName", string("Exact roster name from the request", required = true))
                                    put("verdict", string("Short verdict for this roster in this matchup", required = true))
                                    put("pros", stringArray("Strengths of this roster for this mission/opponent; may be empty"))
                                    put("cons", stringArray("Weaknesses or risks of this roster; may be empty"))
                                },
                                description = "One entry for every selected roster",
                                minItems = 1
                            )
                        )
                    }
                )
                put(
                    "missionStrategy",
                    array(
                        items = blockSchema(),
                        description = "Mission strategy split into titled blocks: deployment, scoring, rounds, Classified objectives, priorities",
                        minItems = 1
                    )
                )
                put(
                    "opponentPlan",
                    array(
                        items = blockSchema(),
                        description = "Playing against the opponent split into titled blocks: main threats, priority targets, how to answer, what to avoid. If the opponent is not fully known, give general guidance and state assumptions.",
                        minItems = 1
                    )
                )
                put("attention", stringArray("Checklist of what to pay attention to", minItems = 1))
                put("assumptions", stringArray("Assumptions made about the opponent or situation; empty if none"))
                put("warnings", stringArray("Limits of this analysis; empty if none"))
                put(
                    "sources",
                    array(
                        items = obj(description = "A web page really used", required = listOf("title", "url")) {
                            put("title", string("Page title", required = true))
                            put("url", string("Full https address of the page", required = true))
                        },
                        description = "Pages really read via web search; empty if web search was not used"
                    )
                )
            }
        )
        put(
            "required",
            JSONArray(
                listOf(
                    "schemaVersion", "summary", "rosterChoice", "missionStrategy", "opponentPlan",
                    "attention", "assumptions", "warnings", "sources"
                )
            )
        )
    }

    private fun blockSchema(): JSONObject = obj(
        description = "A titled block of text",
        required = listOf("title", "text")
    ) {
        put("title", string("Short heading of the block", required = true))
        put("text", string("Concrete advice of the block", required = true))
    }

    private fun string(description: String, required: Boolean = false): JSONObject = JSONObject().apply {
        put("type", "string")
        if (required) put("minLength", 1)
        put("description", description)
    }

    private fun stringArray(description: String, minItems: Int = 0): JSONObject = JSONObject().apply {
        put("type", "array")
        if (minItems > 0) put("minItems", minItems)
        put("items", string("Non-empty text", required = true))
        put("description", description)
    }

    private fun array(items: JSONObject, description: String, minItems: Int = 0): JSONObject = JSONObject().apply {
        put("type", "array")
        if (minItems > 0) put("minItems", minItems)
        put("items", items)
        put("description", description)
    }

    private fun obj(
        description: String,
        required: List<String>,
        properties: JSONObject.() -> Unit
    ): JSONObject = JSONObject().apply {
        put("type", "object")
        put("description", description)
        put("properties", JSONObject().apply(properties))
        put("required", JSONArray(required))
    }
}

enum class AnalysisProblem {
    MISSING,
    EMPTY,
    WRONG_TYPE,
    TOO_SHORT,
    BAD_VALUE
}

data class AnalysisViolation(
    val path: String,
    val problem: AnalysisProblem
)

sealed interface AnalysisParseError {
    data object EmptyResponse : AnalysisParseError
    data object NoJson : AnalysisParseError
    data class InvalidJson(val details: String) : AnalysisParseError
    data class ContractViolation(val violations: List<AnalysisViolation>) : AnalysisParseError
}

sealed interface AnalysisParseResult<out T> {
    data class Success<T>(val value: T) : AnalysisParseResult<T>
    data class Failure(val error: AnalysisParseError) : AnalysisParseResult<Nothing>
}

object MatchAnalysisParser {

    fun parse(response: String): AnalysisParseResult<MatchAnalysis> {
        val text = response.trim()
        if (text.isEmpty()) return AnalysisParseResult.Failure(AnalysisParseError.EmptyResponse)
        val obj = when (val found = findObject(text)) {
            is Found.Object -> found.value
            is Found.Broken -> return AnalysisParseResult.Failure(AnalysisParseError.InvalidJson(found.details))
            Found.Nothing -> return AnalysisParseResult.Failure(AnalysisParseError.NoJson)
        }
        val violations = validate(obj)
        if (violations.isNotEmpty()) {
            return AnalysisParseResult.Failure(AnalysisParseError.ContractViolation(violations))
        }
        val analysis = MatchAnalysis.fromJson(obj)
            ?: return AnalysisParseResult.Failure(
                AnalysisParseError.ContractViolation(listOf(AnalysisViolation("$", AnalysisProblem.WRONG_TYPE)))
            )
        return AnalysisParseResult.Success(analysis)
    }

    private sealed interface Found {
        data class Object(val value: JSONObject) : Found
        data class Broken(val details: String) : Found
        data object Nothing : Found
    }

    private fun findObject(text: String): Found {
        var first: JSONObject? = null
        var broken: String? = null
        var start = text.indexOf('{')
        while (start >= 0) {
            val end = closingBrace(text, start)
            if (end == null) {
                if (looksLikeObject(text, start)) {
                    broken = broken ?: "The JSON object is not closed"
                }
                start = text.indexOf('{', start + 1)
                continue
            }
            val candidate = text.substring(start, end + 1)
            val parsed = try {
                JSONObject(candidate)
            } catch (e: JSONException) {
                if (looksLikeObject(text, start)) {
                    broken = broken ?: (e.message ?: "Invalid JSON").lineSequence().first()
                }
                null
            }
            if (parsed != null) {
                if (parsed.has("schemaVersion") && parsed.has("rosterChoice")) {
                    return Found.Object(parsed)
                }
                if (first == null && parsed.length() > 0) first = parsed
                start = text.indexOf('{', end + 1)
            } else {
                start = text.indexOf('{', start + 1)
            }
        }
        return when {
            broken != null -> Found.Broken(broken)
            first != null -> Found.Object(first)
            else -> Found.Nothing
        }
    }

    /** `{` followed by a quoted property name: meant as JSON. */
    private fun looksLikeObject(text: String, start: Int): Boolean =
        text.substring(start + 1).trimStart().startsWith("\"")

    private fun closingBrace(text: String, start: Int): Int? {
        var depth = 0
        var inString = false
        var escaped = false
        for (index in start until text.length) {
            val character = text[index]
            when {
                escaped -> escaped = false
                inString && character == '\\' -> escaped = true
                character == '"' -> inString = !inString
                inString -> Unit
                character == '{' -> depth++
                character == '}' -> {
                    depth--
                    if (depth == 0) return index
                }
            }
        }
        return null
    }

    private fun validate(root: JSONObject): List<AnalysisViolation> {
        val out = mutableListOf<AnalysisViolation>()
        fun add(path: String, problem: AnalysisProblem) {
            out.add(AnalysisViolation(path, problem))
        }

        fun valueOf(obj: JSONObject, name: String): Any? {
            val value = obj.opt(name)
            return if (value == null || value == JSONObject.NULL) null else value
        }

        fun validateString(obj: JSONObject, name: String, path: String) {
            when (val value = valueOf(obj, name)) {
                null -> add(path, AnalysisProblem.MISSING)
                !is String -> add(path, AnalysisProblem.WRONG_TYPE)
                else -> if (value.trim().isEmpty()) add(path, AnalysisProblem.EMPTY)
            }
        }

        fun validateStringArray(
            obj: JSONObject,
            name: String,
            path: String,
            required: Boolean,
            minItems: Int = 0
        ) {
            when (val value = valueOf(obj, name)) {
                null -> if (required) add(path, AnalysisProblem.MISSING)
                !is JSONArray -> add(path, AnalysisProblem.WRONG_TYPE)
                else -> {
                    if (value.length() < minItems) add(path, AnalysisProblem.TOO_SHORT)
                    for (index in 0 until value.length()) {
                        val item = value.opt(index)
                        when {
                            item == null || item == JSONObject.NULL -> add("$path[$index]", AnalysisProblem.MISSING)
                            item !is String -> add("$path[$index]", AnalysisProblem.WRONG_TYPE)
                            item.trim().isEmpty() -> add("$path[$index]", AnalysisProblem.EMPTY)
                        }
                    }
                }
            }
        }

        fun validateBlocks(name: String, minItems: Int) {
            val path = "$.$name"
            when (val value = valueOf(root, name)) {
                null -> add(path, AnalysisProblem.MISSING)
                !is JSONArray -> add(path, AnalysisProblem.WRONG_TYPE)
                else -> {
                    if (value.length() < minItems) add(path, AnalysisProblem.TOO_SHORT)
                    for (index in 0 until value.length()) {
                        val itemPath = "$path[$index]"
                        val item = value.opt(index)
                        if (item == null || item == JSONObject.NULL) {
                            add(itemPath, AnalysisProblem.MISSING)
                        } else if (item !is JSONObject) {
                            add(itemPath, AnalysisProblem.WRONG_TYPE)
                        } else {
                            validateString(item, "title", "$itemPath.title")
                            validateString(item, "text", "$itemPath.text")
                        }
                    }
                }
            }
        }

        when (val version = valueOf(root, "schemaVersion")) {
            null -> add("$.schemaVersion", AnalysisProblem.MISSING)
            !is Number -> add("$.schemaVersion", AnalysisProblem.WRONG_TYPE)
            else -> if (version.toDouble() != MATCH_ANALYSIS_SCHEMA_VERSION.toDouble()) {
                add("$.schemaVersion", AnalysisProblem.BAD_VALUE)
            }
        }
        validateString(root, "summary", "$.summary")

        when (val choice = valueOf(root, "rosterChoice")) {
            null -> add("$.rosterChoice", AnalysisProblem.MISSING)
            !is JSONObject -> add("$.rosterChoice", AnalysisProblem.WRONG_TYPE)
            else -> {
                validateString(choice, "recommendedRoster", "$.rosterChoice.recommendedRoster")
                validateString(choice, "reason", "$.rosterChoice.reason")
                when (val candidates = valueOf(choice, "candidates")) {
                    null -> add("$.rosterChoice.candidates", AnalysisProblem.MISSING)
                    !is JSONArray -> add("$.rosterChoice.candidates", AnalysisProblem.WRONG_TYPE)
                    else -> {
                        if (candidates.length() < 1) add("$.rosterChoice.candidates", AnalysisProblem.TOO_SHORT)
                        for (index in 0 until candidates.length()) {
                            val path = "$.rosterChoice.candidates[$index]"
                            val item = candidates.opt(index)
                            if (item == null || item == JSONObject.NULL) {
                                add(path, AnalysisProblem.MISSING)
                            } else if (item !is JSONObject) {
                                add(path, AnalysisProblem.WRONG_TYPE)
                            } else {
                                validateString(item, "rosterName", "$path.rosterName")
                                validateString(item, "verdict", "$path.verdict")
                                validateStringArray(item, "pros", "$path.pros", required = true)
                                validateStringArray(item, "cons", "$path.cons", required = true)
                            }
                        }
                    }
                }
            }
        }

        validateBlocks("missionStrategy", minItems = 1)
        validateBlocks("opponentPlan", minItems = 1)
        validateStringArray(root, "attention", "$.attention", required = true, minItems = 1)
        validateStringArray(root, "assumptions", "$.assumptions", required = false)
        validateStringArray(root, "warnings", "$.warnings", required = false)

        when (val sources = valueOf(root, "sources")) {
            null -> Unit
            !is JSONArray -> add("$.sources", AnalysisProblem.WRONG_TYPE)
            else -> {
                for (index in 0 until sources.length()) {
                    val path = "$.sources[$index]"
                    val item = sources.opt(index)
                    if (item == null || item == JSONObject.NULL) {
                        add(path, AnalysisProblem.MISSING)
                    } else if (item !is JSONObject) {
                        add(path, AnalysisProblem.WRONG_TYPE)
                    } else {
                        validateString(item, "title", "$path.title")
                        validateString(item, "url", "$path.url")
                    }
                }
            }
        }
        return out
    }
}

/** The last analysis for one roster; a new analysis overwrites it. */
data class RosterAdvice(
    val analysis: MatchAnalysis,
    val meta: String = "",
    val createdAt: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("meta", meta)
        put("createdAt", createdAt)
        put("analysis", analysis.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): RosterAdvice? {
            if (obj == null) return null
            val analysisObj = obj.optJSONObject("analysis")
            val analysis = if (analysisObj != null) {
                MatchAnalysis.fromJson(analysisObj) ?: return null
            } else {
                // Advice saved by an earlier version as plain text.
                val legacy = obj.optString("text").trim()
                if (legacy.isEmpty()) return null
                MatchAnalysis.legacy(legacy)
            }
            return RosterAdvice(
                analysis = analysis,
                meta = obj.optString("meta"),
                createdAt = obj.optLong("createdAt", 0L)
            )
        }
    }
}

object RosterAdviceCodec {
    fun encode(adviceByCode: Map<String, RosterAdvice>): String {
        val root = JSONObject()
        adviceByCode.forEach { (code, advice) ->
            if (code.isNotBlank()) root.put(code, advice.toJson())
        }
        return root.toString()
    }

    fun decode(json: String?): Map<String, RosterAdvice> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            buildMap {
                root.keys().forEach { key ->
                    val advice = RosterAdvice.fromJson(root.optJSONObject(key))
                    if (advice != null) put(key, advice)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
