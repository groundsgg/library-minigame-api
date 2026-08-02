package gg.grounds.minigame.shop

/**
 * The outcome of a [ShopService.purchase] call.
 *
 * Exhaustive on purpose: every failure a caller has to tell the player about is its own
 * case carrying what the message needs, so no caller has to reconstruct *why* from a
 * boolean.
 */
sealed interface PurchaseResult {
    /** Whether the purchase went through. */
    val succeeded: Boolean
        get() = this is Success

    /**
     * The player was charged and the goods were handed over.
     *
     * @property entry what was bought
     * @property payload what was actually granted — may differ from [ShopEntry.payload] if
     *   a listener substituted it on the
     *   [gg.grounds.minigame.event.ShopPurchaseEvent]
     * @property charged what was taken
     */
    data class Success(
        val entry: ShopEntry,
        val payload: Any?,
        val charged: List<Price>,
    ) : PurchaseResult

    /**
     * The player could not pay. Nothing was taken.
     *
     * @property entry what they tried to buy
     * @property missing the shortfall per currency — the amounts still needed, not the
     *   full prices, so a message can say "3 more iron"
     */
    data class InsufficientFunds(
        val entry: ShopEntry,
        val missing: List<Price>,
    ) : PurchaseResult

    /**
     * A listener vetoed the purchase, or the wallet refused mid-charge. Nothing was taken —
     * a part-charged purchase is refunded before this is returned.
     *
     * @property entry what they tried to buy
     * @property reason the veto reason, if one was given
     */
    data class Denied(
        val entry: ShopEntry,
        val reason: String?,
    ) : PurchaseResult

    /**
     * No entry with that id exists in the shop.
     *
     * @property entryId the id that was asked for
     */
    data class UnknownEntry(val entryId: String) : PurchaseResult
}
