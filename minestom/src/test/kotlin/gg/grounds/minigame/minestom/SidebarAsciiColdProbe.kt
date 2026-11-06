package gg.grounds.minigame.minestom

import net.kyori.adventure.text.Component

/** A fresh JVM keeps the Unicode initializer from being hidden by earlier tests. */
object SidebarAsciiColdProbe {
    @JvmStatic
    fun main(args: Array<String>) {
        for (char in ' '..'~') SidebarFontLayout.width(Component.text(char.toString()))
        for (value in listOf("RANG", "Admin", "COINS", "1.240", "FREUNDE", "0 / 12")) {
            SidebarFontLayout.line(Component.text(value))
            SidebarFontLayout.fallback(Component.text(value))
        }
        println("ASCII_LAYOUT_OK")
    }
}
