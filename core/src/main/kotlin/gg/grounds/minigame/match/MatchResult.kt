package gg.grounds.minigame.match

import gg.grounds.minigame.stats.StatEntry
import gg.grounds.minigame.team.Team
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Immutable snapshot of a completed match, ready for submission to external systems.
 *
 * @property gameModeId the game mode that was played
 * @property winnerTeam the winning team, or null
 * @property winnerPlayer the winning player (solo modes), or null
 * @property participants all players who participated
 * @property duration how long the match lasted (RUNNING phase)
 * @property stats all recorded stat entries
 * @property endedAt when the match ended
 */
data class MatchResult(
    val gameModeId: String,
    val winnerTeam: Team? = null,
    val winnerPlayer: UUID? = null,
    val participants: Set<UUID> = emptySet(),
    val duration: Duration = Duration.ZERO,
    val stats: List<StatEntry> = emptyList(),
    val endedAt: Instant = Instant.now(),
)
