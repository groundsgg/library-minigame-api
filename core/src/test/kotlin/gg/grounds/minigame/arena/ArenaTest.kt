package gg.grounds.minigame.arena

import gg.grounds.minigame.attribute.AttributeKey
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.geometry.GameRegion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArenaTest {

    private val respawnSeconds = AttributeKey<Int>("respawn_seconds")

    @Test
    fun `an undefined group is empty rather than absent`() {
        val arena = arena("empty") {}

        assertTrue(arena.points("nothing").isEmpty())
        assertNull(arena.point("nothing"))
        assertTrue(arena.teamSpawns("red").isEmpty())
    }

    @Test
    fun `points keep their authored order`() {
        val first = GamePoint(1.0, 64.0, 0.0)
        val second = GamePoint(2.0, 64.0, 0.0)
        val arena = arena("ordered") { points("chest", listOf(first, second)) }

        assertEquals(listOf(first, second), arena.points("chest"))
        assertEquals(first, arena.point("chest"))
    }

    @Test
    fun `repeated calls for one group append`() {
        val arena =
            arena("appended") {
                point("chest", GamePoint(1.0, 64.0, 0.0))
                point("chest", GamePoint(2.0, 64.0, 0.0))
            }

        assertEquals(2, arena.points("chest").size)
    }

    @Test
    fun `team spawns use the team naming convention`() {
        val spawn = GamePoint(10.5, 64.0, 10.5, yaw = 90f)
        val arena = arena("teams") { teamSpawn("red", spawn) }

        assertEquals(listOf(spawn), arena.teamSpawns("red"))
        assertEquals(listOf(spawn), arena.points("team:red"))
        assertTrue("team:red" in arena.groups())
    }

    @Test
    fun `arbitrary group names need no library support`() {
        // The point of the design: a new game invents names, the library stays unchanged.
        val arena =
            arena("ctf") {
                point("flag:red", GamePoint(0.0, 64.0, 0.0))
                point("capture:red", GamePoint(1.0, 64.0, 0.0))
            }

        assertEquals(setOf("flag:red", "capture:red"), arena.groups())
    }

    @Test
    fun `bounds default to unbounded`() {
        val arena = arena("open") {}

        assertEquals(GameRegion.UNBOUNDED, arena.bounds)
        assertTrue(arena.isInside(GamePoint(1e6, 1e6, 1e6)))
    }

    @Test
    fun `bounds reject points outside the region`() {
        val arena =
            arena("bounded") { bounds(GameRegion.column(GamePoint(0.0, 64.0, 0.0), 50.0)) }

        assertTrue(arena.isInside(GamePoint(49.0, 200.0, -49.0)))
        assertFalse(arena.isInside(GamePoint(51.0, 64.0, 0.0)))
    }

    @Test
    fun `attributes carry game-specific settings`() {
        val arena = arena("settings") { attribute(respawnSeconds, 5) }

        assertEquals(5, arena.attributes[respawnSeconds])
    }

    @Test
    fun `display name defaults to the id`() {
        assertEquals("bw-flare", arena("bw-flare") {}.displayName)
        assertEquals("Flare", arena("bw-flare") { displayName("Flare") }.displayName)
    }

    @Test
    fun `the built arena does not change when the builder is reused`() {
        val builder = ArenaBuilder("snapshot").point("chest", GamePoint(0.0, 0.0, 0.0))
        val first = builder.build()

        builder.point("chest", GamePoint(1.0, 0.0, 0.0))

        assertEquals(1, first.points("chest").size)
        assertEquals(2, builder.build().points("chest").size)
    }
}
