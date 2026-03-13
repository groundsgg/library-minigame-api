package gg.grounds.minigame.event

import kotlin.reflect.KClass

interface MinigameEventBus {
    fun <T : MinigameEvent> subscribe(
        eventClass: KClass<T>,
        priority: EventPriority = EventPriority.NORMAL,
        handler: (T) -> Unit,
    )

    fun publish(event: MinigameEvent)

    fun clear()
}

inline fun <reified T : MinigameEvent> MinigameEventBus.on(
    priority: EventPriority = EventPriority.NORMAL,
    noinline handler: (T) -> Unit,
) {
    subscribe(T::class, priority, handler)
}
