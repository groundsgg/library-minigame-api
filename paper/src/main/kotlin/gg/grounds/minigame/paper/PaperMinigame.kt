package gg.grounds.minigame.paper

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.Minigame
import gg.grounds.minigame.event.PlayerDeathEvent
import gg.grounds.minigame.event.PlayerJoinEvent
import gg.grounds.minigame.event.PlayerLeaveEvent
import gg.grounds.minigame.event.SimpleEventBus
import gg.grounds.minigame.generator.SimpleGeneratorManager
import gg.grounds.minigame.respawn.SimpleRespawnManager
import gg.grounds.minigame.spectator.SimpleSpectatorManager
import gg.grounds.minigame.team.SimpleTeamManager
import java.util.UUID
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask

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
    private var generatorTask: BukkitTask? = null

    /**
     * Initializes all managers and transitions the game to [GamePhase.WAITING].
     *
     * Also starts the per-tick task that drives [generators]. The task runs for the lifetime of the
     * minigame and does nothing while no generator is running, so there is no need to start or stop
     * it around phases.
     *
     * Must be called once during plugin startup before any player events are handled.
     */
    fun initialize() {
        eventBus = SimpleEventBus()
        teamManager = SimpleTeamManager(eventBus)
        spectators = SimpleSpectatorManager(eventBus)
        generators = SimpleGeneratorManager(eventBus)
        respawns =
            SimpleRespawnManager(
                eventBus = eventBus,
                teamManager = teamManager,
                spectators = spectators,
                spawnResolver = ::teamSpawnFor,
            )
        stateManager = PaperGameStateManager(plugin, this)

        generatorTask =
            Bukkit.getScheduler()
                .runTaskTimer(
                    plugin,
                    Runnable {
                        generators.tick()
                        respawns.tick()
                    },
                    1L,
                    1L,
                )

        onLoad()
        stateManager.transitionTo(GamePhase.WAITING)
        onEnable()
    }

    /**
     * Tracks the player and publishes a [PlayerJoinEvent]. Call from a Bukkit PlayerJoinEvent
     * listener. Subclasses may override to add additional join logic.
     */
    open fun handlePlayerJoin(playerId: UUID) {
        _players.add(playerId)
        eventBus.publish(PlayerJoinEvent(playerId))
    }

    /**
     * Removes the player and publishes a [PlayerLeaveEvent]. Call from a Bukkit PlayerQuitEvent
     * listener. Subclasses may override to add additional leave logic.
     */
    open fun handlePlayerLeave(playerId: UUID) {
        _players.remove(playerId)
        eventBus.publish(PlayerLeaveEvent(playerId))
        // After the event, so listeners can still read the leaving player's session.
        sessions.clear(playerId)
        freeze.unexempt(playerId)
    }

    /**
     * Records kill/death stats and publishes a [PlayerDeathEvent].
     *
     * Call from a Bukkit EntityDeathEvent or PlayerDeathEvent listener. Subclasses may override to
     * add additional death logic.
     *
     * @param playerId UUID of the player who died
     * @param killerId UUID of the killer, or null for environmental deaths
     * @param cause optional death cause string
     */
    open fun handlePlayerDeath(playerId: UUID, killerId: UUID? = null, cause: String? = null) {
        if (killerId != null) {
            stats.trackKill(killerId, playerId)
        } else {
            stats.trackDeath(playerId, cause)
        }
        eventBus.publish(PlayerDeathEvent(playerId, killerId, cause))
    }

    /**
     * Transitions to [GamePhase.SHUTDOWN], calls [onDisable], and releases everything the match
     * held: the generator tick task, generators, sessions and event subscriptions.
     */
    fun shutdown() {
        stateManager.transitionTo(GamePhase.SHUTDOWN)
        onDisable()
        generatorTask?.cancel()
        generatorTask = null
        generators.clear()
        respawns.clear()
        sessions.clearAll()
        freeze.unfreeze()
        eventBus.clear()
    }
}
