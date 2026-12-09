# Runic Gestures — 开发状态与清单 (Development notes)

> 面向开发者的进度/验收文档。面向玩家的模组介绍见根目录 [`README.md`](../README.md)，设计与任务拆解见 [`IMPLEMENTATION.md`](IMPLEMENTATION.md)。

An addon for **Iron's Spells 'n Spellbooks** (Minecraft 1.21.1 / NeoForge) that adds gesture-based spellcasting.

Current state: **M6 complete** (gesture casting works end to end, interacts with a cast that is already in progress, and supports a "tap" shortcut). The addon loads, registers the Rune Drawing Table block/menu/screen, a creative tab, the gesture keybind, the persistent/networked `runic_gestures:gestures` data component, and the gesture-cast packet. The $1 stroke processing, multi-slot matcher, cast-switch policy and tap lookup are covered by unit tests. Holding the gesture key samples the view rotation per render frame, displays a client-only particle trail, matches the stroke against the equipped spellbook's templates on release, and asks the server to cast the matching slot through Iron's normal `attemptInitiateCast` path. A stroke shorter than 5° is treated as a tap and repeats the spell being cast (interrupting it) or the last gesture spell.

## Requirements

- JDK 21 (this project pins Gradle to `D:/SoftWare/_Java_/jdk-21` in `gradle.properties`)
- Network access to the NeoForge, Curios, GeckoLib, PlayerAnimator, and redspace Maven repositories
- Iron's Spells 'n Spellbooks `1.21.1-3.16.4`

## Run

```bash
./gradlew runClient
```

The dev runtime includes Iron's Spells 'n Spellbooks plus its required dependencies, so the addon is loaded alongside them.

## M0 checklist

- [x] Standalone Gradle project, NeoForge 21.1.231
- [x] Iron's full jar + Curios + GeckoLib + PlayerAnimator + Irons Lib dependencies
- [x] Mod metadata, pack metadata, en_us/zh_cn language files
- [x] Rune Drawing Table block + BlockEntity + Menu + placeholder Screen
- [x] Creative tab entry
- [x] Gesture keybind (default `G`)
- [x] `runic_gestures:gestures` data component scaffold (`GestureData` / `GestureTemplate` / `Point2`)
- [x] Placeholder `GestureCastPacket` registration
- [x] Blockstate, models, loot table, mineable tag

## M1 checklist

- [x] `Point2` / `GestureTemplate` / `GestureData` with persistent + stream codecs and a version field
- [x] `GestureProcessing`: 64-point resample, centroid, indicative angle, rotation/scale/translation normalization, $1 score, direction gate
- [x] `GestureMatcher`: stale-template filtering, threshold, margin, typed success/failure result
- [x] Client config: `scoreThreshold`, `scoreMargin`, `directionGateDegrees`, `tapMaxPathLength`, `trailRadius`, `trailParticleDensity`, `debug`
- [x] JUnit 5 tests: codec round-trips, translation/scale/rotation/reversal behavior, degenerate strokes, threshold/margin/stale matching

Run the tests with:

```bash
./gradlew test
```

## M2 checklist

- [x] Rune Drawing Table block + BlockEntity with a single spellbook `ItemStackHandler`, NBT persistence, drops contents on break
- [x] `RuneTableMenu`: slot accepts only `curios:spellbook` tagged spell containers; `stillValid`; shift-click support
- [x] Screen: dark panel, grid, spellbook slot, spell-slot icons, selected/stale states
- [x] Mouse one-stroke canvas with clamping, start arrow, end dot, Save/Clear
- [x] `SaveGesturePacket`: menu/item/slot/spell validation, empty draft = delete
- [x] Stale templates (slot spell changed) shown with a warning and excluded from recognition

## M3 checklist

- [x] Input state machine: hold/release on the gesture key, pre-checks (screen/death/spectator/spellbook/templates), cancel on screen or spell wheel, suppress attack/use while drawing
- [x] Per-render-frame yaw/pitch sampling: `yaw` accumulated with wrap, pitch limit discard, minimum length/points, noise filtering
- [x] Client-only particle trail at `eye + look * trailRadius`, angle-throttled
- [x] Recognition on release with threshold/margin/direction gate; action-bar feedback; `GestureCastPacket` on success
- [x] Server-side validation (equipped spellbook, slot spell, template spell id), view alignment, and `attemptInitiateCast(..., CastSource.SPELLBOOK, true, "spellbook")`
- [x] Mana/cooldown/unlearned/target errors handled by Iron's; failed casts cost no mana and start no cooldown; current SpellSelection is untouched

Manual in-game verification (drawing table → equip book → hold `G` → cast) still requires a human tester; see `docs/IMPLEMENTATION.md` section 10.2.

## M5 checklist

- [x] `gesture/CastSwitchPolicy`: pure `CAST` / `INTERRUPT` / `SWITCH` decision with unit tests
- [x] Drawing starts and continues while Iron's is casting (no `isCasting()` gate in `GestureCastHandler`)
- [x] On release the server mirrors vanilla quick cast: pre-check `canBeCastedBy` before abandoning an ongoing cast, `cancelCast(castType != LONG)` on switch, `attemptInitiateCast` for the same-spell interrupt (cooldown only for CONTINUOUS)
- [x] View alignment happens after the cancel and before the new cast; no new payload fields, no config toggle
- [x] Recast spells keep working per-draw (segment per stroke); interrupting a LONG cast does not consume a recast segment
- [x] Docs (§5.5, §6.1, §11) and this document updated

## M6 checklist

- [x] `gesture/GestureLookup.findSlotForSpell`: resolves a spell id to the lowest slot that still has a matching template, with unit tests
- [x] `tapMaxPathLength` (default 5.0°): strokes shorter than that (or with fewer than 4 samples) are a tap, checked after `pitch_limit` and before shape recognition
- [x] Tap target: the spell currently being cast (`INTERRUPT`), otherwise the last spell cast with a gesture (`CAST`, consumes the next recast segment if active)
- [x] Unresolvable tap shows `too_short`; while casting it never falls back to another spell
- [x] `lastGestureSpellId` updated on every successful gesture match; no new packets, no server state, no config toggle
- [x] Docs (§5.4, §5.6, §11, M6) and this document updated

## Notes

- The design and task breakdown are in `docs/IMPLEMENTATION.md`, so a fresh conversation can start with: "Read `docs/IMPLEMENTATION.md` and continue from M6."
- `neo_version` is `21.1.231` to use the locally cached NeoForge userdev. Iron's `1.21.1-3.16.4` is built against 21.1.200 and runs on 21.1.231.
- Drawing is allowed while a spell is being cast. The ongoing cast keeps running during the stroke; on release the server applies vanilla quick-cast semantics (`gesture/CastSwitchPolicy`): the same spell's glyph interrupts it (never re-casts), another spell's glyph cancels it and starts the new one. A channeled cast pays its cooldown when interrupted, a long cast does not.
- A tap (stroke under 5°) is a shortcut: while casting it interrupts that cast, otherwise it recasts the last spell cast with a gesture (continuing a recast chain for free when one is active). It resolves through the equipped spellbook by spell id, so swapping books cannot select the wrong spell.
- Known limitation: because the decision uses the server's state when the packet arrives, a short LONG cast (5-20 ticks) may finish during the 1-1.5s stroke, in which case the same glyph re-casts instead of interrupting. A tap is short enough that this rarely happens.
- No mixins are used in M0–M6.
- Gesture points are stored as the resampled stroke in canvas coordinates (x right, y up). Rotation/scale normalization happens at match time, so normalization tuning does not require re-drawing templates.