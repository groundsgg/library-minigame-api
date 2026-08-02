package gg.grounds.minigame.minestom

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.SpectatorAddEvent
import gg.grounds.minigame.event.SpectatorRemoveEvent
import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.event.on
import gg.grounds.minigame.spectator.SpectatorManager
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import net.minestom.server.entity.GameMode
import net.minestom.server.entity.Player

/**
 * Applies the visible half of spectating on Minestom.
 *
 * The Minestom counterpart of `PaperSpectatorBinding`, with the same contract: [SpectatorManager]
 * owns the state, this reacts to [SpectatorAddEvent] and [SpectatorRemoveEvent] and changes what
 * players see.
 *
 * Visibility uses Minestom's viewable rule rather than manual viewer bookkeeping, so a spectator is
 * automatically hidden from players who connect later — the rule is re-evaluated per viewer instead
 * of being a snapshot.
 *
 * @param spectators the manager to read current spectators from
 * @param playerLookup resolves a UUID to an online player. Defaults to a scan of the connection
 *   manager; pass the game's own index when it has one, since this is called on every spectator
 *   change
 * @param applyGameMode whether to switch spectators to [GameMode.SPECTATOR]
 * @param hideFromPlayers whether to hide spectators from everyone still playing
 */
class MinestomSpectatorBinding(
    private val spectators: SpectatorManager,
    private val playerLookup: (UUID) -> Player?,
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

    /** Makes [playerId] look like a spectator. Does nothing if they are not online. */
    fun apply(playerId: UUID) {
        val player = playerLookup(playerId) ?: return

        previousStates.computeIfAbsent(playerId) {
            PreviousState(player.gameMode, player.isAllowFlying, player.isFlying)
        }

        if (applyGameMode) {
            player.gameMode = GameMode.SPECTATOR
        }
        if (hideFromPlayers) {
            // Only other spectators may see them. Evaluated per viewer, so this keeps
            // holding as players connect and disconnect.
            player.updateViewableRule { viewer -> spectators.isSpectator(viewer.uuid) }
        }
    }

    /** Puts [playerId] back the way they were before spectating. */
    fun restore(playerId: UUID) {
        val player = playerLookup(playerId)
        val previous = previousStates.remove(playerId)

        if (player == null) return

        if (applyGameMode && previous != null) {
            player.gameMode = previous.gameMode
            player.isAllowFlying = previous.allowFlying
            player.isFlying = previous.flying
        }
        if (hideFromPlayers) {
            player.updateViewableRule { true }
        }
    }

    /** Restores everyone and stops reacting to events. */
    fun close() {
        subscriptions.forEach { it.unsubscribe() }
        subscriptions.clear()
        previousStates.keys.toList().forEach { restore(it) }
    }

    private data class PreviousState(
        val gameMode: GameMode,
        val allowFlying: Boolean,
        val flying: Boolean,
    )

    companion object {
        /** Builds a binding and subscribes it to [eventBus] in one call. */
        fun install(
            eventBus: MinigameEventBus,
            spectators: SpectatorManager,
            playerLookup: (UUID) -> Player?,
            applyGameMode: Boolean = true,
            hideFromPlayers: Boolean = true,
        ): MinestomSpectatorBinding =
            MinestomSpectatorBinding(spectators, playerLookup, applyGameMode, hideFromPlayers)
                .apply { subscribe(eventBus) }
    }
}
