package gg.grounds.minigame.event

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SimpleEventBusTest {

    @Test
    fun `subscribe and publish delivers event to handler`() {
        val bus = SimpleEventBus()
        val received = mutableListOf<PlayerJoinEvent>()

        bus.on<PlayerJoinEvent> { received.add(it) }

        val event = PlayerJoinEvent(UUID.randomUUID())
        bus.publish(event)

        assertEquals(1, received.size)
        assertEquals(event, received.first())
    }

    @Test
    fun `handler only receives matching event type`() {
        val bus = SimpleEventBus()
        val joins = mutableListOf<PlayerJoinEvent>()
        val leaves = mutableListOf<PlayerLeaveEvent>()

        bus.on<PlayerJoinEvent> { joins.add(it) }
        bus.on<PlayerLeaveEvent> { leaves.add(it) }

        bus.publish(PlayerJoinEvent(UUID.randomUUID()))

        assertEquals(1, joins.size)
        assertTrue(leaves.isEmpty())
    }

    @Test
    fun `handlers are called in priority order`() {
        val bus = SimpleEventBus()
        val order = mutableListOf<String>()

        bus.on<MatchStartEvent>(EventPriority.HIGH) { order.add("HIGH") }
        bus.on<MatchStartEvent>(EventPriority.LOWEST) { order.add("LOWEST") }
        bus.on<MatchStartEvent>(EventPriority.NORMAL) { order.add("NORMAL") }

        bus.publish(MatchStartEvent())

        assertEquals(listOf("LOWEST", "NORMAL", "HIGH"), order)
    }

    @Test
    fun `multiple handlers for same event all receive it`() {
        val bus = SimpleEventBus()
        var count = 0

        bus.on<MatchStartEvent> { count++ }
        bus.on<MatchStartEvent> { count++ }
        bus.on<MatchStartEvent> { count++ }

        bus.publish(MatchStartEvent())

        assertEquals(3, count)
    }

    @Test
    fun `clear removes all subscriptions`() {
        val bus = SimpleEventBus()
        var called = false

        bus.on<MatchStartEvent> { called = true }
        bus.clear()
        bus.publish(MatchStartEvent())

        assertTrue(!called)
    }

    @Test
    fun `subclass events are received by parent handler`() {
        val bus = SimpleEventBus()
        val received = mutableListOf<MinigameEvent>()

        bus.on<MinigameEvent> { received.add(it) }

        bus.publish(MatchStartEvent())
        bus.publish(PlayerJoinEvent(UUID.randomUUID()))

        assertEquals(2, received.size)
    }

    @Test
    fun `publish with no subscribers does not throw`() {
        val bus = SimpleEventBus()
        bus.publish(MatchStartEvent())
    }

    @Test
    fun `same priority handlers are called in FIFO order`() {
        val bus = SimpleEventBus()
        val order = mutableListOf<String>()

        bus.on<MatchStartEvent> { order.add("first") }
        bus.on<MatchStartEvent> { order.add("second") }
        bus.on<MatchStartEvent> { order.add("third") }

        bus.publish(MatchStartEvent())

        assertEquals(listOf("first", "second", "third"), order)
    }

    @Test
    fun `unsubscribe removes handler`() {
        val bus = SimpleEventBus()
        var called = false

        val subscription = bus.on<MatchStartEvent> { called = true }
        subscription.unsubscribe()
        bus.publish(MatchStartEvent())

        assertTrue(!called)
    }

    @Test
    fun `unsubscribe only removes specific handler`() {
        val bus = SimpleEventBus()
        val received = mutableListOf<String>()

        bus.on<MatchStartEvent> { received.add("A") }
        val sub = bus.on<MatchStartEvent> { received.add("B") }
        bus.on<MatchStartEvent> { received.add("C") }

        sub.unsubscribe()
        bus.publish(MatchStartEvent())

        assertEquals(listOf("A", "C"), received)
    }

    @Test
    fun `double unsubscribe is no-op`() {
        val bus = SimpleEventBus()
        var count = 0

        val sub = bus.on<MatchStartEvent> { count++ }
        bus.on<MatchStartEvent> { count++ }

        sub.unsubscribe()
        sub.unsubscribe()
        bus.publish(MatchStartEvent())

        assertEquals(1, count)
    }
}
