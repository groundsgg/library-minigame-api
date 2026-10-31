package gg.grounds.minigame.minestom

import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import net.minestom.server.entity.Player
import net.minestom.server.tag.Tag

/** Effective sidebar language belongs to a concrete connection, separately from client settings. */
object SidebarLocale {
    private class State(locale: Locale) {
        @Volatile var stored: Locale? = null
        var effective = locale
        val observers = LinkedHashSet<Runnable>()
    }

    private val stateTag: Tag<State> = Tag.Transient("grounds:sidebar-locale")

    private fun clientLocale(player: Player): Locale = player.locale ?: Locale.ENGLISH

    private fun state(player: Player): State =
        synchronized(player) {
            player.getTag(stateTag)
                ?: State(clientLocale(player)).also { player.setTag(stateTag, it) }
        }

    @JvmStatic fun localeOf(player: Player): Locale = state(player).stored ?: clientLocale(player)

    /** Apply a committed preference on the host scheduler; null/blank follows the real client. */
    @JvmStatic
    fun set(player: Player, tag: String?) {
        val locale =
            tag?.trim()?.takeIf(String::isNotEmpty)?.let(Locale::forLanguageTag)?.takeIf {
                it.language.isNotEmpty()
            }
        val state = state(player)
        synchronized(state) { state.stored = locale }
        refresh(player)
    }

    /** Call on the host scheduler after a client settings packet has been applied. */
    @JvmStatic
    fun refresh(player: Player) {
        val state = state(player)
        val observers =
            synchronized(state) {
                val effective = state.stored ?: clientLocale(player)
                if (state.effective == effective) return
                state.effective = effective
                state.observers.toList()
            }
        // Do not hold the state lock while a renderer enters its own lock or closes an observer.
        observers.forEach { runCatching { it.run() } }
    }

    @JvmStatic
    fun observe(player: Player, observer: Runnable): AutoCloseable {
        val state = state(player)
        synchronized(state) { state.observers += observer }
        val closed = AtomicBoolean(false)
        return AutoCloseable {
            if (closed.compareAndSet(false, true))
                synchronized(state) { state.observers -= observer }
        }
    }
}
