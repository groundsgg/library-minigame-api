package gg.grounds.minigame.geometry

import kotlin.math.floor
import kotlin.math.sqrt

/**
 * An engine-independent point in a world, with optional facing.
 *
 * The core module deliberately knows nothing about `org.bukkit.Location` or
 * `net.minestom.server.coordinate.Pos` — arenas, spawns and generators are expressed in
 * this type, and each engine binding converts at its own boundary. That is what lets one
 * arena definition drive both a Paper and a Minestom server.
 *
 * @property x world X coordinate
 * @property y world Y coordinate
 * @property z world Z coordinate
 * @property yaw horizontal facing in degrees; 0 unless the point is somewhere a player is
 *   placed, such as a team spawn
 * @property pitch vertical facing in degrees
 */
data class GamePoint(
    val x: Double,
    val y: Double,
    val z: Double,
    val yaw: Float = 0f,
    val pitch: Float = 0f,
) {
    /** The block X coordinate containing this point. */
    val blockX: Int
        get() = floor(x).toInt()

    /** The block Y coordinate containing this point. */
    val blockY: Int
        get() = floor(y).toInt()

    /** The block Z coordinate containing this point. */
    val blockZ: Int
        get() = floor(z).toInt()

    /** Returns a copy offset by the given deltas, keeping [yaw] and [pitch]. */
    fun offset(dx: Double = 0.0, dy: Double = 0.0, dz: Double = 0.0): GamePoint =
        copy(x = x + dx, y = y + dy, z = z + dz)

    /**
     * Returns a copy snapped to the centre of the block containing it.
     *
     * Useful for anything placed *at* a block rather than *by* a player — generators,
     * markers, holograms — so an arena authored by clicking a block does not spawn items
     * in a corner.
     */
    fun centered(): GamePoint =
        copy(x = blockX + 0.5, y = blockY.toDouble(), z = blockZ + 0.5)

    /** Returns true if this point and [other] denote the same block. */
    fun isSameBlock(other: GamePoint): Boolean =
        blockX == other.blockX && blockY == other.blockY && blockZ == other.blockZ

    /** Squared distance to [other]. Prefer this over [distanceTo] when only comparing. */
    fun distanceSquaredTo(other: GamePoint): Double {
        val dx = x - other.x
        val dy = y - other.y
        val dz = z - other.z
        return dx * dx + dy * dy + dz * dz
    }

    /** Euclidean distance to [other]. */
    fun distanceTo(other: GamePoint): Double = sqrt(distanceSquaredTo(other))
}
