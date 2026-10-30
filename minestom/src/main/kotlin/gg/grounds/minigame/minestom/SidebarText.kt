package gg.grounds.minigame.minestom

import java.util.Locale
import java.util.ResourceBundle
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.TranslatableComponent
import net.kyori.adventure.text.format.Style
import net.kyori.adventure.translation.GlobalTranslator

/** Resolve text before measuring: client-only dye translations otherwise have unknown widths. */
internal object SidebarText {
    /** Keep leaf styles (notably the viewer's underline) when a bounded label needs an ellipsis. */
    fun fit(value: Component, limit: Int): Component {
        val measured = runCatching { SidebarFontLayout.width(value) }.getOrNull()
        if (measured != null && measured <= limit) return value
        if (limit < 8) return Component.empty()
        val leaves = mutableListOf<TextComponent>()
        fun flatten(component: Component, parent: Style) {
            val style = component.style().merge(parent, Style.Merge.Strategy.IF_ABSENT_ON_TARGET)
            if (component is TextComponent && component.content().isNotEmpty())
                leaves += Component.text(component.content()).style(style)
            component.children().forEach { flatten(it, style) }
        }
        flatten(value, Style.empty())
        val ellipsisWidth =
            leaves.maxOfOrNull { SidebarFontLayout.width(Component.text("…").style(it.style())) }
                ?: 8
        if (limit < ellipsisWidth) return Component.empty()
        val result = mutableListOf<Component>()
        var used = 0
        for (leaf in leaves) {
            val prefix = StringBuilder()
            for (ch in leaf.content()) {
                val step =
                    runCatching {
                            SidebarFontLayout.width(
                                Component.text(ch.toString()).style(leaf.style())
                            )
                        }
                        .getOrNull() ?: continue
                if (used + step > limit - ellipsisWidth) {
                    result += Component.text(prefix.toString() + "…").style(leaf.style())
                    return Component.textOfChildren(*result.toTypedArray())
                }
                prefix.append(ch)
                used += step
            }
            result += Component.text(prefix.toString()).style(leaf.style())
        }
        result += Component.text("…").style(value.style())
        return Component.textOfChildren(*result.toTypedArray())
    }

    fun resolve(value: Component, locale: Locale): Component {
        fun vanilla(component: Component): Component {
            val translated =
                if (component is TranslatableComponent) {
                    val colors =
                        ResourceBundle.getBundle("gg.grounds.minigame.sidebar.colors", locale)
                    val text =
                        when {
                            colors.containsKey(component.key()) -> colors.getString(component.key())
                            component.fallback() != null -> component.fallback()!!
                            else -> component.key().substringAfterLast('.').replace('_', ' ')
                        }
                    Component.text(text).style(component.style())
                } else component
            return translated.children(component.children().map(::vanilla))
        }
        return vanilla(GlobalTranslator.render(value, locale))
    }
}
