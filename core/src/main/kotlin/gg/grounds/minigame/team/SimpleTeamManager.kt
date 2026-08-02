package gg.grounds.minigame.team

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.PlayerEliminateEvent
import gg.grounds.minigame.event.TeamEliminateEvent
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Default thread-safe [TeamManager] implementation.
 *
 * Uses [ConcurrentHashMap] for team storage, player-team mappings, and elimination tracking.
 * When a player is assigned to a new team, they are automatically removed from their previous team.
 *
 * @param eventBus bus to publish elimination events on, or null to track state silently
 */
class SimpleTeamManager(private val eventBus: MinigameEventBus? = null) : TeamManager {
    private val teams = ConcurrentHashMap<String, Team>()
    private val playerTeams = ConcurrentHashMap<UUID, String>()
    private val eliminated = ConcurrentHashMap.newKeySet<UUID>()

    override fun createTeam(id: String, name: String, color: TeamColor?, maxSize: Int): Team {
        val team = SimpleTeam(id, name, color, maxSize)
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
        if (!eliminated.add(playerId)) return

        val team = getPlayerTeam(playerId)
        eventBus?.publish(PlayerEliminateEvent(playerId, team))

        // A team is only gone once its last surviving player is out. Checking after the
        // player event means a listener reacting to TeamEliminateEvent already sees the
        // final state.
        if (team != null && isTeamEliminated(team)) {
            eventBus?.publish(TeamEliminateEvent(team))
        }
    }

    override fun isEliminated(playerId: UUID): Boolean = eliminated.contains(playerId)

    override fun resetEliminations() {
        eliminated.clear()
    }

    override fun getTeamsWithPlayers(): List<Team> = teams.values.filter { !it.isEmpty() }

    override fun getAliveTeams(): List<Team> =
        teams.values.filter { team -> team.getPlayers().any { !eliminated.contains(it) } }

    override fun isTeamEliminated(team: Team): Boolean {
        val players = team.getPlayers()
        return players.isNotEmpty() && players.all { eliminated.contains(it) }
    }

    override fun findAvailableTeam(): Team? =
        teams.values.filter { !it.isFull() }.minByOrNull { it.size() }
}
