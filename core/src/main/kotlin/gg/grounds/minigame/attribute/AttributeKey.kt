package gg.grounds.minigame.attribute

/**
 * A typed key into an [AttributeHolder].
 *
 * Keys are compared by identity, not by name — two keys with the same [name] are still
 * distinct. Declare them once, as constants, next to the code that owns the value:
 *
 * ```kotlin
 * object BedWarsKeys {
 *     val LAST_SHOP_OPEN = AttributeKey<Instant>("last_shop_open")
 *     val BED_ALIVE = AttributeKey<Boolean>("bed_alive")
 * }
 * ```
 *
 * The type parameter is what makes reads cast-free: `attributes[BedWarsKeys.BED_ALIVE]`
 * is a `Boolean?`, not an `Any?`. Because keys are identity-compared, an unshared key is
 * private to its declaring module by construction — two games can both use the name
 * `"cooldown"` without colliding.
 *
 * @param T the type of value stored under this key
 * @property name human-readable name, used only for debugging and [toString]
 */
class AttributeKey<T : Any>(val name: String) {
    override fun toString(): String = "AttributeKey($name)"
}
