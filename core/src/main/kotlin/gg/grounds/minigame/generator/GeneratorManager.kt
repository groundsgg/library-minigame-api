package gg.grounds.minigame.generator

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.geometry.GamePoint

/**
 * Owns a match's generators and advances them.
 *
 * The engine binding must call [tick] once per server tick. Nothing happens otherwise —
 * the manager holds no scheduler of its own, which is what makes the whole generator
 * subsystem testable by calling [tick] in a loop.
 *
 * Each due generator goes through two stages:
 * 1. a cancellable [gg.grounds.minigame.event.GeneratorSpawnEvent] is published, letting
 *    listeners veto or observe;
 * 2. if it survived, every handler registered via [onProduce] runs — that is where the
 *    binding actually drops the item, spawns the mob or awards the point.
 *
 * @see Generator
 */
interface GeneratorManager {
    /** Registers [generator] and returns it. Replaces any generator with the same id. */
    fun register(generator: Generator): Generator

    /**
     * Builds a generator, registers it and returns it.
     *
     * @param id unique identifier
     * @param type grouping key, such as `"gold"`
     * @param point where it sits
     * @param tiers upgrade ladder, in order; must not be empty
     */
    fun create(
        id: String,
        type: String,
        point: GamePoint,
        tiers: List<GeneratorTier>,
        attributes: AttributeHolder? = null,
    ): Generator

    /** Returns the generator with [id], or null. */
    fun get(id: String): Generator?

    /** Every registered generator. */
    fun all(): List<Generator>

    /** Every registered generator whose [Generator.type] is [type]. */
    fun byType(type: String): List<Generator>

    /** Removes the generator with [id], stopping it first. */
    fun remove(id: String)

    /** Starts every registered generator. */
    fun startAll()

    /** Stops every registered generator without discarding it. */
    fun stopAll()

    /** Stops and discards every generator. */
    fun clear()

    /** Sets every generator of [type] to tier [tierIndex]. */
    fun setTier(type: String, tierIndex: Int)

    /**
     * Upgrades every generator of [type] one rung.
     *
     * @return how many actually changed tier
     */
    fun upgrade(type: String): Int

    /**
     * Advances every running generator by one tick, producing where due.
     *
     * @return how many generators produced this tick
     */
    fun tick(): Int

    /**
     * Registers a handler invoked when a generator produces and the event was not
     * cancelled.
     *
     * @return a handle that removes the handler
     */
    fun onProduce(handler: (generator: Generator, amount: Int) -> Unit): Subscription
}
