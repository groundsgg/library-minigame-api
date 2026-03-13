package gg.grounds.minigame.paper

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.GameStateManager
import gg.grounds.minigame.GameTimer
import gg.grounds.minigame.Minigame
import gg.grounds.minigame.event.MatchEndEvent
import gg.grounds.minigame.event.MatchStartEvent
import gg.grounds.minigame.event.PhaseChangeEvent
import gg.grounds.minigame.team.Team
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import org.bukkit.plugin.java.JavaPlugin

/**
 * Paper-specific [GameStateManager] implementation.
 *
 * Manages phase transitions by invoking the appropriate exit/entry hooks on the [Minigame] and
 * publishing [PhaseChangeEvent]s through the minigame's event bus. Timers created via [createTimer]
 * use the Bukkit scheduler.
 *
 * @param plugin the owning [JavaPlugin] for timer scheduling
 * @param minigame the minigame instance whose lifecycle hooks are invoked
 */
class PaperGameStateManager(private val plugin: JavaPlugin, private val minigame: Minigame) :
    GameStateManager {
    override var currentPhase: GamePhase = GamePhase.WAITING
        private set

    private val timers = ConcurrentHashMap<String, GameTimer>()

    override fun transitionTo(phase: GamePhase) {
        val previous = currentPhase
        if (previous == phase) return

        // Call exit hook for the current phase
        when (previous) {
            GamePhase.WAITING -> minigame.onExitWaiting()
            GamePhase.STARTING -> minigame.onExitStarting()
            GamePhase.RUNNING -> minigame.onExitRunning()
            GamePhase.ENDING -> minigame.onExitEnding()
            GamePhase.SHUTDOWN -> {}
        }

        currentPhase = phase
        minigame.eventBus.publish(PhaseChangeEvent(previous, phase))

        // Call entry hook for the new phase
        when (phase) {
            GamePhase.WAITING -> minigame.onWaitingPhase()
            GamePhase.STARTING -> minigame.onStartingPhase()
            GamePhase.RUNNING -> minigame.onRunningPhase()
            GamePhase.ENDING -> minigame.onEndingPhase()
            GamePhase.SHUTDOWN -> minigame.onShutdownPhase()
        }
    }

    override fun startMatch() {
        transitionTo(GamePhase.RUNNING)
        minigame.eventBus.publish(MatchStartEvent())
    }

    override fun endMatch(winner: Team?) {
        minigame.eventBus.publish(MatchEndEvent(winnerTeam = winner))
        transitionTo(GamePhase.ENDING)
    }

    override fun getTimer(name: String): GameTimer? = timers[name]

    override fun createTimer(name: String, duration: Duration): GameTimer {
        val timer = PaperGameTimer(plugin, name, duration)
        timers[name] = timer
        return timer
    }
}
