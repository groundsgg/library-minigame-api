package gg.grounds.minigame.attribute

/**
 * A type-safe bag of arbitrary values, keyed by [AttributeKey].
 *
 * This is the extension point for state the API does not model itself: a team's objective
 * block, a player's cooldowns, an arena's game-specific settings. Anything a concrete game
 * needs to hang off a library object goes here rather than into a subclass or a parallel
 * map keyed by UUID.
 *
 * ```kotlin
 * val COOLDOWN = AttributeKey<Instant>("web_cooldown")
 *
 * session.of(playerId)[COOLDOWN] = Instant.now()
 * val last = session.of(playerId)[COOLDOWN]   // Instant?, no cast
 * ```
 *
 * @see AttributeKey
 * @see SimpleAttributes
 */
interface AttributeHolder {
    /** Returns the value stored under [key], or null if absent. */
    operator fun <T : Any> get(key: AttributeKey<T>): T?

    /** Stores [value] under [key], replacing any previous value. */
    operator fun <T : Any> set(key: AttributeKey<T>, value: T)

    /** Returns true if a value is stored under [key]. */
    operator fun contains(key: AttributeKey<*>): Boolean

    /**
     * Removes the value stored under [key].
     *
     * @return the removed value, or null if nothing was stored
     */
    fun <T : Any> remove(key: AttributeKey<T>): T?

    /**
     * Returns the value stored under [key], computing and storing [default] if absent.
     *
     * The computation is atomic with respect to other callers, so concurrent
     * `getOrPut` calls for the same key all observe the same value.
     */
    fun <T : Any> getOrPut(key: AttributeKey<T>, default: () -> T): T

    /** Removes every stored value. */
    fun clear()

    /** Returns true if nothing is stored. */
    fun isEmpty(): Boolean
}
