package gg.grounds.minigame.paper.match

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.match.MatchConfig
import gg.grounds.minigame.match.MatchResult
import gg.grounds.minigame.match.MatchResultHandler
import gg.grounds.minigame.paper.PaperMinigame
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.title.Title
import org.bukkit.Bukkit
import org.bukkit.GameRule
import org.bukkit.plugin.java.JavaPlugin

/**
 * Match-system-aware [PaperMinigame] that integrates with the grounds match infrastructure.
 *
 * Handles the full match lifecycle: player counting, countdown, rejoin, match end with result
 * submission, and Agones server shutdown. Subclass this to implement game-specific logic in the
 * lifecycle hooks.
 *
 * This replaces `plugin-match`'s `MatchManager` — the minigame itself becomes the match controller,
 * with all game logic expressed through the MinigameAPI lifecycle.
 *
 * @param plugin the owning Paper plugin
 * @param config match configuration (from environment or manual)
 */
abstract class MatchMinigame(plugin: JavaPlugin, val config: MatchConfig) : PaperMinigame(plugin) {

    private val activePlayers = ConcurrentHashMap.newKeySet<UUID>()
    private val disconnectedPlayers = ConcurrentHashMap.newKeySet<UUID>()
    private val allParticipants = ConcurrentHashMap.newKeySet<UUID>()
    private var countdownTaskId = -1
    private var rejoinTaskId = -1
    private var matchStartedAt: Instant? = null
    private var resultHandler: MatchResultHandler? = null

    /** Registers a handler that receives the [MatchResult] when the match ends. */
    fun onResult(handler: MatchResultHandler) {
        resultHandler = handler
    }

    /** Returns the set of currently connected, active players. */
    fun getActivePlayers(): Set<UUID> = activePlayers.toSet()

    /** Returns the set of players who disconnected during PLAYING phase. */
    fun getDisconnectedPlayers(): Set<UUID> = disconnectedPlayers.toSet()

    /**
     * Adds a player to the match. Call from a Bukkit PlayerJoinEvent listener.
     *
     * Handles game mode setup, player counting, and auto-starting the countdown when enough players
     * have joined.
     */
    fun addPlayer(playerId: UUID) {
        val phase = stateManager.currentPhase

        when (phase) {
            GamePhase.WAITING,
            GamePhase.STARTING -> {
                activePlayers.add(playerId)
                allParticipants.add(playerId)
                handlePlayerJoin(playerId)

                val player = Bukkit.getPlayer(playerId)
                if (player != null) {
                    player.gameMode = org.bukkit.GameMode.ADVENTURE
                    player.health = 20.0
                    player.foodLevel = 20
                    player.saturation = 20f
                }

                broadcast(
                    Component.text(
                        "Player joined (${activePlayers.size}/${config.expectedPlayers})",
                        NamedTextColor.YELLOW,
                    )
                )

                if (phase == GamePhase.WAITING && activePlayers.size >= config.expectedPlayers) {
                    startCountdown()
                }
            }
            GamePhase.RUNNING -> {
                if (rejoinPlayer(playerId)) return
                // Late joiner becomes spectator
                val player = Bukkit.getPlayer(playerId)
                player?.gameMode = org.bukkit.GameMode.SPECTATOR
                player?.sendMessage(
                    Component.text("A match is already in progress.", NamedTextColor.RED)
                )
            }
            GamePhase.ENDING,
            GamePhase.SHUTDOWN -> {
                val player = Bukkit.getPlayer(playerId)
                player?.sendMessage(Component.text("This match has ended.", NamedTextColor.GRAY))
            }
        }
    }

    /**
     * Removes a player from the match. Call from a Bukkit PlayerQuitEvent listener.
     *
     * In STARTING phase, cancels the countdown if not enough players remain. In PLAYING phase,
     * starts the rejoin timer if rejoin is enabled.
     */
    fun removePlayer(playerId: UUID) {
        if (!activePlayers.remove(playerId)) return
        handlePlayerLeave(playerId)

        val phase = stateManager.currentPhase

        if (phase == GamePhase.STARTING && activePlayers.size < config.expectedPlayers) {
            cancelCountdown()
            stateManager.transitionTo(GamePhase.WAITING)
            broadcast(
                Component.text("Not enough players, countdown cancelled.", NamedTextColor.RED)
            )
        }

        if (phase == GamePhase.RUNNING) {
            if (config.rejoinEnabled) {
                disconnectedPlayers.add(playerId)
                broadcast(
                    Component.text(
                        "A player disconnected. They have ${config.rejoinTimeout.seconds} seconds to rejoin.",
                        NamedTextColor.YELLOW,
                    )
                )
                startRejoinTimer()
            } else {
                onPlayerEliminated(playerId)
                checkMatchEnd()
            }
        }
    }

