package gg.grounds.minigame.generator

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.event.GeneratorSpawnEvent
import gg.grounds.minigame.event.GeneratorTierChangeEvent
import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.Subscription
import gg.grounds.minigame.geometry.GamePoint
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Default [GeneratorManager].
 *
 * Registration is ordered, so [all] and [tick] visit generators in the order they were
 * created — which keeps a round reproducible when two generators come due on the same
 * tick.
 *
 * Like [SimpleGenerator] this expects to be driven from a single thread (the tick loop).
 * Handler registration is safe from any thread.
 *
 * @param eventBus bus to publish [GeneratorSpawnEvent] and
 *   [gg.grounds.minigame.event.GeneratorTierChangeEvent] on, or null to run without
 *   events — in which case productions can no longer be vetoed and only [onProduce]
 *   handlers fire.
 */
class SimpleGeneratorManager(private val eventBus: MinigameEventBus? = null) : GeneratorManager {
    private val generators = linkedMapOf<String, Generator>()
    private val produceHandlers = CopyOnWriteArrayList<(Generator, Int) -> Unit>()

    override fun register(generator: Generator): Generator {
        generators[generator.id] = generator
        return generator
    }

    override fun create(
        id: String,
        type: String,
        point: GamePoint,
        tiers: List<GeneratorTier>,
        attributes: AttributeHolder?,
    ): Generator {
        val generator =
            if (attributes == null) {
                SimpleGenerator(id, type, point, tiers)
            } else {
                SimpleGenerator(id, type, point, tiers, attributes)
            }
        return register(generator)
    }

    override fun get(id: String): Generator? = generators[id]

    override fun all(): List<Generator> = generators.values.toList()

    override fun byType(type: String): List<Generator> =
        generators.values.filter { it.type == type }

    override fun remove(id: String) {
        generators.remove(id)?.stop()
    }

    override fun startAll() {
        generators.values.forEach { it.start() }
    }

    override fun stopAll() {
        generators.values.forEach { it.stop() }
    }

    override fun clear() {
        stopAll()
        generators.clear()
    }

    override fun setTier(type: String, tierIndex: Int) {
        byType(type).forEach { generator ->
            val before = generator.tierIndex
            generator.setTier(tierIndex)
            publishTierChange(generator, before)
        }
    }

    override fun upgrade(type: String): Int =
        byType(type).count { generator ->
            val before = generator.tierIndex
            val changed = generator.upgrade()
            if (changed) publishTierChange(generator, before)
            changed
        }

    override fun tick(): Int {
        var produced = 0
        // Snapshot: a produce handler may legitimately register or remove a generator
        // (a captured generator being replaced, say), and mutating during iteration would
        // throw.
        for (generator in generators.values.toList()) {
            val amount = (generator as? SimpleGenerator)?.advance() ?: continue
            if (amount <= 0) continue

            val event = GeneratorSpawnEvent(generator, amount)
            eventBus?.publish(event)
            if (event.cancelled) {
                generator.rollbackProduction()
                continue
            }

            produceHandlers.forEach { it(generator, amount) }
            produced++
        }
        return produced
    }

    override fun onProduce(handler: (generator: Generator, amount: Int) -> Unit): Subscription {
        produceHandlers.add(handler)
        return Subscription { produceHandlers.remove(handler) }
    }

    private fun publishTierChange(generator: Generator, previousTier: Int) {
        if (previousTier == generator.tierIndex) return
        eventBus?.publish(
            GeneratorTierChangeEvent(generator, previousTier, generator.tierIndex)
        )
    }
}
