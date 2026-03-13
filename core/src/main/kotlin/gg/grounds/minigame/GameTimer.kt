package gg.grounds.minigame

import java.time.Duration

interface GameTimer {
    val name: String
    val duration: Duration
    val remaining: Duration
    val isRunning: Boolean

    fun start()
    fun pause()
    fun resume()
    fun cancel()
    fun reset()

    fun onTick(handler: (remaining: Duration) -> Unit): GameTimer
    fun onComplete(handler: () -> Unit): GameTimer
}
