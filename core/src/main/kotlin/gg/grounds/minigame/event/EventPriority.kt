package gg.grounds.minigame.event

/**
 * Determines the order in which event handlers are called.
 *
 * Handlers with lower priority run first: [LOWEST] → [LOW] → [NORMAL] → [HIGH] → [HIGHEST].
 */
enum class EventPriority {
    LOWEST,
    LOW,
    NORMAL,
    HIGH,
    HIGHEST,
}
