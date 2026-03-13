package gg.grounds.minigame.stats

import java.time.Instant
import java.util.UUID

data class StatEntry(
    val type: String,
    val playerId: UUID,
    val value: Double = 1.0,
    val metadata: Map<String, String> = emptyMap(),
    val timestamp: Instant = Instant.now(),
)

class MatchStatsCollector {
    private val entries = mutableListOf<StatEntry>()

    fun record(type: String, playerId: UUID, value: Double = 1.0, metadata: Map<String, String> = emptyMap()) {
        entries.add(StatEntry(type, playerId, value, metadata))
    }

    fun trackKill(killerId: UUID, victimId: UUID, weapon: String? = null, isFinalKill: Boolean = false) {
        record("kill", killerId, metadata = buildMap {
            put("victim", victimId.toString())
            if (weapon != null) put("weapon", weapon)
            if (isFinalKill) put("final_kill", "true")
        })
        record("death", victimId, metadata = buildMap {
            put("killer", killerId.toString())
            if (weapon != null) put("weapon", weapon)
        })
    }

    fun trackDeath(playerId: UUID, cause: String? = null) {
        record("death", playerId, metadata = buildMap {
            if (cause != null) put("cause", cause)
        })
    }

    fun trackCustom(type: String, playerId: UUID, value: Double = 1.0) {
        record(type, playerId, value)
    }

    fun getEntries(): List<StatEntry> = entries.toList()

    fun getPlayerStats(playerId: UUID): List<StatEntry> = entries.filter { it.playerId == playerId }

    fun clear() {
        entries.clear()
    }
}
