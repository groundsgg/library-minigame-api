package gg.grounds.minigame.minestom

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.RespawnEvent
import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.event.on
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.spectator.SpectatorManager
import java.util.UUID
import net.minestom.server.coordinate.Pos
import net.minestom.server.entity.Player

/**
 * Puts respawning players back on Minestom.
 *
 * The Minestom counterpart of `PaperRespawnBinding`, with the same contract and the same ordering:
 * vitals first, teleport last.
 *
 * Unlike Paper there is no world parameter — a Minestom player already knows its instance, and a
 * respawn within a match never changes it. A mode that moves players between instances handles that
 * itself.
 *
 * @param playerLookup resolves a UUID to an online player
 * @param spectators taken out of spectating on respawn, or null to leave that alone
 * @param restoreVitals whether to refill health and hunger and clear fire
 */
class MinestomRespawnBinding(
    private val playerLookup: (UUID) -> Player?,
    private val spectators: SpectatorManager? = null,
    private val restoreVitals: Boolean = true,
) {
    private val subscriptions = mutableListOf<Subscription>()

    /** Starts reacting to respawns on [eventBus]. */
    fun subscribe(eventBus: MinigameEventBus) {
        subscriptions += eventBus.on<RespawnEvent> { respawn(it.playerId, it.point) }
    }

    /** Puts [playerId] back at [point]. A null point leaves them where they are. */
    fun respawn(playerId: UUID, point: GamePoint?) {
        spectators?.remove(playerId)

        val player = playerLookup(playerId) ?: return

        if (restoreVitals) {
            player.heal()
            player.food = MAX_FOOD
            player.foodSaturation = DEFAULT_SATURATION
            player.setFireTicks(0)
        }

        // Teleport last, so a player respawning out of a void or a fire tick cannot die
        // again inside their own respawn.
        point?.let { player.teleport(it.toPos()) }
    }

    /** Stops reacting to events. */
    fun close() {
        subscriptions.forEach { it.unsubscribe() }
        subscriptions.clear()
    }

    private fun GamePoint.toPos(): Pos = Pos(x, y, z, yaw, pitch)

    companion object {
        private const val MAX_FOOD = 20
        private const val DEFAULT_SATURATION = 5f

        /** Builds a binding and subscribes it to [eventBus] in one call. */
        fun install(
            eventBus: MinigameEventBus,
            playerLookup: (UUID) -> Player?,
            spectators: SpectatorManager? = null,
            restoreVitals: Boolean = true,
        ): MinestomRespawnBinding =
            MinestomRespawnBinding(playerLookup, spectators, restoreVitals).apply {
                subscribe(eventBus)
            }
    }
}
