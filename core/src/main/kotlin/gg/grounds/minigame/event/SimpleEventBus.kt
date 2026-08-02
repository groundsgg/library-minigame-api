package gg.grounds.minigame.event

import kotlin.reflect.KClass

/**
 * Default [MinigameEventBus] implementation with synchronous, priority-ordered dispatch.
 *
 * Subscriptions are kept sorted by priority on insert, so [publish] iterates directly
 * without sorting. Not thread-safe — intended for use on a single thread (e.g. the main server thread).
 */
class SimpleEventBus : MinigameEventBus {
    private data class SubscriptionEntry<T : MinigameEvent>(
        val eventClass: KClass<T>,
        val priority: EventPriority,
        val handler: (T) -> Unit,
    )

    private val subscriptions = mutableListOf<SubscriptionEntry<*>>()

    override fun <T : MinigameEvent> subscribe(
        eventClass: KClass<T>,
        priority: EventPriority,
        handler: (T) -> Unit,
    ): Subscription {
        val entry = SubscriptionEntry(eventClass, priority, handler)
        val index = subscriptions.indexOfFirst { it.priority.ordinal > priority.ordinal }
        if (index == -1) {
            subscriptions.add(entry)
        } else {
            subscriptions.add(index, entry)
        }
        return Subscription { subscriptions.remove(entry) }
    }

    @Suppress("UNCHECKED_CAST")
    override fun publish(event: MinigameEvent) {
        subscriptions
            .filter { it.eventClass.isInstance(event) }
            .forEach { (it.handler as (MinigameEvent) -> Unit)(event) }
    }

    override fun clear() {
        subscriptions.clear()
    }
}
