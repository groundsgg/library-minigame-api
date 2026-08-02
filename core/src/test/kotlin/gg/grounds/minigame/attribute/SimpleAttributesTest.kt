package gg.grounds.minigame.attribute

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SimpleAttributesTest {

    private val count = AttributeKey<Int>("count")
    private val label = AttributeKey<String>("label")

    @Test
    fun `get returns null for an absent key`() {
        assertNull(SimpleAttributes()[count])
    }

    @Test
    fun `set then get round-trips the typed value`() {
        val attributes = SimpleAttributes()
        attributes[count] = 7

        val value: Int? = attributes[count]
        assertEquals(7, value)
    }

    @Test
    fun `keys with the same name are still distinct`() {
        val attributes = SimpleAttributes()
        val mine = AttributeKey<String>("cooldown")
        val theirs = AttributeKey<String>("cooldown")

        attributes[mine] = "mine"

        assertEquals("mine", attributes[mine])
        assertNull(attributes[theirs])
    }

    @Test
    fun `getOrPut stores the default only once`() {
        val attributes = SimpleAttributes()
        var computed = 0

        val first = attributes.getOrPut(count) { computed++; 1 }
        val second = attributes.getOrPut(count) { computed++; 2 }

        assertEquals(1, first)
        assertEquals(1, second)
        assertEquals(1, computed)
    }

    @Test
    fun `remove returns and clears the value`() {
        val attributes = SimpleAttributes()
        attributes[label] = "hello"

        assertEquals("hello", attributes.remove(label))
        assertFalse(label in attributes)
        assertNull(attributes.remove(label))
    }

    @Test
    fun `clear empties the holder`() {
        val attributes = SimpleAttributes()
        attributes[count] = 1
        attributes[label] = "x"

        attributes.clear()

        assertTrue(attributes.isEmpty())
    }
}
