package gg.grounds.minigame.team

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class SimpleTeamManager : TeamManager {
    private val teams = ConcurrentHashMap<String, Team>()
    private val playerTeams = ConcurrentHashMap<UUID, String>()
    private val eliminated = ConcurrentHashMap.newKeySet<UUID>()

    override fun createTeam(id: String, name: String, color: TeamColor?): Team {
        val team = SimpleTeam(id, name, color)
        teams[id] = team
        return team
    }

    override fun getTeam(id: String): Team? = teams[id]

    override fun getAllTeams(): List<Team> = teams.values.toList()

    override fun removeTeam(id: String) {
        val team = teams.remove(id) ?: return
        team.getPlayers().forEach { playerTeams.remove(it) }
    }

    override fun assignPlayer(playerId: UUID, team: Team) {
        // Remove from previous team
        playerTeams[playerId]?.let { teams[it]?.removePlayer(playerId) }
        team.addPlayer(playerId)
        playerTeams[playerId] = team.id
    }

    override fun getPlayerTeam(playerId: UUID): Team? {
        return playerTeams[playerId]?.let { teams[it] }
    }

    override fun getAlivePlayers(): Set<UUID> {
        return teams.values.flatMap { it.getPlayers() }.filter { !eliminated.contains(it) }.toSet()
    }

    override fun eliminatePlayer(playerId: UUID) {
        eliminated.add(playerId)
    }

    override fun isEliminated(playerId: UUID): Boolean = eliminated.contains(playerId)
}
