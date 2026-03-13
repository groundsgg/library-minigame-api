package gg.grounds.minigame.paper.match

import java.util.logging.Logger
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent

/**
 * Bukkit event listener that bridges server events into the [MatchMinigame] lifecycle.
 *
 * Register this listener during plugin startup to automatically route player join, quit, and death
 * events through the minigame.
 *
 * @param minigame the match minigame to forward events to
 * @param logger logger for death event tracking
 */
class MatchListener(private val minigame: MatchMinigame, private val logger: Logger) : Listener {

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        minigame.addPlayer(event.player.uniqueId)
        event.joinMessage(
            Component.text("+ ", NamedTextColor.GREEN)
                .append(Component.text(event.player.name, NamedTextColor.WHITE))
        )
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        minigame.removePlayer(event.player.uniqueId)
        event.quitMessage(
            Component.text("- ", NamedTextColor.RED)
                .append(Component.text(event.player.name, NamedTextColor.WHITE))
        )
    }

    @EventHandler
    fun onDeath(event: PlayerDeathEvent) {
        val killed = event.player
        val killer = killed.killer

        event.deathMessage(null)
        event.keepInventory = true
        event.drops.clear()

        logger.info("${killed.name} was killed by ${killer?.name ?: "unknown"}")

        minigame.onPlayerDeath(killed.uniqueId, killer?.uniqueId)
    }
}
