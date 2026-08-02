package gg.grounds.minigame.arena

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.geometry.GameRegion

/**
 * The authored layout of a playable map: where things are, independent of what they mean.
 *
 * An arena is deliberately not a list of game-specific fields. It has no `bedLocation`, no
 * `chestSpawns`, no `flagPost` — it has **named point groups**, and each game decides what
 * the names mean:
 *
 * | game | groups it reads |
 * |---|---|
 * | bed-defence | `team:red`, `objective:red`, `generator:gold`, `shop` |
 * | sky island | `team:red`, `chest:mid`, `chest:island` |
 * | capture the flag | `team:red`, `flag:red`, `capture:red` |
 *
 * That is the whole reason one arena format can serve every mode: adding a game never
 * means adding a field here. Two conventions keep the names navigable — `team:<teamId>`
 * for player spawns (see [teamSpawns]) and `<kind>:<variant>` for everything else — but
 * neither is enforced.
 *
 * Arenas are immutable once built. Per-round mutable state belongs on the objects that
 * own it: the team, the session, the generator.
 *
 * @see ArenaBuilder
 * @see SimpleArena
 */
interface Arena {
    /** Stable identifier, unique within the map pool (e.g. `"bw-4-2-flare"`). */
    val id: String

    /** Name shown to players (e.g. `"Flare"`). */
    val displayName: String

    /**
     * Identifier of the world or instance this arena's coordinates refer to, if the game
     * needs one to resolve them. Null when the host decides — most minigame servers load
     * exactly one world per round and do not care what it is called.
     */
    val worldId: String?

    /**
     * The region players may build and fight in.
     *
     * Defaults to [GameRegion.UNBOUNDED], which is the honest answer for arenas that never
     * declared a limit — everything is in bounds, so a boundary check is a no-op rather
     * than a silent rejection.
     */
    val bounds: GameRegion

    /** Game-specific settings authored alongside the layout. */
    val attributes: AttributeHolder

    /** Every group name this arena defines. */
    fun groups(): Set<String>

    /**
     * Returns the points in [group], or an empty list if the group was never defined.
     *
     * Order is as authored — meaningful for anything where the first point is special,
     * such as a per-player spawn ring.
     */
    fun points(group: String): List<GamePoint>

    /**
     * Returns the first point in [group], or null if the group is empty or undefined.
     *
     * The common case: a group with exactly one point, such as a single shop location.
     */
    fun point(group: String): GamePoint? = points(group).firstOrNull()

    /**
     * Returns the spawn points for [teamId], by the `team:<teamId>` naming convention.
     *
     * Empty for a team the arena does not place — which is exactly how an arena built for
     * four teams reports that it cannot host eight.
     */
    fun teamSpawns(teamId: String): List<GamePoint> = points(teamSpawnGroup(teamId))

    /** Returns true if [point] lies within [bounds]. */
    fun isInside(point: GamePoint): Boolean = point in bounds

    companion object {
        /** The group name holding spawn points for [teamId]. */
        fun teamSpawnGroup(teamId: String): String = "team:$teamId"
    }
}
