package gg.grounds.minigame.team

import java.util.UUID

/**
 * Manages teams, player-to-team assignments, and player eliminations.
 *
 * The team manager is the central authority for team state during a match.
 * It tracks which players belong to which teams and which players have
 * been eliminated.
 *
 * @see Team
 * @see TeamColor
 */
interface TeamManager {
    /**
     * Creates a new team with the given [id], [name], and optional [color].
     * @return the created team
     */
    fun createTeam(id: String, name: String, color: TeamColor? = null): Team

    /** Returns the team with the given [id], or null if not found. */
    fun getTeam(id: String): Team?

    /** Returns all registered teams. */
    fun getAllTeams(): List<Team>

    /** Removes the team with the given [id] and unassigns all its players. */
    fun removeTeam(id: String)

    /**
     * Assigns a player to a [team]. If the player was previously in another
     * team, they are removed from it first.
     */
    fun assignPlayer(playerId: UUID, team: Team)

    /** Returns the team the given player belongs to, or null if unassigned. */
    fun getPlayerTeam(playerId: UUID): Team?

    /** Returns all players across all teams who have not been eliminated. */
    fun getAlivePlayers(): Set<UUID>

    /**
     * Marks a player as eliminated. Eliminated players remain in their team
     * but are excluded from [getAlivePlayers].
     */
    fun eliminatePlayer(playerId: UUID)

    /** Returns true if the given player has been eliminated. */
    fun isEliminated(playerId: UUID): Boolean
}
