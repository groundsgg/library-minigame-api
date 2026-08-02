package gg.grounds.minigame.minestom

import gg.grounds.minigame.world.FreezeGuard
import net.minestom.server.event.EventNode
import net.minestom.server.event.item.ItemDropEvent
import net.minestom.server.event.player.PlayerBlockBreakEvent
import net.minestom.server.event.player.PlayerBlockPlaceEvent
import net.minestom.server.event.player.PlayerHandAnimationEvent
import net.minestom.server.event.player.PlayerMoveEvent
import net.minestom.server.event.player.PlayerUseItemEvent
import net.minestom.server.event.trait.InstanceEvent

/**
 * Enforces a [FreezeGuard] on Minestom.
 *
 * The Minestom counterpart of `PaperFreezeListener`: same guard, same rules, different event types.
 * Install it on an event node and the guard alone decides who is held.
 *
 * As on Paper, only *positional* movement is blocked — players may still look around, because
 * cancelling a look-only move fights the client and snaps the camera.
 *
 * @param guard the freeze state to enforce
 */
class MinestomFreezeListener(private val guard: FreezeGuard) {

    /**
     * Registers the freeze listeners on [node].
     *
     * Takes an `EventNode<in InstanceEvent>` so it can be attached to a single instance's node —
     * every event it listens for is a `PlayerInstanceEvent`. That matters for a server hosting
     * several rounds at once: a guard installed on the global handler would freeze players in
     * *other* rounds, because `frozen` is a property of the guard and every non-exempt player fails
     * `shouldFreeze`.
     *
     * @return the node, for chaining
     */
    fun install(node: EventNode<in InstanceEvent>): EventNode<in InstanceEvent> {
        node.addListener(PlayerMoveEvent::class.java) { event ->
            if (!guard.shouldFreeze(event.player.uuid)) return@addListener
            val from = event.player.position
            val to = event.newPosition
            if (
                from.blockX() == to.blockX() &&
                    from.blockY() == to.blockY() &&
                    from.blockZ() == to.blockZ()
            ) {
                return@addListener
            }
            event.isCancelled = true
        }
        node.addListener(PlayerBlockPlaceEvent::class.java) { event ->
            if (guard.shouldFreeze(event.player.uuid)) event.isCancelled = true
        }
        node.addListener(PlayerBlockBreakEvent::class.java) { event ->
            if (guard.shouldFreeze(event.player.uuid)) event.isCancelled = true
        }
        node.addListener(PlayerUseItemEvent::class.java) { event ->
            if (guard.shouldFreeze(event.player.uuid)) event.isCancelled = true
        }
        node.addListener(ItemDropEvent::class.java) { event ->
            if (guard.shouldFreeze(event.player.uuid)) event.isCancelled = true
        }
        // Base Minestom has no combat, so there is no damage event to cancel. Blocking the
        // swing animation is the closest equivalent that works without the vanilla layer;
        // games running `vanilla-core` should additionally gate its damage event on the
        // same guard.
        node.addListener(PlayerHandAnimationEvent::class.java) { event ->
            if (guard.shouldFreeze(event.player.uuid)) event.isCancelled = true
        }
        return node
    }
}
