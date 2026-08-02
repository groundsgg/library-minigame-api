package gg.grounds.minigame.respawn

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.RespawnCountdownEvent
import gg.grounds.minigame.event.RespawnEvent
import gg.grounds.minigame.event.RespawnScheduledEvent
import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.spectator.SpectatorManager
import gg.grounds.minigame.spectator.SpectatorReason
import gg.grounds.minigame.team.TeamManager
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Default [RespawnManager].
 *
 * Eliminating is where this manager is deliberately opinionated: given a [teamManager] and
 * a [spectators], a [RespawnDecision.Eliminate] both marks the player eliminated and moves
 * them to spectating. That coupling is what every elimination mode wants and what every one
 * of them otherwise reimplements — but it is opt-in through the constructor, so a mode that
 * sends dead players straight to the lobby simply passes neither.
 *
 * Ticking expects a single thread (the tick loop); registration is safe from any thread.
 *
 * @param policy the initial rule; can be replaced at any time
 * @param eventBus bus for respawn events, or null to run silently — with no bus, respawns
 *   cannot be vetoed or observed and only [onRespawn] handlers fire
 * @param teamManager used to mark eliminations, or null to skip that
 * @param spectators used to move eliminated players to spectating, or null to skip that
 * @param spawnResolver supplies a spawn point when the decision did not carry one; the
 *   engine binding wires this to the arena's team spawns
 */
class SimpleRespawnManager(
    policy: RespawnPolicy = RespawnPolicy.never(),
    private val eventBus: MinigameEventBus? = null,
    private val teamManager: TeamManager? = null,
    private val spectators: SpectatorManager? = null,
    private val spawnResolver: (UUID) -> GamePoint? = { null },
) : RespawnManager {
    override var policy: RespawnPolicy = policy

    private val pending = ConcurrentHashMap<UUID, PendingRespawn>()
    private val handlers = CopyOnWriteArrayList<(UUID, GamePoint?) -> Unit>()

    override fun requestRespawn(playerId: UUID): RespawnDecision {
        val decision = policy.decide(playerId)

        val event = RespawnScheduledEvent(playerId, decision)
        eventBus?.publish(event)
        // A veto means the game is handling this player itself — do not queue, and do not
        // eliminate either, or a cancelled respawn would silently still end their match.
        if (event.cancelled) return decision

        when (decision) {
            is RespawnDecision.Respawn -> schedule(playerId, decision.delayTicks, decision.point)
            RespawnDecision.Eliminate -> eliminate(playerId)
        }
        return decision
    }

    override fun schedule(playerId: UUID, delayTicks: Long, point: GamePoint?) {
        require(delayTicks >= 0) { "delayTicks must not be negative, was $delayTicks" }
        pending[playerId] = PendingRespawn(delayTicks, point)
    }

    override fun cancel(playerId: UUID): Boolean = pending.remove(playerId) != null

    override fun isPending(playerId: UUID): Boolean = pending.containsKey(playerId)

    override fun remainingTicks(playerId: UUID): Long? = pending[playerId]?.remainingTicks

    override fun pending(): Set<UUID> = pending.keys.toSet()

    override fun tick(): Int {
        if (pending.isEmpty()) return 0

        var respawned = 0
        // Snapshot: a respawn handler may schedule or cancel another player's respawn.
        for ((playerId, entry) in pending.entries.toList()) {
            val before = entry.remainingTicks
            if (before > 0) {
                entry.remainingTicks = before - 1
                publishCountdown(playerId, before, entry.remainingTicks)
            }
            if (entry.remainingTicks > 0) continue

            pending.remove(playerId)
            if (respawn(playerId, entry.point)) respawned++
        }
        return respawned
    }

    override fun onRespawn(handler: (playerId: UUID, point: GamePoint?) -> Unit): Subscription {
        handlers.add(handler)
        return Subscription { handlers.remove(handler) }
    }

    override fun clear() {
        pending.clear()
    }

    /** Resolves the point, publishes, and runs the handlers unless a listener vetoed. */
    private fun respawn(playerId: UUID, requested: GamePoint?): Boolean {
        val point = requested ?: spawnResolver(playerId)

        val event = RespawnEvent(playerId, point)
        eventBus?.publish(event)
        if (event.cancelled) return false

        handlers.forEach { it(playerId, event.point) }
        return true
    }

    private fun eliminate(playerId: UUID) {
        teamManager?.eliminatePlayer(playerId)
        spectators?.add(playerId, SpectatorReason.ELIMINATED)
    }

    /** Fires once per whole second of the countdown, for titles and action bars. */
    private fun publishCountdown(playerId: UUID, before: Long, after: Long) {
        val bus = eventBus ?: return
        val secondsBefore = (before + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND
        val secondsAfter = (after + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND
        if (secondsBefore != secondsAfter) {
            bus.publish(RespawnCountdownEvent(playerId, after, secondsAfter.toInt()))
        }
    }

    private class PendingRespawn(var remainingTicks: Long, val point: GamePoint?)

    private companion object {
        const val TICKS_PER_SECOND = 20L
    }
}