    /**
     * Handles a player death during the match.
     *
     * Tracks stats, sets the killed player to spectator, and checks for match end. Override
     * [onPlayerEliminated] to customize elimination behavior.
     */
    fun onPlayerDeath(killed: UUID, killer: UUID?) {
        if (stateManager.currentPhase != GamePhase.RUNNING) return
        if (!activePlayers.remove(killed)) return

        handlePlayerDeath(killed, killer)

        val killedPlayer = Bukkit.getPlayer(killed)
        killedPlayer?.gameMode = org.bukkit.GameMode.SPECTATOR

        onPlayerEliminated(killed)
        checkMatchEnd()
    }

    /**
     * Called when a player is eliminated from the match (death or disconnect without rejoin).
     *
     * Override to add custom elimination logic (e.g. bed destruction checks, lives system). The
     * default implementation does nothing.
     */
    open fun onPlayerEliminated(playerId: UUID) {}

    /**
     * Checks if the match should end based on remaining players.
     *
     * Override to implement custom win conditions (e.g. team-based, objective-based). The default
     * implementation ends the match when 1 or fewer players remain.
     */
    open fun checkMatchEnd() {
        if (activePlayers.size <= 1) {
            val winner = activePlayers.firstOrNull()
            endMatchWithWinner(winnerPlayer = winner)
        }
    }

    /** Ends the match, broadcasts the result, submits stats, and schedules server shutdown. */
    fun endMatchWithWinner(winnerPlayer: UUID? = null) {
        if (
            stateManager.currentPhase == GamePhase.ENDING ||
                stateManager.currentPhase == GamePhase.SHUTDOWN
        ) {
            return
        }

        cancelCountdown()
        cancelRejoinTimer()

        val matchDuration =
            matchStartedAt?.let { Duration.between(it, Instant.now()) } ?: Duration.ZERO

        val result =
            MatchResult(
                gameModeId = config.gameModeId,
                winnerPlayer = winnerPlayer,
                participants = allParticipants.toSet(),
                duration = matchDuration,
                stats = stats.getEntries(),
            )

        resultHandler?.onMatchResult(result)

        val winner = winnerPlayer?.let { Bukkit.getPlayer(it) }
        if (winner != null) {
            broadcastAll(
                Title.title(
                    Component.text(winner.name, NamedTextColor.GOLD),
                    Component.text("wins!", NamedTextColor.YELLOW),
                )
            )
        }

        stateManager.endMatch()

        // Kick players and schedule shutdown
        Bukkit.getScheduler()
            .scheduleSyncDelayedTask(
                plugin,
                {
                    for (player in Bukkit.getOnlinePlayers()) {
                        player.kick(Component.text("Returning to lobby...", NamedTextColor.GRAY))
                    }
                    scheduleShutdown()
                },
                RETURN_DELAY_TICKS,
            )
    }

    // ── Countdown ──────────────────────────────────────────────────────────

    private fun startCountdown() {
        stateManager.transitionTo(GamePhase.STARTING)
        var seconds = config.countdownDuration.seconds.toInt()

        Bukkit.getWorlds().firstOrNull()?.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true)

