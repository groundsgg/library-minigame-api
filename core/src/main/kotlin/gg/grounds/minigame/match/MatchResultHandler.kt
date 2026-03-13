package gg.grounds.minigame.match

/**
 * Callback for submitting match results to external systems (stats service, leaderboards, etc.).
 *
 * Implementations should be non-blocking or async. The handler is called once after the
 * match transitions to the ENDING phase.
 */
fun interface MatchResultHandler {
    /** Called with the completed [result] after the match ends. */
    fun onMatchResult(result: MatchResult)
}
