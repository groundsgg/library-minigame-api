package gg.grounds.minigame.minestom

import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.world.AbstractBlockTracker
import net.minestom.server.coordinate.Point
import net.minestom.server.event.EventNode
import net.minestom.server.event.player.PlayerBlockBreakEvent
import net.minestom.server.event.player.PlayerBlockPlaceEvent
import net.minestom.server.event.trait.InstanceEvent
import net.minestom.server.instance.Instance
import net.minestom.server.instance.block.Block

/**
 * Tracks player-placed blocks on Minestom and can put the world back.
 *
 * The Minestom counterpart of `PaperBlockTracker`. Attach it to an event node with [install] and it
 * maintains itself.
 *
 * ```kotlin
 * val tracker = MinestomBlockTracker(instance)
 * tracker.install(MinecraftServer.getGlobalEventHandler())
 *
 * // deny breaking the map, allow breaking what players built
 * node.addListener(PlayerBlockBreakEvent::class.java) { event ->
 *     if (!tracker.isTracked(event.blockPosition)) event.isCancelled = true
 * }
 *
 * // at round end
 * tracker.restoreAll()
 * ```
 *
 * Listeners run at the node's normal priority *after* the event has been handed round, and check
 * the cancelled flag themselves — Minestom has no equivalent of Bukkit's `ignoreCancelled`, so a
 * cancelled placement would otherwise be tracked as if it had happened.
 *
 * @param instance the instance to track and restore blocks in; events from any other instance are
 *   ignored
 */
class MinestomBlockTracker(private val instance: Instance) : AbstractBlockTracker() {

    /**
     * Registers the placement and break listeners on [node].
     *
     * @return the node, for chaining
     */
    fun install(node: EventNode<in InstanceEvent>): EventNode<in InstanceEvent> {
        node.addListener(PlayerBlockPlaceEvent::class.java) { event ->
            if (event.isCancelled || event.instance != instance) return@addListener
            track(event.blockPosition.toGamePoint())
        }
        node.addListener(PlayerBlockBreakEvent::class.java) { event ->
            if (event.isCancelled || event.instance != instance) return@addListener
            untrack(event.blockPosition.toGamePoint())
        }
        return node
    }

    /** Returns true if the block at [point] was placed by a player during this match. */
    fun isTracked(point: Point): Boolean = isTracked(point.toGamePoint())

    /** Records the block at [point] as player-placed. */
    fun track(point: Point) = track(point.toGamePoint())

    /** Stops tracking the block at [point]. */
    fun untrack(point: Point) = untrack(point.toGamePoint())

    override fun removeBlock(point: GamePoint) {
        instance.setBlock(point.blockX, point.blockY, point.blockZ, Block.AIR)
    }

    private fun Point.toGamePoint(): GamePoint =
        GamePoint(blockX().toDouble(), blockY().toDouble(), blockZ().toDouble())
}
