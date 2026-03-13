package gg.grounds.minigame.event

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.team.Team
import java.util.UUID

abstract class MinigameEvent

class PhaseChangeEvent(
    val previousPhase: GamePhase,
    val newPhase: GamePhase,
) : MinigameEvent()

class PlayerJoinEvent(val playerId: UUID) : MinigameEvent()

class PlayerLeaveEvent(val playerId: UUID) : MinigameEvent()

class PlayerDeathEvent(
    val playerId: UUID,
    val killerId: UUID? = null,
    val cause: String? = null,
    val isFinalKill: Boolean = false,
) : MinigameEvent()

class PlayerEliminateEvent(
    val playerId: UUID,
    val team: Team?,
) : MinigameEvent()

class TeamEliminateEvent(val team: Team) : MinigameEvent()

class MatchStartEvent : MinigameEvent()

class MatchEndEvent(
    val winnerTeam: Team? = null,
    val winnerPlayer: UUID? = null,
) : MinigameEvent()
