package com.schaubeck.waddeln.rules.agent

import com.schaubeck.waddeln.rules.Action
import com.schaubeck.waddeln.rules.Card
import com.schaubeck.waddeln.rules.Observation
import com.schaubeck.waddeln.rules.partnerOf
import kotlin.random.Random

/**
 * Lets [base] (the rule bot, which otherwise gives up nearly every Schub) answer a Schub by calculating:
 * it stays if the chance to win the game ([SchubManners.winChance], in deals that fit what the partner
 * said about his cards) is worth it at this score ([MatchValue.stayFrom]). Everything else, also the clear cases
 * of [SchubRule] and [LastTrick], stays with [base]. For bots at the table, not part of training.
 */
class SchubAnswers(private val base: Agent, private val random: Random = Random.Default) : Agent {

    override fun chooseAction(observation: Observation, legalActions: List<Action>): Action {
        if (Action.Bleiben !in legalActions || SchubRule.mustStay(observation) || LastTrick.ourChance(observation) != null) {
            return base.chooseAction(observation, legalActions)
        }
        return if (chance(observation) >= MatchValue.stayFrom(observation)) Action.Bleiben else Action.Gehen
    }

    private fun chance(obs: Observation): Double {
        val partner = partnerOf(obs.player)
        val hint = obs.hints.lastOrNull()?.takeIf { it.player == partner && it.schub == obs.schubs.lastIndex }?.hint
            ?: return SchubManners.winChance(obs, random)
        fun fits(hands: List<List<Card>>) = PartnerHints.hintFor(obs.copy(player = partner, hand = hands[partner])) == hint
        // A human partner may say what no deal fits; then the hint is left out.
        return SchubManners.winChanceOrNull(obs, random, fits = ::fits) ?: SchubManners.winChance(obs, random)
    }
}
