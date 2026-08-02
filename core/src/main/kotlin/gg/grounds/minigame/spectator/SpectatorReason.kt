package gg.grounds.minigame.spectator

/**
 * Why a player is spectating.
 *
 * The reason is not cosmetic: games treat these differently. An [ELIMINATED] player counts
 * towards "the round is over", a [LATE_JOIN] does not; [STAFF] may be exempt from the
 * spectator chat channel; a [VOLUNTARY] spectator may be allowed to re-enter play.
 */
enum class SpectatorReason {
    /** Knocked out of the running. The usual case, and the one that can end a match. */
    ELIMINATED,

    /** Connected after the match had already started, so never had a place in it. */
    LATE_JOIN,

    /** Watching in an official capacity — moderation, casting, production. */
    STAFF,

    /** Chose to watch rather than play, and may be able to choose otherwise later. */
    VOLUNTARY,
}
