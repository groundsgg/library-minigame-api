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
     *
     * @param maxSize how many players fit, or 0 for no limit
     * @return the created team
     */
    fun createTeam(id: String, name: String, color: TeamColor? = null, maxSize: Int = 0): Team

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
     *
     * Publishes [gg.grounds.minigame.event.PlayerEliminateEvent], and
     * [gg.grounds.minigame.event.TeamEliminateEvent] if this was the last player their
     * team had left.
     */
    fun eliminatePlayer(playerId: UUID)

    /** Returns true if the given player has been eliminated. */
    fun isEliminated(playerId: UUID): Boolean

    /** Clears every elimination, returning all assigned players to the running. */
    fun resetEliminations()

    /** Returns every team that has at least one player assigned, eliminated or not. */
    fun getTeamsWithPlayers(): List<Team>

    /**
     * Returns every team that still has at least one player in the running.
     *
     * This is the win condition for most team modes: one alive team left means the match
     * is over. A team whose players all disconnected is not alive — it has no players at
     * all — so quitting cannot stall a round.
     */
    fun getAliveTeams(): List<Team>

    /** Returns true if [team] has players but none of them are still in the running. */
    fun isTeamEliminated(team: Team): Boolean

    /**
     * Returns the team best suited to take another player: the emptiest one with room.
     *
     * @return the team, or null if every team is full
     */
    fun findAvailableTeam(): Team?
}
