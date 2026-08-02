package gg.grounds.minigame.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CancellableMinigameEventTest {

    private class TestEvent : CancellableMinigameEvent()

    @Test
    fun `an event starts uncancelled`() {
        val event = TestEvent()

        assertFalse(event.cancelled)
        assertNull(event.cancelReason)
    }

    @Test
    fun `cancel records the reason`() {
        val event = TestEvent()

        event.cancel("not allowed yet")

        assertTrue(event.cancelled)
        assertEquals("not allowed yet", event.cancelReason)
    }

    @Test
    fun `a second cancel cannot overwrite the first reason`() {
        val event = TestEvent()

        event.cancel("first")
        event.cancel("second")

        assertEquals("first", event.cancelReason)
    }

    @Test
    fun `every handler still runs after a cancel, in priority order`() {
        val bus = SimpleEventBus()
        val seen = mutableListOf<String>()
        bus.on<TestEvent>(EventPriority.LOWEST) {
            seen.add("lowest")
            it.cancel("vetoed")
        }
        bus.on<TestEvent>(EventPriority.HIGHEST) {
            seen.add("highest:cancelled=${it.cancelled}")
        }

        val event = TestEvent()
        bus.publish(event)

        // The bus does not short-circuit — a later listener can observe the veto.
        assertEquals(listOf("lowest", "highest:cancelled=true"), seen)
        assertTrue(event.cancelled)
    }
}
