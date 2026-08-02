package gg.grounds.minigame.minestom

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
import net.minestom.server.MinecraftServer
import net.minestom.server.timer.Scheduler
import net.minestom.server.timer.Task
import net.minestom.server.timer.TaskSchedule

/**
 * Minestom-specific [Minigame] implementation that bridges Minestom into the minigame event system.
 *
 * Subclass this to create a Minestom-based minigame. Call [initialize] once the server is up to
 * wire the event bus, team manager, and state manager, then forward player actions into the
 * lifecycle with [handlePlayerJoin], [handlePlayerLeave], and [handlePlayerDeath] from your own
 * Minestom event listeners.
 *
 * Unlike Paper, base Minestom has no built-in death event (death is a vanilla mechanic), so the
 * `handlePlayer*` methods are intentionally caller-driven: hook the Minestom events (or the vanilla
 * layer's events) that mean "joined", "left", and "died" for your game and forward them here. This
 * keeps the binding free of assumptions about which events constitute those actions.
 *
 * @param scheduler the Minestom scheduler used for timers; defaults to the global
 *   `MinecraftServer.getSchedulerManager()`. Tests may inject a standalone
 *   `Scheduler.newScheduler()` driven manually via `processTick()`.
 */
abstract class MinestomMinigame(val scheduler: Scheduler = MinecraftServer.getSchedulerManager()) :
    Minigame() {
    private var generatorTask: Task? = null

    /**
     * Initializes all managers and transitions the game to [GamePhase.WAITING].
     *
     * Also starts the per-tick task that drives [generators]. The task runs for the lifetime of the
     * minigame and does nothing while no generator is running, so there is no need to start or stop
     * it around phases.
     *
     * Must be called once during startup before any player events are handled.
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
        stateManager = MinestomGameStateManager(scheduler, this)

        generatorTask =
            scheduler.scheduleTask(
                {
                    generators.tick()
                    respawns.tick()
                },
                TaskSchedule.tick(1),
                TaskSchedule.tick(1),
            )

        onLoad()
        stateManager.transitionTo(GamePhase.WAITING)
        onEnable()
    }

    /**
     * Tracks the player and publishes a [PlayerJoinEvent]. Call from your Minestom join listener
     * (e.g. on first spawn). Subclasses may override to add additional join logic.
     */
    open fun handlePlayerJoin(playerId: UUID) {
        _players.add(playerId)
        eventBus.publish(PlayerJoinEvent(playerId))
    }

    /**
     * Removes the player and publishes a [PlayerLeaveEvent]. Call from your Minestom disconnect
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
     * Call from the event that means "died" in your game (base Minestom has no death event; the
     * vanilla layer raises one). Subclasses may override to add additional death logic.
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
