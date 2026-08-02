package gg.grounds.minigame.team

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.attribute.SimpleAttributes
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor

/**
 * Default thread-safe [Team] implementation backed by a [ConcurrentHashMap]-based set.
 *
 * @param id unique identifier for this team
 * @param name display name for this team
 * @param color optional team color used for rendering
 * @param maxSize how many players fit, or 0 for no limit
 * @param attributes game-specific team state
 */
class SimpleTeam(
    override val id: String,
    override val name: String,
    override val color: TeamColor? = null,
    override var maxSize: Int = 0,
    override val attributes: AttributeHolder = SimpleAttributes(),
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
