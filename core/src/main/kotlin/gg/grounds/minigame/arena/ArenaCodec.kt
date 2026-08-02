package gg.grounds.minigame.arena

import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.geometry.GameRegion

/**
 * Reads and writes arenas as plain maps and lists.
 *
 * The core module has no configuration-format dependency, and this keeps it that way: the
 * codec speaks `Map<String, Any?>`, which every config library already produces. Bukkit's
 * `YamlConfiguration.getValues(true)`, a Jackson or kotlinx tree, a TOML parser and a JSON
 * document all hand over the same shape.
 *
 * ```kotlin
 * val data = YamlConfiguration.loadConfiguration(file).getValues(true)
 * val arena = ArenaCodec.decode("bw-4-2-flare", data)
 * ```
 *
 * ## Document shape
 *
 * ```yaml
 * displayName: Flare          # optional, defaults to the id
 * world: bw-4-2-flare         # optional
 * bounds:                     # optional, defaults to unbounded
 *   type: column              # or "box"
 *   center: "0;64;0"          # column only
 *   radius: 100               # column only
 *   min: "-50;0;-50"          # box only
 *   max: "50;128;50"          # box only
 * groups:
 *   team:red:
 *     - "10.5;64;10.5;90;0"
 *   objective:red:
 *     - "12;64;10"
 *   generator:gold:
 *     - "20;64;20"
 *     - "-20;64;-20"
 * ```
 *
 * ## Point forms
 *
 * A point may be written three ways, so an existing map file usually needs no rewriting:
 *
 * | form | example |
 * |---|---|
 * | string | `"10.5;64;10.5"` or `"10.5;64;10.5;90;0"` |
 * | list | `[10.5, 64, 10.5]` or `[10.5, 64, 10.5, 90, 0]` |
 * | map | `{x: 10.5, y: 64, z: 10.5, yaw: 90, pitch: 0}` |
 *
 * [encode] always emits the string form, which is the compact one an in-game setup command
 * can write back.
 *
 * ## What is not covered
 *
 * [Arena.attributes] is deliberately absent from both directions. `AttributeKey` is
 * identity-compared and carries a static type, neither of which survives a round trip
 * through a document — a decoded key would be a different key. Games set attributes on the
 * arena after decoding it.
 */
object ArenaCodec {

    /**
     * Builds an [Arena] with [id] from [data].
     *
     * @throws ArenaFormatException if a value is missing or malformed, naming its path
     */
    fun decode(id: String, data: Map<String, Any?>): Arena {
        val builder = ArenaBuilder(id)

        (data["displayName"] as? String)?.let { builder.displayName(it) }
        (data["world"] as? String)?.let { builder.world(it) }

        data["bounds"]?.let { builder.bounds(decodeBounds(it, "bounds")) }

        val groups = data["groups"]
        if (groups != null) {
            val map =
                groups as? Map<*, *>
                    ?: throw ArenaFormatException("groups", "expected a map of group name to points")
            for ((rawName, rawPoints) in map) {
                val name =
                    rawName as? String
                        ?: throw ArenaFormatException("groups", "group names must be strings")
                builder.points(name, decodePoints(rawPoints, "groups.$name"))
            }
        }

        return builder.build()
    }

    /**
     * Renders [arena] back to a map suitable for a config writer.
     *
     * Round-trips through [decode] except for attributes, which the codec does not carry.
     */
    fun encode(arena: Arena): Map<String, Any?> {
        val out = linkedMapOf<String, Any?>()
        out["displayName"] = arena.displayName
        arena.worldId?.let { out["world"] = it }
        if (arena.bounds != GameRegion.UNBOUNDED) {
            out["bounds"] = encodeBounds(arena.bounds)
        }
        out["groups"] =
            arena.groups().sorted().associateWith { group ->
                arena.points(group).map { encodePoint(it) }
            }
        return out
    }

    /** Parses a single point in any of the three accepted forms. */
    fun decodePoint(value: Any?, path: String): GamePoint =
        when (value) {
            is String -> decodePointString(value, path)
            is List<*> -> decodePointList(value, path)
            is Map<*, *> -> decodePointMap(value, path)
            null -> throw ArenaFormatException(path, "point is missing")
            else ->
                throw ArenaFormatException(
                    path,
                    "expected a point as a string, list or map, got ${value::class.simpleName}",
                )
        }

