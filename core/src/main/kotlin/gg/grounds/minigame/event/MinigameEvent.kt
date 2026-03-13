package gg.grounds.minigame.event

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.team.Team
import java.util.UUID

/**
 * Base class for all minigame events.
 *
 * Extend this class to create custom events that can be published
 * and subscribed to via [MinigameEventBus].
 */
abstract class MinigameEvent

/**
 * Published when the game transitions between [GamePhase] values.
 *
 * @property previousPhase the phase the game was in before the transition
 * @property newPhase the phase the game transitioned to
 */
class PhaseChangeEvent(
    val previousPhase: GamePhase,
    val newPhase: GamePhase,
) : MinigameEvent()

/**
 * Published when a player joins the match.
 *
 * @property playerId UUID of the joining player
 */
class PlayerJoinEvent(val playerId: UUID) : MinigameEvent()

/**
 * Published when a player leaves the match.
 *
 * @property playerId UUID of the leaving player
 */
class PlayerLeaveEvent(val playerId: UUID) : MinigameEvent()

/**
 * Published when a player dies during the match.
 *
 * @property playerId UUID of the player who died
 * @property killerId UUID of the killer, or null for environmental deaths
 * @property cause optional death cause string (e.g. "void", "explosion")
 * @property isFinalKill whether this death eliminates the player permanently
 */
class PlayerDeathEvent(
    val playerId: UUID,
    val killerId: UUID? = null,
    val cause: String? = null,
    val isFinalKill: Boolean = false,
) : MinigameEvent()

/**
 * Published when a player is eliminated from the match.
 *
 * @property playerId UUID of the eliminated player
 * @property team the team the player belonged to, if any
 */
class PlayerEliminateEvent(
    val playerId: UUID,
    val team: Team?,
) : MinigameEvent()

/**
 * Published when an entire team is eliminated (all members eliminated).
 *
 * @property team the eliminated team
 */
class TeamEliminateEvent(val team: Team) : MinigameEvent()

/** Published when the match enters [GamePhase.RUNNING]. */
class MatchStartEvent : MinigameEvent()

/**
 * Published when the match ends.
 *
 * @property winnerTeam the winning team, or null if no team won
 * @property winnerPlayer the winning player (for solo modes), or null
 */
class MatchEndEvent(
    val winnerTeam: Team? = null,
    val winnerPlayer: UUID? = null,
) : MinigameEvent()
