# Runic Gestures

An addon for **Iron's Spells 'n Spellbooks** (Minecraft 1.21.1 / NeoForge) that adds gesture-based spellcasting.

Current state: **M3 complete** (gesture casting works end to end). The addon loads, registers the Rune Drawing Table block/menu/screen, a creative tab, the gesture keybind, the persistent/networked `runic_gestures:gestures` data component, and the gesture-cast packet. The $1 stroke processing and multi-slot matcher are covered by unit tests. Holding the gesture key samples the view rotation per render frame, displays a client-only particle trail, matches the stroke against the equipped spellbook's templates on release, and asks the server to cast the matching slot through Iron's normal `attemptInitiateCast` path.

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
- [x] Client config: `scoreThreshold`, `scoreMargin`, `directionGateDegrees`, `trailRadius`, `trailParticleDensity`, `debug`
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

- [x] Input state machine: hold/release on the gesture key, pre-checks (screen/casting/death/spectator/spellbook/templates), cancel on screen or spell wheel, suppress attack/use while drawing
- [x] Per-render-frame yaw/pitch sampling: `yaw` accumulated with wrap, pitch limit discard, minimum length/points, noise filtering
- [x] Client-only particle trail at `eye + look * trailRadius`, angle-throttled
- [x] Recognition on release with threshold/margin/direction gate; action-bar feedback; `GestureCastPacket` on success
- [x] Server-side validation (equipped spellbook, slot spell, template spell id), view alignment, and `attemptInitiateCast(..., CastSource.SPELLBOOK, true, "spellbook")`
- [x] Mana/cooldown/unlearned/target errors handled by Iron's; failed casts cost no mana and start no cooldown; current SpellSelection is untouched

Manual in-game verification (drawing table → equip book → hold `G` → cast) still requires a human tester; see `docs/IMPLEMENTATION.md` section 10.2.

## Notes

- The design and task breakdown are in `docs/IMPLEMENTATION.md`, so a fresh conversation can start with: "Read `docs/IMPLEMENTATION.md` and continue from M4."
- `neo_version` is `21.1.231` to use the locally cached NeoForge userdev. Iron's `1.21.1-3.16.4` is built against 21.1.200 and runs on 21.1.231.
- No mixins are used in M0–M3.
- Gesture points are stored as the resampled stroke in canvas coordinates (x right, y up). Rotation/scale normalization happens at match time, so normalization tuning does not require re-drawing templates.