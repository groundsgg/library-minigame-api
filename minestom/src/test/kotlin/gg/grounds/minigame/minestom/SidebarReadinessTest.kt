package gg.grounds.minigame.minestom

import java.nio.ByteBuffer
import java.util.UUID
import kotlin.test.*

class SidebarReadinessTest {
    private val id = UUID.randomUUID()

    private fun payload(revision: Long, value: Int = 1, target: UUID = id): ByteArray =
        ByteBuffer.allocate(26)
            .put(1)
            .putLong(target.mostSignificantBits)
            .putLong(target.leastSignificantBits)
            .putLong(revision)
            .put(value.toByte())
            .array()

    @Test
    fun `readiness belongs to one connection and ignores stale revisions`() {
        val state = SidebarReadiness.State(id)
        assertEquals(true, state.accept(payload(2)))
        assertNull(state.accept(payload(1, 0)))
        assertTrue(state.ready)
        assertEquals(false, state.accept(payload(3, 0)))
        assertFalse(state.ready)
        val reconnected = SidebarReadiness.State(id)
        assertFalse(reconnected.ready)
        assertEquals(true, reconnected.accept(payload(1)))
    }

    @Test
    fun `invalid data and other player identity cannot enable graphics`() {
        val state = SidebarReadiness.State(id)
        assertNull(state.accept(payload(1, target = UUID.randomUUID())))
        assertNull(state.accept(payload(1, 2)))
        assertNull(state.accept(payload(0)))
        assertNull(state.accept(byteArrayOf(1)))
        assertFalse(state.ready)
    }
}
