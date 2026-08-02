package gg.grounds.minigame.generator

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.attribute.SimpleAttributes
import gg.grounds.minigame.geometry.GamePoint

/**
 * Default [Generator] implementation: a countdown, advanced by its manager.
 *
 * Not thread-safe by design — it is advanced from the server tick loop, and adding
 * synchronisation to something touched twenty times a second per generator would cost more
 * than it protects. Drive it from one thread.
 */
class SimpleGenerator(
    override val id: String,
    override val type: String,
    override val point: GamePoint,
    override val tiers: List<GeneratorTier>,
    override val attributes: AttributeHolder = SimpleAttributes(),
) : Generator {
    init {
        require(tiers.isNotEmpty()) { "generator '$id' needs at least one tier" }
    }

    override var tierIndex: Int = 0
        private set

    override var isRunning: Boolean = false
        private set

    override var ticksUntilNext: Long = tiers[0].initialDelayTicks
        private set

    override var productionCount: Long = 0L
        private set

    override fun start() {
        if (isRunning) return
        isRunning = true
    }

    override fun stop() {
        isRunning = false
    }

    override fun setTier(index: Int) {
        if (index !in tiers.indices) {
            throw IndexOutOfBoundsException(
                "tier $index out of range for generator '$id' with ${tiers.size} tiers"
            )
        }
        if (index == tierIndex) return
        tierIndex = index
        ticksUntilNext = tiers[index].intervalTicks
    }

    override fun upgrade(): Boolean {
        if (tierIndex >= tiers.lastIndex) return false
        setTier(tierIndex + 1)
        return true
    }

    override fun reset() {
        isRunning = false
        tierIndex = 0
        ticksUntilNext = tiers[0].initialDelayTicks
        productionCount = 0L
    }

    /**
     * Advances the countdown by one tick.
     *
     * Called by [SimpleGeneratorManager]; not part of the public [Generator] contract,
     * because a game driving individual generators by hand would desynchronise them from
     * the manager's own tick.
     *
     * @return the amount to produce this tick, or 0 for nothing
     */
    internal fun advance(): Int {
        if (!isRunning) return 0
        ticksUntilNext--
        if (ticksUntilNext > 0) return 0
        ticksUntilNext = tier.intervalTicks
        productionCount++
        return tier.amount
    }

    /** Restores the countdown after a production was vetoed, so the veto costs no time. */
    internal fun rollbackProduction() {
        productionCount--
    }

    override fun toString(): String =
        "SimpleGenerator(id=$id, type=$type, tier=$tierIndex/${tiers.lastIndex}, running=$isRunning)"
}
