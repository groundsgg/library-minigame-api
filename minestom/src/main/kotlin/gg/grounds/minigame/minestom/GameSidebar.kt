package gg.grounds.minigame.minestom

import java.util.Locale
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.minestom.server.entity.Player
import net.minestom.server.scoreboard.Sidebar

/** The accepted Grounds frame with compact, game-owned information instead of lobby sections. */
class GameSidebar
internal constructor(
    private val title: Component,
    private val icon: GameSidebarIcon,
    private val fontReady: () -> Boolean,
    private val locale: () -> Locale = { Locale.ENGLISH },
) : AutoCloseable {
    internal val native = Sidebar(Component.text("Grounds"))
    private var viewer: Player? = null
    private var attached = false
    private var visibilityObserver: AutoCloseable? = null
    private var localeObserver: AutoCloseable? = null
    private var localeChanged: Runnable? = null
    private var closed = false
    private var rows = emptyList<GameSidebarRow>()
    private var shown = emptyList<Component>()

    var timer: Component? = null
        @Synchronized
        set(value) {
            field = value
            refresh()
        }

    var matchId: String? = null
        @Synchronized
        set(value) {
            field = value?.trim()?.takeIf(String::isNotEmpty)
            refresh()
        }

    @Synchronized
    fun setRows(value: List<GameSidebarRow>) {
        if (closed) return
        require(value.size <= MAX_ROWS) { "Game sidebar holds at most $MAX_ROWS information rows" }
        rows = value.toList()
        refresh()
    }

    /**
     * Rebuild game-owned literal labels from their translations when the effective locale changes.
     */
    @Synchronized
    fun onLocaleChange(redraw: Runnable) {
        if (!closed) localeChanged = redraw
    }

    @Synchronized
    private fun refreshLocale() {
        if (closed) return
        localeChanged?.run()
        refresh()
    }

    @Synchronized
    fun refresh() {
        if (closed) return
        observeVisibility()
        val ready = fontReady()
        val body = mutableListOf(GameSidebarRow(icon, title, timer))
        if (rows.isNotEmpty() && rows.size < MAX_ROWS)
            body += GameSidebarRow(icon, Component.empty())
        body += rows
        val hasMatch = matchId != null
        val base = if (ready) maxOf(6, body.size + 3) else 14
        val count = base + if (hasMatch) 1 else 0
        val footer = count - 1
        val content =
            MutableList<Component>(count) {
                if (ready) SidebarFontLayout.space(SidebarFontLayout.WIDTH) else Component.empty()
            }
        native.setTitle(
            if (ready) SidebarFontLayout.header(Component.empty())
            else Component.text("Grounds", GroundsSidebar.GOLD)
        )
        if (ready) {
            content[0] = SidebarFontLayout.separator()
            content[base - 2] = SidebarFontLayout.separator(bottom = true)
        } else content[0] = Component.text(" ".repeat(SidebarFontLayout.FALLBACK_WIDTH / 4))
        body.forEachIndexed { i, row -> content[i + 1] = line(row, ready) }
        if (hasMatch) {
            val text = GroundsSidebar.matchIdLine(matchId!!)
            content[footer - 1] =
                if (ready) SidebarFontLayout.footer(text) else SidebarFontLayout.fallback(text)
        }
        val domain = Component.text("grounds.gg", GroundsSidebar.TEXT_SECONDARY)
        content[footer] = if (ready) SidebarFontLayout.footer(domain) else domain
        for (i in content.size until shown.size) native.removeLine("grounds-game-$i")
        content.forEachIndexed { i, text ->
            val id = "grounds-game-$i"
            if (i >= shown.size)
                native.createLine(
                    Sidebar.ScoreboardLine(id, text, 15 - i, Sidebar.NumberFormat.blank())
                )
            else if (shown[i] != text) native.updateLineContent(id, text)
        }
        shown = content
        syncViewer()
    }

    private fun line(row: GameSidebarRow, ready: Boolean): Component {
        val label =
            Component.textOfChildren(SidebarText.resolve(row.label, locale()))
                .color(GroundsSidebar.TEXT_SECONDARY)
        val value =
            row.value?.let {
                Component.textOfChildren(SidebarText.resolve(it, locale()))
                    .color(GroundsSidebar.TEXT_PRIMARY)
            }
        if (row.label == Component.empty() && value == null)
            return if (ready) SidebarFontLayout.space(SidebarFontLayout.WIDTH)
            else Component.empty()
        val width =
            if (ready) SidebarFontLayout.WIDTH - SidebarFontLayout.TEXT_INSET
            else SidebarFontLayout.FALLBACK_WIDTH
        val text =
            if (value == null) SidebarText.fit(label, width)
            else {
                val fittedValue = SidebarText.fit(value, width - 16)
                val fittedLabel =
                    SidebarText.fit(label, width - SidebarFontLayout.width(fittedValue) - 4)
                Component.textOfChildren(
                    fittedLabel,
                    if (ready) SidebarFontLayout.space(4) else Component.space(),
                    fittedValue,
                )
            }
        if (!ready) return SidebarFontLayout.fallback(text)
        val glyph =
            Component.text(
                    (0xE340 + row.icon.ordinal).toChar().toString(),
                    GroundsSidebar.TEXT_SECONDARY,
                )
                .font(GAME_FONT)
        return Component.empty()
            .append(SidebarFontLayout.space(7))
            .append(glyph)
            .append(SidebarFontLayout.space(SidebarFontLayout.TEXT_INSET - 16))
            .append(text)
            .append(SidebarFontLayout.space(width - SidebarFontLayout.width(text)))
    }

    private fun observeVisibility() {
        if (visibilityObserver == null)
            viewer?.let {
                visibilityObserver = SidebarVisibility.observe(it, Runnable { syncViewer() })
            }
        if (localeObserver == null)
            viewer?.let { localeObserver = SidebarLocale.observe(it, Runnable { refreshLocale() }) }
    }

    @Synchronized
    private fun syncViewer() {
        if (closed) return
        val player = viewer ?: return
        val visible = shown.isNotEmpty() && SidebarVisibility.isVisible(player)
        if (visible && !attached) {
            native.addViewer(player)
            attached = true
        } else if (!visible && attached) {
            native.removeViewer(player)
            attached = false
        }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        visibilityObserver?.close()
        visibilityObserver = null
        localeObserver?.close()
        localeObserver = null
        localeChanged = null
        attached = false
        viewer?.let { player ->
            native.removeViewer(player)
            if (player.getTag(SidebarReadiness.FRAME) === this)
                player.removeTag(SidebarReadiness.FRAME)
        }
        viewer = null
    }

    companion object {
        const val MAX_ROWS = 8
        internal val GAME_FONT: Key = Key.key("grounds", "game_sidebar")

        /** Call during host installation, before any player can connect; close during host stop. */
        @JvmStatic fun install(): AutoCloseable = SidebarReadiness.install()

        @JvmStatic
        fun create(player: Player, title: Component, icon: GameSidebarIcon): GameSidebar {
            player.getTag(SidebarReadiness.FRAME)?.close()
            return GameSidebar(
                    title,
                    icon,
                    { player.getTag(SidebarReadiness.READY) == true },
                    { SidebarLocale.localeOf(player) },
                )
                .also {
                    it.viewer = player
                    player.setTag(SidebarReadiness.FRAME, it)
                    it.refresh()
                }
        }
    }
}
