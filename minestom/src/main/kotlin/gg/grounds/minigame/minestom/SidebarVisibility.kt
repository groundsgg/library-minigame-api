package gg.grounds.minigame.minestom

import java.util.concurrent.atomic.AtomicBoolean
import net.minestom.server.entity.Player
import net.minestom.server.tag.Tag

/** Per-connection sidebar preference, shared by lobby and game frames. No global UUID cache. */
object SidebarVisibility {
    private class State {
        @Volatile var visible = true
        val observers = LinkedHashSet<Runnable>()
    }

    private val stateTag: Tag<State> = Tag.Transient("grounds:sidebar-visibility")

    private fun state(player: Player): State =
        synchronized(player) {
            player.getTag(stateTag) ?: State().also { player.setTag(stateTag, it) }
        }

    @JvmStatic fun isVisible(player: Player): Boolean = state(player).visible

    /**
     * Call on the host scheduler; observers always read the newest value, never a captured flag.
     */
    @JvmStatic
    fun setVisible(player: Player, visible: Boolean) {
        val state = state(player)
        val observers =
            synchronized(state) {
                if (state.visible == visible) return
                state.visible = visible
                state.observers.toList()
            }
        // Release the state lock before entering a frame's own lock (including close()).
        observers.forEach { runCatching { it.run() } }
    }

    internal fun observe(player: Player, observer: Runnable): AutoCloseable {
        val state = state(player)
        synchronized(state) { state.observers += observer }
        val closed = AtomicBoolean(false)
        return AutoCloseable {
            if (closed.compareAndSet(false, true))
                synchronized(state) { state.observers -= observer }
        }
    }
}
