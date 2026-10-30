# Grounds game presentation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Apply the accepted Grounds scoreboard and existing chat design to every Stage game.

**Architecture:** Add GameSidebar + GameSidebarRow + GameSidebarIcon and SidebarReadiness in library-minigame-api/minestom. Extend resourcepack with matching compact row icons and6..13-row geometry. Migrate the five game hosts and unify chat versions; deploy ordered immutable artifacts on Stage.

**Tech Stack:** Kotlin, Minestom26.3, Adventure, GLSL330, Gradle/JDK25, GitHub CI, Argo/Agones.

**Spec:** ../specs/2026-10-30-game-presentation-design.md

## Global Constraints
- Retain accepted Lobby output; native panel width110 (content106), left radius4/right square, same wordmark/separators/footer.
- Verified game canvases6..13 actual native rows; text fallback14/15 rows; no PUA before readiness.
- Per-player/per-match frames; network-wide chat delivery and preserved INSTANCE scoping.
- Current central chat: role-coloured sender names + native skin head where supported; no chat rank badges. System messages use Logo · context | body after verified readiness.
- Stage only; preserve Production Stable and existing runtime/maps/permissions/maintenance.

## Review Focus
- No capability at first spawn, delayed readiness, stale revisions and same-UUID reconnect: redraw only current player and keep fallback safe.
- Eight teams and GetDown viewer outside top five: keep teams and viewer, never silently drop current-player state.
- Long/localized text and non-ASCII status marks: bounded layout preserves numeric values and styles.
- Empty Match ID and variable size: remove row and native canvas shrinks without flicker.
- Concurrent duels, cross-proxy transfers, unverified/Bedrock recipients: no match/chat leakage or custom glyphs.

### Task1: Shared compact sidebar + readiness
Files: minestom/.../{GameSidebar,GameSidebarRow,SidebarReadiness}.kt and tests; SidebarFontLayout.kt.
Produces GameSidebar.create(player,title,icon), .setRows(rows), .timer, .matchId, .close(); .install() returns AutoCloseable readiness receiver. GameSidebarRow(icon,label,value?).
- [ ] Add tests for6..13-row width106 frames,14/15-row fallback, changing match ID, stable identities, bounded long labels/statuses and per-player readiness revisions; run RED.
- [ ] Implement shared renderer/readiness with lifecycle ownership, localization and priority for values; run GREEN/full build.

### Task2: Resourcepack geometry and icons
Files: SidebarFont.kt, ProductGraph.kt, gui.vsh and tests.
- [ ] Add contract tests for game font/icon advances and6..13 eligibility; unchanged lobby assets, excluded14/15 fallback; run RED.
- [ ] Extend exact native background classifier and generated8px game icons; no chat/world shader changes; run GREEN/full deterministic pack build.
- [ ] Capture actual native Minecraft6/13-row and lobby11/12-row canvases at GUI2/3/Auto, including fallback and opacity.

### Task3: Four existing game sidebars
Files in each game: Game.kt, Server.kt/module lifecycle, build.gradle.kts, affected tests/resources.
- [ ] Add presentation tests for team counts/status, progress/timer, GetDown top-five+self and localized SG stats; run RED.
- [ ] Migrate game-owned models to shared frame and install/close readiness once per host. Preserve match IDs and game rules. Run GREEN/full builds.

### Task4: Duel sidebar
Files: duel/match/{DuelMatch,DuelService}.kt, DuelMessage.kt/resources, DuelServer.kt and tests, build.gradle.kts.
- [ ] Test independent match/viewer frames, opponent/kit/rating/phase timer and teardown; run RED.
- [ ] Attach/refresh/close frame at existing spawn/tick/end/leave lifecycle. Preserve opponent identity from match authority; no proxy-local remote lookup. Run GREEN/full build.

### Task5: Consistent chat
Files: five game build.gradle.kts and chat/message tests; plugin-chat only if a concrete gap is found.
- [ ] Prove all game announcements use current SystemMessageRenderer + actual recipient readiness and player chat routes through current shared formatter with INSTANCE recipient scoping.
- [ ] Pin plugin-chat-minestom2.15.0 consistently; preserve per-game routing/moderation env and original texts. Test named context, role-coloured names, heads/glyph capability and literal message preservation.

### Task6: Review and Stage activation
- [ ] Run applicable full checks, native fixtures and fresh whole-change review; resolve material findings.
- [ ] Publish immutable API/pack then verify CDN hashes; Stage proxy allowlists first; immutable game images after prerequisites.
- [ ] Verify all six Stage game components (BedWars2x1/squads, Keystone, GetDown, SurvivalGames, Duel with both BedWars variants) and both proxies, active plugin versions, per-match scoping contracts and same-match friend/presence authority.
- [ ] Save rollback/proofs and remove only own temporary administrative transport.
