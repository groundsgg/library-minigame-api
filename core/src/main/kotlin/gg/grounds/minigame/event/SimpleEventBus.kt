package gg.grounds.minigame.event

import kotlin.reflect.KClass

class SimpleEventBus : MinigameEventBus {
    private data class Subscription<T : MinigameEvent>(
        val eventClass: KClass<T>,
        val priority: EventPriority,
        val handler: (T) -> Unit,
    )

    private val subscriptions = mutableListOf<Subscription<*>>()

    override fun <T : MinigameEvent> subscribe(
        eventClass: KClass<T>,
        priority: EventPriority,
        handler: (T) -> Unit,
    ) {
        subscriptions.add(Subscription(eventClass, priority, handler))
    }

    @Suppress("UNCHECKED_CAST")
    override fun publish(event: MinigameEvent) {
        subscriptions
            .filter { it.eventClass.isInstance(event) }
            .sortedBy { it.priority.ordinal }
            .forEach { (it.handler as (MinigameEvent) -> Unit)(event) }
    }

    override fun clear() {
        subscriptions.clear()
    }
}
