package gg.grounds.minigame.minestom

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.minestom.server.entity.Player
import net.minestom.server.scoreboard.Sidebar

/** Opt-in branded frame. Legacy game frames and their match IDs remain independent. */
class BrandedSidebar internal constructor(private val fontReady: () -> Boolean) {
    internal val native = Sidebar(Component.text("Grounds"))
    private var viewer: Player? = null
    private var closed = false
    private var attached = false
    private var visibilityObserver: AutoCloseable? = null
    private var shown = emptyList<Component>()

    @Synchronized
    fun render(presentation: SidebarPresentation) {
        require(presentation.sections.size == 3) {
            "Branded sidebar requires exactly three sections"
        }
        if (closed) return
        observeVisibility()
        val ready = fontReady()
        val title =
            if (ready) SidebarFontLayout.header(presentation.serverKind)
            else SidebarFontLayout.fallback(presentation.serverKind)
        if (native.title != title) native.setTitle(title)
        val matchId = presentation.matchId?.trim()?.takeIf { it.isNotEmpty() }
        // Keep unstyled fallback geometry outside the pack's eleven/twelve-row canvas.
        val footerIndex = (if (ready) 10 else 13) + if (matchId != null) 1 else 0
        // Removing the optional row also moves the domain and shrinks the native objective.
        val lines =
            MutableList<Component>(footerIndex + 1) {
                if (ready) SidebarFontLayout.space(SidebarFontLayout.WIDTH) else Component.empty()
            }
        if (ready) {
            lines[0] = SidebarFontLayout.separator()
            lines[9] = SidebarFontLayout.separator(bottom = true)
        } else lines[0] = Component.text(" ".repeat(SidebarFontLayout.FALLBACK_WIDTH / 4))
        presentation.sections.forEachIndexed { i, section ->
            val index = if (ready) 1 + i * 3 else 1 + i * 4
            val label = Component.textOfChildren(section.label).color(GroundsSidebar.TEXT_SECONDARY)
            val value =
                Component.textOfChildren(section.value ?: Component.text("—"))
                    .color(GroundsSidebar.TEXT_PRIMARY)
            lines[index] =
                if (ready) {
                    val textWidth = SidebarFontLayout.WIDTH - SidebarFontLayout.TEXT_INSET
                    val fitted = SidebarFontLayout.fit(label, textWidth)
                    val icon =
                        when (section.icon) {
                            SidebarIcon.RANK -> '\uE303'
                            SidebarIcon.COINS -> '\uE304'
                            SidebarIcon.FRIENDS -> '\uE305'
                            null -> '\uE301'
                        }
                    val mark =
                        section.playerHead?.let {
                            Component.`object`(it).color(NamedTextColor.WHITE)
                        } ?: SidebarFontLayout.glyph(icon).color(section.accent)
                    val iconInset = if (section.playerHead != null) 7 else 6
                    Component.empty()
                        .append(SidebarFontLayout.space(iconInset))
                        .append(mark)
                        .append(
                            SidebarFontLayout.space(
                                SidebarFontLayout.TEXT_INSET -
                                    iconInset -
                                    SidebarFontLayout.width(mark)
                            )
                        )
                        .append(fitted)
                        .append(
                            SidebarFontLayout.space(textWidth - SidebarFontLayout.width(fitted))
                        )
                } else SidebarFontLayout.fallback(label)
            lines[index + 1] =
                if (ready) SidebarFontLayout.line(value) else SidebarFontLayout.fallback(value)
        }
        if (matchId != null) {
            val match = GroundsSidebar.matchIdLine(matchId)
            lines[footerIndex - 1] =
                if (ready) SidebarFontLayout.footer(match) else SidebarFontLayout.fallback(match)
        }
        val footer = Component.text("grounds.gg", GroundsSidebar.TEXT_SECONDARY)
        lines[footerIndex] = if (ready) SidebarFontLayout.footer(footer) else footer
        for (index in lines.size until shown.size) native.removeLine("grounds-branded-$index")
        lines.forEachIndexed { index, content ->
            val id = "grounds-branded-$index"
            if (index >= shown.size)
                native.createLine(
                    Sidebar.ScoreboardLine(id, content, 15 - index, Sidebar.NumberFormat.blank())
                )
            else if (shown[index] != content) native.updateLineContent(id, content)
        }
        shown = lines
        syncViewer()
    }

    private fun observeVisibility() {
        if (visibilityObserver == null)
            viewer?.let {
                visibilityObserver = SidebarVisibility.observe(it, Runnable { syncViewer() })
            }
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
    fun close() {
        if (closed) return
        closed = true
        visibilityObserver?.close()
        visibilityObserver = null
        attached = false
        viewer?.let { native.removeViewer(it) }
        viewer = null
    }

    companion object {
        @JvmStatic
        fun create(player: Player, fontReady: () -> Boolean): BrandedSidebar =
            BrandedSidebar(fontReady).also {
                it.viewer = player
                // Initial rows are installed by render before the first viewer is attached.
            }
    }
}
