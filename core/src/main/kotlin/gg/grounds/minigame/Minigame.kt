package gg.grounds.minigame

import gg.grounds.minigame.arena.Arena
import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.generator.GeneratorManager
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.respawn.RespawnManager
import gg.grounds.minigame.session.SessionStore
import gg.grounds.minigame.session.SimpleSessionStore
import gg.grounds.minigame.spectator.SpectatorManager
import gg.grounds.minigame.stats.MatchStatsCollector
import gg.grounds.minigame.team.TeamManager
import gg.grounds.minigame.world.FreezeGuard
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

    /**
     * Tracks who is watching rather than playing.
     *
     * Initialized during the binding's `initialize` call and must not be accessed before
     * that call completes.
     */
    lateinit var spectators: SpectatorManager
        protected set

    /**
     * Owns the match's resource generators. The binding ticks it once per server tick.
     *
     * Initialized during the binding's `initialize` call and must not be accessed before
     * that call completes.
     */
    lateinit var generators: GeneratorManager
        protected set

    /**
     * Runs the death-to-respawn loop. The binding ticks it once per server tick.
     *
     * Defaults to [gg.grounds.minigame.respawn.RespawnPolicy.never] — set
     * `respawns.policy` in [onLoad] for a mode where death is not the end.
     *
     * Initialized during the binding's `initialize` call and must not be accessed before
     * that call completes.
     */
    lateinit var respawns: RespawnManager
        protected set

    /** Collects match statistics locally for batch submission after match end. */
    val stats: MatchStatsCollector = MatchStatsCollector()

    /** Per-player scratch state for the duration of the match. */
    val sessions: SessionStore = SimpleSessionStore()

    /** Holds players still during countdowns and resets. */
    val freeze: FreezeGuard = FreezeGuard()

    /**
     * The map this round is being played on, or null before one has been chosen.
     *
     * Set it once the arena for the round is known — usually in [onStartingPhase], after
     * map voting or matchmaker allocation has resolved. Everything that needs coordinates
     * (team spawns, generator placement, boundary checks) reads it from here.
     */
    var arena: Arena? = null

    /** Mutable backing set for player tracking. Thread-safe. */
    protected val _players: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

    /** Read-only view of all players currently in this minigame. */
    val players: Set<UUID> get() = Collections.unmodifiableSet(_players)

    /**
     * Returns where [playerId] should spawn: a point from their team's group in the
     * current [arena].
     *
     * This is what [respawns] uses by default to resolve a respawn that did not name a
     * point. When a team has several spawns they are handed out by the player's stable
     * position within the team, so a four-player team lands on four different pads instead
     * of stacking on one — deterministically, which keeps a round reproducible.
     *
     * @return the spawn, or null if there is no arena, no team, or the arena does not
     *   place that team
     */
    fun teamSpawnFor(playerId: UUID): GamePoint? {
        val currentArena = arena ?: return null
        val team = teamManager.getPlayerTeam(playerId) ?: return null
        val spawns = currentArena.teamSpawns(team.id)
        if (spawns.isEmpty()) return null

        val index = team.getPlayers().sorted().indexOf(playerId)
        return spawns[if (index < 0) 0 else index % spawns.size]
    }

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
