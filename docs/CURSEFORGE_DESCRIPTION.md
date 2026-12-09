# Runic Gestures

*Draw your spells in the air. Literally.*

<!--
  Cover image / video go here.
  ![Runic Gestures](https://i.imgur.com/your-cover.png)
-->

Tired of scrolling a spell wheel while a zombie eats your face? **Runic Gestures** is an addon for **Iron's Spells 'n Spellbooks** that lets you cast by *drawing with your view*.

Hold the gesture key, turn your head to trace a shape — a check mark, a circle, a little lightning bolt — and let go. Whatever glyph you drew, that's what gets cast.

---

## How it actually feels

1. Put your spellbook on a **Rune Drawing Table** and draw a glyph for each spell slot with your mouse.
2. Take the book with you.
3. In combat, hold **G** and trace that same glyph by turning your head. Release.

The closer your shape, the better the match. Forget your own glyph? You'll find out fast.

---

## What's inside

- **Glyphs live on the spellbook**, not in a menu somewhere. Different books, different glyphs — and if a slot's spell changes, its old glyph politely marks itself as stale.
- **Enchanted particle trail** shows the stroke in front of you while you draw. Only you can see it, so nobody knows you're about to do something.
- **Tap to repeat** — a tiny flick (shorter than a few degrees) isn't a failed gesture. It re-casts the spell you're currently casting (interrupting it) or the last spell you cast by gesture. Perfect for chaining a recast spell.
- **Works mid-cast** — you can start drawing while a spell is already going. Same glyph interrupts it, a different glyph switches to it.
- **Mistakes are free** — a failed cast costs no mana and starts no cooldown.
- **No mixins.** Everything goes through Iron's public API, so it plays nice with other addons.

---

## Settings you'll probably want to poke

Config lives in `config/runic_gestures-client.toml` and applies instantly — no restart.

- `scoreThreshold` — how picky recognition is (lower = more forgiving)
- `directionGateDegrees` — how much rotation error is allowed
- `tapMaxPathLength` — how short a stroke counts as a "tap"
- `trailRadius` / `trailParticleDensity` — the particle trail
- `debug` — print match scores to the log, great for tuning your own glyphs

---

## Requirements

- **Minecraft** 1.21.1
- **NeoForge** 21.1.200 or newer
- **Iron's Spells 'n Spellbooks** `1.21.1-3.16.4` or newer (bring its dependencies, Curios included)

Install it on **both client and server**. The client draws and recognizes, the server does the actual casting and validation.

---

## FAQ

**Is this a client-side cheat?**
No. The client only recognizes the stroke; the server re-checks the spellbook, the slot, the spell and the glyph before casting. Worst case, a hacked client is equivalent to quick-cast.

**Does it work with modded spells?**
Any spell that sits in your spellbook's slots works, as long as it goes through Iron's normal cast path — which includes most addons.

**Can I use it in a modpack?**
Yes, please do. MIT licensed, no permission needed.

**Does it work with a controller / keyboard mouse?**
It reads your view rotation, so whatever you use to look around is what you draw with.

---

## Feedback

Bugs, ideas, "my glyph never matches" — all welcome in the issue tracker.

<!-- ![Drawing a glyph](https://i.imgur.com/your-screenshot.png) -->

---

### 中文简介

*在空中把法术“画”出来。*

**符文手势**（Runic Gestures）是铁魔法（Iron's Spells 'n Spellbooks）的附属模组：不用滚轮选法术，按住手势键、转动视角画一个符文，松手就施放对应的法术。

玩法很简单：把法术书放进**符文绘制台**，给每个法术槽位用鼠标画一个手势；在战斗里按住 `G`，用视角照着画一遍，松手。形状画得越像，匹配分越高。

亮点：

- 手势存在**法术书本身**上，换书即换一套手势；槽位法术变了，旧手势会自动标记过期。
- 绘制时眼前有**附魔粒子轨迹**，只有自己看得到。
- **轻点**（极短的笔画）不是失败，而是重复当前法术（=中断）或上一次用手势放的法术。
- 施法中也能画：同一手势中断，另一手势切换。
- 施法失败不扣蓝、不进冷却。
- 不使用 mixin，全程走铁魔法公开 API。

需要 Minecraft 1.21.1 + NeoForge 21.1.200+ + 铁魔法 `1.21.1-3.16.4` 以上，客户端与服务端都要装。配置在 `config/runic_gestures-client.toml`，改完即时生效。MIT 协议，随便塞进整合包。

欢迎在 issue 区反馈问题或想法。