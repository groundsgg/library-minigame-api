package gg.grounds.minigame

import gg.grounds.minigame.team.Team
import java.time.Duration

/**
 * Manages the game phase state machine and provides timer utilities.
 *
 * Handles transitions between [GamePhase] values, triggering the appropriate
 * lifecycle hooks on the [Minigame] and publishing [gg.grounds.minigame.event.PhaseChangeEvent]
 * to the event bus.
 *
 * @see GamePhase
 * @see Minigame
 */
interface GameStateManager {
    /** The current phase of the game. */
    val currentPhase: GamePhase

    /**
     * Transitions to the given [phase].
     *
     * This calls the exit hook for the current phase, updates the phase,
     * publishes a [gg.grounds.minigame.event.PhaseChangeEvent], and calls
     * the entry hook for the new phase. Does nothing if already in [phase].
     */
    fun transitionTo(phase: GamePhase)

    /**
     * Convenience method to transition to [GamePhase.RUNNING] and publish
     * a [gg.grounds.minigame.event.MatchStartEvent].
     */
    fun startMatch()

    /**
     * Convenience method to publish a [gg.grounds.minigame.event.MatchEndEvent]
     * and transition to [GamePhase.ENDING].
     *
     * @param winner the winning team, or null if there is no winner
     */
    fun endMatch(winner: Team? = null)

    /**
     * Returns the timer with the given [name], or null if no such timer exists.
     */
    fun getTimer(name: String): GameTimer?

    /**
     * Creates a new timer with the given [name] and [duration].
     *
     * The timer is not started automatically — call [GameTimer.start] to begin.
     */
    fun createTimer(name: String, duration: Duration): GameTimer
}
