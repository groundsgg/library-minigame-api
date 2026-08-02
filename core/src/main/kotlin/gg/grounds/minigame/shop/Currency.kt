package gg.grounds.minigame.shop

import net.kyori.adventure.text.Component

/**
 * Something a shop can charge in.
 *
 * A currency is just an identity and a label — the library never holds balances. What a
 * currency *is* lives in the [Wallet] the game supplies: counted items in an inventory,
 * a column in a database, points on a scoreboard. That is why a resource-collection game
 * and a persistent-coins game can use the same shop code.
 *
 * @property id stable identifier, unique within the shop (e.g. `"iron"`)
 * @property displayName label shown to players
 */
data class Currency(val id: String, val displayName: Component) {
    /** Builds a price of [amount] of this currency. */
    fun price(amount: Int): Price = Price(this, amount)
}

/**
 * An amount of one currency.
 *
 * @property currency what is being charged
 * @property amount how much; must be positive
 */
data class Price(val currency: Currency, val amount: Int) {
    init {
        require(amount > 0) { "price amount must be positive, was $amount" }
    }
}
