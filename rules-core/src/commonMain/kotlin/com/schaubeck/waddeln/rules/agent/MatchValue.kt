package com.schaubeck.waddeln.rules.agent

import com.schaubeck.waddeln.rules.MATCH_POINTS
import com.schaubeck.waddeln.rules.Observation

/**
 * Chance to win the match from a score: the table of training/waddeln/match_value.json (a test keeps
 * both the same), and what follows from it for answering a Schub.
 */
object MatchValue {

    /** Even where the table makes going and losing look the same, a nearly hopeless game is given up. */
    const val MIN_STAY_FROM = 0.05

    /** Chance of the team with [own] points to win the match against [opponents] points. */
    fun winChance(own: Int, opponents: Int): Double = when {
        own >= MATCH_POINTS -> 1.0
        opponents >= MATCH_POINTS -> 0.0
        else -> TABLE[own][opponents]
    }

    /**
     * Chance to win the game from which staying at a Schub is better than going: going surely gives the
     * opponents the game value; staying wins or loses one point more.
     */
    fun stayFrom(obs: Observation): Double {
        val own = obs.scores[obs.team]
        val opponents = obs.scores[1 - obs.team]
        val go = winChance(own, opponents + obs.gameValue)
        val lose = winChance(own, opponents + obs.gameValue + 1)
        val win = winChance(own + obs.gameValue + 1, opponents)
        return ((go - lose) / (win - lose)).coerceAtLeast(MIN_STAY_FROM)
    }

    /** `TABLE[own][opponents]`. */
    private val TABLE = arrayOf(
        doubleArrayOf(0.5, 0.38136, 0.38908, 0.25722, 0.26456, 0.14991, 0.15782, 0.06738, 0.06936, 0.01699, 0.01821),
        doubleArrayOf(0.61864, 0.5, 0.49704, 0.36916, 0.36322, 0.23846, 0.22992, 0.11403, 0.11501, 0.03, 0.03311),
        doubleArrayOf(0.61092, 0.50296, 0.5, 0.3667, 0.37082, 0.23233, 0.23488, 0.11369, 0.11865, 0.0337, 0.03412),
        doubleArrayOf(0.74278, 0.63084, 0.6333, 0.5, 0.49867, 0.36315, 0.34638, 0.19813, 0.1976, 0.05947, 0.06573),
        doubleArrayOf(0.73544, 0.63678, 0.62918, 0.50133, 0.5, 0.34756, 0.34919, 0.19128, 0.19419, 0.06563, 0.06672),
        doubleArrayOf(0.85009, 0.76154, 0.76767, 0.63685, 0.65244, 0.5, 0.49961, 0.31841, 0.31731, 0.11383, 0.13241),
        doubleArrayOf(0.84218, 0.77008, 0.76512, 0.65362, 0.65081, 0.50039, 0.5, 0.31618, 0.31795, 0.12791, 0.12803),
        doubleArrayOf(0.93262, 0.88597, 0.88631, 0.80187, 0.80872, 0.68159, 0.68382, 0.5, 0.50664, 0.24456, 0.25554),
        doubleArrayOf(0.93064, 0.88499, 0.88135, 0.8024, 0.80581, 0.68269, 0.68205, 0.49336, 0.5, 0.24953, 0.2525),
        doubleArrayOf(0.98301, 0.97, 0.9663, 0.94053, 0.93437, 0.88617, 0.87209, 0.75544, 0.75047, 0.5, 0.5101),
        doubleArrayOf(0.98179, 0.96689, 0.96588, 0.93427, 0.93328, 0.86759, 0.87197, 0.74446, 0.7475, 0.4899, 0.5),
    )
}
