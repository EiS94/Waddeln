package com.schaubeck.waddeln.rules.agent

import com.schaubeck.waddeln.rules.Card
import com.schaubeck.waddeln.rules.GameState
import com.schaubeck.waddeln.rules.Observation
import com.schaubeck.waddeln.rules.PLAYER_COUNT
import com.schaubeck.waddeln.rules.Trump
import com.schaubeck.waddeln.rules.Waddeln
import com.schaubeck.waddeln.rules.trickWinnerIndex
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Answer to "Was soll ich machen?": [NICHTS] don't take the trick; [STICHELN] take it, but not too high,
 * so the opponent after you has to spend a good card that the partner beats at the end; [MACHEN] play a
 * card that takes the trick fairly surely (roughly a Haubi-Schlag or better).
 */
@Serializable
enum class TrickAdvice { NICHTS, STICHELN, MACHEN }

/**
 * "Was soll ich machen?": after an opponent led, the second player of the trick asks the partner, who
 * plays last in it. A plain heuristic (no ML) for asking and answering. The answer is
 * advice, not an order: the asker keeps all cards to choose from (the network sees the answer in its input).
 * Bots that had to follow it played clearly worse (the network without that duty won 58.9 % ± 0.6 of 5000 matches).
 */
object Advice {

    /** The partner says "Nichts" if they take the trick themselves with this chance. */
    const val NICHTS_FROM = 0.6

    /** How often a bot that [mayAsk] really asks; always asking would make the bots predictable and the game slow. */
    const val ASK_CHANCE = 0.6

    /** True if a bot asks now: it [mayAsk], with [ASK_CHANCE]. */
    fun asks(state: GameState, player: Int, random: Random): Boolean =
        mayAsk(state, player) && random.nextDouble() < ASK_CHANCE

    /** A bot considers asking if it could take the trick and has a choice of cards. */
    fun mayAsk(state: GameState, player: Int): Boolean {
        if (!Waddeln.canAskAdvice(state, player)) return false
        val trump = state.trump ?: return false
        val lead = state.currentTrick.map { it.card }
        val playable = Waddeln.playableCards(state, player)
        return playable.size > 1 && playable.any { beats(lead, it, trump) }
    }

    /**
     * The partner's answer; they play last in the trick and see the card of the opponent before them.
     * Holding a card that beats whatever that opponent plays, they say "Sticheln" (or "Nichts" if nobody
     * else can beat the lead anyway). Taking the trick themselves with a chance of [NICHTS_FROM], they
     * say "Nichts". Otherwise "Machen", unless no unseen card beats the lead: then there is nothing to do.
     */
    fun answerFor(obs: Observation): TrickAdvice {
        val trump = obs.trump ?: return TrickAdvice.NICHTS
        val lead = obs.currentTrick.map { it.card }
        if (lead.isEmpty()) return TrickAdvice.NICHTS
        val unknown = PartnerHints.unseen(obs)
        val leadBeaters = unknown.filter { beats(lead, it, trump) }
        val opponent = (obs.player + PLAYER_COUNT - 1) % PLAYER_COUNT
        val chance = obs.hand.filter { beats(lead, it, trump) }.maxOfOrNull { card ->
            val unanswered = leadBeaters.count { !beats(lead + it, card, trump) }
            PartnerHints.chanceNoneAmong(unknown.size, unanswered, obs.handSizes[opponent])
        } ?: 0.0
        return when {
            chance >= 1.0 -> if (leadBeaters.isNotEmpty()) TrickAdvice.STICHELN else TrickAdvice.NICHTS
            chance >= NICHTS_FROM || leadBeaters.isEmpty() -> TrickAdvice.NICHTS
            else -> TrickAdvice.MACHEN
        }
    }

    private fun beats(cards: List<Card>, card: Card, trump: Trump): Boolean = trickWinnerIndex(cards + card, trump) == cards.size
}
