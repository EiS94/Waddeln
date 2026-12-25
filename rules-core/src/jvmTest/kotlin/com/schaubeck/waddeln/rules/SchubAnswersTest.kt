package com.schaubeck.waddeln.rules

import com.schaubeck.waddeln.rules.agent.Agent
import com.schaubeck.waddeln.rules.agent.MatchRunner
import com.schaubeck.waddeln.rules.agent.MatchValue
import com.schaubeck.waddeln.rules.agent.PartnerHint
import com.schaubeck.waddeln.rules.agent.RuleBasedAgent
import com.schaubeck.waddeln.rules.agent.SchubAnswers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SchubAnswersTest {
    private val answers = listOf(Action.Bleiben, Action.Gehen)

    @Test
    fun `the table is the one of the training`() {
        val rows = Json.parseToJsonElement(File("../training/waddeln/match_value.json").readText()).jsonObject["value"]!!.jsonArray
        for (own in 0 until MATCH_POINTS) for (opponents in 0 until MATCH_POINTS) {
            assertEquals(rows[own].jsonArray[opponents].jsonPrimitive.double, MatchValue.winChance(own, opponents))
        }
    }

    @Test
    fun `staying pays well below an even chance, but not if losing costs the match`() {
        fun stayFrom(scores: List<Int>) =
            MatchValue.stayFrom(playingWith(STANDARD_HANDS, Rank.OBER, Suit.GRAS, scores = scores).observationFor(1))
        assertTrue(stayFrom(listOf(0, 0)) in 0.1..0.4)
        assertTrue(stayFrom(listOf(8, 0)) < stayFrom(listOf(8, 8)))
        for (a in 0..8) for (b in 0..10) assertTrue(stayFrom(listOf(a, b)) in 0.0..1.0)
    }

    @Test
    fun `the partner's hint decides a middling hand`() {
        // Player 1 has little himself: what the partner said makes the difference.
        val s = playingWith(listOf("SA EA G8 H9 E9", "GK SU E10 H8 S8", "SK EU HU S9 G10", "HK S7 GO HO EO"), Rank.OBER, Suit.GRAS)
            .act(0, Action.Schub)
        fun answer(hint: PartnerHint) =
            SchubAnswers(RuleBasedAgent(), Random(1)).chooseAction(Waddeln.giveHint(s, 3, hint).observationFor(1), answers)
        assertEquals(Action.Bleiben, answer(PartnerHint.ALL_TRICKS))
        assertEquals(Action.Gehen, answer(PartnerHint.NOTHING))
    }

    @Test
    fun `saying Schub every time does not beat the rule bot any more`() {
        val rule = RuleBasedAgent()
        val pushy = Agent { obs, legal -> if (Action.Schub in legal) Action.Schub else rule.chooseAction(obs, legal) }
        val matches = 200
        val won = (0 until matches).count { i ->
            val agents = List(PLAYER_COUNT) { if (teamOf(it) == 0) pushy else SchubAnswers(rule, Random(i * 4 + it)) }
            Waddeln.matchWinner(MatchRunner(agents, Random(i)).playMatch()) == 0
        }
        // It won 93 % against the bare rule bot.
        assertTrue(won < matches * 0.65, "won $won of $matches")
    }
}
