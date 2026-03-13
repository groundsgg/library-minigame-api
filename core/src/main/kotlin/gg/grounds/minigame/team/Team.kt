package gg.grounds.minigame.team

import java.util.UUID
import net.kyori.adventure.text.Component

interface Team {
    val id: String
    val name: String
    val color: TeamColor?

    fun getPlayers(): Set<UUID>
    fun addPlayer(playerId: UUID)
    fun removePlayer(playerId: UUID)
    fun hasPlayer(playerId: UUID): Boolean
    fun size(): Int

    fun displayName(): Component
}
