package gg.grounds.minigame.team

import gg.grounds.minigame.attribute.AttributeHolder
import java.util.UUID
import net.kyori.adventure.text.Component

/**
 * Represents a team in a minigame.
 *
 * Teams hold a set of players and provide display information.
 * Use [TeamManager] to create teams and assign players.
 *
 * Where a team *spawns* is not stored here — it lives in the
 * [gg.grounds.minigame.arena.Arena], looked up with
 * [gg.grounds.minigame.arena.Arena.teamSpawns]. Teams outlive arenas across a
 * multi-round server, so binding a spawn to a team is how a round two ends up
 * teleporting players into round one's map.
 *
 * @see TeamManager
 * @see TeamColor
 */
interface Team {
    /** Unique identifier for this team (e.g. "red", "blue"). */
    val id: String

    /** Display name of the team (e.g. "Red Team"). */
    val name: String

    /** Optional color used for display. May be null for colorless teams. */
    val color: TeamColor?

    /**
     * How many players fit, or 0 for no limit.
     *
     * Mutable because team sizes are a property of the round, not of the team: the same
     * "red" team is 4 players in a 4v4 and 1 in a duel.
     */
    var maxSize: Int

    /** Game-specific team state, such as which objective this team still holds. */
    val attributes: AttributeHolder

    /** Returns a snapshot of all player UUIDs currently in this team. */
    fun getPlayers(): Set<UUID>

    /** Adds a player to this team. */
    fun addPlayer(playerId: UUID)

    /** Removes a player from this team. */
    fun removePlayer(playerId: UUID)

    /** Returns true if the given player is in this team. */
    fun hasPlayer(playerId: UUID): Boolean

    /** Returns the number of players in this team. */
    fun size(): Int

    /** Returns true if the team has no players. */
    fun isEmpty(): Boolean = size() == 0

    /** Returns true if [maxSize] is set and reached. Always false for an unlimited team. */
    fun isFull(): Boolean = maxSize > 0 && size() >= maxSize

    /** Returns how many more players fit, or [Int.MAX_VALUE] for an unlimited team. */
    fun remainingSlots(): Int =
        if (maxSize <= 0) Int.MAX_VALUE else (maxSize - size()).coerceAtLeast(0)

    /** Returns the team name as a colored [Component] using the team's [color]. */
    fun displayName(): Component
}
