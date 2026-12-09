# Runic Gestures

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
- **No mixins** — pure API addon, everything goes through Iron's normal `attemptInitiateCast` path.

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

## Status

Feature-complete for the core loop (drawing table → glyph → gesture cast → tap shortcut). Not done yet: crafting recipe, in-game documentation, and artwork (block models/textures are placeholders).

See [`docs/IMPLEMENTATION.md`](docs/IMPLEMENTATION.md) for the design and [`docs/DEVELOPMENT.md`](docs/DEVELOPMENT.md) for the milestone checklists.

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

## 中文简介

**符文手势**（Runic Gestures）是 **Iron's Spells 'n Spellbooks（铁魔法）** 的附属模组：不用滚轮选法术，而是**按住手势键、转动视角在空中画出符文笔画**，松手即施放与笔画匹配的那个法术。

- 新增方块 **符文绘制台**：放入法术书后，为每个法术槽位用鼠标画一个手势模板（目前仅创造模式可获取，暂无合成配方）。
- 手势存在法术书物品上，随书走；槽位法术变化后旧手势自动过期。
- 绘制时眼睛前方有附魔粒子轨迹（仅自己可见）。
- **轻点**（笔画极短）不是施法失败，而是重复当前正在施放的法术（=中断）或上一次用手势施放的法术。
- 施法中也能画：同一手势是中断，另一手势是切换；施法失败不扣蓝、不进冷却。
- 全模组不使用 mixin，只调用铁魔法的公开 API。

安装：Minecraft 1.21.1 + NeoForge + 铁魔法 `1.21.1-3.16.4` 以上，把 jar 丢进 `mods/` 即可（客户端与服务端都要装）。

开源协议：[MIT](LICENSE)，可自由修改、再分发、用于整合包；欢迎 PR。

致谢：手势识别算法参考 **$1 Unistroke Recognizer**（Wobbrock, Wilson & Li, UIST 2007），本模组为其论文算法的独立 Java 实现（归一化步骤有改动），未包含原作者参考实现代码；铁魔法及其 UI/法术内容版权归其作者所有。详见 [Credits](#credits)。