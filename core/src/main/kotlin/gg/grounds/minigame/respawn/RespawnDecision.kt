package gg.grounds.minigame.respawn

import gg.grounds.minigame.geometry.GamePoint

/**
 * What should happen to a player who just died.
 *
 * Every mode answers this question and the answers differ by game and by moment: a
 * bed-defence game respawns you while your objective stands and eliminates you after it
 * falls, a last-man-standing game never respawns, a round-based game respawns everyone
 * between rounds. Making it one return value keeps that decision in one readable place
 * instead of scattered across death handlers.
 *
 * @see RespawnPolicy
 */
sealed interface RespawnDecision {
    /**
     * Put the player back into the match.
     *
     * @property delayTicks how long to wait first; 0 respawns on the next tick
     * @property point where to put them, or null to let the respawn manager's spawn
     *   resolver decide — normally their team's spawn in the current arena
     */
    data class Respawn(val delayTicks: Long, val point: GamePoint? = null) : RespawnDecision {
        init {
            require(delayTicks >= 0) { "delayTicks must not be negative, was $delayTicks" }
        }
    }

    /**
     * The player is out.
     *
     * The respawn manager marks them eliminated and moves them to spectating if it was
     * given a team manager and a spectator manager.
     */
    data object Eliminate : RespawnDecision
}
