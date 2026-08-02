package gg.grounds.minigame.shop

import gg.grounds.minigame.event.MinigameEventBus
import gg.grounds.minigame.event.ShopOpenEvent
import gg.grounds.minigame.event.ShopPurchaseEvent
import gg.grounds.minigame.event.Subscription
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Default [ShopService].
 *
 * The purchase path is ordered so that the cheap, side-effect-free checks happen before
 * anything is taken:
 *
 * 1. resolve the entry,
 * 2. check the whole price against the wallet,
 * 3. publish a cancellable [ShopPurchaseEvent],
 * 4. charge — refunding everything already taken if any single withdrawal fails,
 * 5. run the fulfilment handlers.
 *
 * Step 4's refund matters because [Wallet] is game-supplied: an inventory-backed wallet can
 * legitimately fail a withdrawal that step 2 said would succeed, if the player moved items
 * in between. Without the refund that is a player paying gold for nothing.
 *
 * @param shop the catalogue to sell from
 * @param wallet where balances live
 * @param eventBus bus for shop events, or null to run without them — with no bus,
 *   purchases cannot be vetoed or altered
 */
class SimpleShopService(
    override val shop: Shop,
    private val wallet: Wallet,
    private val eventBus: MinigameEventBus? = null,
) : ShopService {
    private val fulfilHandlers = CopyOnWriteArrayList<(UUID, ShopEntry, Any?) -> Unit>()

    override fun canAfford(playerId: UUID, entry: ShopEntry): Boolean =
        missingFunds(playerId, entry).isEmpty()

    override fun missingFunds(playerId: UUID, entry: ShopEntry): List<Price> =
        // Prices are summed per currency first: an entry priced in the same currency
        // twice must be checked against the total, not against each part separately.
        entry.prices
            .groupBy { it.currency }
            .mapNotNull { (currency, prices) ->
                val required = prices.sumOf { it.amount }
                val shortfall = required - wallet.balance(playerId, currency)
                if (shortfall > 0) Price(currency, shortfall) else null
            }

    override fun open(playerId: UUID, categoryId: String?): Boolean {
        val bus = eventBus ?: return true
        val event = ShopOpenEvent(playerId, shop, categoryId)
        bus.publish(event)
        return !event.cancelled
    }

    override fun purchase(playerId: UUID, entryId: String): PurchaseResult {
        val entry = shop.entry(entryId) ?: return PurchaseResult.UnknownEntry(entryId)

        val missing = missingFunds(playerId, entry)
        if (missing.isNotEmpty()) return PurchaseResult.InsufficientFunds(entry, missing)

        val event = ShopPurchaseEvent(playerId, entry)
        eventBus?.publish(event)
        if (event.cancelled) return PurchaseResult.Denied(entry, event.cancelReason)

        val charged = charge(playerId, entry) ?: return PurchaseResult.Denied(entry, WALLET_REFUSED)

        val payload = event.grantedPayload
        fulfilHandlers.forEach { it(playerId, entry, payload) }
        return PurchaseResult.Success(entry, payload, charged)
    }

    override fun onFulfil(
        handler: (playerId: UUID, entry: ShopEntry, payload: Any?) -> Unit
    ): Subscription {
        fulfilHandlers.add(handler)
        return Subscription { fulfilHandlers.remove(handler) }
    }

    /**
     * Takes the full price, or takes nothing.
     *
     * @return what was charged, or null if a withdrawal failed and everything was refunded
     */
    private fun charge(playerId: UUID, entry: ShopEntry): List<Price>? {
        val taken = mutableListOf<Price>()
        for (price in entry.prices) {
            if (wallet.withdraw(playerId, price.currency, price.amount)) {
                taken.add(price)
            } else {
                taken.forEach { wallet.deposit(playerId, it.currency, it.amount) }
                return null
            }
        }
        return taken
    }

    private companion object {
        const val WALLET_REFUSED = "wallet refused the charge"
    }
}
