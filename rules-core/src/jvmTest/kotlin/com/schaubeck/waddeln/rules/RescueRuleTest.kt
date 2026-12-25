package com.schaubeck.waddeln.rules

import com.schaubeck.waddeln.rules.agent.RescueRule
import com.schaubeck.waddeln.rules.ml.MlAgent
import com.schaubeck.waddeln.rules.ml.QFunction
import kotlin.test.Test
import kotlin.test.assertEquals

class RescueRuleTest {
    /** Player 3 (Haubi Gras Ober) plays last; only his G9 and SO take Schell 10. */
    private fun last(opponentTricks: Int, vararg trick: String = arrayOf("S9", "S8", "S10")): Observation {
        val s = playingWith(STANDARD_HANDS, Rank.OBER, Suit.GRAS).play(*trick)
        return s.observationFor(3).copy(tricksWon = listOf(opponentTricks, 0))
    }

    private val legal = cards("SO G9 HA EK H8").map { Action.PlayCard(it) } + Action.Schub
    private val saving = cards("SO G9").map { Action.PlayCard(it) } + Action.Schub

    @Test
    fun `playing last the opponents' third trick must be taken`() {
        assertEquals(saving, RescueRule.allowed(last(2), legal))
    }

    @Test
    fun `free choice while the opponents need more tricks or the partner has it`() {
        assertEquals(legal, RescueRule.allowed(last(1), legal))
        assertEquals(legal, RescueRule.allowed(last(2, "S9", "SK", "S10"), legal))
    }

    @Test
    fun `nothing is dropped if no card takes the trick`() {
        val weak = cards("HA EK H8").map { Action.PlayCard(it) }
        assertEquals(weak, RescueRule.allowed(last(2), weak))
    }

    @Test
    fun `the network bot keeps to it`() {
        val prefersH8 = QFunction { rows -> FloatArray(rows.size) { -it.toFloat() } }
        val order = cards("H8 HA EK SO G9").map { Action.PlayCard(it) }
        assertEquals(Action.PlayCard(c("SO")), MlAgent(prefersH8).chooseAction(last(2), order))
    }
}
