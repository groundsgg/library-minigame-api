package gg.grounds.minigame.event

import kotlin.reflect.KClass

/**
 * Publish/subscribe event bus for minigame events.
 *
 * Events are dispatched synchronously in [EventPriority] order.
 * Use [on] for a convenient inline subscription syntax.
 *
 * @see MinigameEvent
 * @see SimpleEventBus
 */
interface MinigameEventBus {
    /**
     * Subscribes a [handler] to events of the given [eventClass].
     *
     * @param eventClass the event type to subscribe to
     * @param priority the dispatch priority (default: [EventPriority.NORMAL])
     * @param handler the callback invoked when a matching event is published
     */
    fun <T : MinigameEvent> subscribe(
        eventClass: KClass<T>,
        priority: EventPriority = EventPriority.NORMAL,
        handler: (T) -> Unit,
    )

    /**
     * Publishes an [event] to all matching subscribers.
     *
     * Handlers are invoked synchronously in [EventPriority] order.
     */
    fun publish(event: MinigameEvent)

    /** Removes all subscriptions. */
    fun clear()
}

/**
 * Inline extension for subscribing to events with reified type inference.
 *
 * Example:
 * ```kotlin
 * eventBus.on<PlayerDeathEvent> { event ->
 *     println("${event.playerId} died")
 * }
 * ```
 */
inline fun <reified T : MinigameEvent> MinigameEventBus.on(
    priority: EventPriority = EventPriority.NORMAL,
    noinline handler: (T) -> Unit,
) {
    subscribe(T::class, priority, handler)
}
