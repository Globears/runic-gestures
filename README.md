# Runic Gestures

**English** | [简体中文](README.zh-CN.md)

An addon for **[Iron's Spells 'n Spellbooks](https://www.curseforge.com/minecraft/mc-mods/irons-spells-n-spellbooks)** that lets you cast spells by **drawing glyphs in the air with your view**.

Instead of scrolling a spell wheel, hold the gesture key and trace a stroke by turning your head — a check mark, a circle, a zigzag — and the slot whose glyph matches is cast on release.

- **Minecraft** 1.21.1
- **Loader** NeoForge 21.1.200+
- **Requires** Iron's Spells 'n Spellbooks `1.21.1-3.16.4` or newer (Curios comes with it)

## Features

- **Gesture casting** — hold `G` (rebindable), draw a stroke with your view, release to cast. Recognition runs on the client with a $1 (Dollar One) single-stroke recognizer; the server validates the slot, the spell and the gesture template before casting.
- **Rune Drawing Table** — a new block with a spellbook slot. Pick a spell slot, draw its glyph with the mouse, save. One glyph per slot, redraw to overwrite.
- **Per-spellbook glyphs** — glyphs are stored on the spellbook item itself as a data component, so they travel with the book. If a slot's spell changes, its glyph is marked stale and ignored until you redraw it.
- **Particle trail** — the stroke is visualized with enchanted particles in front of your eyes while you draw. Client-side only: other players don't see it.
- **Tap shortcut** — a release with a stroke shorter than a few degrees (a "tap") casts the spell being cast (interrupting it) or the last spell you cast with a gesture, instead of being rejected.
- **Plays nice with Iron's** — drawing while a cast is already running is allowed: the same glyph interrupts it, another glyph switches to it. Failed casts cost no mana and start no cooldown.

## Installation

1. Install Minecraft 1.21.1 with NeoForge 21.1.200 or newer.
2. Install **Iron's Spells 'n Spellbooks** `1.21.1-3.16.4` or newer (plus anything it requires).
3. Drop the `runic_gestures-<version>.jar` into your `mods/` folder.
4. Launch the game.

Client-side only input handling, but the mod must be installed on **both** client and server (the cast is requested by the client and validated by the server).

## How to use

1. Get a **Rune Drawing Table** from the *Runic Gestures* creative tab (no crafting recipe yet).
2. Place it, right-click, and put your spellbook in the slot.
3. Select a spell slot, then draw its glyph on the canvas with your mouse. Press **Save**.
4. Take the spellbook out, equip it in your Curios spellbook slot.
5. Hold the gesture key (default `G`) and trace the same glyph with your view — the closer the shape, the better the match. Release to cast.

Notes:

- Up on the canvas = look up, right = turn right. Looking (almost) straight up or down while drawing discards the stroke.
- Opening a screen or the Iron's spell wheel cancels the stroke without casting.
- Attack and use are suppressed while you are drawing, so a gesture flick never punches or right-clicks.

## Configuration

`config/runic_gestures-client.toml` (client config, edits apply immediately):

| Key | Default | Description |
| --- | --- | --- |
| `scoreThreshold` | `0.1` | Minimum $1 score for a gesture to be accepted. |
| `scoreMargin` | `0.00` | Minimum lead over the second-best slot. |
| `directionGateDegrees` | `45.0` | Maximum angle difference between the drawn glyph and the template. |
| `tapMaxPathLength` | `5.0` | Strokes shorter than this (in view degrees) count as a tap instead of a shape. Raise it if short flicks are not recognized. |
| `trailRadius` | `2.5` | Distance in blocks in front of the eyes where trail particles spawn. |
| `trailParticleDensity` | `1` | Particles per accepted trail sample. |
| `debug` | `false` | Log gesture scores and matching details. |

## Building from source

```bash
./gradlew build     # jar in build/libs/
./gradlew runClient # dev client with Iron's Spells 'n Spellbooks loaded
./gradlew test      # unit tests for the recognizer, matcher, cast policy and glyph lookup
```

JDK 21 is required. `gradle.properties` pins `org.gradle.java.home` to a local JDK path — change it to your own JDK 21 install. The dev runtime downloads Iron's Spells 'n Spellbooks and its dependencies from the redspace, Curios, GeckoLib and PlayerAnimator Maven repositories, so an internet connection is needed on first launch.

## Credits

- **$1 Unistroke Recognizer** — the recognition approach follows Wobbrock, J.O., Wilson, A.D. and
  Li, Y. (2007). *Gestures without libraries, toolkits or training: A $1 recognizer for user
  interface prototypes.* Proceedings of UIST '07, ACM Press, pp. 159–168.
  <https://dl.acm.org/doi/10.1145/1294211.1294238>
  This mod is an independent Java implementation of the algorithm described in that paper (with a
  modified normalization step: uniform scaling by the longest side instead of stretching to a
  square); no code from the authors' reference implementation is included.
- **[Iron's Spells 'n Spellbooks](https://www.curseforge.com/minecraft/mc-mods/irons-spells-n-spellbooks)** (Iron431 / redspace) — this mod is an addon for it and casts through its public API;
  all spells, assets and gameplay belong to its authors.
- **NeoForge, Curios, GeckoLib, PlayerAnimator** — runtime dependencies of the above.

## License

[MIT](LICENSE) © 2026 Globear

Code and assets are free to use, modify and redistribute, including in modpacks — no permission needed. Attribution is appreciated but not required beyond keeping the copyright notice. Pull requests are welcome.