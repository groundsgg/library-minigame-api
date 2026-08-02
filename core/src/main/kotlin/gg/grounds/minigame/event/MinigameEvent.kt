package gg.grounds.minigame.event

import gg.grounds.minigame.GamePhase
import gg.grounds.minigame.generator.Generator
import gg.grounds.minigame.geometry.GamePoint
import gg.grounds.minigame.respawn.RespawnDecision
import gg.grounds.minigame.shop.Shop
import gg.grounds.minigame.shop.ShopEntry
import gg.grounds.minigame.spectator.SpectatorReason
import gg.grounds.minigame.team.Team
import java.util.UUID

/**
 * Base class for all minigame events.
 *
 * Extend this class to create custom events that can be published
 * and subscribed to via [MinigameEventBus].
 */
abstract class MinigameEvent

/**
 * Base class for events a listener may veto.
 *
 * The bus itself does not act on [cancelled] — it always runs every handler, so a
 * high-priority listener can still inspect an event a low-priority one cancelled. It is
 * the code that *publishes* the event that must check the flag afterwards:
 *
 * ```kotlin
 * val event = ShopPurchaseEvent(playerId, entry)
 * eventBus.publish(event)
 * if (event.cancelled) return PurchaseResult.Denied(event.cancelReason)
 * ```
 *
 * This is the extension point that lets perks, cosmetics and staff tooling change what a
 * game does without the game knowing they exist.
 */
abstract class CancellableMinigameEvent : MinigameEvent() {
    /** Whether a listener has vetoed this event. */
    var cancelled: Boolean = false
        private set

    /** Why the event was cancelled, if a listener gave a reason. */
    var cancelReason: String? = null
        private set

    /**
     * Vetoes this event.
     *
     * Once cancelled, the event stays cancelled — a later listener cannot un-cancel it,
     * so a veto cannot be silently overridden by handler ordering. The first [reason]
     * given is the one kept.
     */
    fun cancel(reason: String? = null) {
        if (!cancelled) {
            cancelled = true
            cancelReason = reason
        }
    }
}

/**
 * Published when the game transitions between [GamePhase] values.
 *
 * @property previousPhase the phase the game was in before the transition
 * @property newPhase the phase the game transitioned to
 */
class PhaseChangeEvent(
    val previousPhase: GamePhase,
    val newPhase: GamePhase,
) : MinigameEvent()

/**
 * Published when a player joins the match.
 *
 * @property playerId UUID of the joining player
 */
class PlayerJoinEvent(val playerId: UUID) : MinigameEvent()

/**
 * Published when a player leaves the match.
 *
 * @property playerId UUID of the leaving player
 */
class PlayerLeaveEvent(val playerId: UUID) : MinigameEvent()

/**
 * Published when a player dies during the match.
 *
 * @property playerId UUID of the player who died
 * @property killerId UUID of the killer, or null for environmental deaths
 * @property cause optional death cause string (e.g. "void", "explosion")
 * @property isFinalKill whether this death eliminates the player permanently
 */
class PlayerDeathEvent(
    val playerId: UUID,
    val killerId: UUID? = null,
    val cause: String? = null,
    val isFinalKill: Boolean = false,
) : MinigameEvent()

/**
 * Published when a player is eliminated from the match.
 *
 * @property playerId UUID of the eliminated player
 * @property team the team the player belonged to, if any
 */
class PlayerEliminateEvent(
    val playerId: UUID,
    val team: Team?,
) : MinigameEvent()

/**
 * Published when an entire team is eliminated (all members eliminated).
 *
 * @property team the eliminated team
 */
class TeamEliminateEvent(val team: Team) : MinigameEvent()

/** Published when the match enters [GamePhase.RUNNING]. */
class MatchStartEvent : MinigameEvent()

/**
 * Published when the match ends.
 *
 * @property winnerTeam the winning team, or null if no team won
 * @property winnerPlayer the winning player (for solo modes), or null
 */
class MatchEndEvent(
    val winnerTeam: Team? = null,
    val winnerPlayer: UUID? = null,
) : MinigameEvent()

/**
 * Published when a player starts spectating, or when their reason for spectating changes.
 *
 * @property playerId UUID of the player now spectating
 * @property reason why they are spectating
 * @property previousReason the reason they were spectating before, or null if they were
 *   playing until now — the discriminator between "entered spectator mode" and "was
 *   already a spectator, for a different reason"
 */
