package gg.grounds.minigame.shop

import gg.grounds.minigame.attribute.AttributeHolder
import gg.grounds.minigame.attribute.SimpleAttributes
import net.kyori.adventure.text.Component

/**
 * One thing a player can buy.
 *
 * The goods are an opaque [payload]. The core module has no item type — it cannot, and
 * still serve both Paper and Minestom — so what a purchase yields is decided by whoever
 * consumes it: the engine binding that puts an `ItemStack` in an inventory, or a game that
 * treats the payload as a perk id, an upgrade level or a spawn request.
 *
 * @property id stable identifier, unique within the shop
 * @property categoryId the category this entry belongs to
 * @property prices what it costs. Multiple entries mean *all* are charged, not a choice;
 *   an empty list means free
 * @property payload what the buyer receives, interpreted by the fulfilment handler
 * @property displayName label for menus, or null to let the renderer derive one from the
 *   payload
 * @property slot preferred position in a grid menu, or null to let the renderer place it
 * @property attributes game-specific flags, such as a per-match purchase limit
 */
data class ShopEntry(
    val id: String,
    val categoryId: String,
    val prices: List<Price>,
    val payload: Any? = null,
    val displayName: Component? = null,
    val slot: Int? = null,
    val attributes: AttributeHolder = SimpleAttributes(),
) {
    /** Convenience for the common single-currency entry. */
    constructor(
        id: String,
        categoryId: String,
        price: Price,
        payload: Any? = null,
        displayName: Component? = null,
        slot: Int? = null,
    ) : this(id, categoryId, listOf(price), payload, displayName, slot)

    /** Whether this entry costs nothing. */
    val isFree: Boolean
        get() = prices.isEmpty()
}

/**
 * A named group of entries — one tab, page or trade list in the rendered shop.
 *
 * @property id stable identifier, unique within the shop
 * @property displayName label shown to players
 * @property entries the entries in this category, in authored order
 * @property slot preferred position among the categories, or null
 */
data class ShopCategory(
    val id: String,
    val displayName: Component,
    val entries: List<ShopEntry>,
    val slot: Int? = null,
) {
    /** Returns the entry with [entryId], or null. */
    fun entry(entryId: String): ShopEntry? = entries.firstOrNull { it.id == entryId }
}

/**
 * A catalogue: what is for sale, grouped into categories.
 *
 * A shop is pure data and immutable. It knows nothing about inventories, menus or
 * balances — rendering is the engine binding's job (`library-gui` on Minestom, a Bukkit
 * inventory on Paper) and charging is [ShopService]'s. Keeping the catalogue inert is what
 * lets the same definition drive a chest menu, a villager trade list and a web preview.
 *
 * Build one with [ShopBuilder].
 *
 * @property id stable shop identifier
 * @property categories the categories, in authored order
 */
class Shop(val id: String, val categories: List<ShopCategory>) {
    private val entriesById: Map<String, ShopEntry> =
        categories.flatMap { it.entries }.associateBy { it.id }

    init {
        val total = categories.sumOf { it.entries.size }
        require(total == entriesById.size) {
            "shop '$id' has duplicate entry ids across its categories"
        }
    }

    /** Returns the category with [categoryId], or null. */
    fun category(categoryId: String): ShopCategory? = categories.firstOrNull { it.id == categoryId }

    /** Returns the entry with [entryId] from any category, or null. */
    fun entry(entryId: String): ShopEntry? = entriesById[entryId]

    /** Every entry in the shop, across all categories. */
    fun allEntries(): List<ShopEntry> = categories.flatMap { it.entries }

    /** Every distinct currency this shop charges in. */
    fun currencies(): Set<Currency> =
        allEntries().flatMap { entry -> entry.prices.map { it.currency } }.toSet()

    override fun toString(): String =
        "Shop(id=$id, categories=${categories.size}, entries=${entriesById.size})"
}
