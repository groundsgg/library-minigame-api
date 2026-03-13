package gg.grounds.minigame

/**
 * Represents the phases a minigame progresses through during its lifecycle.
 *
 * The standard flow is: [WAITING] → [STARTING] → [RUNNING] → [ENDING] → [SHUTDOWN].
 * Transitions are managed by [GameStateManager] and trigger the corresponding
 * lifecycle hooks on [Minigame].
 */
enum class GamePhase {
    /** Server is waiting for players. Minimum player count has not been reached. */
    WAITING,

    /** Countdown is running. Players are being prepared (teleported, given items). */
    STARTING,

    /** Match is live. Gameplay events are actively tracked. */
    RUNNING,

    /** Match has ended. Stats are being submitted, end screen is shown. */
    ENDING,

    /** Server is shutting down. Players are sent back to the lobby. */
    SHUTDOWN,
}
