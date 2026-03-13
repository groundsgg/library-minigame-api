package gg.grounds.minigame.team

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

class SimpleTeam(
    override val id: String,
    override val name: String,
    override val color: TeamColor? = null,
) : Team {
    private val players = ConcurrentHashMap.newKeySet<UUID>()

    override fun getPlayers(): Set<UUID> = players.toSet()
    override fun addPlayer(playerId: UUID) { players.add(playerId) }
    override fun removePlayer(playerId: UUID) { players.remove(playerId) }
    override fun hasPlayer(playerId: UUID): Boolean = players.contains(playerId)
    override fun size(): Int = players.size

    override fun displayName(): Component {
        val textColor = color?.textColor ?: NamedTextColor.WHITE
        return Component.text(name, textColor)
    }
}
