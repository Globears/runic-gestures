# Runic Gestures

An addon for **Iron's Spells 'n Spellbooks** (Minecraft 1.21.1 / NeoForge) that adds gesture-based spellcasting.

Current state: **M1 complete** (data model + $1 recognition). The addon loads, registers a placeholder Rune Drawing Table block, a creative tab, the gesture keybind, the persistent/networked `runic_gestures:gestures` data component, and a placeholder gesture-cast packet. The $1 stroke processing and multi-slot matcher are implemented and covered by unit tests. The drawing canvas and server-side casting start in M2–M3.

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

## Notes

- The design and task breakdown are in `docs/IMPLEMENTATION.md`, so a fresh conversation can start with: "Read `docs/IMPLEMENTATION.md` and continue from M1."
- `neo_version` is `21.1.231` to use the locally cached NeoForge userdev. Iron's `1.21.1-3.16.4` is built against 21.1.200 and runs on 21.1.231.
- No mixins are used in M0/M1.
- Gesture points are stored as the resampled stroke in canvas coordinates (x right, y up). Rotation/scale normalization happens at match time, so normalization tuning does not require re-drawing templates.