package gg.grounds.minigame.minestom

import net.kyori.adventure.text.Component

/** Eight-pixel symbols supplied by the verified game-sidebar font. */
enum class GameSidebarIcon {
    BED,
    TEAM,
    PROGRESS,
    COINS,
    MAP,
    PLAYERS,
    SWORDS,
    TROPHY,
}

/** A compact information line; no value means a full-width label, not a fabricated zero. */
data class GameSidebarRow(
    val icon: GameSidebarIcon,
    val label: Component,
    val value: Component? = null,
)
