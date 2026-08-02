package gg.grounds.minigame.ui

import java.util.UUID
import net.kyori.adventure.text.Component

/**
 * The scoreboard panel down the right-hand side of the screen.
 *
 * Every mode wants one and neither engine offers a comfortable API for it — Bukkit makes
 * you model lines as scoreboard *entries* with numeric scores and unique text, Minestom has
 * its own `Sidebar` with different rules. This interface hides both behind the thing games
 * actually mean: a title and a list of lines, indexed from the top.
 *
 * Lines are addressed by index, and an index that was never set simply does not render, so
 * a game can write line 0 and line 4 and leave a gap.
 *
 * Implementations are per-match, not per-player: [show] decides who sees it. Content is
 * shared by all viewers — for per-player content, create one sidebar per player.
 */
interface Sidebar {
    /** The heading above the lines. */
    var title: Component

    /** Every line index currently set, ascending. */
    fun lines(): List<Int>

    /** Returns the content of line [index], or null if unset. */
    fun line(index: Int): Component?

    /**
     * Sets line [index] to [text], where 0 is the topmost line.
     *
     * @throws IllegalArgumentException if [index] is negative
     */
    fun setLine(index: Int, text: Component)

    /** Replaces every line with [lines], top to bottom. */
    fun setLines(lines: List<Component>)

    /** Clears line [index]. Later lines keep their indices; a gap appears. */
    fun removeLine(index: Int)

    /** Clears every line, keeping the title and the viewers. */
    fun clearLines()

    /** Shows the sidebar to [playerId]. */
    fun show(playerId: UUID)

    /** Hides the sidebar from [playerId]. */
    fun hide(playerId: UUID)

    /** Everyone currently seeing this sidebar. */
    fun viewers(): Set<UUID>

    /** Hides the sidebar from everyone and releases any engine resources it holds. */
    fun close()
}