        countdownTaskId =
            Bukkit.getScheduler()
                .scheduleSyncRepeatingTask(
                    plugin,
                    Runnable {
                        if (seconds <= 0) {
                            cancelCountdown()
                            beginMatch()
                            return@Runnable
                        }

                        val color =
                            when {
                                seconds <= 3 -> NamedTextColor.RED
                                seconds <= 5 -> NamedTextColor.YELLOW
                                else -> NamedTextColor.GREEN
                            }

                        for (uuid in activePlayers) {
                            Bukkit.getPlayer(uuid)
                                ?.showTitle(
                                    Title.title(
                                        Component.text(seconds.toString(), color),
                                        Component.text(displayName, NamedTextColor.GRAY),
                                    )
                                )
                        }
                        seconds--
                    },
                    0L,
                    20L,
                )
    }

    private fun beginMatch() {
        matchStartedAt = Instant.now()
        stateManager.startMatch()

        for (uuid in activePlayers) {
            val player = Bukkit.getPlayer(uuid) ?: continue
            player.gameMode = org.bukkit.GameMode.SURVIVAL
            player.health = 20.0
            player.foodLevel = 20
            player.saturation = 20f
        }

        broadcast(Component.text("Fight!", NamedTextColor.RED))
        plugin.logger.info("Match started with ${activePlayers.size} players")
    }

    private fun cancelCountdown() {
        if (countdownTaskId != -1) {
            Bukkit.getScheduler().cancelTask(countdownTaskId)
            countdownTaskId = -1
        }
    }

    // ── Rejoin ─────────────────────────────────────────────────────────────

    private fun rejoinPlayer(playerId: UUID): Boolean {
        if (stateManager.currentPhase != GamePhase.RUNNING) return false
        if (!disconnectedPlayers.remove(playerId)) return false

        activePlayers.add(playerId)
        cancelRejoinTimer()

        val player = Bukkit.getPlayer(playerId)
        if (player != null) {
            player.gameMode = org.bukkit.GameMode.SURVIVAL
            player.health = 20.0
            player.foodLevel = 20
            player.saturation = 20f
        }

        broadcast(Component.text("Player reconnected! Match continues.", NamedTextColor.GREEN))
        handlePlayerJoin(playerId)
        plugin.logger.info("Player $playerId rejoined the match")
        return true
    }

    private fun startRejoinTimer() {
        cancelRejoinTimer()
        var secondsLeft = config.rejoinTimeout.seconds.toInt()

        rejoinTaskId =
            Bukkit.getScheduler()
                .scheduleSyncRepeatingTask(
                    plugin,
                    Runnable {
                        if (disconnectedPlayers.isEmpty()) {
                            cancelRejoinTimer()
                            return@Runnable
                        }

                        if (secondsLeft <= 0) {
                            cancelRejoinTimer()
                            broadcast(
                                Component.text(
                                    "Opponent did not rejoin. Match over.",
                                    NamedTextColor.RED,
                                )
                            )
                            val winner = activePlayers.firstOrNull()
                            if (winner != null) {
                                val winnerPlayer = Bukkit.getPlayer(winner)
                                if (winnerPlayer != null) {
                                    broadcastAll(
                                        Title.title(
                                            Component.text(winnerPlayer.name, NamedTextColor.GOLD),
                                            Component.text(
                                                "wins by forfeit!",
                                                NamedTextColor.YELLOW,
                                            ),
                                        )
                                    )
                                }
                            }
                            endMatchWithWinner(winnerPlayer = winner)
                            return@Runnable
                        }

                        if (secondsLeft % 5 == 0 || secondsLeft <= 5) {
                            broadcast(
                                Component.text(
                                    "Opponent has $secondsLeft seconds to rejoin...",
                                    NamedTextColor.YELLOW,
                                )
                            )
                        }
                        secondsLeft--
                    },
                    20L,
                    20L,
                )
    }

    private fun cancelRejoinTimer() {
        if (rejoinTaskId != -1) {
            Bukkit.getScheduler().cancelTask(rejoinTaskId)
            rejoinTaskId = -1
        }
    }

    // ── Shutdown ────────────────────────────────────────────────────────────

    private fun scheduleShutdown() {
        Bukkit.getScheduler()
            .scheduleSyncRepeatingTask(
                plugin,
                object : Runnable {
                    private var ticksWaited = 0L

                    override fun run() {
                        ticksWaited += SHUTDOWN_CHECK_INTERVAL_TICKS
                        val hasPlayers = Bukkit.getOnlinePlayers().isNotEmpty()

                        if (!hasPlayers && ticksWaited >= SHUTDOWN_GRACE_TICKS) {
                            plugin.logger.info("No players and grace period over, shutting down")
                            Bukkit.getScheduler()
                                .runTaskAsynchronously(plugin, Runnable { requestAgonesShutdown() })
                        } else if (ticksWaited >= SHUTDOWN_MAX_WAIT_TICKS) {
                            plugin.logger.info("Max wait time reached, forcing shutdown")
                            Bukkit.getScheduler()
                                .runTaskAsynchronously(plugin, Runnable { requestAgonesShutdown() })
                        }
                    }
                },
                SHUTDOWN_CHECK_INTERVAL_TICKS,
                SHUTDOWN_CHECK_INTERVAL_TICKS,
            )
    }

    private fun requestAgonesShutdown() {
        try {
            val request =
                HttpRequest.newBuilder()
                    .uri(URI.create("$AGONES_SDK_URL/shutdown"))
                    .POST(HttpRequest.BodyPublishers.ofString("{}"))
                    .header("Content-Type", "application/json")
                    .build()
            HttpClient.newHttpClient().send(request, BodyHandlers.discarding())
            plugin.logger.info("Agones shutdown requested")
        } catch (e: Exception) {
            plugin.logger.warning("Failed to request Agones shutdown: ${e.message}")
        }
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private fun broadcast(message: Component) {
        for (uuid in activePlayers) {
            Bukkit.getPlayer(uuid)?.sendMessage(message)
        }
    }

    private fun broadcastAll(message: Component) {
        for (player in Bukkit.getOnlinePlayers()) {
            player.sendMessage(message)
        }
    }

    private fun broadcastAll(title: Title) {
        for (player in Bukkit.getOnlinePlayers()) {
            player.showTitle(title)
        }
    }

    companion object {
        private const val RETURN_DELAY_TICKS = 60L
        private const val SHUTDOWN_GRACE_TICKS = 600L
        private const val SHUTDOWN_MAX_WAIT_TICKS = 2400L
        private const val SHUTDOWN_CHECK_INTERVAL_TICKS = 40L
        private const val AGONES_SDK_URL = "http://localhost:9358"
    }
}