    /** Renders a point as `x;y;z` or, when it faces somewhere, `x;y;z;yaw;pitch`. */
    fun encodePoint(point: GamePoint): String =
        if (point.yaw == 0f && point.pitch == 0f) {
            "${point.x};${point.y};${point.z}"
        } else {
            "${point.x};${point.y};${point.z};${point.yaw};${point.pitch}"
        }

    private fun decodePoints(value: Any?, path: String): List<GamePoint> {
        // A group with a single point may be written without the list, because that is how
        // people write it and rejecting it teaches nothing.
        if (value !is List<*>) return listOf(decodePoint(value, path))
        return value.mapIndexed { index, entry -> decodePoint(entry, "$path[$index]") }
    }

    private fun decodePointString(value: String, path: String): GamePoint {
        val parts = value.split(';')
        if (parts.size != 3 && parts.size != 5) {
            throw ArenaFormatException(
                path,
                "expected \"x;y;z\" or \"x;y;z;yaw;pitch\", got \"$value\"",
            )
        }
        return GamePoint(
            x = parts[0].toDoubleAt(path),
            y = parts[1].toDoubleAt(path),
            z = parts[2].toDoubleAt(path),
            yaw = if (parts.size == 5) parts[3].toFloatAt(path) else 0f,
            pitch = if (parts.size == 5) parts[4].toFloatAt(path) else 0f,
        )
    }

    private fun decodePointList(value: List<*>, path: String): GamePoint {
        if (value.size != 3 && value.size != 5) {
            throw ArenaFormatException(
                path,
                "expected [x, y, z] or [x, y, z, yaw, pitch], got ${value.size} elements",
            )
        }
        return GamePoint(
            x = value[0].toDoubleAt(path),
            y = value[1].toDoubleAt(path),
            z = value[2].toDoubleAt(path),
            yaw = if (value.size == 5) value[3].toFloatAt(path) else 0f,
            pitch = if (value.size == 5) value[4].toFloatAt(path) else 0f,
        )
    }

    private fun decodePointMap(value: Map<*, *>, path: String): GamePoint =
        GamePoint(
            x = value["x"].toDoubleAt("$path.x"),
            y = value["y"].toDoubleAt("$path.y"),
            z = value["z"].toDoubleAt("$path.z"),
            yaw = value["yaw"]?.toFloatAt("$path.yaw") ?: 0f,
            pitch = value["pitch"]?.toFloatAt("$path.pitch") ?: 0f,
        )

    private fun decodeBounds(value: Any?, path: String): GameRegion {
        val map =
            value as? Map<*, *>
                ?: throw ArenaFormatException(path, "expected a map with a \"type\" of column or box")
        return when (val type = map["type"] as? String) {
            "column" ->
                GameRegion.column(
                    center = decodePoint(map["center"], "$path.center"),
                    radius = map["radius"].toDoubleAt("$path.radius"),
                )
            "box" ->
                GameRegion.box(
                    decodePoint(map["min"], "$path.min"),
                    decodePoint(map["max"], "$path.max"),
                )
            null -> throw ArenaFormatException(path, "missing \"type\"")
            else -> throw ArenaFormatException(path, "unknown type \"$type\", expected column or box")
        }
    }

    private fun encodeBounds(region: GameRegion): Map<String, Any?> =
        if (region.minY == Double.NEGATIVE_INFINITY && region.maxY == Double.POSITIVE_INFINITY) {
            val center = region.center()
            linkedMapOf(
                "type" to "column",
                "center" to encodePoint(GamePoint(center.x, 0.0, center.z)),
                "radius" to (region.maxX - region.minX) / 2.0,
            )
        } else {
            linkedMapOf(
                "type" to "box",
                "min" to encodePoint(GamePoint(region.minX, region.minY, region.minZ)),
                "max" to encodePoint(GamePoint(region.maxX, region.maxY, region.maxZ)),
            )
        }

    private fun Any?.toDoubleAt(path: String): Double =
        when (this) {
            is Number -> toDouble()
            is String -> toDoubleOrNull() ?: throw ArenaFormatException(path, "\"$this\" is not a number")
            null -> throw ArenaFormatException(path, "value is missing")
            else -> throw ArenaFormatException(path, "expected a number, got ${this::class.simpleName}")
        }

    private fun Any?.toFloatAt(path: String): Float = toDoubleAt(path).toFloat()
}
