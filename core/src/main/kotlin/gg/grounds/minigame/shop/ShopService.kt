package gg.grounds.minigame.shop

import gg.grounds.minigame.event.Subscription
import java.util.UUID

/**
 * Runs purchases against a [Shop] and a [Wallet].
 *
 * This owns the part of a shop that is easy to get subtly wrong — checking affordability,
 * charging several currencies without leaving a player part-charged, letting listeners
 * veto or alter a sale, and only then handing over the goods.
 *
 * Handing over is not done here. Register a fulfilment handler with [onFulfil]; that is
 * where the engine binding puts the item in the inventory.
 *
 * @see SimpleShopService
 */
interface ShopService {
    /** The catalogue this service sells from. */
    val shop: Shop

    /** Returns true if the player can pay for [entry] in full right now. */
    fun canAfford(playerId: UUID, entry: ShopEntry): Boolean

    /**
     * Returns what the player is still short of for [entry].
     *
     * Empty when they can afford it. Each [Price] is the *shortfall*, not the full cost.
     */
    fun missingFunds(playerId: UUID, entry: ShopEntry): List<Price>

    /**
     * Announces that a player is opening the shop, letting listeners veto it.
     *
     * Publishes [gg.grounds.minigame.event.ShopOpenEvent]. The caller renders the menu
     * only if this returns true.
     *
     * @param categoryId the category to open at, or null for the landing view
     * @return false if a listener cancelled
     */
    fun open(playerId: UUID, categoryId: String? = null): Boolean

    /**
     * Buys the entry with [entryId] for the player.
     *
     * Either the player is charged in full and the fulfilment handlers run, or nothing is
     * taken. See [PurchaseResult] for the failure cases.
     */
    fun purchase(playerId: UUID, entryId: String): PurchaseResult

    /**
     * Registers a handler that hands over the goods after a successful charge.
     *
     * @return a handle that removes the handler
     */
    fun onFulfil(handler: (playerId: UUID, entry: ShopEntry, payload: Any?) -> Unit): Subscription
}
