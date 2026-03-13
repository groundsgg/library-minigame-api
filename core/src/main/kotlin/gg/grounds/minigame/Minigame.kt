package gg.grounds.minigame

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.stats.MatchStatsCollector
import gg.grounds.minigame.team.TeamManager

abstract class Minigame {
    abstract val id: String
    abstract val displayName: String
    open val variant: GameVariant = GameVariant.CASUAL

    lateinit var stateManager: GameStateManager
        protected set
    lateinit var teamManager: TeamManager
        protected set
    lateinit var eventBus: MinigameEventBus
        protected set
    val stats: MatchStatsCollector = MatchStatsCollector()

    // Standard lifecycle hooks
    open fun onLoad() {}
    open fun onEnable() {}
    open fun onDisable() {}

    // Phase entry hooks
    open fun onWaitingPhase() {}
    open fun onStartingPhase() {}
    open fun onRunningPhase() {}
    open fun onEndingPhase() {}
    open fun onShutdownPhase() {}

    // Phase exit hooks
    open fun onExitWaiting() {}
    open fun onExitStarting() {}
    open fun onExitRunning() {}
    open fun onExitEnding() {}
}
