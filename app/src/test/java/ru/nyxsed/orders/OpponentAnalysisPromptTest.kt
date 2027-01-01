package ru.nyxsed.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.nyxsed.orders.ai.AnalysisParseError
import ru.nyxsed.orders.ai.AnalysisParseResult
import ru.nyxsed.orders.ai.AnalysisProblem
import ru.nyxsed.orders.ai.AnalysisRosterOption
import ru.nyxsed.orders.ai.CURRENT_ROSTER_KEY
import ru.nyxsed.orders.ai.MatchAnalysisParser
import ru.nyxsed.orders.ai.OpponentAnalysisInput
import ru.nyxsed.orders.ai.OpponentAnalysisPromptBuilder
import ru.nyxsed.orders.ai.PromptRoster
import ru.nyxsed.orders.ai.RosterAdvice
import ru.nyxsed.orders.ai.RosterAdviceCodec
import ru.nyxsed.orders.ai.RosterPromptFormatter
import ru.nyxsed.orders.ai.analysisRosterKey
import ru.nyxsed.orders.ai.buildAnalysisRosterOptions
import ru.nyxsed.orders.model.ArmyImportGroup
import ru.nyxsed.orders.model.ArmyImportPlan
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.MissionCatalog
import ru.nyxsed.orders.model.OrderCounts
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.SavedArmy

class OpponentAnalysisPromptTest {

    private val mission = MissionCatalog.byId("area_of_interest")!!

    private fun unit(id: Int = 1, groupIndex: Int = 0, unitId: Int = 42) = RosterUnit(
        id = id,
        groupIndex = groupIndex,
        unitId = unitId,
        profileGroupId = 1,
        optionId = 2,
        orders = OrderCounts(regular = 2, irregular = 1, lieutenant = 1),
        maxWounds = 1,
        currentWounds = 1
    )

    private fun sampleAnswerJson(): String = """
        {
          "schemaVersion": 1,
          "summary": "Ростер A лучше подходит под миссию.",
          "rosterChoice": {
            "recommendedRoster": "A-list",
            "reason": "Больше специалистов и приказов.",
            "candidates": [
              {
                "rosterName": "A-list",
                "verdict": "Хороший выбор.",
                "pros": ["Много приказов", "Есть специалисты"],
                "cons": ["Мало дальнего урона"]
              },
              {
                "rosterName": "B-list",
                "verdict": "Слабее в этой миссии.",
                "pros": ["Живучий"],
                "cons": ["Мало специалистов"]
              }
            ]
          },
          "missionStrategy": [
            {"title": "Деплой", "text": "Спрятать специалистов."},
            {"title": "Раунд 1", "text": "Взять центральную зону."}
          ],
          "opponentPlan": [
            {"title": "Угрозы", "text": "Остерегаться снайпера."},
            {"title": "Ответ", "text": "Дымить и заходить с фланга."}
          ],
          "attention": ["Не терять лейтенанта", "Следить за Classified"],
          "assumptions": ["Оппонент — Yu Jing"],
          "warnings": ["Ростер оппонента известен не полностью"],
          "sources": [
            {"title": "Infinity Wiki", "url": "https://infinitythewiki.com/"}
          ]
        }
    """.trimIndent()

    @Test
    fun singleRosterPromptAsksForAdviceAndContainsSchema() {
        val prompt = OpponentAnalysisPromptBuilder.build(
            OpponentAnalysisInput(
                language = "ru",
                mission = mission,
                myRosters = listOf(
                    PromptRoster("code1", "Мой ростер", "Roster: Мой ростер\n- Fusilier")
                ),
                opponentText = "Играю против Yu Jing, видел Hsien и Daoying",
                opponentIsDecodedRoster = false,
                wishes = "без TAG"
            )
        )

        val text = prompt.manualText
        assertTrue(prompt.system.contains("Дай советы по игре этим ростером"))
        assertFalse(prompt.system.contains("Порекомендуй, какой ростер выбрать"))
        assertTrue(text.contains("=== МИССИЯ ==="))
        assertTrue(text.contains(mission.name))
        assertTrue(text.contains("Мой ростер"))
        assertTrue(text.contains("Fusilier"))
        assertTrue(text.contains("Описание оппонента со слов игрока"))
        assertTrue(text.contains("Играю против Yu Jing, видел Hsien и Daoying"))
        assertTrue(text.contains("без TAG"))
        assertTrue(text.contains("выбрано: 1"))
        assertTrue(text.contains("JSON Schema:"))
        assertTrue(text.contains("\"schemaVersion\""))
        assertTrue(text.contains("\"rosterChoice\""))
        assertTrue(text.contains("\"missionStrategy\""))
        assertTrue(text.contains("\"opponentPlan\""))
        assertTrue(text.contains("\"attention\""))
        assertTrue(text.contains("\"sources\""))
        assertTrue(prompt.system.contains("веб-поиск"))
        assertTrue(text.contains("приложено фото"))
        assertTrue(text.contains("Отвечай") || text.contains("на русском языке"))
    }

