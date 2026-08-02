package gg.grounds.minigame.world

import gg.grounds.minigame.geometry.GamePoint

/**
 * Remembers which blocks players put down, so the map can be told apart from the match.
 *
 * Almost every building game needs this exact distinction and gets it wrong the same way:
 * without it, "can I break this?" has no correct answer, and a player can mine the arena
 * out from under the objective. With it the rule is one call —
 * `if (!tracker.isTracked(point)) deny()`.
 *
 * The second use is teardown. A server that hosts one round per process can throw the
 * world away; one that hosts several must put it back, and [restoreAll] is the cheap way
 * to do it — restoring only what changed instead of reloading a region.
 *
 * Positions are compared by block, so a point anywhere inside a block matches it.
 *
 * @see AbstractBlockTracker
 */
interface BlockTracker {
    /** How many blocks are currently tracked. */
    val size: Int

    /** Records that a player placed the block at [point]. */
    fun track(point: GamePoint)

    /** Forgets the block at [point], without changing the world. */
    fun untrack(point: GamePoint)

    /** Returns true if a player placed the block at [point] during this match. */
    fun isTracked(point: GamePoint): Boolean

    /** Every tracked block, as block-aligned points. */
    fun tracked(): Set<GamePoint>

    /**
     * Removes every tracked block from the world and forgets them.
     *
     * Order is unspecified, so a binding that cares about gravity-affected or attached
     * blocks should override this.
     */
    fun restoreAll()

    /** Forgets every tracked block without changing the world. */
    fun clear()
}
