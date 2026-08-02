package gg.grounds.minigame.respawn

import java.util.UUID

/**
 * Decides what happens to a player who died.
 *
 * A single function, so the rule can be a lambda over whatever the game already knows —
 * the state of a team's objective, the round number, how long is left on the clock.
 *
 * ```kotlin
 * // respawn while the team's objective still stands, otherwise out
 * respawns.policy = RespawnPolicy.conditional(delayTicks = 100) { playerId ->
 *     teamManager.getPlayerTeam(playerId)?.attributes?.get(OBJECTIVE_ALIVE) == true
 * }
 * ```
 *
 * @see RespawnDecision
 */
fun interface RespawnPolicy {
    /** Returns what should happen to [playerId], who has just died. */
    fun decide(playerId: UUID): RespawnDecision

    companion object {
        /** Always respawns, after [delayTicks]. */
        fun after(delayTicks: Long): RespawnPolicy = RespawnPolicy {
            RespawnDecision.Respawn(delayTicks)
        }

        /** Never respawns — every death eliminates. The default. */
        fun never(): RespawnPolicy = RespawnPolicy { RespawnDecision.Eliminate }

        /**
         * Respawns after [delayTicks] when [canRespawn] holds for the player, otherwise
         * eliminates.
         *
         * The common shape: a per-team or per-player condition that decays during the
         * match.
         */
        fun conditional(delayTicks: Long, canRespawn: (UUID) -> Boolean): RespawnPolicy =
            RespawnPolicy { playerId ->
                if (canRespawn(playerId)) {
                    RespawnDecision.Respawn(delayTicks)
                } else {
                    RespawnDecision.Eliminate
                }
            }
    }
}
