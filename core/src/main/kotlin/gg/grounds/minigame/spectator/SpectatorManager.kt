package gg.grounds.minigame.spectator

import java.util.UUID

/**
 * Tracks who is watching rather than playing.
 *
 * This is the state half of spectating. It answers "is this player in the round?" — which
 * win conditions, damage checks, chat routing and scoreboards all need — and publishes
 * [gg.grounds.minigame.event.SpectatorAddEvent] and
 * [gg.grounds.minigame.event.SpectatorRemoveEvent] when the answer changes.
 *
 * The visible half — invisibility, flight, collision, dropped items — is applied by the
 * engine binding (`PaperSpectatorBinding`, `MinestomSpectatorBinding`), which subscribes
 * to those events. Keeping them apart is what makes the state testable without a server
 * and the same game logic runnable on both engines.
 *
 * Note that this is independent of [gg.grounds.minigame.team.TeamManager.eliminatePlayer]:
 * a player can be eliminated and still be present (a game with no spectating sends them
 * straight to the lobby), and a spectator need never have been eliminated. Games that want
 * the usual coupling subscribe to
 * [gg.grounds.minigame.event.PlayerEliminateEvent] and call [add].
 *
 * @see SimpleSpectatorManager
 */
interface SpectatorManager {
    /** Every player currently spectating. */
    val spectators: Set<UUID>

    /** Returns true if [playerId] is spectating. */
    fun isSpectator(playerId: UUID): Boolean

    /**
     * Marks [playerId] as spectating for [reason].
     *
     * @return true if the player was not already spectating
     */
    fun add(playerId: UUID, reason: SpectatorReason = SpectatorReason.ELIMINATED): Boolean

    /**
     * Returns [playerId] to play.
     *
     * @return true if the player was spectating
     */
    fun remove(playerId: UUID): Boolean

    /** Returns why [playerId] is spectating, or null if they are not. */
    fun reasonFor(playerId: UUID): SpectatorReason?

    /** Returns every spectator whose reason is [reason]. */
    fun withReason(reason: SpectatorReason): Set<UUID>

    /** Returns everyone to play, firing a removal event for each. */
    fun clear()
}
