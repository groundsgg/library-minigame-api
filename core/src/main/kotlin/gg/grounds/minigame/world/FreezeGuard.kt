package gg.grounds.minigame.world

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Holds players still — during a start countdown, a round reset, or a cutscene.
 *
 * All the state lives here, in core; an engine binding only asks [shouldFreeze] from its
 * movement and interaction handlers and cancels. That keeps the rule ("who is frozen right
 * now?") in one testable place instead of duplicated across two engines' event listeners.
 *
 * Exemptions are by player, so staff and spectators keep moving while the field is locked.
 *
 * This class is thread-safe and cheap to poll — [shouldFreeze] is a set lookup, called on
 * every movement packet.
 */
class FreezeGuard {
    private val exempt = ConcurrentHashMap.newKeySet<UUID>()

    /** Whether the freeze is currently in effect. */
    @Volatile
    var frozen: Boolean = false
        private set

    /**
     * Starts freezing everyone except [exemptions].
     *
     * Replaces any previous exemption set, so a second call is a redefinition rather than
     * an addition.
     */
    fun freeze(exemptions: Set<UUID> = emptySet()) {
        exempt.clear()
        exempt.addAll(exemptions)
        frozen = true
    }

    /** Ends the freeze and clears the exemptions. */
    fun unfreeze() {
        frozen = false
        exempt.clear()
    }

    /** Exempts [playerId] from the current and future freezes until [unfreeze]. */
    fun exempt(playerId: UUID) {
        exempt.add(playerId)
    }

    /** Removes [playerId]'s exemption. */
    fun unexempt(playerId: UUID) {
        exempt.remove(playerId)
    }

    /** Returns true if [playerId] is exempt. */
    fun isExempt(playerId: UUID): Boolean = exempt.contains(playerId)

    /**
     * Returns true if [playerId]'s movement and interaction should be blocked right now.
     *
     * This is the only method a binding needs.
     */
    fun shouldFreeze(playerId: UUID): Boolean = frozen && !exempt.contains(playerId)
}
