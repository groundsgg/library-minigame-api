package gg.grounds.minigame.team

import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor

/**
 * Standard team colors with display names and Adventure [TextColor] values.
 *
 * @property displayName human-readable color name
 * @property textColor Adventure text color for rendering
 */
enum class TeamColor(val displayName: String, val textColor: TextColor) {
    RED("Red", NamedTextColor.RED),
    BLUE("Blue", NamedTextColor.BLUE),
    GREEN("Green", NamedTextColor.GREEN),
    YELLOW("Yellow", NamedTextColor.YELLOW),
    AQUA("Aqua", NamedTextColor.AQUA),
    WHITE("White", NamedTextColor.WHITE),
    PINK("Pink", NamedTextColor.LIGHT_PURPLE),
    GRAY("Gray", NamedTextColor.GRAY),
}
