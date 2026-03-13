package gg.grounds.minigame.team

import java.util.UUID
import net.kyori.adventure.text.Component

/**
 * Represents a team in a minigame.
 *
 * Teams hold a set of players and provide display information.
 * Use [TeamManager] to create teams and assign players.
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

    /** Returns the team name as a colored [Component] using the team's [color]. */
    fun displayName(): Component
}
