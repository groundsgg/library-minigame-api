package gg.grounds.minigame.stats

import java.time.Instant
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

/**
 * A single recorded statistic entry.
 *
 * @property type the stat category (e.g. "kill", "death", or a custom type)
 * @property playerId the UUID of the player this stat belongs to
 * @property value numeric value of the stat (defaults to 1.0)
 * @property metadata additional key-value context (e.g. weapon, victim)
 * @property timestamp when the stat was recorded
 */
data class StatEntry(
    val type: String,
    val playerId: UUID,
    val value: Double = 1.0,
    val metadata: Map<String, String> = emptyMap(),
    val timestamp: Instant = Instant.now(),
)

/**
 * Collects and queries per-match statistics.
 *
 * Provides convenience methods for common stats (kills, deaths) as well as
 * a generic [record] method for custom stat types. All entries are stored
 * in insertion order and can be queried per player.
 */
class MatchStatsCollector {
    private val entries = CopyOnWriteArrayList<StatEntry>()

    /** Records a stat entry with the given [type], [playerId], [value], and optional [metadata]. */
    fun record(type: String, playerId: UUID, value: Double = 1.0, metadata: Map<String, String> = emptyMap()) {
        entries.add(StatEntry(type, playerId, value, metadata))
    }

    /**
     * Records a kill and the corresponding death as two linked stat entries.
     *
     * @param killerId UUID of the player who scored the kill
     * @param victimId UUID of the player who was killed
     * @param weapon optional weapon identifier
     * @param isFinalKill whether this kill eliminates the victim permanently
     */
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

    /**
     * Records an environmental or self-inflicted death (no killer).
     *
     * @param playerId UUID of the player who died
     * @param cause optional death cause (e.g. "void", "explosion")
     */
    fun trackDeath(playerId: UUID, cause: String? = null) {
        record("death", playerId, metadata = buildMap {
            if (cause != null) put("cause", cause)
        })
    }

    /** Records a custom stat entry with the given [type] and [value]. */
    fun trackCustom(type: String, playerId: UUID, value: Double = 1.0) {
        record(type, playerId, value)
    }

    /** Returns a snapshot of all recorded stat entries. */
    fun getEntries(): List<StatEntry> = entries.toList()

    /** Returns all stat entries for the given [playerId]. */
    fun getPlayerStats(playerId: UUID): List<StatEntry> = entries.filter { it.playerId == playerId }

    /** Removes all recorded stat entries. */
    fun clear() {
        entries.clear()
    }
}
