package gg.grounds.minigame

import java.time.Duration

/**
 * A named, controllable timer for countdowns, game duration, or custom intervals.
 *
 * Timers are created via [GameStateManager.createTimer] and tick once per second.
 * They support pause/resume, tick callbacks, and a completion callback.
 *
 * Example:
 * ```kotlin
 * stateManager.createTimer("countdown", Duration.ofSeconds(10))
 *     .onTick { remaining -> broadcast("${remaining.seconds}s left") }
 *     .onComplete { stateManager.startMatch() }
 *     .start()
 * ```
 */
interface GameTimer {
    /** Unique name of this timer. */
    val name: String

    /** Total duration this timer was created with. */
    val duration: Duration

    /** Time remaining before completion. */
    val remaining: Duration

    /** Whether the timer is currently running. */
    val isRunning: Boolean

    /** Starts the timer. Does nothing if already running. */
    fun start()

    /** Pauses the timer, preserving the remaining time. */
    fun pause()

    /** Resumes a paused timer. */
    fun resume()

    /** Stops the timer without triggering the completion callback. */
    fun cancel()

    /** Stops the timer and resets remaining time to the original [duration]. */
    fun reset()

    /**
     * Adds a handler called every tick (once per second) with the [remaining] time.
     * Multiple handlers may be registered and will be invoked in order.
     * @return this timer for chaining
     */
    fun onTick(handler: (remaining: Duration) -> Unit): GameTimer

    /**
     * Adds a handler called when the timer reaches zero.
     * Multiple handlers may be registered and will be invoked in order.
     * @return this timer for chaining
     */
    fun onComplete(handler: () -> Unit): GameTimer
}
