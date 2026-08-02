package gg.grounds.minigame

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.stats.MatchStatsCollector
import gg.grounds.minigame.team.TeamManager
import java.util.Collections
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Abstract base class for all minigames.
 *
 * Extend this class (or [gg.grounds.minigame.paper.PaperMinigame] for Paper) and
 * override the lifecycle hooks to implement your game logic. The API handles
 * state management, team tracking, event dispatch, and statistics collection.
 *
 * Example:
 * ```kotlin
 * class BedWarsMinigame(plugin: JavaPlugin) : PaperMinigame(plugin) {
 *     override val id = "bedwars"
 *     override val displayName = "BedWars"
 *
 *     override fun onRunningPhase() {
 *         // Start generators, enable PvP
 *     }
 *
 *     override fun onEndingPhase() {
 *         // Show winner, submit stats
 *     }
 * }
 * ```
 *
 * @see GamePhase
 * @see GameStateManager
 */
abstract class Minigame {
    /** Unique identifier for this minigame (e.g. "bedwars", "duel"). */
    abstract val id: String

    /** Human-readable display name (e.g. "BedWars", "1v1 Duel"). */
    abstract val displayName: String

    /** The competitive variant. Defaults to [GameVariant.CASUAL]. */
    open val variant: GameVariant = GameVariant.CASUAL

    /**
     * Manages phase transitions and timers.
     *
     * Initialized during [gg.grounds.minigame.paper.PaperMinigame.initialize] and must not be
     * accessed before that call completes.
     */
    lateinit var stateManager: GameStateManager
        protected set

    /**
     * Manages teams, player assignment, and eliminations.
     *
     * Initialized during [gg.grounds.minigame.paper.PaperMinigame.initialize] and must not be
     * accessed before that call completes.
     */
    lateinit var teamManager: TeamManager
        protected set

    /**
     * Publish/subscribe event bus for minigame events.
     *
     * Initialized during [gg.grounds.minigame.paper.PaperMinigame.initialize] and must not be
     * accessed before that call completes.
     */
    lateinit var eventBus: MinigameEventBus
        protected set

    /** Collects match statistics locally for batch submission after match end. */
    val stats: MatchStatsCollector = MatchStatsCollector()

    /** Mutable backing set for player tracking. Thread-safe. */
    protected val _players: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    /** Read-only view of all players currently in this minigame. */
    val players: Set<UUID> get() = Collections.unmodifiableSet(_players)

    /** Called once when the minigame is first loaded. Set up teams and event subscriptions here. */
    open fun onLoad() {}

    /** Called after [onLoad] and initial phase transition. The minigame is ready. */
    open fun onEnable() {}

    /** Called when the minigame is shutting down. Clean up resources here. */
    open fun onDisable() {}

    /** Called when the game enters [GamePhase.WAITING]. */
    open fun onWaitingPhase() {}

    /** Called when the game enters [GamePhase.STARTING]. Set up countdown, teleport players. */
    open fun onStartingPhase() {}

    /** Called when the game enters [GamePhase.RUNNING]. Enable gameplay mechanics. */
    open fun onRunningPhase() {}

    /** Called when the game enters [GamePhase.ENDING]. Show results, submit stats. */
    open fun onEndingPhase() {}

    /** Called when the game enters [GamePhase.SHUTDOWN]. Players are being sent to lobby. */
    open fun onShutdownPhase() {}

    /** Called when the game exits [GamePhase.WAITING]. */
    open fun onExitWaiting() {}

    /** Called when the game exits [GamePhase.STARTING]. */
    open fun onExitStarting() {}

    /** Called when the game exits [GamePhase.RUNNING]. */
    open fun onExitRunning() {}

    /** Called when the game exits [GamePhase.ENDING]. */
    open fun onExitEnding() {}
}
