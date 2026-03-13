package gg.grounds.minigame.team

import java.util.UUID

interface TeamManager {
    fun createTeam(id: String, name: String, color: TeamColor? = null): Team
    fun getTeam(id: String): Team?
    fun getAllTeams(): List<Team>
    fun removeTeam(id: String)

    fun assignPlayer(playerId: UUID, team: Team)
    fun getPlayerTeam(playerId: UUID): Team?

    fun getAlivePlayers(): Set<UUID>
    fun eliminatePlayer(playerId: UUID)
    fun isEliminated(playerId: UUID): Boolean
}