    @Test
    fun multipleRostersPromptAsksWhichRosterToPick() {
        val prompt = OpponentAnalysisPromptBuilder.build(
            OpponentAnalysisInput(
                language = "ru",
                mission = mission,
                myRosters = listOf(
                    PromptRoster("a", "A-list", "Roster: A-list"),
                    PromptRoster("b", "B-list", "Roster: B-list")
                )
            )
        )

        assertTrue(prompt.system.contains("Порекомендуй, какой ростер выбрать"))
        assertFalse(prompt.system.contains("Дай советы по игре этим ростером"))
        assertTrue(prompt.user.contains("выбрано: 2"))
        assertTrue(prompt.user.contains("--- Ростер 1: A-list ---"))
        assertTrue(prompt.user.contains("--- Ростер 2: B-list ---"))
        assertTrue(prompt.user.contains("Ростер оппонента не указан"))
        assertTrue(prompt.user.contains("приложено фото"))
    }

    @Test
    fun decodedOpponentCodeIsMarkedAsDecoded() {
        val prompt = OpponentAnalysisPromptBuilder.build(
            OpponentAnalysisInput(
                language = "ru",
                mission = mission,
                myRosters = listOf(PromptRoster("a", "A-list", "Roster: A-list")),
                opponentText = "Ростер: Yu Jing\nСекториал: Imperial Service",
                opponentIsDecodedRoster = true
            )
        )

        assertTrue(prompt.user.contains("Ростер оппонента (разобран из кода Infinity Army)"))
        assertTrue(prompt.user.contains("Imperial Service"))
        assertFalse(prompt.user.contains("Описание оппонента со слов игрока"))
    }

    @Test
    fun englishPromptIsLocalizedAndMentionsWebSearch() {
        val prompt = OpponentAnalysisPromptBuilder.build(
            OpponentAnalysisInput(
                language = "en",
                mission = mission,
                myRosters = listOf(
                    PromptRoster("a", "A-list", "Roster: A-list"),
                    PromptRoster("b", "B-list", "Roster: B-list")
                ),
                opponentText = "Playing against Yu Jing",
                opponentIsDecodedRoster = false
            )
        )

        assertTrue(prompt.system.contains("Recommend which roster to pick"))
        assertTrue(prompt.system.contains("web search"))
        assertTrue(prompt.system.contains("Answer in English") || prompt.user.contains("Write the texts inside JSON fields in English"))
        assertTrue(prompt.user.contains("=== ANSWER FORMAT ==="))
        assertTrue(prompt.user.contains("Opponent description in the player's own words"))
        assertTrue(prompt.user.contains("=== MY ROSTERS (selected: 2) ==="))
    }

    @Test
    fun lockedMissionChoiceIsIncluded() {
        val missionWithChoice = MissionCatalog.missions.first { it.choices.isNotEmpty() }
        val choice = missionWithChoice.choices.first()
        val prompt = OpponentAnalysisPromptBuilder.build(
            OpponentAnalysisInput(
                language = "ru",
                mission = missionWithChoice,
                lockedChoiceId = choice.id,
                myRosters = listOf(PromptRoster("a", "A-list", "Roster: A-list"))
            )
        )

        assertTrue(prompt.user.contains("Выбранный вариант миссии"))
        assertTrue(prompt.user.contains(choice.titleRu))
        assertFalse(prompt.user.contains("Вариант миссии ещё не выбран"))
    }

