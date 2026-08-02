# library-minigame-api

The parts every Grounds minigame needs, written once, against neither engine.

```kotlin
dependencies {
    implementation("gg.grounds:library-minigame-api-core:<version>")
    implementation("gg.grounds:library-minigame-api-paper:<version>")    // or
    implementation("gg.grounds:library-minigame-api-minestom:<version>")
}
```

## The shape

`core` holds the model and knows nothing about Bukkit or Minestom. `paper` and `minestom`
hold the bindings — the code that turns model state into what a player actually sees.

That split is the whole design. State is engine-free, so it is testable without a server
and identical on both engines; effects are engine-specific, so each binding can use what
its engine does best. A game written against `core` moves between them.

```
core/       phases · timers · teams · events · spectators · sessions
            arenas · generators · shops · stats · freeze state
paper/      Minigame binding + spectator, block tracking, freeze, sidebar
minestom/   the same four, on Minestom
```

## Starting a game

Subclass the binding for your engine and override the phase hooks.

```kotlin
class MyGame(plugin: JavaPlugin) : PaperMinigame(plugin) {
    override val id = "mygame"
    override val displayName = "My Game"

    override fun onLoad() {
        teamManager.createTeam("red", "Red", TeamColor.RED, maxSize = 4)
        teamManager.createTeam("blue", "Blue", TeamColor.BLUE, maxSize = 4)
    }

    override fun onStartingPhase() {
        arena = loadArena()
        freeze.freeze()
        stateManager.createTimer("countdown", Duration.ofSeconds(10))
            .onTick { broadcast("${it.seconds}…") }
            .onComplete { stateManager.startMatch() }
            .start()
    }

    override fun onRunningPhase() {
        freeze.unfreeze()
        generators.startAll()
    }
}
```

`initialize()` wires the managers and starts the per-tick task that drives generators;
`shutdown()` releases everything. Forward joins, leaves and deaths in with
`handlePlayerJoin`, `handlePlayerLeave` and `handlePlayerDeath`.

## Arenas

An arena has no game-specific fields — no `bedLocation`, no `chestSpawns`. It has **named
point groups**, and each game decides what the names mean. Adding a mode never means
adding a field.

```kotlin
val map = arena("flare") {
    displayName("Flare")
    bounds(GameRegion.column(center, radius = 100.0))
    teamSpawn("red", GamePoint(10.5, 64.0, 10.5, yaw = 90f))
    point("objective:red", GamePoint(12.0, 64.0, 10.0))
    points("generator:gold", goldPoints)
}

map.teamSpawns("red")          // team:red, by convention
map.points("objective:red")    // whatever your game invented
map.isInside(playerPoint)      // boundary check
```

Coordinates are `GamePoint`, not `Location` or `Pos`, so one arena definition drives both
engines. The bindings convert at their own edge. There is no config-format dependency —
point your existing YAML, JSON or database loader at `ArenaBuilder`.

## Spectators

`SpectatorManager` owns *who* is spectating; the binding owns what that looks like.

```kotlin
spectators.add(playerId, SpectatorReason.ELIMINATED)
```

Install the binding once and that single call switches game mode, hides the player and
remembers what to put back if they return to play.

```kotlin
PaperSpectatorBinding.install(plugin, eventBus, spectators)
```

Spectating is deliberately independent of elimination: a player can be out but still
present, and a caster is neither. Games that want the usual coupling subscribe to
`PlayerEliminateEvent` and call `add`.

## Generators

A generator decides *when* something appears; a listener decides *what*. That is why
resource spawners, mob spawners and scoring tickers are the same object.

Intervals are in **ticks**, because real generators run faster than once a second.

```kotlin
generators.create(
    id = "gold-1",
    type = "gold",
    point = spawnPoint,
    tiers = listOf(
        GeneratorTier(intervalTicks = 600, amount = 1),
        GeneratorTier(intervalTicks = 300, amount = 1, label = "II"),
    ),
)
generators.onProduce { generator, amount -> dropItem(generator.point, amount) }
generators.startAll()

generators.upgrade("gold")   // every gold generator, one rung
```

`GeneratorSpawnEvent` is published before each production and can be cancelled — a paused
generator, a full inventory, an event mutator.

## Shops

The catalogue is inert data. Balances live in a `Wallet` you implement over whatever holds
the value — counted items, a profile service, a scoreboard. Goods are an opaque payload,
because `core` has no item type.

```kotlin
val catalogue = shop("mygame") {
    category("gear", Component.text("Gear")) {
        entry("sword", iron.price(4), payload = SWORD_ITEM)
        entry("bow", listOf(gold.price(3), iron.price(2)), payload = BOW_ITEM)
    }
}

val shopService = SimpleShopService(catalogue, MyWallet(), eventBus)
shopService.onFulfil { playerId, _, payload -> give(playerId, payload) }

when (val result = shopService.purchase(playerId, "sword")) {
    is PurchaseResult.Success -> …
    is PurchaseResult.InsufficientFunds -> tell(result.missing)   // the shortfall
    is PurchaseResult.Denied -> tell(result.reason)
    is PurchaseResult.UnknownEntry -> …
}
```

Either the full price is charged or nothing is — a multi-currency purchase that fails
part-way is refunded before it returns.

## Sessions and attributes

`AttributeKey<T>` is a typed, identity-compared key. It is how anything the API does not
model itself gets attached to a team, an arena, a generator or a player, without a
subclass and without a parallel `Map<UUID, …>`.

```kotlin
val OPEN_MENU = AttributeKey<MenuView>("open_menu")

sessions.of(playerId)[OPEN_MENU] = view
val view: MenuView? = sessions.of(playerId)[OPEN_MENU]   // no cast
```

Sessions are cleared automatically when a player leaves and at shutdown. Nothing here is
persisted; anything that must outlive the match belongs in a service.

## Blocks, freezing, sidebar

Three things every mode reimplements, here once per engine.

```kotlin
// tell the map apart from what players built, and put it back afterwards
val tracker = PaperBlockTracker(world)
Bukkit.getPluginManager().registerEvents(tracker, plugin)
if (!tracker.isTracked(event.block)) event.isCancelled = true
tracker.restoreAll()

// hold players still; the guard is the single source of truth
Bukkit.getPluginManager().registerEvents(PaperFreezeListener(freeze), plugin)
freeze.freeze(exemptions = staffIds)

// sidebar addressed by line index, 0 at the top
val sidebar = PaperSidebar(initialTitle = Component.text("My Game"))
sidebar.setLine(0, Component.text("Red: 3"))
sidebar.show(playerId)
```

The Minestom equivalents are `MinestomBlockTracker`, `MinestomFreezeListener` and
`MinestomSidebar`, installed on an `EventNode` instead of registered as listeners.

## Events

`MinigameEventBus` dispatches synchronously in priority order. `subscribe` returns a
`Subscription` you can detach.

Cancellable events (`ShopOpenEvent`, `ShopPurchaseEvent`, `GeneratorSpawnEvent`) let
perks, cosmetics and staff tooling change what a game does without the game knowing they
exist. The bus never short-circuits — every handler runs, so a later listener can observe
a veto — and a veto cannot be undone, so handler ordering cannot silently override it.

```kotlin
eventBus.on<ShopPurchaseEvent> { event ->
    if (inGracePeriod) event.cancel("not yet")
    else event.grantedPayload = upgraded(event.grantedPayload)
}
```

## Build

```bash
./gradlew build
./gradlew spotlessApply   # formatting is enforced by the build
```
