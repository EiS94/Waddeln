package com.schaubeck.waddeln.rules.agent

import com.schaubeck.waddeln.rules.Action
import com.schaubeck.waddeln.rules.Observation
import com.schaubeck.waddeln.rules.PLAYER_COUNT
import com.schaubeck.waddeln.rules.TRICKS_TO_WIN
import com.schaubeck.waddeln.rules.teamOf
import com.schaubeck.waddeln.rules.trickWinnerIndex

/**
 * The opponents need one more trick and are taking the current one: whoever plays last in it must take
 * it if he can, otherwise the game is lost at once. The network missed this in 12 % of these cases.
 */
object RescueRule {

    /** [legalActions] with only the cards that save the game, if this is such a case; otherwise unchanged. */
    fun allowed(obs: Observation, legalActions: List<Action>): List<Action> {
        val trump = obs.trump ?: return legalActions
        val trick = obs.currentTrick
        if (trick.size != PLAYER_COUNT - 1 || obs.tricksWon[1 - obs.team] != TRICKS_TO_WIN - 1) return legalActions
        val cards = trick.map { it.card }
        if (teamOf(trick[trickWinnerIndex(cards, trump)].player) == obs.team) return legalActions
        val saving = legalActions.filter { it !is Action.PlayCard || trickWinnerIndex(cards + it.card, trump) == cards.size }
        return if (saving.any { it is Action.PlayCard }) saving else legalActions
    }
}
