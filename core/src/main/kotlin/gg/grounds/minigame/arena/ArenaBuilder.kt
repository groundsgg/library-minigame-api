package gg.grounds.minigame.arena

import gg.grounds.minigame.attribute.AttributeKey
import gg.grounds.minigame.attribute.SimpleAttributes
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.geometry.GameRegion

/**
 * Builds an [Arena].
 *
 * The core module has no configuration-format dependency on purpose — YAML, JSON, a
 * database row and an in-game setup command are all legitimate sources, and each project
 * already has a parser it likes. This builder is the single target they all write to:
 *
 * ```kotlin
 * val arena = arena("bw-4-2-flare") {
 *     displayName("Flare")
 *     bounds(GameRegion.column(center, radius = 100.0))
 *     teamSpawn("red", GamePoint(10.5, 64.0, 10.5, yaw = 90f))
 *     point("objective:red", GamePoint(12.0, 64.0, 10.0))
 *     points("generator:gold", goldPoints)
 * }
 * ```
 *
 * Repeated calls for the same group append, so a loader can stream points in without
 * collecting them first.
 *
 * @param id stable arena identifier
 */
class ArenaBuilder(private val id: String) {
    private var displayName: String = id
    private var worldId: String? = null
    private var bounds: GameRegion = GameRegion.UNBOUNDED
    private val pointGroups = linkedMapOf<String, MutableList<GamePoint>>()
    private val attributes = SimpleAttributes()

    /** Sets the name shown to players. Defaults to the arena id. */
    fun displayName(name: String): ArenaBuilder = apply { displayName = name }

    /** Sets the world or instance identifier the coordinates refer to. */
    fun world(id: String?): ArenaBuilder = apply { worldId = id }

    /** Sets the buildable region. Defaults to [GameRegion.UNBOUNDED]. */
    fun bounds(region: GameRegion): ArenaBuilder = apply { bounds = region }

    /** Appends one point to [group]. */
    fun point(group: String, point: GamePoint): ArenaBuilder = apply {
        pointGroups.getOrPut(group) { mutableListOf() }.add(point)
    }

    /** Appends every point in [points] to [group], preserving order. */
    fun points(group: String, points: Iterable<GamePoint>): ArenaBuilder = apply {
        pointGroups.getOrPut(group) { mutableListOf() }.addAll(points)
    }

    /** Appends a spawn point for [teamId], using the `team:<teamId>` convention. */
    fun teamSpawn(teamId: String, point: GamePoint): ArenaBuilder =
        point(Arena.teamSpawnGroup(teamId), point)

    /** Stores a game-specific setting on the arena. */
    fun <T : Any> attribute(key: AttributeKey<T>, value: T): ArenaBuilder = apply {
        attributes[key] = value
    }

    /** Builds the arena. The builder may be reused and extended afterwards. */
    fun build(): Arena =
        SimpleArena(
            id = id,
            displayName = displayName,
            worldId = worldId,
            bounds = bounds,
            pointGroups = pointGroups.mapValues { (_, points) -> points.toList() },
            attributes = attributes,
        )
}

/** Builds an [Arena] with [id], configured by [block]. */
fun arena(id: String, block: ArenaBuilder.() -> Unit): Arena =
    ArenaBuilder(id).apply(block).build()
