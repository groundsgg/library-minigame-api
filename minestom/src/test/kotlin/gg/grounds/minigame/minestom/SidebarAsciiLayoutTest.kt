package gg.grounds.minigame.minestom

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import net.kyori.adventure.text.Component

class SidebarAsciiLayoutTest {
    @Test
    fun `ASCII layout does not initialize Unicode normalization in a fresh JVM`() {
        val log = Files.createTempFile("sidebar-ascii-class-init-", ".log")
        val process =
            ProcessBuilder(
                    Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "-Xmx64m",
                    "-XX:ActiveProcessorCount=1",
                    "-Xlog:class+init=info",
                    "-cp",
                    requireNotNull(System.getProperty("grounds.test.runtimeClasspath")),
                    SidebarAsciiColdProbe::class.java.name,
                )
                .redirectErrorStream(true)
                .redirectOutput(log.toFile())
                .start()
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "ASCII layout probe timed out")
            val output = Files.readString(log)
            assertEquals(0, process.exitValue(), output.takeLast(2_000))
            assertTrue(output.contains("ASCII_LAYOUT_OK"), "Layout probe did not finish")
            val unicodeInitializers =
                output.lines().filter {
                    it.contains("Initializing 'java/text/Normalizer'") ||
                        it.contains("Initializing 'jdk/internal/icu/")
                }
            assertFalse(
                unicodeInitializers.isNotEmpty(),
                "ASCII layout initialized Unicode normalization: $unicodeInitializers",
            )
        } finally {
            if (process.isAlive) {
                process.destroy()
                process.waitFor(5, TimeUnit.SECONDS)
            }
            Files.deleteIfExists(log)
        }
    }

    @Test
    fun `accented letters and special widths retain their existing advances`() {
        for ((accented, base) in listOf('é' to 'e', 'ö' to 'o', 'Å' to 'A', 'Å' to 'A')) {
            assertEquals(
                SidebarFontLayout.width(Component.text(base.toString())),
                SidebarFontLayout.width(Component.text(accented.toString())),
            )
        }
        for ((char, width) in listOf('ß' to 6, 'ì' to 3, 'î' to 4, '—' to 9, '…' to 8)) {
            assertEquals(width, SidebarFontLayout.width(Component.text(char.toString())))
        }
    }
}