    @Test
    fun parserReadsJsonInsideCodeFenceWithSurroundingText() {
        val raw = "Вот анализ:\n```json\n${sampleAnswerJson()}\n```\nГотово."
        val result = MatchAnalysisParser.parse(raw)
        assertTrue(result is AnalysisParseResult.Success)
        val analysis = (result as AnalysisParseResult.Success).value
        assertEquals("Ростер A лучше подходит под миссию.", analysis.summary)
        assertEquals("A-list", analysis.rosterChoice.recommendedRoster)
        assertEquals(2, analysis.rosterChoice.candidates.size)
        assertEquals(listOf("Много приказов", "Есть специалисты"), analysis.rosterChoice.candidates[0].pros)
        assertEquals(listOf("Мало дальнего урона"), analysis.rosterChoice.candidates[0].cons)
        assertEquals(2, analysis.missionStrategy.size)
        assertEquals("Деплой", analysis.missionStrategy[0].title)
        assertEquals(2, analysis.opponentPlan.size)
        assertEquals(listOf("Не терять лейтенанта", "Следить за Classified"), analysis.attention)
        assertEquals(listOf("Оппонент — Yu Jing"), analysis.assumptions)
        assertEquals(listOf("Ростер оппонента известен не полностью"), analysis.warnings)
        assertEquals("Infinity Wiki", analysis.sources[0].title)
        assertEquals("https://infinitythewiki.com/", analysis.sources[0].url)
    }

    @Test
    fun parserReportsMissingRequiredFields() {
        val minimal = """
            {
              "schemaVersion": 1,
              "rosterChoice": {
                "recommendedRoster": "A-list",
                "reason": "ok",
                "candidates": [
                  {"rosterName": "A-list", "verdict": "ok", "pros": [], "cons": []}
                ]
              },
              "missionStrategy": [{"title": "T", "text": "X"}],
              "opponentPlan": [{"title": "T", "text": "X"}],
              "attention": ["A"]
            }
        """.trimIndent()
        val result = MatchAnalysisParser.parse(minimal)
        assertTrue(result is AnalysisParseResult.Failure)
        val error = (result as AnalysisParseResult.Failure).error
        assertTrue(error is AnalysisParseError.ContractViolation)
        val violations = (error as AnalysisParseError.ContractViolation).violations
        assertTrue(violations.any { it.path == "$.summary" && it.problem == AnalysisProblem.MISSING })
    }

    @Test
    fun parserRejectsWrongSchemaVersionAndEmptyBlocks() {
        val bad = """
            {
              "schemaVersion": 2,
              "summary": "ok",
              "rosterChoice": {
                "recommendedRoster": "A-list",
                "reason": "ok",
                "candidates": []
              },
              "missionStrategy": [],
              "opponentPlan": [],
              "attention": [],
              "assumptions": [],
              "warnings": [],
              "sources": []
            }
        """.trimIndent()
        val result = MatchAnalysisParser.parse(bad)
        assertTrue(result is AnalysisParseResult.Failure)
        val error = (result as AnalysisParseResult.Failure).error as AnalysisParseError.ContractViolation
        val paths = error.violations.map { it.path to it.problem }
        assertTrue("$.schemaVersion" to AnalysisProblem.BAD_VALUE in paths)
        assertTrue("$.rosterChoice.candidates" to AnalysisProblem.TOO_SHORT in paths)
        assertTrue("$.missionStrategy" to AnalysisProblem.TOO_SHORT in paths)
        assertTrue("$.opponentPlan" to AnalysisProblem.TOO_SHORT in paths)
        assertTrue("$.attention" to AnalysisProblem.TOO_SHORT in paths)
    }

    @Test
    fun parserReportsEmptyNoJsonAndBrokenJson() {
        assertTrue(
            (MatchAnalysisParser.parse("  ") as AnalysisParseResult.Failure).error ==
                AnalysisParseError.EmptyResponse
        )
        assertTrue(
            (MatchAnalysisParser.parse("просто текст без json") as AnalysisParseResult.Failure).error ==
                AnalysisParseError.NoJson
        )
        val broken = MatchAnalysisParser.parse("{\"schemaVersion\": 1, \"summary\": \"x\"")
        assertTrue(
            (broken as AnalysisParseResult.Failure).error is AnalysisParseError.InvalidJson
        )
    }

