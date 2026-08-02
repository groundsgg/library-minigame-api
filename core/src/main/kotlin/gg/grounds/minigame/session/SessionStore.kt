package gg.grounds.minigame.session

import gg.grounds.minigame.attribute.AttributeHolder
import java.util.UUID

/**
 * Per-player scratch state for the duration of a match.
 *
 * Every game accumulates short-lived state that belongs to a player but not to their
 * profile: an open menu, a cooldown, an in-flight ability, the entity they are riding.
 * Without a home for it, each plugin grows its own `Map<UUID, Something>` and its own
 * cleanup bug. This is that home.
 *
 * ```kotlin
 * val OPEN_SHOP = AttributeKey<ShopView>("open_shop")
 *
 * sessions.of(playerId)[OPEN_SHOP] = view
 * sessions.clear(playerId)   // on quit — one call, nothing leaks
 * ```
 *
 * Data here is deliberately not persisted. Anything that must outlive the match belongs
 * in a service, not in a session.
 *
 * @see SimpleSessionStore
 */
interface SessionStore {
    /**
     * Returns the attribute holder for [playerId], creating an empty one on first access.
     *
     * Never returns null — a player with no stored state simply gets an empty holder.
     */
    fun of(playerId: UUID): AttributeHolder

    /** Returns the ids of every player with a session, whether or not it holds values. */
    fun trackedPlayers(): Set<UUID>

    /** Discards all state for [playerId]. Call this when the player leaves. */
    fun clear(playerId: UUID)

    /** Discards all state for every player. Call this at match end. */
    fun clearAll()
}
