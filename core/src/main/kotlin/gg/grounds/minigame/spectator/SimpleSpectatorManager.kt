package gg.grounds.minigame.spectator

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.SpectatorAddEvent
import gg.grounds.minigame.event.SpectatorRemoveEvent
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Default thread-safe [SpectatorManager].
 *
 * @param eventBus bus to publish spectator changes on, or null to track state silently.
 *   Passing null is for tests and for games that drive the visible side themselves — with
 *   no bus, no engine binding will react.
 */
class SimpleSpectatorManager(private val eventBus: MinigameEventBus? = null) : SpectatorManager {
    private val reasons = ConcurrentHashMap<UUID, SpectatorReason>()

    override val spectators: Set<UUID>
        get() = reasons.keys.toSet()

    override fun isSpectator(playerId: UUID): Boolean = reasons.containsKey(playerId)

    override fun add(playerId: UUID, reason: SpectatorReason): Boolean {
        val previous = reasons.put(playerId, reason)
        if (previous == reason) return false
        // A reason change still fires — a player promoted from LATE_JOIN to ELIMINATED
        // may need different treatment, and listeners are cheaper than a missed update.
        eventBus?.publish(SpectatorAddEvent(playerId, reason, previous))
        return previous == null
    }

    override fun remove(playerId: UUID): Boolean {
        val reason = reasons.remove(playerId) ?: return false
        eventBus?.publish(SpectatorRemoveEvent(playerId, reason))
        return true
    }

    override fun reasonFor(playerId: UUID): SpectatorReason? = reasons[playerId]

    override fun withReason(reason: SpectatorReason): Set<UUID> =
        reasons.entries.filter { it.value == reason }.map { it.key }.toSet()

    override fun clear() {
        reasons.keys.toList().forEach { remove(it) }
    }
}
