package gg.grounds.minigame.paper

import gg.grounds.minigame.GameTimer
import java.time.Duration
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin

/**
 * Paper-specific [GameTimer] implementation using the Bukkit scheduler.
 *
 * Ticks once per second (every 20 game ticks) and invokes the registered [onTick] handler with the
 * remaining duration. When the timer reaches zero, it auto-cancels and invokes the [onComplete]
 * handler.
 *
 * @param plugin the owning [JavaPlugin] for scheduler registration
 * @param name unique timer name within the match
 * @param duration total countdown duration
 */
class PaperGameTimer(
    private val plugin: JavaPlugin,
    override val name: String,
    override val duration: Duration,
) : GameTimer {
    private var remainingTicks = duration.seconds * 20L
    private var taskId = -1
    private val tickHandlers = mutableListOf<(Duration) -> Unit>()
    private val completeHandlers = mutableListOf<() -> Unit>()

    override val remaining: Duration
        get() = Duration.ofMillis(remainingTicks * 50L)

    override val isRunning: Boolean
        get() = taskId != -1

    override fun start() {
        if (isRunning) return
        taskId =
            Bukkit.getScheduler()
                .scheduleSyncRepeatingTask(
                    plugin,
                    {
                        remainingTicks -= 20L
                        tickHandlers.forEach { it(remaining) }
                        if (remainingTicks <= 0) {
                            cancel()
                            completeHandlers.forEach { it() }
                        }
                    },
                    20L,
                    20L,
                )
    }

    override fun pause() {
        if (!isRunning) return
        Bukkit.getScheduler().cancelTask(taskId)
        taskId = -1
    }

    override fun resume() = start()

    override fun cancel() {
        if (!isRunning) return
        Bukkit.getScheduler().cancelTask(taskId)
        taskId = -1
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
