package gg.grounds.minigame.minestom

import gg.grounds.minigame.ui.Sidebar
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import net.kyori.adventure.text.Component
import net.minestom.server.entity.Player
import net.minestom.server.scoreboard.Sidebar as MinestomNativeSidebar

/**
 * [Sidebar] on Minestom, wrapping the engine's own `net.minestom.server.scoreboard.Sidebar`.
 *
 * Minestom already solves the hard part — it manages the objective, the teams and the packets. What
 * it does not give you is the index-addressed line model games actually write against: its lines
 * are identified by an opaque string id and ordered by an arbitrary score. This maps our "line 0 is
 * the top line" contract onto that.
 *
 * The line cap matches the Paper implementation so a game cannot render on one engine and silently
 * truncate on the other.
 *
 * @param playerLookup resolves a UUID to an online player, needed because Minestom's sidebar takes
 *   `Player` instances while the API addresses viewers by id
 * @param initialTitle the heading shown above the lines
 */
class MinestomSidebar(
    private val playerLookup: (UUID) -> Player?,
    initialTitle: Component = Component.empty(),
) : Sidebar {
    internal val native = MinestomNativeSidebar(initialTitle)
    private val contents = ConcurrentHashMap<Int, Component>()
    private val viewers = ConcurrentHashMap.newKeySet<UUID>()
    private var closed = false

    override var title: Component = initialTitle
        set(value) {
            field = value
            if (!closed) native.setTitle(value)
        }

    override fun lines(): List<Int> = contents.keys.sorted()

    override fun line(index: Int): Component? = contents[index]

    override fun setLine(index: Int, text: Component) {
        require(index >= 0) { "line index must not be negative, was $index" }
        require(index < MAX_LINES) { "sidebar holds at most $MAX_LINES lines, got index $index" }
        if (closed) return

        val id = lineId(index)
        if (contents.put(index, text) == null) {
            // Higher score sorts higher, so index 0 must score most. blank(): vanilla otherwise
            // paints each score as a red number down the right-hand edge.
            native.createLine(
                MinestomNativeSidebar.ScoreboardLine(
                    id,
                    text,
                    MAX_LINES - index,
                    MinestomNativeSidebar.NumberFormat.blank(),
                )
            )
        } else {
            native.updateLineContent(id, text)
        }
    }

    override fun setLines(lines: List<Component>) {
        clearLines()
        lines.forEachIndexed { index, text -> setLine(index, text) }
    }

    override fun removeLine(index: Int) {
        if (closed || contents.remove(index) == null) return
        native.removeLine(lineId(index))
    }

    override fun clearLines() {
        contents.keys.toList().forEach { removeLine(it) }
    }

    override fun show(playerId: UUID) {
        if (closed) return
        viewers.add(playerId)
        playerLookup(playerId)?.let { native.addViewer(it) }
    }

    override fun hide(playerId: UUID) {
        viewers.remove(playerId)
        playerLookup(playerId)?.let { native.removeViewer(it) }
    }

    override fun viewers(): Set<UUID> = viewers.toSet()

    override fun close() {
        if (closed) return
        viewers.toList().forEach { hide(it) }
        clearLines()
        closed = true
    }

    private fun lineId(index: Int): String = "mgl-$index"

    companion object {
        /** Most lines a sidebar can hold, matching the Paper implementation. */
        const val MAX_LINES: Int = 15
    }
}
