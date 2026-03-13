package gg.grounds.minigame

/**
 * Defines the competitive context of a minigame.
 *
 * The variant determines MMR visibility, leaderboard inclusion,
 * and other competitive features.
 */
enum class GameVariant {
    /** Casual play with hidden MMR. Used for matchmaking without visible ranking. */
    CASUAL,

    /** Competitive play with visible MMR and leaderboard tracking. */
    PRO,
}
