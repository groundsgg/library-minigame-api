package gg.grounds.minigame.minestom

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.event.MatchEndEvent
import gg.grounds.minigame.event.MatchStartEvent
import gg.grounds.minigame.event.PhaseChangeEvent
import gg.grounds.minigame.event.on
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import net.minestom.server.timer.Scheduler

class MinestomGameStateManagerTest {

    /** Records lifecycle and phase hooks into [log] so test cases can assert their order. */
    private class RecordingMinigame(scheduler: Scheduler, val log: MutableList<String>) :
        MinestomMinigame(scheduler) {
        override val id = "test"
        override val displayName = "Test"

        override fun onLoad() {
            log.add("load")
        }

        override fun onEnable() {
            log.add("enable")
        }

        override fun onDisable() {
            log.add("disable")
        }

        override fun onWaitingPhase() {
            log.add("enter:WAITING")
        }

        override fun onStartingPhase() {
            log.add("enter:STARTING")
        }

        override fun onRunningPhase() {
            log.add("enter:RUNNING")
        }

        override fun onEndingPhase() {
            log.add("enter:ENDING")
        }

        override fun onShutdownPhase() {
            log.add("enter:SHUTDOWN")
        }

        override fun onExitWaiting() {
            log.add("exit:WAITING")
        }

        override fun onExitStarting() {
            log.add("exit:STARTING")
        }

        override fun onExitRunning() {
            log.add("exit:RUNNING")
        }

        override fun onExitEnding() {
            log.add("exit:ENDING")
        }
    }

    private fun newGame(): RecordingMinigame {
        val game = RecordingMinigame(Scheduler.newScheduler(), mutableListOf())
        game.initialize()
        return game
    }

    @Test
    fun `initialize lands in WAITING and runs load then enable`() {
        val log = mutableListOf<String>()
        val game = RecordingMinigame(Scheduler.newScheduler(), log)

        game.initialize()

        assertEquals(GamePhase.WAITING, game.stateManager.currentPhase)
        // Initial WAITING is the manager's default, so transitioning to it is a no-op:
        // only the load/enable hooks run, no WAITING entry hook or phase-change event.
        assertEquals(listOf("load", "enable"), log)
    }

    @Test
    fun `transition runs exit hook then entry hook and publishes PhaseChangeEvent`() {
        val game = newGame()
        game.log.clear()
        val changes = mutableListOf<PhaseChangeEvent>()
        game.eventBus.on<PhaseChangeEvent> { changes.add(it) }

        game.stateManager.transitionTo(GamePhase.STARTING)

        assertEquals(listOf("exit:WAITING", "enter:STARTING"), game.log)
        assertEquals(GamePhase.STARTING, game.stateManager.currentPhase)
        assertEquals(1, changes.size)
        assertEquals(GamePhase.WAITING, changes.first().previousPhase)
        assertEquals(GamePhase.STARTING, changes.first().newPhase)
    }

    @Test
    fun `startMatch enters RUNNING and publishes MatchStartEvent`() {
        val game = newGame()
        var started = false
        game.eventBus.on<MatchStartEvent> { started = true }

        game.stateManager.startMatch()

        assertEquals(GamePhase.RUNNING, game.stateManager.currentPhase)
        assertTrue(started)
    }

    @Test
    fun `endMatch publishes MatchEndEvent then enters ENDING`() {
        val game = newGame()
        game.stateManager.startMatch()
        val ended = mutableListOf<MatchEndEvent>()
        game.eventBus.on<MatchEndEvent> {
            // The event is published while still RUNNING, before the ENDING transition.
            assertEquals(GamePhase.RUNNING, game.stateManager.currentPhase)
            ended.add(it)
        }

        game.stateManager.endMatch()

        assertEquals(1, ended.size)
        assertNull(ended.first().winnerTeam)
        assertEquals(GamePhase.ENDING, game.stateManager.currentPhase)
    }

    @Test
    fun `transitioning to the current phase is a no-op`() {
        val game = newGame()
        game.log.clear()
        var changes = 0
        game.eventBus.on<PhaseChangeEvent> { changes++ }

        game.stateManager.transitionTo(GamePhase.WAITING)

        assertTrue(game.log.isEmpty())
        assertEquals(0, changes)
    }

    @Test
    fun `createTimer registers a timer retrievable by name`() {
        val game = newGame()

        val timer = game.stateManager.createTimer("countdown", Duration.ofSeconds(5))

        assertSame(timer, game.stateManager.getTimer("countdown"))
        assertEquals("countdown", timer.name)
        assertEquals(Duration.ofSeconds(5), timer.duration)
        assertNull(game.stateManager.getTimer("missing"))
    }

    @Test
    fun `shutdown enters SHUTDOWN and runs disable`() {
        val game = newGame()
        game.log.clear()

        game.shutdown()

        assertEquals(GamePhase.SHUTDOWN, game.stateManager.currentPhase)
        assertTrue(game.log.contains("enter:SHUTDOWN"))
        assertTrue(game.log.contains("disable"))
    }
}
