package gg.grounds.minigame.paper

import gg.grounds.minigame.world.FreezeGuard
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.block.BlockPlaceEvent
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.player.PlayerDropItemEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerMoveEvent

/**
 * Enforces a [FreezeGuard] on Paper.
 *
 * Register it as a Bukkit listener; it cancels movement, building, interaction, item drops and
 * melee for anyone the guard says is frozen. The guard itself stays the single source of truth, so
 * `freeze.freeze()` and `freeze.unfreeze()` are the only calls a game makes.
 *
 * Only *positional* movement is blocked, not looking around. Cancelling a look-only move event is
 * what produces the notorious camera snap-back: the client keeps sending its real yaw and the
 * server keeps rejecting it. Players can turn on the spot while frozen.
 *
 * @param guard the freeze state to enforce
 */
class PaperFreezeListener(private val guard: FreezeGuard) : Listener {

    /** Cancels positional movement while frozen, leaving head rotation alone. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onMove(event: PlayerMoveEvent) {
        if (!guard.shouldFreeze(event.player.uniqueId)) return
        val from = event.from
        val to = event.to
        if (from.blockX == to.blockX && from.blockY == to.blockY && from.blockZ == to.blockZ) {
            // Same block: sub-block drift is harmless and cancelling it fights the client.
            return
        }
        event.isCancelled = true
    }

    /** Cancels block placement while frozen. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onBlockPlace(event: BlockPlaceEvent) {
        if (guard.shouldFreeze(event.player.uniqueId)) event.isCancelled = true
    }

    /** Cancels block breaking while frozen. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onBlockBreak(event: BlockBreakEvent) {
        if (guard.shouldFreeze(event.player.uniqueId)) event.isCancelled = true
    }

    /** Cancels item and block interaction while frozen. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onInteract(event: PlayerInteractEvent) {
        if (guard.shouldFreeze(event.player.uniqueId)) event.isCancelled = true
    }

    /** Cancels item drops while frozen. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onDropItem(event: PlayerDropItemEvent) {
        if (guard.shouldFreeze(event.player.uniqueId)) event.isCancelled = true
    }

    /** Cancels melee damage dealt by a frozen player. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    fun onDamage(event: EntityDamageByEntityEvent) {
        val damager = event.damager as? Player ?: return
        if (guard.shouldFreeze(damager.uniqueId)) event.isCancelled = true
    }
}
