package gg.grounds.minigame.session

import gg.grounds.minigame.attribute.AttributeKey
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimpleSessionStoreTest {

    private val cooldown = AttributeKey<Long>("cooldown")

    @Test
    fun `of returns an empty holder for an unknown player`() {
        val store = SimpleSessionStore()

        assertTrue(store.of(UUID.randomUUID()).isEmpty())
    }

    @Test
    fun `state survives between lookups`() {
        val store = SimpleSessionStore()
        val player = UUID.randomUUID()

        store.of(player)[cooldown] = 42L

        assertEquals(42L, store.of(player)[cooldown])
    }

    @Test
    fun `sessions are separate per player`() {
        val store = SimpleSessionStore()
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        store.of(first)[cooldown] = 1L

        assertNull(store.of(second)[cooldown])
    }

    @Test
    fun `clear discards one player's state`() {
        val store = SimpleSessionStore()
        val player = UUID.randomUUID()
        store.of(player)[cooldown] = 1L

        store.clear(player)

        assertNull(store.of(player)[cooldown])
    }

    @Test
    fun `clearAll discards everything and forgets the players`() {
        val store = SimpleSessionStore()
        repeat(3) { store.of(UUID.randomUUID())[cooldown] = 1L }

        store.clearAll()

        assertTrue(store.trackedPlayers().isEmpty())
    }
}
