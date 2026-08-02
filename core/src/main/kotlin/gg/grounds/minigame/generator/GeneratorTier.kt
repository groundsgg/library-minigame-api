package gg.grounds.minigame.generator

import java.time.Duration

/**
 * One rung on a generator's upgrade ladder: how often it produces, and how much.
 *
 * Intervals are in **server ticks**, not seconds, and that is deliberate. Real resource
 * generators run faster than once a second — a common low-value generator ticks every 11
 * ticks (0.55s) — and a seconds-based API cannot express that at all. [Duration]
 * convenience factories exist for the slow ones.
 *
 * @property intervalTicks ticks between productions; must be positive
 * @property amount units produced each time
 * @property initialDelayTicks ticks before the *first* production after
 *   [Generator.start]. Defaults to a full interval. Set it longer for a resource that
 *   should not appear until the round has settled, or to 0 to produce immediately.
 * @property label optional name for this rung, shown on holograms and in upgrade menus
 */
data class GeneratorTier(
    val intervalTicks: Long,
    val amount: Int = 1,
    val initialDelayTicks: Long = intervalTicks,
    val label: String? = null,
) {
    init {
        require(intervalTicks > 0) { "intervalTicks must be positive, was $intervalTicks" }
        require(amount > 0) { "amount must be positive, was $amount" }
        require(initialDelayTicks >= 0) {
            "initialDelayTicks must not be negative, was $initialDelayTicks"
        }
    }

    /** The interval expressed as a [Duration], at the standard 20 ticks per second. */
    val interval: Duration
        get() = Duration.ofMillis(intervalTicks * MILLIS_PER_TICK)

    companion object {
        /** Milliseconds in one server tick at the standard 20 TPS. */
        const val MILLIS_PER_TICK: Long = 50L

        /** Converts [duration] to whole ticks, rounding down but never below one tick. */
        fun ticks(duration: Duration): Long =
            (duration.toMillis() / MILLIS_PER_TICK).coerceAtLeast(1L)

        /** Builds a tier from a [Duration] interval instead of a tick count. */
        fun every(
            interval: Duration,
            amount: Int = 1,
            initialDelay: Duration = interval,
            label: String? = null,
        ): GeneratorTier =
            GeneratorTier(
                intervalTicks = ticks(interval),
                amount = amount,
                initialDelayTicks = ticks(initialDelay),
                label = label,
            )
    }
}
