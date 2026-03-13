package gg.grounds.minigame.stats

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MatchStatsCollectorTest {

    @Test
    fun `record adds stat entry`() {
        val collector = MatchStatsCollector()
        val player = UUID.randomUUID()

        collector.record("custom", player, 5.0)

        val entries = collector.getEntries()
        assertEquals(1, entries.size)
        assertEquals("custom", entries.first().type)
        assertEquals(player, entries.first().playerId)
        assertEquals(5.0, entries.first().value)
    }

    @Test
    fun `trackKill records kill and death`() {
        val collector = MatchStatsCollector()
        val killer = UUID.randomUUID()
        val victim = UUID.randomUUID()

        collector.trackKill(killer, victim, weapon = "sword", isFinalKill = true)

        val entries = collector.getEntries()
        assertEquals(2, entries.size)

        val killEntry = entries.first { it.type == "kill" }
        assertEquals(killer, killEntry.playerId)
        assertEquals(victim.toString(), killEntry.metadata["victim"])
        assertEquals("sword", killEntry.metadata["weapon"])
        assertEquals("true", killEntry.metadata["final_kill"])

        val deathEntry = entries.first { it.type == "death" }
        assertEquals(victim, deathEntry.playerId)
        assertEquals(killer.toString(), deathEntry.metadata["killer"])
    }

    @Test
    fun `trackDeath records environmental death`() {
        val collector = MatchStatsCollector()
        val player = UUID.randomUUID()

        collector.trackDeath(player, cause = "void")

        val entries = collector.getEntries()
        assertEquals(1, entries.size)
        assertEquals("death", entries.first().type)
        assertEquals("void", entries.first().metadata["cause"])
    }

    @Test
    fun `trackDeath without cause has empty metadata`() {
        val collector = MatchStatsCollector()
        val player = UUID.randomUUID()

        collector.trackDeath(player)

        val entry = collector.getEntries().first()
        assertTrue(entry.metadata.isEmpty())
    }

    @Test
    fun `trackCustom records custom stat`() {
        val collector = MatchStatsCollector()
        val player = UUID.randomUUID()

        collector.trackCustom("beds_broken", player, 3.0)

        val entry = collector.getEntries().first()
        assertEquals("beds_broken", entry.type)
        assertEquals(3.0, entry.value)
    }

    @Test
    fun `getPlayerStats filters by player`() {
        val collector = MatchStatsCollector()
        val p1 = UUID.randomUUID()
        val p2 = UUID.randomUUID()

        collector.trackCustom("kills", p1, 5.0)
        collector.trackCustom("kills", p2, 3.0)
        collector.trackCustom("deaths", p1, 2.0)

        val p1Stats = collector.getPlayerStats(p1)
        assertEquals(2, p1Stats.size)
        assertTrue(p1Stats.all { it.playerId == p1 })
    }

    @Test
    fun `clear removes all entries`() {
        val collector = MatchStatsCollector()
        collector.trackCustom("test", UUID.randomUUID())
        collector.trackCustom("test", UUID.randomUUID())

        collector.clear()

        assertTrue(collector.getEntries().isEmpty())
    }

    @Test
    fun `getEntries returns snapshot`() {
        val collector = MatchStatsCollector()
        val entries = collector.getEntries()

        collector.trackCustom("test", UUID.randomUUID())

        assertTrue(entries.isEmpty())
    }
}
