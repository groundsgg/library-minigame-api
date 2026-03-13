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

abstract class PaperMinigame(val plugin: JavaPlugin) : Minigame() {
    fun initialize() {
        eventBus = SimpleEventBus()
        teamManager = SimpleTeamManager()
        stateManager = PaperGameStateManager(plugin, this)

        onLoad()
        stateManager.transitionTo(GamePhase.WAITING)
        onEnable()
    }

    fun handlePlayerJoin(playerId: UUID) {
        eventBus.publish(PlayerJoinEvent(playerId))
    }

    fun handlePlayerLeave(playerId: UUID) {
        eventBus.publish(PlayerLeaveEvent(playerId))
    }

    fun handlePlayerDeath(playerId: UUID, killerId: UUID? = null, cause: String? = null) {
        if (killerId != null) {
            stats.trackKill(killerId, playerId)
        } else {
            stats.trackDeath(playerId, cause)
        }
        eventBus.publish(PlayerDeathEvent(playerId, killerId, cause))
    }

    fun shutdown() {
        stateManager.transitionTo(GamePhase.SHUTDOWN)
        onDisable()
        eventBus.clear()
    }
}
