package gg.grounds.minigame.minestom

import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import net.minestom.server.MinecraftServer
import net.minestom.server.entity.Player
import net.minestom.server.event.Event
import net.minestom.server.event.EventNode
import net.minestom.server.event.player.PlayerDisconnectEvent
import net.minestom.server.event.player.PlayerPluginMessageEvent
import net.minestom.server.event.player.PlayerSettingsChangeEvent
import net.minestom.server.tag.Tag

/** One receiver per host, installed before the first player configuration packet. */
internal object SidebarReadiness {
    const val CHANNEL = "grounds:sidebar_style"
    val READY: Tag<Boolean> = Tag.Boolean("grounds:game-sidebar-font-ready")
    val FRAME: Tag<GameSidebar> = Tag.Transient("grounds:game-sidebar-frame")
    private val STATE: Tag<State> = Tag.Transient("grounds:game-sidebar-state")
    private var references = 0
    private var node: EventNode<Event>? = null

    @Synchronized
    fun install(): AutoCloseable {
        if (references++ == 0) {
            val events = EventNode.all("grounds.game-sidebar-readiness")
            events.addListener(PlayerPluginMessageEvent::class.java) { event ->
                if (event.identifier == CHANNEL) accept(event.player, event.message)
            }
            events.addListener(PlayerSettingsChangeEvent::class.java) { event ->
                MinecraftServer.getSchedulerManager()
                    .scheduleNextTick(Runnable { SidebarLocale.refresh(event.player) })
            }
            events.addListener(PlayerDisconnectEvent::class.java) { event ->
                event.player.getTag(FRAME)?.close()
                event.player.removeTag(READY)
                event.player.removeTag(STATE)
            }
            MinecraftServer.getGlobalEventHandler().addChild(events)
            node = events
        }
        val released = AtomicBoolean(false)
        return AutoCloseable { if (released.compareAndSet(false, true)) release() }
    }

    private fun accept(player: Player, payload: ByteArray) {
        val state =
            synchronized(player) {
                player.getTag(STATE) ?: State(player.uuid).also { player.setTag(STATE, it) }
            }
        state.accept(payload) ?: return
        MinecraftServer.getSchedulerManager()
            .scheduleNextTick(
                Runnable {
                    if (player.getTag(STATE) === state) {
                        player.setTag(READY, state.ready)
                        player.getTag(FRAME)?.refresh()
                    }
                }
            )
    }

    @Synchronized
    private fun release() {
        check(references > 0)
        if (--references != 0) return
        node?.let { MinecraftServer.getGlobalEventHandler().removeChild(it) }
        node = null
        MinecraftServer.getConnectionManager().onlinePlayers.forEach { player ->
            player.removeTag(READY)
            player.removeTag(STATE)
            player.getTag(FRAME)?.refresh()
        }
    }

    class State(private val playerId: UUID) {
        private var revision = 0L
        @Volatile
        var ready = false
            private set

        @Synchronized
        fun accept(payload: ByteArray): Boolean? {
            if (payload.size != 26) return null
            val bytes = ByteBuffer.wrap(payload)
            if (bytes.get().toInt() != 1) return null
            if (UUID(bytes.long, bytes.long) != playerId) return null
            val next = bytes.long
            val flag = bytes.get().toInt()
            if (next <= revision || flag !in 0..1) return null
            revision = next
            ready = flag == 1
            return ready
        }
    }
}
