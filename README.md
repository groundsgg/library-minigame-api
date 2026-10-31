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
            arenas · generators · shops · respawns · stats · freeze state
paper/      Minigame binding + spectator, respawn, block tracking, freeze, sidebar
minestom/   the same five, on Minestom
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
engines. The bindings convert at their own edge.

### Loading them

`core` has no configuration-format dependency, so `ArenaCodec` speaks plain maps and lists
— the shape every config library already produces.

```kotlin
val data = YamlConfiguration.loadConfiguration(file).getValues(true)
val map = ArenaCodec.decode("bw-4-2-flare", data)

// and back, for an in-game setup command
config.createSection("arena", ArenaCodec.encode(map))
```

```yaml
displayName: Flare
world: bw-4-2-flare
bounds: { type: column, center: "0;64;0", radius: 100 }
groups:
  team:red: ["10.5;64;10.5;90;0"]
  objective:red: ["12;64;10"]
  generator:gold: ["20;64;20", "-20;64;-20"]
```

Points may be written as `"x;y;z"`, `"x;y;z;yaw;pitch"`, `[x, y, z]` or
`{x:, y:, z:, yaw:, pitch:}`, so an existing map file usually needs no rewriting. Errors
name their path (`groups.team:red[1]`) rather than saying "invalid point" against a file
with two hundred of them.

Arena attributes are deliberately outside the codec: `AttributeKey` is identity-compared
and typed, neither of which survives a round trip. Set them after decoding.

## Respawning

The death-to-respawn loop, which is the core cycle of almost every mode. A game calls
`requestRespawn` on death and stops thinking about it.

```kotlin
respawns.policy = RespawnPolicy.conditional(delayTicks = 100) { playerId ->
    teamManager.getPlayerTeam(playerId)?.attributes?.get(OBJECTIVE_ALIVE) == true
}

override fun handlePlayerDeath(playerId: UUID, killerId: UUID?, cause: String?) {
    super.handlePlayerDeath(playerId, killerId, cause)
    respawns.requestRespawn(playerId)     // respawn, or eliminate — the policy decides
}
```

`RespawnPolicy.after(ticks)`, `.never()` (the default) and `.conditional(ticks) { … }`
cover most modes; anything else is a lambda over what your game already knows.

An `Eliminate` decision marks the player eliminated *and* moves them to spectating, if the
manager was given a team manager and a spectator manager — the coupling every elimination
mode wants, opt-in rather than assumed.

Where a player lands comes from the decision, or failing that from `teamSpawnFor`, which
reads the arena's `team:<id>` group. Teams with several spawns hand them out by the
player's stable position in the team, so four players land on four pads.

```kotlin
PaperRespawnBinding.install(eventBus, world, spectators)
```

That binding does the moving: it takes the player out of spectating, restores health,
hunger, fire and fall distance, and teleports — in that order, so a player respawning out
of a void cannot die again inside their own respawn. `RespawnCountdownEvent` fires once
per second for the "respawning in 3…" title.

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

### The Grounds sidebar (Minestom)

`GroundsSidebar` is the frame every game and the lobby share. The game fills the body;
the frame draws the rest in the Grounds Minecraft Mini-CD colours.

```
[G] grounds.gg     sidebar title: signet and wordmark, gold.primary bold
                   blank
SurvivalGames      the title, text.primary unless it has a colour; omitted when empty
#3f9a1c2e          match short id, text.secondary; omitted without a match
Map Ruins          your lines: label text.secondary, value text.primary
Kills 3
```

The G signet shows once plugin-chat has confirmed the player's resource pack
(`grounds:chat-font-ready`); until then the header is the wordmark alone. For the lobby,
`GroundsSidebar.create(player, null as Component?)` gives the header and your lines only.

```kotlin
// one per player, so values and translations can differ between players
val sidebar = GroundsSidebar.create(player, "SurvivalGames")

sidebar.setLines(
    listOf(
        GroundsSidebar.row("Map", map.displayName),
        GroundsSidebar.row(messages.render(KILLS, player), Component.text(kills)),
        Component.empty(),                       // a blank line of your own
        Component.text("Deathmatch in 2:00"),
    )
)
// or, for rows only
sidebar.setRows(listOf(Component.text("Kills") to Component.text(kills)))

sidebar.close() // on leave
```

Call `setLines` as often as you like: lines keep their ids and only changed lines are
sent, so nothing flickers. Score numbers are hidden. A game has 12 lines to fill.

## Branded lobby sidebar

`BrandedSidebar.create(player, fontReady)` opts a lobby into the fixed three-section
frame without changing `GroundsSidebar` or its game/match identifiers. Render a
`SidebarPresentation(serverKind, sections)` with exactly three `SidebarSection`s;
`close()` removes the viewer and is safe to repeat.
The optional `SidebarPresentation.matchId` appears as `#` plus its first eight
characters directly above the domain; null or blank removes that native row and moves the domain up.

The ready frame has eleven rows, or twelve with a match ID. Confirmed `grounds:sidebar` assets provide the
full-width rounded header, separators and optional pixel icons on a 110px native
panel. The callback must reflect a
successful load of the new font pack, not older chat-font readiness. Without it,
bounded default-font text and a vanilla-space anchor give a stable 108px panel
without new PUA characters. Null values show `—`; overlong components are fitted.
Data fetching, permissions and discovery belong to the consumer.

The branded reference layout uses an optional `SidebarIcon` on each `SidebarSection`
(`RANK`, `COINS`, `FRIENDS`). The ready presentation keeps eleven/twelve actual rows:
separators at 0/9, label/value pairs at 1/2, 4/5 and 7/8, optional match ID at
10, and domain at 10 or 11. The optional `SidebarSection.playerHead` uses a native
eight-pixel player sprite in place of the rank symbol. Its full-width header and 106px content budget correspond
to the matching local resourcepack fixture. Both separators have seven GUI pixels of visible padding to their neighbouring objects.
The native body background supplies the entire canvas, including the logo area,
and reaches the exact viewport edge while respecting native opacity.
Left corners are rounded; the right edge is square. The text-only fallback
uses fourteen/fifteen rows to stay outside the graphical canvas signature,
remains bounded and sends no pack glyphs.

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

## Live sidebar language

`SidebarLocale.localeOf(player)` selects the committed server preference before the
client language. Apply saved tags with `SidebarLocale.set(player, tag)` on the host
scheduler; null or blank follows the real client language without changing
`Player.locale`. The settings module loads preferences and refreshes them through
network-wide invalidations. `SidebarLocale.observe(player, redraw)` returns a
subscription that must be closed when its connection or module stops.

Game frames resolve translatable rows in that locale automatically. Games that
supply already-rendered labels must register `frame.onLocaleChange(Runnable { ... })`
to rebuild those labels from their existing translations. The callback updates the
same frame, including while hidden. `GameSidebar.install()` handles client-language
changes; saved preferences are applied by the settings module. Close frames normally
to release both visibility and language observers.
