package gg.grounds.minigame.world

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FreezeGuardTest {

    @Test
    fun `nobody is frozen before freeze is called`() {
        assertFalse(FreezeGuard().shouldFreeze(UUID.randomUUID()))
    }

    @Test
    fun `freeze holds everyone who is not exempt`() {
        val guard = FreezeGuard()
        val player = UUID.randomUUID()
        val staff = UUID.randomUUID()

        guard.freeze(setOf(staff))

        assertTrue(guard.shouldFreeze(player))
        assertFalse(guard.shouldFreeze(staff))
    }

    @Test
    fun `unfreeze releases everyone and drops exemptions`() {
        val guard = FreezeGuard()
        val staff = UUID.randomUUID()
        guard.freeze(setOf(staff))

        guard.unfreeze()

        assertFalse(guard.frozen)
        assertFalse(guard.isExempt(staff))
    }

    @Test
    fun `a second freeze replaces the exemption set rather than adding to it`() {
        val guard = FreezeGuard()
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()

        guard.freeze(setOf(first))
        guard.freeze(setOf(second))

        assertTrue(guard.shouldFreeze(first))
        assertFalse(guard.shouldFreeze(second))
    }

    @Test
    fun `exempt and unexempt work while frozen`() {
        val guard = FreezeGuard()
        val player = UUID.randomUUID()
        guard.freeze()

        guard.exempt(player)
        assertFalse(guard.shouldFreeze(player))

        guard.unexempt(player)
        assertTrue(guard.shouldFreeze(player))
    }
}