    @Test
    fun rosterFormatterWithoutCatalogUsesFallbackNames() {
        val roster = ArmyRoster(
            armyName = "Test Army",
            sectorialId = 501,
            sectorialName = "Generic Sectorial",
            maxPoints = 300,
            units = listOf(unit())
        )
        val text = RosterPromptFormatter.formatRoster(roster, catalog = null, language = "ru")

        assertTrue(text.contains("Ростер: Test Army"))
        assertTrue(text.contains("Секториал: Generic Sectorial"))
        assertTrue(text.contains("Очки: 300"))
        assertTrue(text.contains("Unit #42"))
        assertTrue(text.contains("Regular 2"))
        assertTrue(text.contains("Irregular 1"))
        assertTrue(text.contains("LT 1"))
    }

    @Test
    fun planFormatterIncludesGroupsAndOrders() {
        val plan = ArmyImportPlan(
            sourceCode = "code",
            armyName = "Plan Army",
            sectorialId = 501,
            sectorialName = "Sectorial",
            maxPoints = 300,
            groups = listOf(
                ArmyImportGroup(
                    counts = OrderCounts(regular = 2, irregular = 1, lieutenant = 1),
                    orderTypes = emptyList(),
                    units = listOf(unit())
                )
            ),
            unknownMembers = 0
        )
        val text = RosterPromptFormatter.formatPlan(plan, catalog = null, language = "en")

        assertTrue(text.contains("Roster: Plan Army"))
        assertTrue(text.contains("Combat group 1 (orders: 4)"))
        assertTrue(text.contains("Unit #42"))
        assertTrue(text.contains("orders: Regular 2, Irregular 1, LT 1"))
    }

    @Test
    fun adviceCodecRoundTripAndLegacyFallback() {
        val parsed = (MatchAnalysisParser.parse(sampleAnswerJson()) as AnalysisParseResult.Success).value
        val advice = RosterAdvice(analysis = parsed, meta = "Миссия", createdAt = 1234L)
        val encoded = RosterAdviceCodec.encode(mapOf("codeA" to advice))
        val decoded = RosterAdviceCodec.decode(encoded)

        assertEquals(1, decoded.size)
        val restored = decoded["codeA"]
        assertNotNull(restored)
        assertEquals("Миссия", restored?.meta)
        assertEquals(1234L, restored?.createdAt)
        assertEquals("Ростер A лучше подходит под миссию.", restored?.analysis?.summary)
        assertEquals(2, restored?.analysis?.rosterChoice?.candidates?.size)

        val legacy = RosterAdviceCodec.decode(
            """{"old":{"text":"Старый совет","meta":"Миссия","createdAt":5}}"""
        )
        assertEquals("Старый совет", legacy["old"]?.analysis?.summary)
        assertEquals("Миссия", legacy["old"]?.meta)
        assertTrue(RosterAdviceCodec.decode("not json").isEmpty())
        assertTrue(RosterAdviceCodec.decode(null).isEmpty())
    }

    @Test
    fun rosterOptionsIncludeCurrentFirstAndDeduplicateSaved() {
        val current = ArmyRoster(
            armyName = "Current Army",
            sectorialId = 1,
            sectorialName = "Sectorial A",
            maxPoints = 300,
            units = emptyList(),
            sourceCode = "same-code"
        )
        val saved = listOf(
            SavedArmy(
                id = 1,
                name = "Saved A",
                code = "same-code",
                sectorialId = 1,
                sectorialName = "Sectorial A",
                maxPoints = 300,
                savedAt = 1
            ),
            SavedArmy(
                id = 2,
                name = "Saved B",
                code = "other-code",
                sectorialId = 2,
                sectorialName = "Sectorial B",
                maxPoints = 300,
                savedAt = 2
            )
        )
        val options = buildAnalysisRosterOptions(current, saved)

        assertEquals(2, options.size)
        assertEquals(AnalysisRosterOption("same-code", "Current Army", 1, "Sectorial A", 300, true), options[0])
        assertEquals(AnalysisRosterOption("other-code", "Saved B", 2, "Sectorial B", 300, false), options[1])
        assertEquals("same-code", analysisRosterKey(current))
        assertEquals(CURRENT_ROSTER_KEY, analysisRosterKey(emptyCodeRoster()))
    }

    private fun emptyCodeRoster() = ArmyRoster(
        armyName = null,
        sectorialId = 0,
        sectorialName = "",
        maxPoints = 0,
        units = emptyList(),
        sourceCode = ""
    )
}
