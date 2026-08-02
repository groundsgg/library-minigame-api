package gg.grounds.minigame.geometry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeometryTest {

    @Test
    fun `block coordinates floor towards negative infinity`() {
        val point = GamePoint(-0.5, 64.9, -12.1)

        assertEquals(-1, point.blockX)
        assertEquals(64, point.blockY)
        assertEquals(-13, point.blockZ)
    }

    @Test
    fun `centered snaps to the middle of the block and keeps facing`() {
        val point = GamePoint(10.9, 64.0, -3.2, yaw = 90f, pitch = 10f)

        val centered = point.centered()

        assertEquals(10.5, centered.x)
        assertEquals(64.0, centered.y)
        assertEquals(-3.5, centered.z)
        assertEquals(90f, centered.yaw)
    }

    @Test
    fun `isSameBlock ignores sub-block position`() {
        assertTrue(GamePoint(10.1, 64.0, 10.9).isSameBlock(GamePoint(10.8, 64.4, 10.2)))
        assertFalse(GamePoint(10.1, 64.0, 10.9).isSameBlock(GamePoint(11.0, 64.0, 10.9)))
    }

    @Test
    fun `distance is euclidean`() {
        assertEquals(5.0, GamePoint(0.0, 0.0, 0.0).distanceTo(GamePoint(3.0, 4.0, 0.0)))
    }

    @Test
    fun `box normalises corners given in any order`() {
        val a = GameRegion.box(GamePoint(10.0, 70.0, 10.0), GamePoint(0.0, 60.0, 0.0))
        val b = GameRegion.box(GamePoint(0.0, 60.0, 0.0), GamePoint(10.0, 70.0, 10.0))

        assertEquals(a, b)
        assertTrue(GamePoint(5.0, 65.0, 5.0) in a)
        assertFalse(GamePoint(5.0, 75.0, 5.0) in a)
    }

    @Test
    fun `column bounds x and z but not y`() {
        val region = GameRegion.column(GamePoint(0.0, 64.0, 0.0), radius = 100.0)

        assertTrue(GamePoint(99.0, -500.0, -99.0) in region)
        assertTrue(GamePoint(0.0, 5000.0, 0.0) in region)
        assertFalse(GamePoint(101.0, 64.0, 0.0) in region)
    }

    @Test
    fun `unbounded contains everything`() {
        assertTrue(GamePoint(1e9, -1e9, 1e9) in GameRegion.UNBOUNDED)
    }

    @Test
    fun `expand grows the region`() {
        val region = GameRegion.box(GamePoint(0.0, 0.0, 0.0), GamePoint(1.0, 1.0, 1.0))

        assertFalse(GamePoint(2.0, 0.5, 0.5) in region)
        assertTrue(GamePoint(2.0, 0.5, 0.5) in region.expand(2.0))
    }
}
