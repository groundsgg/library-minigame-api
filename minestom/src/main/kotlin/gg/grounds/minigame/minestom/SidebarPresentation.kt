package gg.grounds.minigame.minestom

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.`object`.PlayerHeadObjectContents

enum class SidebarIcon {
    RANK,
    COINS,
    FRIENDS,
}

/** One two-line group; null is an unknown value, never a fabricated zero. */
data class SidebarSection
@JvmOverloads
constructor(
    val label: Component,
    val value: Component?,
    val accent: TextColor,
    val icon: SidebarIcon? = null,
    val playerHead: PlayerHeadObjectContents? = null,
)

/** The branded lobby frame deliberately has no player-name field. */
data class SidebarPresentation
@JvmOverloads
constructor(
    val serverKind: Component,
    val sections: List<SidebarSection>,
    val matchId: String? = null,
)
