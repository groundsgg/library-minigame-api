package gg.grounds.minigame.paper

import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.world.AbstractBlockTracker
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent

/**
 * Tracks player-placed blocks on Paper and can put the world back.
 *
 * Register it as a Bukkit listener and it maintains itself: blocks players place are tracked,
 * blocks they break are untracked.
 *
 * ```kotlin
 * val tracker = PaperBlockTracker(world)
 * Bukkit.getPluginManager().registerEvents(tracker, plugin)
 *
 * // deny breaking the map, allow breaking what players built
 * if (!tracker.isTracked(event.block)) event.isCancelled = true
 *
 * // at round end
 * tracker.restoreAll()
 * ```
 *
 * Placements are recorded at [EventPriority.MONITOR] so a block another plugin cancelled is never
 * tracked, and breaks are untracked at MONITOR for the same reason.
 *
 * @param world the world to restore blocks in. Placements in any other world are ignored, which is
 *   what keeps a lobby or a spectator dimension out of the round's teardown
 */
class PaperBlockTracker(private val world: World) : AbstractBlockTracker(), Listener {

    /** Records the placed block, unless the event was cancelled or it is in another world. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        val block = event.blockPlaced
        if (block.world != world) return
        track(block.toPoint())
    }

    /** Stops tracking a block a player removed. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        val block = event.block
        if (block.world != world) return
        untrack(block.toPoint())
    }

    /** Returns true if [block] was placed by a player during this match. */
    fun isTracked(block: Block): Boolean = block.world == world && isTracked(block.toPoint())

    /** Returns true if the block at [location] was placed by a player during this match. */
    fun isTracked(location: Location): Boolean =
        location.world == world && isTracked(location.toPoint())

    /** Records [block] as player-placed, for blocks created outside a place event. */
    fun track(block: Block) {
        if (block.world == world) track(block.toPoint())
    }

    override fun removeBlock(point: GamePoint) {
        world.getBlockAt(point.blockX, point.blockY, point.blockZ).type = Material.AIR
    }

    private fun Block.toPoint(): GamePoint = GamePoint(x.toDouble(), y.toDouble(), z.toDouble())

    private fun Location.toPoint(): GamePoint =
        GamePoint(blockX.toDouble(), blockY.toDouble(), blockZ.toDouble())
}
