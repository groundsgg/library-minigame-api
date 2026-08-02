package gg.grounds.minigame.session

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.attribute.SimpleAttributes
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Default thread-safe [SessionStore] backed by a [ConcurrentHashMap] of
 * [SimpleAttributes].
 */
class SimpleSessionStore : SessionStore {
    private val sessions = ConcurrentHashMap<UUID, AttributeHolder>()

    override fun of(playerId: UUID): AttributeHolder =
        sessions.computeIfAbsent(playerId) { SimpleAttributes() }

    override fun trackedPlayers(): Set<UUID> = sessions.keys.toSet()

    override fun clear(playerId: UUID) {
        sessions.remove(playerId)
    }

    override fun clearAll() {
        sessions.clear()
    }
}
