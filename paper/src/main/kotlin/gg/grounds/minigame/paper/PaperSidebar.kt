package gg.grounds.minigame.paper

import gg.grounds.minigame.ui.Sidebar
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.scoreboard.Criteria
import org.bukkit.scoreboard.DisplaySlot
import org.bukkit.scoreboard.Objective
import org.bukkit.scoreboard.Scoreboard

/**
 * [Sidebar] on Paper, built on a private Bukkit scoreboard.
 *
 * Bukkit models a sidebar as scored *entries*, which brings two problems this class hides: entries
 * must be unique (two lines reading "0 kills" collapse into one) and changing one means removing
 * and re-adding it, which flickers.
 *
 * The fix is the standard one: each line owns an invisible, unique entry — a colour code pair,
 * rendering as nothing — and the text lives in that entry's team prefix. Updating a line then
 * rewrites a prefix, which the client applies in place. Lines may repeat, and they do not flicker.
 *
 * That caps the sidebar at [MAX_LINES] lines, since there are only sixteen colour codes to build
 * unique entries from. Vanilla clients only render fifteen anyway.
 *
 * Viewers get this scoreboard assigned; [hide] and [close] put them back on the server's main
 * scoreboard.
 *
 * @param objectiveName scoreboard objective name; only visible to commands and other plugins, but
 *   must be unique among concurrently open sidebars on the same server
 * @param initialTitle the heading shown above the lines
 */
class PaperSidebar(
    objectiveName: String = "mg-sidebar",
    initialTitle: Component = Component.empty(),
) : Sidebar {
    private val scoreboard: Scoreboard = Bukkit.getScoreboardManager().newScoreboard
    private val objective: Objective =
        scoreboard.registerNewObjective(objectiveName, Criteria.DUMMY, initialTitle).apply {
            displaySlot = DisplaySlot.SIDEBAR
        }

    private val contents = ConcurrentHashMap<Int, Component>()
    private val viewers = ConcurrentHashMap.newKeySet<UUID>()
    private var closed = false

    override var title: Component = initialTitle
        set(value) {
            field = value
            if (!closed) objective.displayName(value)
        }

    override fun lines(): List<Int> = contents.keys.sorted()

    override fun line(index: Int): Component? = contents[index]

    override fun setLine(index: Int, text: Component) {
        require(index >= 0) { "line index must not be negative, was $index" }
        require(index < MAX_LINES) { "sidebar holds at most $MAX_LINES lines, got index $index" }
        if (closed) return

        contents[index] = text
        val entry = entryFor(index)
        val team =
            scoreboard.getTeam(teamName(index)) ?: scoreboard.registerNewTeam(teamName(index))
        if (!team.hasEntry(entry)) team.addEntry(entry)
        team.prefix(text)
        // Higher score sorts higher, so index 0 must score most.
        objective.getScore(entry).score = MAX_LINES - index
    }

    override fun setLines(lines: List<Component>) {
        clearLines()
        lines.forEachIndexed { index, text -> setLine(index, text) }
    }

    override fun removeLine(index: Int) {
        if (closed || contents.remove(index) == null) return
        scoreboard.resetScores(entryFor(index))
        scoreboard.getTeam(teamName(index))?.unregister()
    }

    override fun clearLines() {
        contents.keys.toList().forEach { removeLine(it) }
    }

    override fun show(playerId: UUID) {
        if (closed) return
        viewers.add(playerId)
        Bukkit.getPlayer(playerId)?.scoreboard = scoreboard
    }

    override fun hide(playerId: UUID) {
        viewers.remove(playerId)
        Bukkit.getPlayer(playerId)?.scoreboard = Bukkit.getScoreboardManager().mainScoreboard
    }

    override fun viewers(): Set<UUID> = viewers.toSet()

    override fun close() {
        if (closed) return
        viewers.toList().forEach { hide(it) }
        clearLines()
        objective.unregister()
        closed = true
    }

    /** The invisible, unique entry string standing in for line [index]. */
    private fun entryFor(index: Int): String = "§${Integer.toHexString(index)}§r"

    private fun teamName(index: Int): String = "mgl-$index"

    companion object {
        /**
         * Most lines a sidebar can hold.
         *
         * Bounded by the sixteen legacy colour codes available to build unique invisible entries
         * from; vanilla clients render fifteen.
         */
        const val MAX_LINES: Int = 15
    }
}
