package gg.grounds.minigame.shop

import gg.grounds.minigame.event.ShopOpenEvent
import gg.grounds.minigame.event.ShopPurchaseEvent
import gg.grounds.minigame.event.SimpleEventBus
import gg.grounds.minigame.event.on
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import net.kyori.adventure.text.Component

class SimpleShopServiceTest {

    private val iron = Currency("iron", Component.text("Iron"))
    private val gold = Currency("gold", Component.text("Gold"))
    private val player = UUID.randomUUID()

    private val catalogue =
        shop("test") {
            category("gear", Component.text("Gear")) {
                entry("sword", iron.price(4), payload = "sword")
                entry("bow", listOf(gold.price(3), iron.price(2)), payload = "bow")
                entry("stick", emptyList(), payload = "stick")
            }
        }

    /** In-memory wallet standing in for an inventory or a profile service. */
    private class TestWallet(initial: Map<Currency, Int> = emptyMap()) : Wallet {
        val balances = initial.toMutableMap()
        var failWithdrawalsOf: Currency? = null

        override fun balance(playerId: UUID, currency: Currency): Int = balances[currency] ?: 0

        override fun withdraw(playerId: UUID, currency: Currency, amount: Int): Boolean {
            if (currency == failWithdrawalsOf) return false
            val current = balances[currency] ?: 0
            if (current < amount) return false
            balances[currency] = current - amount
            return true
        }

        override fun deposit(playerId: UUID, currency: Currency, amount: Int) {
            balances[currency] = (balances[currency] ?: 0) + amount
        }
    }

    @Test
    fun `purchase charges the price and hands over the payload`() {
        val wallet = TestWallet(mapOf(iron to 10))
        val service = SimpleShopService(catalogue, wallet)
        val fulfilled = mutableListOf<Any?>()
        service.onFulfil { _, _, payload -> fulfilled.add(payload) }

        val result = service.purchase(player, "sword")

        assertIs<PurchaseResult.Success>(result)
        assertEquals("sword", result.payload)
        assertEquals(6, wallet.balances[iron])
        assertEquals(listOf<Any?>("sword"), fulfilled)
    }

    @Test
    fun `an unaffordable purchase reports the shortfall and charges nothing`() {
        val wallet = TestWallet(mapOf(iron to 1))
        val service = SimpleShopService(catalogue, wallet)

        val result = service.purchase(player, "sword")

        assertIs<PurchaseResult.InsufficientFunds>(result)
        assertEquals(listOf(Price(iron, 3)), result.missing)
        assertEquals(1, wallet.balances[iron])
    }

    @Test
    fun `a multi-currency price is charged in full`() {
        val wallet = TestWallet(mapOf(gold to 5, iron to 5))
        val service = SimpleShopService(catalogue, wallet)

        assertIs<PurchaseResult.Success>(service.purchase(player, "bow"))

        assertEquals(2, wallet.balances[gold])
        assertEquals(3, wallet.balances[iron])
    }

    @Test
    fun `a wallet that refuses part-way refunds what was already taken`() {
        val wallet = TestWallet(mapOf(gold to 5, iron to 5))
        // The balance check passes, then the second withdrawal fails — the case an
        // inventory-backed wallet hits when the player moves items mid-purchase.
        wallet.failWithdrawalsOf = iron
        val service = SimpleShopService(catalogue, wallet)

        val result = service.purchase(player, "bow")

        assertIs<PurchaseResult.Denied>(result)
        assertEquals(5, wallet.balances[gold])
        assertEquals(5, wallet.balances[iron])
    }

    @Test
    fun `a cancelled purchase charges nothing and does not fulfil`() {
        val bus = SimpleEventBus()
        val wallet = TestWallet(mapOf(iron to 10))
        val service = SimpleShopService(catalogue, wallet, bus)
        var fulfilments = 0
        service.onFulfil { _, _, _ -> fulfilments++ }
        bus.on<ShopPurchaseEvent> { it.cancel("grace period") }

        val result = service.purchase(player, "sword")

        assertIs<PurchaseResult.Denied>(result)
        assertEquals("grace period", result.reason)
        assertEquals(10, wallet.balances[iron])
        assertEquals(0, fulfilments)
    }

    @Test
    fun `a listener can substitute what the buyer receives`() {
        val bus = SimpleEventBus()
        val service = SimpleShopService(catalogue, TestWallet(mapOf(iron to 10)), bus)
        bus.on<ShopPurchaseEvent> { it.grantedPayload = "enchanted sword" }

        val result = service.purchase(player, "sword")

        assertIs<PurchaseResult.Success>(result)
        assertEquals("enchanted sword", result.payload)
    }

    @Test
    fun `a free entry succeeds with an empty wallet`() {
        val service = SimpleShopService(catalogue, TestWallet())

        val result = service.purchase(player, "stick")

        assertIs<PurchaseResult.Success>(result)
        assertTrue(result.charged.isEmpty())
    }

    @Test
    fun `an unknown entry is reported as such`() {
        val service = SimpleShopService(catalogue, TestWallet())

        assertIs<PurchaseResult.UnknownEntry>(service.purchase(player, "nope"))
    }

    @Test
    fun `open reports a listener veto`() {
        val bus = SimpleEventBus()
        val service = SimpleShopService(catalogue, TestWallet(), bus)

        assertTrue(service.open(player))

        bus.on<ShopOpenEvent> { it.cancel() }
        assertFalse(service.open(player))
    }

    @Test
    fun `open always succeeds without an event bus`() {
        assertTrue(SimpleShopService(catalogue, TestWallet()).open(player))
    }

    @Test
    fun `the catalogue indexes entries across categories`() {
        assertEquals("gear", catalogue.entry("bow")?.categoryId)
        assertEquals(3, catalogue.allEntries().size)
        assertEquals(setOf(iron, gold), catalogue.currencies())
    }

    @Test
    fun `duplicate entry ids are rejected at construction`() {
        val duplicate =
            runCatching {
                shop("dupes") {
                    category("a", Component.text("A")) { entry("x", iron.price(1)) }
                    category("b", Component.text("B")) { entry("x", iron.price(1)) }
                }
            }

        assertTrue(duplicate.isFailure)
    }
}
