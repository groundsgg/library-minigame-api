package gg.grounds.minigame.minestom

import gg.grounds.minigame.GameTimer
import java.time.Duration
import net.minestom.server.timer.Scheduler
import net.minestom.server.timer.Task
import net.minestom.server.timer.TaskSchedule

/**
 * Minestom-specific [GameTimer] implementation using a Minestom [Scheduler].
 *
 * Ticks once per second (every 20 server ticks) and invokes the registered [onTick] handler with
 * the remaining duration. When the timer reaches zero, it auto-cancels and invokes the [onComplete]
 * handler. The behaviour mirrors the Paper implementation; only the scheduling primitive differs.
 *
 * @param scheduler the Minestom scheduler to run on — `MinecraftServer.getSchedulerManager()` in
 *   production, or `Scheduler.newScheduler()` driven manually via `processTick()` in tests
 * @param name unique timer name within the match
 * @param duration total countdown duration
 */
class MinestomGameTimer(
    private val scheduler: Scheduler,
    override val name: String,
    override val duration: Duration,
) : GameTimer {
    private var remainingTicks = duration.seconds * 20L
    private var task: Task? = null
    private val tickHandlers = mutableListOf<(Duration) -> Unit>()
    private val completeHandlers = mutableListOf<() -> Unit>()

    override val remaining: Duration
        get() = Duration.ofMillis(remainingTicks * 50L)

    override val isRunning: Boolean
        get() = task != null

    override fun start() {
        if (isRunning) return
        task =
            scheduler.scheduleTask(
                {
                    remainingTicks -= 20L
                    tickHandlers.forEach { it(remaining) }
                    if (remainingTicks <= 0) {
                        cancel()
                        completeHandlers.forEach { it() }
                    }
                },
                TaskSchedule.tick(20),
                TaskSchedule.tick(20),
            )
    }

    override fun pause() {
        task?.cancel()
        task = null
    }

    override fun resume() = start()

    override fun cancel() {
        task?.cancel()
        task = null
    }

    override fun reset() {
        cancel()
        remainingTicks = duration.seconds * 20L
    }

    override fun onTick(handler: (remaining: Duration) -> Unit): GameTimer {
        tickHandlers.add(handler)
        return this
    }

    override fun onComplete(handler: () -> Unit): GameTimer {
        completeHandlers.add(handler)
        return this
    }
}
