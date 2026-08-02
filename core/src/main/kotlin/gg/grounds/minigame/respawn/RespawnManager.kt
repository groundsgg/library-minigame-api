package gg.grounds.minigame.respawn

import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.geometry.GamePoint
import java.util.UUID

/**
 * Runs the death-to-respawn loop: the core cycle of almost every mode.
 *
 * A game calls [requestRespawn] when a player dies and stops thinking about it. The
 * manager consults its [policy], either queues a delayed respawn or eliminates the player,
 * counts the delay down and — when it expires — publishes the respawn so the engine
 * binding can move them.
 *
 * As with generators, the countdown is advanced by [tick] from the binding's per-tick task,
 * so timing is testable in a loop without a server.
 *
 * Nothing here touches a player. Where they end up is decided by the resolved point and
 * applied by `PaperRespawnBinding` / `MinestomRespawnBinding`.
 *
 * @see RespawnPolicy
 * @see SimpleRespawnManager
 */
interface RespawnManager {
    /**
     * The rule applied on each death. Defaults to [RespawnPolicy.never].
     *
     * Mutable because the rule changes during a match — a mode may respawn freely during
     * a grace period and eliminate afterwards.
     */
    var policy: RespawnPolicy

    /**
     * Handles the death of [playerId] according to [policy].
     *
     * Publishes a cancellable [gg.grounds.minigame.event.RespawnScheduledEvent] first; if a
     * listener cancels it, nothing is queued and nothing is eliminated — the game has taken
     * responsibility for the player.
     *
     * @return the decision that was acted on
     */
    fun requestRespawn(playerId: UUID): RespawnDecision

    /**
     * Queues a respawn for [playerId] directly, bypassing [policy].
     *
     * For respawns that are not deaths: a round reset, an admin putting someone back in,
     * a player joining a match already in progress.
     */
    fun schedule(playerId: UUID, delayTicks: Long, point: GamePoint? = null)

    /**
     * Drops a queued respawn.
     *
     * @return true if one was queued
     */
    fun cancel(playerId: UUID): Boolean

    /** Returns true if [playerId] is waiting to respawn. */
    fun isPending(playerId: UUID): Boolean

    /** Ticks left before [playerId] respawns, or null if they are not waiting. */
    fun remainingTicks(playerId: UUID): Long?

    /** Everyone currently waiting to respawn. */
    fun pending(): Set<UUID>

    /**
     * Advances every queued respawn by one tick, respawning those whose delay expired.
     *
     * @return how many players respawned this tick
     */
    fun tick(): Int

    /**
     * Registers a handler that puts the player back — teleport, heal, re-equip.
     *
     * Runs only for respawns that were not cancelled. [point] is null when neither the
     * decision nor the spawn resolver produced one, which the handler should treat as
     * "leave them where they are".
     *
     * @return a handle that removes the handler
     */
    fun onRespawn(handler: (playerId: UUID, point: GamePoint?) -> Unit): Subscription

    /** Drops every queued respawn without respawning anyone. */
    fun clear()
}
