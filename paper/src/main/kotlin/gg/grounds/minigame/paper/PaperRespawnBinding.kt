package gg.grounds.minigame.paper

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.RespawnEvent
import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.event.on
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.spectator.SpectatorManager
import java.util.UUID
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.World
import org.bukkit.attribute.Attribute

/**
 * Puts respawning players back on Paper.
 *
 * `RespawnManager` decides *when* and *where*; this does the moving. Subscribe it to the event bus
 * and a game never touches a player on respawn again.
 *
 * If a [spectators] manager is supplied, respawning first takes the player out of spectating —
 * which is the shape most modes want: dead players watch during the countdown and rejoin when it
 * ends. Removing them there also means `PaperSpectatorBinding` restores their game mode and flight,
 * so this class does not have to know what they were.
 *
 * ```kotlin
 * PaperRespawnBinding.install(eventBus, world, spectators)
 * ```
 *
 * @param world the world respawn points refer to. `GamePoint` carries no world, because an arena is
 *   authored independently of the world it is loaded into
 * @param spectators taken out of spectating on respawn, or null to leave that alone
 * @param restoreVitals whether to refill health and hunger and clear fire and fall distance. Off
 *   for modes that carry damage across a respawn
 */
class PaperRespawnBinding(
    private val world: World,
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

        val player = Bukkit.getPlayer(playerId) ?: return

        if (restoreVitals) {
            player.getAttribute(Attribute.MAX_HEALTH)?.let { player.health = it.value }
            player.foodLevel = MAX_FOOD
            player.saturation = DEFAULT_SATURATION
            player.fireTicks = 0
            player.fallDistance = 0f
        }

        // Teleport last: doing it before the vitals reset means a player who respawns into
        // a void or a fire tick can die again inside their own respawn.
        point?.let { player.teleport(it.toLocation(world)) }
    }

    /** Stops reacting to events. */
    fun close() {
        subscriptions.forEach { it.unsubscribe() }
        subscriptions.clear()
    }

    private fun GamePoint.toLocation(world: World): Location = Location(world, x, y, z, yaw, pitch)

    companion object {
        private const val MAX_FOOD = 20
        private const val DEFAULT_SATURATION = 5f

        /** Builds a binding and subscribes it to [eventBus] in one call. */
        fun install(
            eventBus: MinigameEventBus,
            world: World,
            spectators: SpectatorManager? = null,
            restoreVitals: Boolean = true,
        ): PaperRespawnBinding =
            PaperRespawnBinding(world, spectators, restoreVitals).apply { subscribe(eventBus) }
    }
}
