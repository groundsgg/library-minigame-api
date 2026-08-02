package gg.grounds.minigame.attribute

import java.util.concurrent.ConcurrentHashMap

/**
 * Default thread-safe [AttributeHolder] backed by a [ConcurrentHashMap].
 *
 * Values are stored under the key instance itself, so the map's identity semantics come
 * from [AttributeKey] having no `equals` override.
 */
class SimpleAttributes : AttributeHolder {
    private val values = ConcurrentHashMap<AttributeKey<*>, Any>()

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> get(key: AttributeKey<T>): T? = values[key] as T?

    override fun <T : Any> set(key: AttributeKey<T>, value: T) {
        values[key] = value
    }

    override fun contains(key: AttributeKey<*>): Boolean = values.containsKey(key)

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> remove(key: AttributeKey<T>): T? = values.remove(key) as T?

    @Suppress("UNCHECKED_CAST")
    override fun <T : Any> getOrPut(key: AttributeKey<T>, default: () -> T): T =
        values.computeIfAbsent(key) { default() } as T

    override fun clear() {
        values.clear()
    }

    override fun isEmpty(): Boolean = values.isEmpty()
}
