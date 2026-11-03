package gg.grounds.hud

import com.google.gson.JsonParser

/** Advances extracted from the pinned target client's bitmap fonts, never guessed. */
object HudMetrics {
    private val data =
        HudMetrics::class
            .java
            .getResourceAsStream("/gg/grounds/hud/metrics-v1.json")!!
            .bufferedReader()
            .use {
                JsonParser.parseReader(it).asJsonObject
            }
    private val advances =
        data.getAsJsonObject("advances").entrySet().associate { (key, value) ->
            key.codePointAt(0) to value.asInt
        }

    fun advance(codePoint: Int, bold: Boolean = false): Int? =
        advances[codePoint]?.plus(if (bold) 1 else 0)

    fun width(text: String, bold: Boolean = false): Int =
        text.codePoints().toArray().sumOf {
            requireNotNull(advance(it, bold)) { "Unsupported HUD character U+${it.toString(16)}" }
        }

    fun layout(key: String): Int = data.getAsJsonObject("layout").get(key).asInt
}
