package gg.grounds.minigame.generator

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.geometry.GamePoint

/**
 * A point on the map that produces something on an interval.
 *
 * The generator itself produces *nothing* — it only decides **when**. What actually
 * appears is up to the engine binding, which reacts to
 * [gg.grounds.minigame.event.GeneratorSpawnEvent]. That split is what keeps resource
 * generators, mob spawners, powerup pedestals and scoring tickers the same object: they
 * differ in what a listener does, not in how time is counted.
 *
 * Time is counted by the owning [GeneratorManager], which must be ticked once per server
 * tick by the binding. Generators do not schedule anything themselves.
 *
 * @see GeneratorTier
 * @see GeneratorManager
 */
interface Generator {
    /** Unique identifier within the manager. */
    val id: String

    /**
     * Free-form grouping key, such as `"gold"` or `"powerup"`.
     *
     * The library never interprets it; it exists so a game can upgrade, start or stop a
     * whole class of generators at once — see [GeneratorManager.byType].
     */
    val type: String

    /** Where the generator sits. */
    val point: GamePoint

    /** The upgrade ladder, in order. Never empty. */
    val tiers: List<GeneratorTier>

    /** Index into [tiers] of the currently active rung. */
    val tierIndex: Int

    /** The currently active rung. */
    val tier: GeneratorTier
        get() = tiers[tierIndex]

    /** Whether this generator is counting down. */
    val isRunning: Boolean

    /** Ticks remaining until the next production. Meaningless while stopped. */
    val ticksUntilNext: Long

    /** How many times this generator has produced since the last [reset]. */
    val productionCount: Long

    /** Game-specific state, such as which team currently holds this generator. */
    val attributes: AttributeHolder

    /**
     * Starts counting down, from the current tier's
     * [GeneratorTier.initialDelayTicks]. Does nothing if already running.
     */
    fun start()

    /** Stops counting down, keeping [ticksUntilNext] so [start] can resume mid-interval. */
    fun stop()

    /**
     * Switches to the tier at [index] and restarts the countdown from that tier's
     * interval.
     *
     * Restarting rather than keeping the elapsed time is the safe direction: an upgrade
     * never hands out a free instant production, which is what a naive carry-over does
     * when the new interval is shorter than the elapsed time.
     *
     * @throws IndexOutOfBoundsException if [index] is not a valid tier
     */
    fun setTier(index: Int)

    /**
     * Advances to the next tier, if there is one.
     *
     * @return true if the tier changed, false if already at the top
     */
    fun upgrade(): Boolean

    /** Stops, returns to tier 0 and clears [productionCount]. */
    fun reset()
}
