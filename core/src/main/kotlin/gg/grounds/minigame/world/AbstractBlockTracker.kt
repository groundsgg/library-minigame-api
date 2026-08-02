package gg.grounds.minigame.world

import gg.grounds.minigame.geometry.GamePoint
import java.util.concurrent.ConcurrentHashMap

/**
 * The engine-independent half of a [BlockTracker]: the bookkeeping.
 *
 * Subclasses supply only [removeBlock] — how to actually clear one block. Everything else
 * (block-aligned identity, the set, iteration order on restore) is shared, so the Paper and
 * Minestom trackers cannot drift apart in behaviour.
 *
 * Blocks are restored highest-first. That is not cosmetic: clearing a supporting block
 * before what rests on it makes the server drop or pop the attachment as an entity, which
 * leaves litter behind exactly when you were trying to clean up.
 */
abstract class AbstractBlockTracker : BlockTracker {
    private val blocks = ConcurrentHashMap.newKeySet<BlockKey>()

    override val size: Int
        get() = blocks.size

    override fun track(point: GamePoint) {
        blocks.add(BlockKey.of(point))
    }

    override fun untrack(point: GamePoint) {
        blocks.remove(BlockKey.of(point))
    }

    override fun isTracked(point: GamePoint): Boolean = blocks.contains(BlockKey.of(point))

    override fun tracked(): Set<GamePoint> = blocks.map { it.toPoint() }.toSet()

    override fun restoreAll() {
        blocks.sortedByDescending { it.y }.forEach { removeBlock(it.toPoint()) }
        blocks.clear()
    }

    override fun clear() {
        blocks.clear()
    }

    /** Clears the block at [point] in the world. Called by [restoreAll]. */
    protected abstract fun removeBlock(point: GamePoint)

    /** Block coordinates, so any point inside a block identifies the same block. */
    private data class BlockKey(val x: Int, val y: Int, val z: Int) {
        fun toPoint(): GamePoint = GamePoint(x.toDouble(), y.toDouble(), z.toDouble())

        companion object {
            fun of(point: GamePoint): BlockKey =
                BlockKey(point.blockX, point.blockY, point.blockZ)
        }
    }
}
