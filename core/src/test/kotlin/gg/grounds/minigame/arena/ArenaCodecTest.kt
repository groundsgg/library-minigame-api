package gg.grounds.minigame.arena

import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.geometry.GameRegion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArenaCodecTest {

    @Test
    fun `decodes the documented shape`() {
        val arena =
            ArenaCodec.decode(
                "flare",
                mapOf(
                    "displayName" to "Flare",
                    "world" to "bw-4-2-flare",
                    "bounds" to
                        mapOf("type" to "column", "center" to "0;64;0", "radius" to 100),
                    "groups" to
                        mapOf(
                            "team:red" to listOf("10.5;64;10.5;90;0"),
                            "generator:gold" to listOf("20;64;20", "-20;64;-20"),
                        ),
                ),
            )

        assertEquals("flare", arena.id)
        assertEquals("Flare", arena.displayName)
        assertEquals("bw-4-2-flare", arena.worldId)
        assertEquals(listOf(GamePoint(10.5, 64.0, 10.5, 90f, 0f)), arena.teamSpawns("red"))
        assertEquals(2, arena.points("generator:gold").size)
        assertTrue(arena.isInside(GamePoint(99.0, 5.0, 0.0)))
        assertFalse(arena.isInside(GamePoint(101.0, 64.0, 0.0)))
    }

    @Test
    fun `display name defaults to the id`() {
        assertEquals("flare", ArenaCodec.decode("flare", emptyMap()).displayName)
    }

    @Test
    fun `an empty document yields an unbounded arena with no groups`() {
        val arena = ArenaCodec.decode("empty", emptyMap())

        assertEquals(GameRegion.UNBOUNDED, arena.bounds)
        assertTrue(arena.groups().isEmpty())
    }

    @Test
    fun `all three point forms parse to the same point`() {
        val expected = GamePoint(1.5, 64.0, -2.5, 90f, 45f)

        assertEquals(expected, ArenaCodec.decodePoint("1.5;64;-2.5;90;45", "p"))
        assertEquals(expected, ArenaCodec.decodePoint(listOf(1.5, 64, -2.5, 90, 45), "p"))
        assertEquals(
            expected,
            ArenaCodec.decodePoint(
                mapOf("x" to 1.5, "y" to 64, "z" to -2.5, "yaw" to 90, "pitch" to 45),
                "p",
            ),
        )
    }

    @Test
    fun `facing is optional in every form`() {
        val expected = GamePoint(1.0, 2.0, 3.0)

        assertEquals(expected, ArenaCodec.decodePoint("1;2;3", "p"))
        assertEquals(expected, ArenaCodec.decodePoint(listOf(1, 2, 3), "p"))
        assertEquals(expected, ArenaCodec.decodePoint(mapOf("x" to 1, "y" to 2, "z" to 3), "p"))
    }

    @Test
    fun `a group may be written without the surrounding list`() {
        val arena = ArenaCodec.decode("x", mapOf("groups" to mapOf("shop" to "1;2;3")))

        assertEquals(listOf(GamePoint(1.0, 2.0, 3.0)), arena.points("shop"))
    }

    @Test
    fun `a box bound parses`() {
        val arena =
            ArenaCodec.decode(
                "x",
                mapOf(
                    "bounds" to
                        mapOf("type" to "box", "min" to "0;0;0", "max" to "10;10;10")
                ),
            )

        assertTrue(arena.isInside(GamePoint(5.0, 5.0, 5.0)))
        assertFalse(arena.isInside(GamePoint(5.0, 11.0, 5.0)))
    }

    @Test
    fun `errors name the path into the document`() {
        val failure =
            assertFailsWith<ArenaFormatException> {
                ArenaCodec.decode(
                    "x",
                    mapOf("groups" to mapOf("team:red" to listOf("1;2;3", "nonsense"))),
                )
            }

        assertEquals("groups.team:red[1]", failure.path)
        assertTrue(failure.message!!.contains("groups.team:red[1]"))
    }

    @Test
    fun `a non-numeric coordinate is rejected`() {
        val failure =
            assertFailsWith<ArenaFormatException> { ArenaCodec.decodePoint("a;b;c", "p") }

        assertTrue(failure.message!!.contains("not a number"))
    }

    @Test
    fun `an unknown bounds type is rejected`() {
        assertFailsWith<ArenaFormatException> {
            ArenaCodec.decode("x", mapOf("bounds" to mapOf("type" to "sphere")))
        }
    }

    @Test
    fun `encode round-trips through decode`() {
        val original =
            arena("flare") {
                displayName("Flare")
                world("bw-4-2-flare")
                bounds(GameRegion.column(GamePoint(0.0, 0.0, 0.0), 100.0))
                teamSpawn("red", GamePoint(10.5, 64.0, 10.5, 90f, 0f))
                points(
                    "generator:gold",
                    listOf(GamePoint(20.0, 64.0, 20.0), GamePoint(-20.0, 64.0, -20.0)),
                )
            }

        val restored = ArenaCodec.decode(original.id, ArenaCodec.encode(original))

        assertEquals(original.displayName, restored.displayName)
        assertEquals(original.worldId, restored.worldId)
        assertEquals(original.bounds, restored.bounds)
        assertEquals(original.groups(), restored.groups())
        for (group in original.groups()) {
            assertEquals(original.points(group), restored.points(group), group)
        }
    }

    @Test
    fun `a box round-trips as a box`() {
        val original =
            arena("boxed") {
                bounds(GameRegion.box(GamePoint(0.0, 0.0, 0.0), GamePoint(10.0, 20.0, 30.0)))
            }

        val restored = ArenaCodec.decode("boxed", ArenaCodec.encode(original))

        assertEquals(original.bounds, restored.bounds)
    }

    @Test
    fun `unbounded arenas write no bounds key`() {
        assertFalse(ArenaCodec.encode(arena("open") {}).containsKey("bounds"))
    }

    @Test
    fun `encode omits facing when there is none`() {
        assertEquals("1.0;2.0;3.0", ArenaCodec.encodePoint(GamePoint(1.0, 2.0, 3.0)))
        assertEquals(
            "1.0;2.0;3.0;90.0;45.0",
            ArenaCodec.encodePoint(GamePoint(1.0, 2.0, 3.0, 90f, 45f)),
        )
    }
}
