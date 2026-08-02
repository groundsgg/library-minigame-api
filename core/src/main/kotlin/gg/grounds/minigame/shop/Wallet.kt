package gg.grounds.minigame.shop

import java.util.UUID

/**
 * Where a player's money actually lives.
 *
 * The library models prices but never balances, because balances are the one part of a
 * shop that is always engine- and game-specific. Implement this over whatever holds the
 * value:
 *
 * - counted stacks in a Bukkit or Minestom inventory,
 * - a field on a persistent profile behind a gRPC service,
 * - a scoreboard objective.
 *
 * Implementations must be consistent between [balance] and [withdraw] — [ShopService]
 * checks affordability first and charges second, and a balance that lies makes the
 * refund path in [SimpleShopService] the only thing standing between a player and free
 * goods.
 */
interface Wallet {
    /** Returns how much of [currency] the player holds. Never negative. */
    fun balance(playerId: UUID, currency: Currency): Int

    /**
     * Takes [amount] of [currency] from the player.
     *
     * Must be all-or-nothing: either the full amount is taken and this returns true, or
     * nothing is taken and it returns false.
     */
    fun withdraw(playerId: UUID, currency: Currency, amount: Int): Boolean

    /**
     * Gives [amount] of [currency] to the player.
     *
     * Used for refunds when a multi-currency purchase fails part-way, and by games that
     * pay out rewards through the same abstraction.
     */
    fun deposit(playerId: UUID, currency: Currency, amount: Int)
}
