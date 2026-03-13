package gg.grounds.minigame.match

import java.time.Duration

/**
 * Configuration for a match within the match system.
 *
 * Populated from environment variables set by the match director (Agones allocation),
 * or provided manually for local development.
 *
 * @property gameModeId the game mode identifier (e.g. "bedwars_solo", "duel")
 * @property expectedPlayers number of players required to start
 * @property teamSize players per team
 * @property teamCount number of teams
 * @property rejoinEnabled whether disconnected players may rejoin
 * @property countdownDuration duration of the pre-match countdown
 * @property rejoinTimeout how long to wait for a disconnected player before forfeit
 */
data class MatchConfig(
    val gameModeId: String,
    val expectedPlayers: Int,
    val teamSize: Int = 1,
    val teamCount: Int = 2,
    val rejoinEnabled: Boolean = false,
    val countdownDuration: Duration = Duration.ofSeconds(5),
    val rejoinTimeout: Duration = Duration.ofSeconds(30),
) {
    companion object {
        /**
         * Reads match configuration from environment variables set by the match director.
         *
         * Expected env vars:
         * - `MATCH_GAME_MODE` — game mode id
         * - `MATCH_EXPECTED_PLAYERS` — required player count
         * - `MATCH_TEAM_SIZE` — players per team (default 1)
         * - `MATCH_TEAM_COUNT` — number of teams (default 2)
         * - `MATCH_REJOIN_ENABLED` — "true" to enable rejoin (default false)
         *
         * @return the parsed config, or null if `MATCH_GAME_MODE` is not set
         */
        fun fromEnvironment(): MatchConfig? {
            val gameModeId = System.getenv("MATCH_GAME_MODE") ?: return null
            val expectedPlayers = System.getenv("MATCH_EXPECTED_PLAYERS")?.toIntOrNull()

            val teamSize = System.getenv("MATCH_TEAM_SIZE")?.toIntOrNull() ?: 1
            val teamCount = System.getenv("MATCH_TEAM_COUNT")?.toIntOrNull() ?: 2

            return MatchConfig(
                gameModeId = gameModeId,
                expectedPlayers = expectedPlayers ?: (teamSize * teamCount),
                teamSize = teamSize,
                teamCount = teamCount,
                rejoinEnabled = System.getenv("MATCH_REJOIN_ENABLED")?.toBoolean() ?: false,
            )
        }
    }
}
