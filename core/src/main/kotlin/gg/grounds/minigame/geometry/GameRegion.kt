package gg.grounds.minigame.geometry

/**
 * An axis-aligned box, used for arena bounds, no-build zones and objective areas.
 *
 * Construct through [box] or [column] rather than the constructor — they normalise the
 * corners, so a region built from two arbitrary clicks behaves the same as one authored
 * min-first.
 *
 * A [column] has infinite vertical extent, which is how most arena boundaries actually
 * behave: the limit is how far out you may build, not how high.
 *
 * @property minX lower X bound, inclusive
 * @property minY lower Y bound, inclusive
 * @property minZ lower Z bound, inclusive
 * @property maxX upper X bound, inclusive
 * @property maxY upper Y bound, inclusive
 * @property maxZ upper Z bound, inclusive
 */
data class GameRegion(
    val minX: Double,
    val minY: Double,
    val minZ: Double,
    val maxX: Double,
    val maxY: Double,
    val maxZ: Double,
) {
    /** Returns true if [point] lies inside this region, bounds inclusive. */
    operator fun contains(point: GamePoint): Boolean =
        point.x in minX..maxX && point.y in minY..maxY && point.z in minZ..maxZ

    /** Returns a copy grown by [amount] on every axis. Negative values shrink it. */
    fun expand(amount: Double): GameRegion =
        GameRegion(
            minX - amount,
            minY - amount,
            minZ - amount,
            maxX + amount,
            maxY + amount,
            maxZ + amount,
        )

    /** The point at the centre of this region, with no facing. */
    fun center(): GamePoint =
        GamePoint((minX + maxX) / 2.0, (minY + maxY) / 2.0, (minZ + maxZ) / 2.0)

    companion object {
        /** A region containing every point. The default when an arena declares no bounds. */
        val UNBOUNDED: GameRegion =
            GameRegion(
                Double.NEGATIVE_INFINITY,
                Double.NEGATIVE_INFINITY,
                Double.NEGATIVE_INFINITY,
                Double.POSITIVE_INFINITY,
                Double.POSITIVE_INFINITY,
                Double.POSITIVE_INFINITY,
            )

        /** Builds a region spanning the two corners, in any order. */
        fun box(a: GamePoint, b: GamePoint): GameRegion =
            GameRegion(
                minOf(a.x, b.x),
                minOf(a.y, b.y),
                minOf(a.z, b.z),
                maxOf(a.x, b.x),
                maxOf(a.y, b.y),
                maxOf(a.z, b.z),
            )

        /**
         * Builds a square column of half-width [radius] around [center], unbounded in Y.
         *
         * This is the common "you may not build more than N blocks from the middle" arena
         * boundary.
         */
        fun column(center: GamePoint, radius: Double): GameRegion =
            GameRegion(
                center.x - radius,
                Double.NEGATIVE_INFINITY,
                center.z - radius,
                center.x + radius,
                Double.POSITIVE_INFINITY,
                center.z + radius,
            )
    }
}
