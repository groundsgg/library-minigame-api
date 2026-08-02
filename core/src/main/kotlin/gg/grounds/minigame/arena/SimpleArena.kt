package gg.grounds.minigame.arena

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.attribute.SimpleAttributes
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.geometry.GameRegion

/**
 * Immutable [Arena] built from a fixed set of point groups.
 *
 * Build one with [ArenaBuilder] rather than calling this constructor — the builder is what
 * a config loader targets, and it defensively copies.
 */
class SimpleArena(
    override val id: String,
    override val displayName: String,
    override val worldId: String?,
    override val bounds: GameRegion,
    private val pointGroups: Map<String, List<GamePoint>>,
    override val attributes: AttributeHolder = SimpleAttributes(),
) : Arena {
    override fun groups(): Set<String> = pointGroups.keys

    override fun points(group: String): List<GamePoint> = pointGroups[group] ?: emptyList()

    override fun toString(): String =
        "SimpleArena(id=$id, groups=${pointGroups.keys.sorted()}, bounds=$bounds)"
}
