package gg.grounds.minigame

import gg.grounds.minigame.team.Team
import java.time.Duration

interface GameStateManager {
    val currentPhase: GamePhase

    fun transitionTo(phase: GamePhase)
    fun startMatch()
    fun endMatch(winner: Team? = null)

    fun getTimer(name: String): GameTimer?
    fun createTimer(name: String, duration: Duration): GameTimer
}