class SpectatorAddEvent(
    val playerId: UUID,
    val reason: SpectatorReason,
    val previousReason: SpectatorReason? = null,
) : MinigameEvent()

/**
 * Published when a player stops spectating and returns to play.
 *
 * @property playerId UUID of the player returning to play
 * @property reason why they had been spectating
 */
class SpectatorRemoveEvent(
    val playerId: UUID,
    val reason: SpectatorReason,
) : MinigameEvent()

/**
 * Published when a generator is about to produce.
 *
 * Cancel to suppress this one production — an upgrade that pauses a captured generator,
 * a full-inventory check, an event mutator. Cancelling does not stop the generator; it
 * will offer again on its next interval.
 *
 * @property generator the generator producing
 * @property amount how many units it is about to produce, from its current tier
 */
class GeneratorSpawnEvent(
    val generator: Generator,
    val amount: Int,
) : CancellableMinigameEvent()

/**
 * Published when a generator changes tier.
 *
 * @property generator the generator that changed
 * @property previousTier the tier index before the change
 * @property newTier the tier index after the change
 */
class GeneratorTierChangeEvent(
    val generator: Generator,
    val previousTier: Int,
    val newTier: Int,
) : MinigameEvent()

/**
 * Published before a shop is shown to a player.
 *
 * Cancel to refuse the shop — during a grace period, for a spectator, or while the player
 * is mid-ability.
 *
 * @property playerId UUID of the player opening the shop
 * @property shop the shop being opened
 * @property categoryId the category to open at, or null for the shop's landing view
 */
class ShopOpenEvent(
    val playerId: UUID,
    val shop: Shop,
    val categoryId: String? = null,
) : CancellableMinigameEvent()

/**
 * Published after a purchase has been validated but before the price is taken.
 *
 * Cancel to refuse the sale; the player is not charged and receives nothing. This is where
 * perks alter what a purchase costs or hands over — a listener may mutate [grantedPayload]
 * to substitute what the player actually receives.
 *
 * @property playerId UUID of the buyer
 * @property entry the shop entry being bought
 */
/**
 * Published when a dead player's fate has been decided but not yet acted on.
 *
 * Cancel to take the player off the library's hands entirely: nothing is queued and — this
 * is the part worth noting — nothing is eliminated either, so a cancelled respawn cannot
 * silently still end someone's match. The game is then responsible for them.
 *
 * @property playerId UUID of the player who died
 * @property decision what the policy returned
 */
class RespawnScheduledEvent(
    val playerId: UUID,
    val decision: RespawnDecision,
) : CancellableMinigameEvent()

/**
 * Published once per whole second while a player waits to respawn.
 *
 * The hook for the "respawning in 3…" title, without every game polling the manager.
 *
 * @property playerId UUID of the waiting player
 * @property remainingTicks ticks left before respawn
 * @property remainingSeconds the same, rounded up — what you show
 */
class RespawnCountdownEvent(
    val playerId: UUID,
    val remainingTicks: Long,
    val remainingSeconds: Int,
) : MinigameEvent()

/**
 * Published at the moment of respawn, before the player is moved.
 *
 * Cancel to suppress the respawn — the player stays where they are and the queued entry is
 * gone. Mutate [point] to send them somewhere other than the resolved spawn.
 *
 * @property playerId UUID of the respawning player
 */
class RespawnEvent(
    val playerId: UUID,
    point: GamePoint?,
) : CancellableMinigameEvent() {
    /**
     * Where the player will be put, initially the point the decision or the spawn resolver
     * produced.
     *
     * Null means "leave them where they are" — a game with no fixed spawns, or a resolver
     * that had no arena to ask.
     */
    var point: GamePoint? = point
}

/**
 * Published after a purchase has been validated but before the price is taken.
 *
 * Cancel to refuse the sale; the player is not charged and receives nothing. This is where
 * perks alter what a purchase costs or hands over — a listener may mutate [grantedPayload]
 * to substitute what the player actually receives.
 *
 * @property playerId UUID of the buyer
 * @property entry the shop entry being bought
 */
class ShopPurchaseEvent(
    val playerId: UUID,
    val entry: ShopEntry,
) : CancellableMinigameEvent() {
    /**
     * What the player will receive, initially [ShopEntry.payload].
     *
     * Listeners may replace this to upgrade, downgrade or substitute the goods without
     * the shop definition knowing about them.
     */
    var grantedPayload: Any? = entry.payload
}
