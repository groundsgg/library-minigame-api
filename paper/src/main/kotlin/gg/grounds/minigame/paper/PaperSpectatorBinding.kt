package gg.grounds.minigame.paper

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.SpectatorAddEvent
import gg.grounds.minigame.event.SpectatorRemoveEvent
import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.event.on
import gg.grounds.minigame.spectator.SpectatorManager
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin

/**
 * Applies the visible half of spectating on Paper.
 *
 * [SpectatorManager] decides *who* spectates; this turns that into game mode, tab list and
 * visibility changes by subscribing to [SpectatorAddEvent] and [SpectatorRemoveEvent]. Install it
 * once, then never call it — `minigame.spectators.add(playerId)` is the whole API a game needs.
 *
 * What a player looked like before spectating is remembered per player and put back on removal, so
 * a game that lets spectators re-enter play does not have to reconstruct their state.
 *
 * ```kotlin
 * val binding = PaperSpectatorBinding.install(plugin, eventBus, spectators)
 * // …
 * binding.close()   // on shutdown
 * ```
 *
 * @param plugin owning plugin, required by Bukkit's visibility API
 * @param spectators the manager to read current spectators from when re-syncing
 * @param applyGameMode whether to switch spectators to [GameMode.SPECTATOR]. Turn off for games
 *   that implement their own ghost mode (adventure mode plus invisibility, say, where spectators
 *   must still be blocked by walls)
 * @param hideFromPlayers whether to hide spectators from everyone still playing. Spectator game
 *   mode already hides the entity; this additionally removes the tab list entry
 */
class PaperSpectatorBinding(
    private val plugin: JavaPlugin,
    private val spectators: SpectatorManager,
    private val applyGameMode: Boolean = true,
    private val hideFromPlayers: Boolean = true,
) {
    private val previousStates = ConcurrentHashMap<UUID, PreviousState>()
    private val subscriptions = mutableListOf<Subscription>()

    /** Starts reacting to spectator events on [eventBus]. */
    fun subscribe(eventBus: MinigameEventBus) {
        subscriptions += eventBus.on<SpectatorAddEvent> { apply(it.playerId) }
        subscriptions += eventBus.on<SpectatorRemoveEvent> { restore(it.playerId) }
    }

    /**
     * Makes [playerId] look like a spectator.
     *
     * Safe to call for an offline player — nothing happens, and [refresh] will apply the state when
     * they are next seen.
     */
    fun apply(playerId: UUID) {
        val player = Bukkit.getPlayer(playerId) ?: return

        previousStates.computeIfAbsent(playerId) {
            PreviousState(player.gameMode, player.allowFlight, player.isFlying)
        }

        if (applyGameMode) {
            player.gameMode = GameMode.SPECTATOR
        }
        if (hideFromPlayers) {
            forEachPlayingPlayer { it.hidePlayer(plugin, player) }
        }
    }

    /** Puts [playerId] back the way they were before spectating. */
    fun restore(playerId: UUID) {
        val player = Bukkit.getPlayer(playerId)
        val previous = previousStates.remove(playerId)

        if (player == null) return

        if (applyGameMode && previous != null) {
            player.gameMode = previous.gameMode
            player.allowFlight = previous.allowFlight
            player.isFlying = previous.flying
        }
        if (hideFromPlayers) {
            Bukkit.getOnlinePlayers().forEach { it.showPlayer(plugin, player) }
        }
    }

    /**
     * Re-applies spectator visibility for everyone currently online.
     *
     * Call after a player joins mid-match: a fresh connection has not been told to hide the
     * existing spectators, so without this they see ghosts in their tab list.
     */
    fun refresh() {
        if (!hideFromPlayers) return
        val spectating = spectators.spectators
        for (viewer in Bukkit.getOnlinePlayers()) {
            for (id in spectating) {
                val spectator = Bukkit.getPlayer(id) ?: continue
                if (viewer.uniqueId == id) continue
                if (spectators.isSpectator(viewer.uniqueId)) {
                    viewer.showPlayer(plugin, spectator)
                } else {
                    viewer.hidePlayer(plugin, spectator)
                }
            }
        }
    }

    /** Restores everyone and stops reacting to events. */
    fun close() {
        subscriptions.forEach { it.unsubscribe() }
        subscriptions.clear()
        previousStates.keys.toList().forEach { restore(it) }
    }

    /** Runs [action] for every online player who is not spectating. */
    private inline fun forEachPlayingPlayer(action: (Player) -> Unit) {
        Bukkit.getOnlinePlayers().filter { !spectators.isSpectator(it.uniqueId) }.forEach(action)
    }

    private data class PreviousState(
        val gameMode: GameMode,
        val allowFlight: Boolean,
        val flying: Boolean,
    )

    companion object {
        /** Builds a binding and subscribes it to [eventBus] in one call. */
        fun install(
            plugin: JavaPlugin,
            eventBus: MinigameEventBus,
            spectators: SpectatorManager,
            applyGameMode: Boolean = true,
            hideFromPlayers: Boolean = true,
        ): PaperSpectatorBinding =
            PaperSpectatorBinding(plugin, spectators, applyGameMode, hideFromPlayers).apply {
                subscribe(eventBus)
            }
    }
}
