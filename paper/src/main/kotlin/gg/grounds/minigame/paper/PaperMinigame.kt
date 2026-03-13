package gg.grounds.minigame.paper

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.Minigame
import gg.grounds.minigame.event.PlayerDeathEvent
import gg.grounds.minigame.event.PlayerJoinEvent
import gg.grounds.minigame.event.PlayerLeaveEvent
import gg.grounds.minigame.event.SimpleEventBus
import gg.grounds.minigame.team.SimpleTeamManager
import java.util.UUID
import org.bukkit.plugin.java.JavaPlugin

/**
 * Paper-specific [Minigame] implementation that bridges Bukkit events to the minigame event system.
 *
 * Subclass this to create a Paper-based minigame. Call [initialize] during plugin startup to wire
 * up the event bus, team manager, and state manager, then use [handlePlayerJoin],
 * [handlePlayerLeave], and [handlePlayerDeath] from your Bukkit event listeners to forward player
 * actions into the minigame lifecycle.
 *
 * @param plugin the owning [JavaPlugin] instance, used for scheduling and registration
 */
abstract class PaperMinigame(val plugin: JavaPlugin) : Minigame() {
    /**
     * Initializes all managers and transitions the game to [GamePhase.WAITING].
     *
     * Must be called once during plugin startup before any player events are handled.
     */
    fun initialize() {
        eventBus = SimpleEventBus()
        teamManager = SimpleTeamManager()
        stateManager = PaperGameStateManager(plugin, this)

        onLoad()
        stateManager.transitionTo(GamePhase.WAITING)
        onEnable()
    }

    /**
     * Publishes a [PlayerJoinEvent] for the given player. Call from a Bukkit PlayerJoinEvent
     * listener.
     */
    fun handlePlayerJoin(playerId: UUID) {
        eventBus.publish(PlayerJoinEvent(playerId))
    }

    /**
     * Publishes a [PlayerLeaveEvent] for the given player. Call from a Bukkit PlayerQuitEvent
     * listener.
     */
    fun handlePlayerLeave(playerId: UUID) {
        eventBus.publish(PlayerLeaveEvent(playerId))
    }

    /**
     * Records kill/death stats and publishes a [PlayerDeathEvent].
     *
     * Call from a Bukkit EntityDeathEvent or PlayerDeathEvent listener.
     *
     * @param playerId UUID of the player who died
     * @param killerId UUID of the killer, or null for environmental deaths
     * @param cause optional death cause string
     */
    fun handlePlayerDeath(playerId: UUID, killerId: UUID? = null, cause: String? = null) {
        if (killerId != null) {
            stats.trackKill(killerId, playerId)
        } else {
            stats.trackDeath(playerId, cause)
        }
        eventBus.publish(PlayerDeathEvent(playerId, killerId, cause))
    }

    /**
     * Transitions to [GamePhase.SHUTDOWN], calls [onDisable], and clears all event subscriptions.
     */
    fun shutdown() {
        stateManager.transitionTo(GamePhase.SHUTDOWN)
        onDisable()
        eventBus.clear()
    }
}
