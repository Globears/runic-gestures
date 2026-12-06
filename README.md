# Runic Gestures

An addon for **Iron's Spells 'n Spellbooks** (Minecraft 1.21.1 / NeoForge) that adds gesture-based spellcasting.

Current state: **M0 project skeleton**. The addon loads, registers a placeholder Rune Drawing Table block, a creative tab, the gesture keybind, a data component scaffold, and a placeholder gesture-cast packet. Gesture recognition, the drawing canvas, and server-side casting start in M1–M3.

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

## Notes

- The design and task breakdown are in `docs/IMPLEMENTATION.md`, so a fresh conversation can start with: "Read `docs/IMPLEMENTATION.md` and continue from M1."
- `neo_version` is `21.1.231` to use the locally cached NeoForge userdev. Iron's `1.21.1-3.16.4` is built against 21.1.200 and runs on 21.1.231.
- No mixins are used in M0.