package gg.grounds.minigame.shop

import net.kyori.adventure.text.Component

/**
 * Builds a [Shop].
 *
 * ```kotlin
 * val iron = Currency("iron", Component.text("Iron"))
 * val gold = Currency("gold", Component.text("Gold"))
 *
 * val shop = shop("bedwars") {
 *     category("armour", Component.text("Armour"), slot = 1) {
 *         entry("chestplate", iron.price(1), payload = CHAINMAIL)
 *         entry("chestplate_ii", iron.price(7), payload = CHAINMAIL_PROT_II, slot = 6)
 *     }
 *     category("special", Component.text("Special")) {
 *         entry("pearl", gold.price(14), payload = ENDER_PEARL)
 *         entry("bridge_egg", listOf(gold.price(3), iron.price(2)), payload = BRIDGE_EGG)
 *     }
 * }
 * ```
 *
 * @param id stable shop identifier
 */
class ShopBuilder(private val id: String) {
    private val categories = mutableListOf<ShopCategory>()

    /**
     * Adds a category, configured by [block].
     *
     * @param categoryId stable identifier, unique within the shop
     * @param displayName label shown to players
     * @param slot preferred position among the categories
     */
    fun category(
        categoryId: String,
        displayName: Component,
        slot: Int? = null,
        block: CategoryBuilder.() -> Unit,
    ): ShopBuilder = apply {
        val builder = CategoryBuilder(categoryId)
        builder.block()
        categories.add(ShopCategory(categoryId, displayName, builder.entries(), slot))
    }

    /** Builds the shop. */
    fun build(): Shop = Shop(id, categories.toList())

    /** Collects the entries of one category. */
    class CategoryBuilder(private val categoryId: String) {
        private val entries = mutableListOf<ShopEntry>()

        /** Adds an entry costing a single [price]. */
        fun entry(
            entryId: String,
            price: Price,
            payload: Any? = null,
            displayName: Component? = null,
            slot: Int? = null,
        ): CategoryBuilder = entry(entryId, listOf(price), payload, displayName, slot)

        /** Adds an entry costing all of [prices]. An empty list makes it free. */
        fun entry(
            entryId: String,
            prices: List<Price>,
            payload: Any? = null,
            displayName: Component? = null,
            slot: Int? = null,
        ): CategoryBuilder = apply {
            entries.add(ShopEntry(entryId, categoryId, prices, payload, displayName, slot))
        }

        internal fun entries(): List<ShopEntry> = entries.toList()
    }
}

/** Builds a [Shop] with [id], configured by [block]. */
fun shop(id: String, block: ShopBuilder.() -> Unit): Shop = ShopBuilder(id).apply(block).build()
