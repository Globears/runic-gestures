# Runic Gestures — Iron's Spells 'n Spellbooks 手势施法附属模组

## Context

目标：为 Iron's Spells 'n Spellbooks（NeoForge 1.21.1，`1.21.1-3.16.4`）制作独立附属模组 **Runic Gestures**。
玩家按住“手势施法键”时，用视角转动（yaw/pitch）在空中绘制轨迹；松开后用 **$1 识别器**与法术书槽位上的手势模板匹配，得到槽位 index，发给服务端；服务端复用原版 `attemptInitiateCast` 完成施法。
新增“符文绘制台”方块，玩家把法术书放入后，为每个法术槽位用鼠标绘制一个手势模板。

核心原则：**不改 Iron's 源码、不写 mixin（第一版）**，只依赖其公开 API/数据组件/网络入口。

---

## 一、已确认的需求决策

| 主题 | 决策 |
|---|---|
| 轨迹输入 | 视角转动轨迹：`x = yaw 增量`，`y = pitch 增量（抬头为正）` |
| 绘制期间移动 | 允许正常移动/跳跃 |
| 松手后视角 | 保持结束朝向，不回正 |
| 施法中按手势键 | 允许绘制；松手后按原版 QuickCast 语义中断 / 切换（见 §5.5） |
| 极短笔画（tap） | 不识别形状；重复“正在施放的法术”（=中断）或“上次手势施放的法术”（见 §5.6） |
| 手势绑定 | 按“法术书槽位 index”存储，同时记录绘制时的法术 ID；法术变化后手势过期 |
| 模板数量 | 每槽位 1 个模板，可重画覆盖 |
| 识别库 | $1（Dollar One），单笔画 |
| 旋转/方向 | 形状按指示角归一化后比较；额外方向门限（默认 ±30°）区分方向；缩放不变、平移不变 |
| 匹配判定 | 绝对分数阈值（默认 0.75）+ 与第二名的领先优势（默认 0.08）；不满足则失败 |
| 模板存储 | 法术书物品的自定义 DataComponent（随物品走） |
| 作用范围 | 仅 Curios `spellbook` 槽里装备的主法术书 |
| 模板识别位置 | 客户端识别，服务端只接收槽位并校验 |
| 施法后选择 | 不改变当前 `SpellSelection`（类似 QuickCast） |
| 失败消耗 | 不扣蓝、不进冷却、不施法 |
| 绘制反馈 | 世界空间粒子轨迹：固定半径球面、自然淡出、仅施法者可见、接受方块遮挡 |
| 绘制台 | 方块 + BlockEntity + Menu + Screen；占位美术；一个法术书槽；槽位标签；鼠标单笔画；保存/清除 |
| 绘制台测试模式 | 不做 |
| 配方 | 第一版不做（创造模式标签可获取），后续补 |
| 工程 | 独立 Gradle 项目，与当前仓库平级 |
| 命名 | mod id `runic_gestures`；显示名 “Runic Gestures”；包根 `io.github.globears.runicgestures` |
| 默认手势键 | 建议 `G`，可重绑定 |

---

## 二、架构总览

```
[客户端]
  手势键按下
    └─ 检查：非 GUI / 未施法 / 有装备法术书 / 有有效模板
       └─ 开始采样 yaw/pitch（每渲染帧）
          └─ 世界空间粒子轨迹（eye + look * R）
  手势键松开
    └─ 轨迹后处理 → $1 与所有槽位模板比较
       ├─ 失败/歧义 → 动作栏提示，结束
       └─ 成功 → GestureCastPacket(slotIndex, finalYaw, finalPitch)
                   │
[服务端]           ▼
  GestureCastPacket
    ├─ 取 Curios spellbook 槽的物品，校验 ISpellContainer
    ├─ 校验 slotIndex 存在法术、模板存在、模板 spellId 与当前法术一致
    ├─ 设置 serverPlayer 朝向为包内 finalYaw/finalPitch（保证施法方向一致）
    └─ spell.attemptInitiateCast(ItemStack.EMPTY, level, level, player,
                                 CastSource.SPELLBOOK, true, "spellbook")
         └─ 原版施法流程：mana/cooldown/event/CastType/onCast...
```

**关键简化**：服务端不需要 `SpellSelectionManager`，也不需要修改当前选择；直接用主法术书容器 + `attemptInitiateCast`。这样避开了全局 index 漂移和选择同步问题。

---

## 三、数据模型

### 3.1 手势模板

每个槽位一个模板：

```
GestureTemplate
  int slotIndex                  // SpellContainer 的槽位 index，不是 activeSpells 列表位置
  String spellId                 // 绘制时该槽位的法术 ID，用于过期校验
  float indicativeAngle          // $1 的指示角（centroid -> first point），用于方向门限
  List<Point2> points            // resample 后的 64 个点，画布坐标（y-up）
```

- `Point2`：两个 float，归一化到画布坐标（例如 [-1,1]）。
- 只保存处理后的 64 点，识别时不必重新 resample 模板；候选轨迹需要 resample。
- 版本字段 `version` 可选，建议加，便于以后迁移。

### 3.2 DataComponent

- 组件：`runic_gestures:gestures`
- 类型：`DataComponentType<GestureData>`，`GestureData` 内含 `List<GestureTemplate>`
- 注册：附属模组自己的 `DeferredRegister<DataComponentType<?>>`
- 必须同时 `persistent(Codec)` 和 `networkSynchronized(StreamCodec)`，否则客户端拿不到模板
- 大小估算：10 槽 × 64 点 × 2 float ≈ 5KB，可接受

### 3.3 存储位置

- 模板写在法术书物品的 DataComponent 上。
- 绘制台只修改“菜单槽里的那本法术书”；施法时读“Curios spellbook 槽里的那本法术书”。
- 绘制台为空时，槽位直接代理玩家已装备的 Curios 法术书（见 §7.1），此时两处是同一本书。
- 两本法术书是不同物品时，各自拥有自己的手势；只有装备的那本参与施法。

---

## 四、$1 识别设计

### 4.1 轨迹采样（施法时）

- 按渲染帧采样（`RenderFrameEvent` 或等效客户端帧事件），不按 20Hz tick。
- 记录：
  - `x = accumulatedYawDelta`（用 `Mth.wrapDegrees` 累积，允许跨 ±180°）
  - `y = startPitch - currentPitch`（抬头为正）
- 起始参考：按下手势键瞬间的 yaw/pitch。
- 过滤：
  - pitch 接近 ±90°（如 |pitch| ≥ 89°）→ 本次作废
  - 总路径长度太短 / 点数太少 → 作废
  - 相邻点距离过小 → 丢弃（降噪）
- 松开后：resample 到 64 点 → 识别。

### 4.2 $1 处理流程

1. Resample 到 64 点（按路径长度均匀重采样）。
2. 计算 centroid 与 indicative angle（centroid 到第一个点的角度）。
3. 形状比较：
   - 模板和候选都旋转 `-indicativeAngle`（形状归一化）
   - **统一按 max(width, height) 缩放**（保留宽高比，避免把“宽弧”和“窄弧”强行拉成一样）
   - 平移到原点
   - 逐点距离 → 标准 $1 分数
4. 方向门限：
   - `abs(wrapDegrees(candidateAngle - templateAngle)) <= 30°`
   - 门限不通过则视为不匹配（分数置 0 / 排除）
5. 多槽位比较：
   - 只比较“模板存在 + 模板 spellId == 当前槽位法术 ID”的槽位
   - 取最高分；若最高分 < 阈值 → 失败
   - 若存在第二名且 `best - second < margin` → 判定歧义，失败
   - 否则发送该槽位 index

### 4.3 配置项（客户端）

- `scoreThreshold` 默认 0.75
- `scoreMargin` 默认 0.08
- `directionGateDegrees` 默认 30
- `trailRadius` 默认 2.5
- `trailParticleDensity` 默认 1（每帧/每点）
- 建议加 debug 日志开关，打印每个槽位的分数

### 4.4 已知限制

- 起点/方向敏感：同一形状从不同位置起笔或反向画，会被方向门限/点序列判为不同。绘制台必须显示起点箭头和终点圆点，并提示“从箭头处起笔”。
- 圆形等闭合形状的 indicative angle 强依赖起点；这是方向敏感的必然结果。
- 因此阈值/门限必须可配置，便于实际测试后调整。

---

## 五、输入与客户端行为

### 5.1 键位

- 新 `KeyMapping`：`key.runic_gestures.gesture_cast`，默认 `G`，`KeyConflictContext.IN_GAME`，可重绑定。
- 使用 `isDown()` + 自行记录上升/下降沿（需要按住/松开语义，不是单次 consume）。

### 5.2 开始绘制的前置检查（客户端）

- `Minecraft.screen == null`
- 不在 spectator / 未死亡
- 玩家装备了主法术书（`Utils.getPlayerSpellbookStack`，Curios `spellbook` 槽）
- 法术书有 DataComponent，且至少一个“槽位有法术 + 模板 spellId 匹配”的手势
- 否则：动作栏提示（无法术书 / 未绘制手势），不开始记录
- **正在施法不是拒绝理由**（M5 起）：读条/引导期间允许开始绘制，见 §5.5。

### 5.3 绘制期间

- 允许移动。
- 世界空间粒子：
  - 每帧在 `eyePos + lookVec * trailRadius` 生成短寿命粒子（如 `ParticleTypes.ENCHANT`）
  - 仅客户端生成，其他玩家看不到
  - 固定半径，不做方块遮挡处理（已确认接受）
  - 按最小角距离节流，避免粒子爆炸
- 取消条件：
  - 手势键松开（正常结束）
  - 打开任意 Screen（原版 GUI / 绘制台）
  - 法术轮盘被打开（检测 `SpellWheelOverlay.instance.active`，需要完整 mod jar）
  - 死亡 / 切换世界 / 掉线
  - 注意：**自身或别人的施法开始/结束都不是取消条件**（见 §5.5）；绘制中途打开界面时，Iron's 自己也会取消当前施法（`ClientPlayerEvents.onPlayerOpenScreen`）。
- 输入抑制：
  - 绘制期间取消 `InputEvent.InteractionKeyMappingTriggered` 的 attack/use，避免误攻击/误右键
  - 不尝试用 mixin 屏蔽 Iron's 的其他自定义键（如 R/V）；第一版接受边缘情况

### 5.4 松开后

- 后处理 + 识别；失败则动作栏提示：
  - `message.runic_gestures.pitch_limit`
  - `message.runic_gestures.no_match`
  - `message.runic_gestures.ambiguous`
  - `message.runic_gestures.no_gestures`
  - `message.runic_gestures.too_short`（仅在 tap 解析不到目标时，见 §5.6）
- 成功：发送 `GestureCastPacket(slotIndex, finalYaw, finalPitch)`
- 极短笔画不发 `too_short`，而是解释为 tap（§5.6）
- 不在客户端预测施法/扣蓝；等服务端正常同步 cast state

### 5.5 与进行中的施法交互（M5）

**提交时机**：按下手势键只是开始采样，正在进行的读条/引导**继续正常执行**；松手并识别成功后，服务端才决定这次手势要做什么。因此画错、识别失败都**零代价**（不会取消旧施法；引导也不会因绘制而吃冷却）。极短笔画（tap）例外：那是主动指令，会中断或重复（见 §5.6）。

**判定**：服务端在收到 `GestureCastPacket` 时按自己的权威状态决定（见 `CastSwitchPolicy`），客户端不参与分支：

| 收包时服务端状态 | 画出的法术 | 行为 | 旧施法冷却 |
|---|---|---|---|
| 空闲 | 任意 | 正常施放 | — |
| LONG 读条中 | 同 | 只中断，不重放 | 不吃 |
| LONG 读条中 | 异 | 取消旧的 + 起手新的（朝向=手势终点） | 不吃 |
| CONTINUOUS 引导中 | 同 | 只中断 | **吃**（否则可无限重置引导） |
| CONTINUOUS 引导中 | 异 | 取消旧的 + 起手新的 | **吃** |
| 任意 | 异，但蓝不够/冷却/未学 | 什么都不做，旧施法继续 | 不产生 |
| 任意 | 异，但 `checkPreCastConditions` 失败（无目标等） | 旧的已被取消 + 原版报错 | 按原版 |

- 冷却规则逐字照抄原版：`cancelCast(triggerCooldown = castType != LONG)`；同法术分支由 `attemptInitiateCast()` 内部的 `Utils.serverSideCancelCast()` 处理（仅 CONTINUOUS 吃冷却）。
- 切换前只预检 `canBeCastedBy`（纯查询）。**不要**预检 `checkPreCastConditions`：它成功时会写 `additionalCastData`、发目标消息、甚至生成目标指示实体（如 `ScorchSpell`），不能调用两次。
- 同法术“只中断”依赖 `attemptInitiateCast()` 在 `isCasting()` 时的内部分支，不额外调用 `castSpell`。
- **静默**：不新增任何“已中断/已切换”提示，读条条与音效就是反馈。
- recast 类法术（`FlamingBarrage`、`EldritchBlast`、`ThunderStep` 等 INSTANT+recast）在段落之间 `isCasting == false`，所以每次绘制天然消耗一段，无需特殊处理；`SummonSwords` / `RaiseDead`（LONG+recast）每段是一次完整读条，读条中途打断**不消耗**段数。
- 已知限制：短读条（5-20 tick）可能在 1-1.5 秒的绘制过程中自然结束，此时“同法术”会变成**重放一次**（服务端只看收包瞬间的状态）。

### 5.6 极短笔画 = 重复施法（tap，M6）

**判定**（`GestureCastHandler.finish()`，优先级从高到低）：

1. 视角触界 → `pitch_limit`（最优先，不当 tap）
2. `采样点数 < 4` 或 `路径长度 < tapMaxPathLength`（**5.0°，默认灵敏度约 33px**）→ tap
3. 否则 → 正常形状识别

**tap 的目标（只有两级）**：

| 优先级 | 条件 | 目标法术 | 服务端行为 |
|---|---|---|---|
| 1 | `ClientMagicData.isCasting()` | 正在施放的法术 | `INTERRUPT`（读条免费 / 引导吃冷却） |
| 2 | 否则 | `lastGestureSpellId`（本次登录上次**手势**施放成功的法术） | `CAST`；有 active recast 时自动消耗下一段 |
| — | 解析不到 | — | `too_short`，什么都不做 |

- **解析方式**：按 spell id 在当前装备的法术书里找“法术匹配 + 模板存在”的最低槽位（`GestureLookup.findSlotForSpell`），不复用旧 slotIndex，所以换书/改槽不会选错法术。
- **“正在施法”级不做回退**：若正在引导卷轴或施放一个不在书里/没有模板的法术，tap 只尝试中断；解析失败就 `too_short`，绝不能把“我想停下”变成“我换了个法术”。
- **tap 不更新** `lastGestureSpellId`（保持“上次手势”语义），所以重复点击始终指向同一个法术。
- 复用同一套服务端校验与 M5 语义，无新包、无服务端状态、无配置项。
- 这个捷径让 M5 的“短读条重放”限制几乎消失：tap 只有约 100ms，5-20 tick 的读条基本不会在 tap 期间结束。

---

## 六、服务端

### 6.1 GestureCastPacket 处理

1. 取 `Utils.getPlayerSpellbookStack(serverPlayer)`。
2. `ISpellContainer.isSpellContainer(book)`，取 `ISpellContainer.get(book)`。
3. `SpellData data = container.getSpellAtIndex(slotIndex)`；若 `SpellData.EMPTY` → 拒绝。
4. 读法术书 DataComponent，校验 `template.spellId.equals(data.getSpell().getSpellId())`；不匹配 → 拒绝（防过期/防伪造）。
5. `CastSwitchPolicy.decide(magicData.isCasting(), magicData.getCastingSpellId(), spell.getSpellId())` → `CAST` / `INTERRUPT` / `SWITCH`。
6. 仅 `SWITCH`：先 `spell.canBeCastedBy(level, CastSource.SPELLBOOK, magicData, serverPlayer)`；失败则发原版错误并 **return**（不动旧施法）；成功则 `CancelCastPacket.cancelCast(serverPlayer, magicData.getCastType() != CastType.LONG)`。
7. `serverPlayer.setYRot(yaw); setXRot(pitch); setYHeadRot(yaw);`（在取消之后、施法之前），确保 `onCast` 读取的朝向与客户端结束朝向一致。
8. `spell.attemptInitiateCast(ItemStack.EMPTY, level, serverPlayer.level(), serverPlayer, CastSource.SPELLBOOK, true, "spellbook")`：`INTERRUPT` 时它内部取消旧施法并返回 false；`CAST`/`SWITCH` 时正常起手。
9. 失败时原版会发 action bar 错误（mana/cooldown/unlearned）；不需要额外处理。

### 6.2 安全边界

- 客户端只发槽位，不发法术 ID / 等级；服务端从物品解析。
- 客户端识别可被伪造，但效果等价于现有 `QuickCastPacket`，不引入新的作弊面。
- 打断/切换同样等价于原版快捷施法：客户端无法获得超出 QuickCast 的能力（连续施法的冷却规则也原版一致）。
- 服务端校验模板 spellId，避免槽位换法术后旧手势误放新法术。

---

## 七、符文绘制台

### 7.1 方块与容器

- 方块：`runic_gestures:rune_drawing_table`
- BlockEntity：一个 `ItemStackHandler` 槽（法术书）
- Menu：一个 slot；`mayPlace` 只接受 `curios:spellbook` 标签且 `ISpellContainer.isSpellContainer`
- Screen：客户端 GUI
- 占位美术：
  - 方块模型使用原版材质引用（如 `minecraft:block/enchanting_table_*` 风格）或简单 cube
  - GUI 背景用 `GuiGraphics.fill` 画深色面板 + 网格，不依赖自定义贴图
- 破坏方块时掉落法术书
- 打开 GUI 时，如果方块实体本身没有法术书、而玩家 Curios `spellbook` 槽里装备了法术书，则书槽直接代理那本已装备的书（`EquippedSpellbookContainer`）：右键绘制台即可直接编辑，无需先把书从饰品栏取出。
  - 物品不离开 Curios 位置，手势 DataComponent 直接写在装备中的书上；关闭/崩溃/断线都不会复制或丢失
  - 取出书槽里的书 = 卸下饰品；放入另一本 = 装备到 spellbook 槽
  - 方块实体里已有法术书时优先显示方块实体里的那本，玩家装备的书保持在饰品栏
- 加入创造模式标签；第一版不做配方

### 7.2 GUI 交互

- 左侧：法术书槽 + 槽位标签（用 `SpellSlot.spellData().getSpell().getSpellIconResource()` 显示图标）
- 中间：方形绘图画布
- 底部：`保存` / `清除`
- 只显示有法术的槽位；空槽不显示
- 选中槽位时显示已保存手势（如果有），带起点箭头 + 终点圆点 + 方向提示
- 单笔画：
  - 鼠标按下开始新草稿（替换当前草稿）
  - 拖动绘制；离开画布则钳制到边界
  - 鼠标松开结束
- `保存`：
  - 草稿太短 → 提示，不保存
  - 处理成 64 点 + indicativeAngle，发 `SaveGesturePacket(containerId, slotIndex, points, angle)`
  - 服务端校验菜单/物品/槽位/法术后写入 DataComponent
- `清除`：清空草稿；再点保存时删除该槽位模板（或提供独立删除按钮，二选一，建议空草稿+保存=删除）
- 切换槽位：丢弃未保存草稿（第一版不做草稿缓存/提示）
- 过期模板（spellId 不匹配）：标签显示警告图标；仍可重画/清除；不参与识别
- 不做“试画”按钮；不做实时匹配预览

### 7.3 画布坐标

- 画布中心为原点，x 向右为正（右转），y 向上为正（抬头）
- 屏幕 y 向下，渲染/取点时要翻转
- 模板与施法轨迹使用同一坐标系，保证方向门限一致
- 建议画网格 + 中心十字 + 文案提示：“上 = 抬头，右 = 右转，从箭头处起笔”

---

## 八、网络包

| 包 | 方向 | 内容 |
|---|---|---|
| `GestureCastPacket` | C→S | `int slotIndex`, `float finalYaw`, `float finalPitch` |
| `SaveGesturePacket` | C→S | `int containerId`, `int slotIndex`, `List<Point2> points64`, `float indicativeAngle` |

- 使用附属模组自己的 `RegisterPayloadHandlersEvent` 注册。
- 服务端处理用 `context.enqueueWork(...)`。
- `SaveGesturePacket` 校验：玩家当前打开的是 RuneTableMenu、containerId 匹配、槽位物品是法术书、slotIndex 有法术；服务端不信任客户端传来的 spellId（自己从物品读）。
- 可选：保存成功后给客户端一个确认包/动作栏提示；先依赖菜单 slot 同步。

---

## 九、工程与依赖

- 独立 Gradle 项目，建议目录：`D:\JustEnoughProjects\runic-gestures`（与 `iron spells` 平级）
- NeoForge `21.1.200`，MC `1.21.1`，Java 21，Parchment `2024.11.17`
- 依赖：
  - Iron's **完整 jar**（不是只有 `api` classifier）：`io.redspace:irons_spellbooks:1.21.1-3.16.4`
    - Maven：`https://code.redspace.io/releases`
    - 或把本仓库 `gradlew build` 产物放 `libs/` + `flatDir`
  - Curios 9.x（`Utils.getPlayerSpellbookStack`、Curios 槽）
  - NeoForge 21.1.x
- `neoforge.mods.toml` 声明依赖 `irons_spellbooks`，版本建议 pin `[1.21.1-3.16.4,1.21.2)`
- 第一版无 mixin；后续若需要屏蔽 Iron's 的 R/V 键或改轮盘，再加
- `$1` 算法自行实现并注明算法来源；不直接拷贝受限制的第三方代码

### 包结构建议

```
io.github.globears.runicgestures
  RunicGestures.java
  Config.java
  registry/ (Block, Item, BlockEntity, Menu, DataComponent, Keybind, Payload)
  gesture/ (GestureTemplate, GestureData, GestureProcessing, DollarOne, GestureMatch)
  network/ (GestureCastPacket, SaveGesturePacket)
  client/ (GestureInputHandler, GestureTrail, RuneTableScreen)
  common/ (RuneTableBlock, RuneTableBlockEntity, RuneTableMenu)
```

---

## 十、测试与验证

### 10.1 单元测试（不依赖 Minecraft）

- $1：同一手势平移/缩放 → 高分
- $1：旋转 45° → 形状分高但方向门限拒绝
- $1：反向绘制 → 低分/拒绝
- $1：不同手势 → 低于阈值
- 直线/圆/闭合形状/退化单点 → 不崩溃
- 阈值 + margin 的歧义判定

### 10.2 手动客户端测试

1. 放置绘制台，放入法术书，为 2-3 个槽位绘制不同手势，保存。
2. 退出 GUI，装备法术书，按住 G 画手势，确认粒子轨迹、识别、服务端施法。
3. 检查：法力/冷却/未学习/无目标等错误由原版正常提示。
4. 检查：不改变当前 SpellSelection；轮盘/HUD 原选择不变。
5. 检查：槽位换法术后手势过期、不施放、绘制台提示。
6. 检查：pitch 触界、太短、无匹配、歧义、无手势、未装备法术书。
7. 检查：施法中按 G **可以**绘制；读条中画异法术=切换、画同法术=中断（无重放）；引导中打断按原版吃冷却；打开 GUI/轮盘取消绘制；死亡/切世界重置。
8. 检查：世界重载后模板仍在；两本不同法术书各自模板独立。
9. 多人：两个玩家各自模板；粒子只有自己可见。
10. 边界：贴墙粒子被遮挡（已接受）；第三人称；移动中绘制。

---

## 十一、风险与后续

1. **方向/起点敏感**可能导致玩家觉得识别苛刻：先用可配置阈值/门限，实际测试后调；绘制台起点箭头很关键。
2. **pitch ±90°** 限制垂直手势：只作废，不做动态参考系。
3. **世界粒子遮挡**：已接受；若后续觉得不可接受，再升级为按射线命中距离钳制或无深度渲染。
4. **客户端识别可伪造**：等价于 QuickCast，接受。
5. **版本耦合**：依赖 Iron's 完整 jar；其内部行为可能升级变化，pin 版本。
6. **默认键冲突**：`G` 可重绑定；绘制期间不屏蔽 Iron's 的 R/V，属于已知边缘情况。
7. **tap 误触会真的施法**：极短笔画以前是安全的空操作，M6 起会中断/重复法术。阈值 `tapMaxPathLength`（默认 5.0°，灵敏度约 33px），太敏感就降到 3.0，太难触发就升到 6.0~8.0。
8. **tap 只认手势法术**：`lastGestureSpellId` 只记录手势施放成功的法术（不记录 V 键/快捷键/卷轴），且不跨会话保留；重连后第一次 tap 需要先画一次。
9. **短读条的同法术重放**：松手时服务端按当前状态判定，5-20 tick 的 LONG 法术可能在绘制期间自然结束，于是“同法术”变成重放一次。这是 M5 决策 4 的已知限制；tap 路径几乎不受影响。
10. **后续可选**：试画模式、屏幕辅助轨迹、附近玩家可见、配方/正式美术、屏蔽其他键的 mixin。

---

## 十二、实现任务拆分（可执行 checklist）

> 这不是重复的设计文档，而是按依赖排序、每项都有产出/验收标准的任务清单。
> 顺序：M0 → M1 → M2 → M3 → M4 → M5 → M6。M2/M3 在 M1 完成后可部分并行，但单人开发建议顺序推进。

### M0 — 工程骨架

| 任务 | 产出 | 验收 |
|---|---|---|
| M0.1 创建独立 Gradle 项目 | `D:\JustEnoughProjects\runic-gestures`：`settings.gradle`、`build.gradle`、`gradle.properties`、wrapper、`src/main/java`、`src/main/resources/META-INF/neoforge.mods.toml`、`pack.mcmeta` | `gradlew runClient` 能启动，日志中出现 `Runic Gestures`，与 Iron's/Curios 共存 |
| M0.2 基础注册 | 主类 `RunicGestures`；Block/Item/BlockEntity/Menu/DataComponent/CreativeTab 的 DeferredRegister；占位方块与方块物品 | 创造模式标签中出现方块；方块可放置/破坏 |
| M0.3 客户端注册 | KeyMapping（默认 `G`）、Payload 注册、Client Config、MenuScreen 注册 | 控制设置中出现手势键；无注册崩溃 |
| M0.4 依赖验证 | 确认能编译引用 `Utils.getPlayerSpellbookStack`、`ISpellContainer`、`SpellData`、`AbstractSpell.attemptInitiateCast` | 写一个临时客户端命令打印装备法术书的槽位，确认 API 可用（验证后删除） |

### M1 — 数据模型与 $1 算法

| 任务 | 产出 | 验收 |
|---|---|---|
| M1.1 手势数据模型 | `Point2`、`GestureTemplate`、`GestureData`；Codec + StreamCodec；`GESTURES` DataComponent（persistent + networkSynchronized） | 单元测试 round-trip；给书架物品写入组件后退出重进仍存在 |
| M1.2 轨迹处理 | `GestureProcessing`：resample 64、centroid、indicative angle、旋转归一化、统一缩放、平移、$1 分数、方向门限 | 单元测试：平移/缩放同形状高分；旋转 45° 被门限拒绝；反向低分；退化点不崩溃 |
| M1.3 多槽位匹配 | `GestureMatcher`：过滤过期模板、阈值、margin、返回 slot 或失败原因 | 单元测试：阈值失败、歧义失败、唯一最佳成功、过期模板排除 |
| M1.4 客户端配置 | `scoreThreshold`、`scoreMargin`、`directionGateDegrees`、`trailRadius`、debug 日志 | 配置文件生成；改值生效 |

### M2 — 符文绘制台

| 任务 | 产出 | 验收 |
|---|---|---|
| M2.1 方块与 BlockEntity | `RuneTableBlock`、`RuneTableBlockEntity`、`ItemStackHandler(1)`、NBT 持久化、破坏掉落 | 放入/取出法术书；退出重进内容保留；破坏方块掉书 |
| M2.2 Menu | `RuneTableMenu`、slot 只接受 `curios:spellbook` + `ISpellContainer`、`stillValid`、quickMove | 非法术书放不进去；两名玩家各自 GUI 正常 |
| M2.3 Screen 基础 | 深色面板 + 网格 + 法术书槽 + 槽位标签（法术图标）+ 选中态 | 打开 GUI 不崩溃；标签只显示有法术的槽位 |
| M2.4 画布绘制 | 鼠标单笔画、画布边界钳制、起点箭头/终点圆点、方向提示、保存/清除按钮 | 能画出一条连续线；离开画布不越界；切换槽位丢弃草稿 |
| M2.5 保存链路 | `SaveGesturePacket(containerId, slotIndex, points64, angle)`；服务端校验菜单/物品/槽位/法术；写入组件；空草稿=删除 | 保存后重开 GUI 仍显示；清除后模板消失；非法包被拒绝 |
| M2.6 过期显示 | 模板 spellId 与当前槽位法术不一致时显示警告；不参与识别 | 在铭文台换法术后回到绘制台能看到警告 |

### M3 — 手势施法

| 任务 | 产出 | 验收 |
|---|---|---|
| M3.1 输入状态机 | 手势键按住/松开；前置检查（GUI/死亡/spectator/法术书/模板）；打开 Screen 或轮盘取消；取消 attack/use | 按住开始、松开结束；打开背包取消（“施法中禁止”在 M5 已放开） |
| M3.2 轨迹采样 | 每帧 yaw/pitch 累积；yaw wrap；pitch 触界作废；最小长度/点数/去噪 | 慢速/快速画都能采样；触顶提示作废；太短不识别 |
| M3.3 粒子轨迹 | `eye + look * trailRadius` 生成短寿命粒子；按角距离节流；仅客户端 | 空中可见符文轨迹；其他玩家看不到；贴墙时可被遮挡（接受） |
| M3.4 识别与发包 | 调用 `GestureMatcher`；成功发 `GestureCastPacket(slotIndex, finalYaw, finalPitch)`；失败发动作栏消息 | 匹配成功/失败/歧义均有正确反馈 |
| M3.5 服务端施法 | 校验装备法术书、容器、槽位、模板 spellId；设置玩家朝向；`attemptInitiateCast(..., SPELLBOOK, true, "spellbook")` | INSTANT/LONG/CONTINUOUS 都能施放；不改变当前 SpellSelection |
| M3.6 端到端 | 法力不足、冷却、未学习、槽位过期、无目标等由原版处理 | 错误提示正确；失败不扣蓝不进冷却 |

### M4 — 打磨、调参与验证

| 任务 | 产出 | 验收 |
|---|---|---|
| M4.1 本地化 | `en_us.json`、`zh_cn.json`：按键、方块、GUI、动作栏消息、配置项 | 两种语言无缺失 key |
| M4.2 边界处理 | 死亡/切维度/掉线/换书/换槽位/多人/第三人称/移动中绘制 | 不崩溃、不残留状态、不误施法 |
| M4.3 识别调参 | 用真实绘制样本调整阈值/门限；debug 输出每槽位分数 | 常用手势稳定；相似手势可区分；误识别率可接受 |
| M4.4 构建与联调 | `gradlew build`；把 addon jar 与 Iron's/Curios 一起放入客户端/服务端 | 专用服务器 + 客户端均正常；无客户端类加载错误 |
| M4.5 文档 | README：操作方式、绘制台用法、配置、已知限制 | 新玩家能按文档完成一次手势施法 |

### M5 — 与进行中的施法交互（替代 M3.1 中“施法中按 G 无反应”）

| 任务 | 产出 | 验收 |
|---|---|---|
| M5.1 决策模型 | `gesture/CastSwitchPolicy`：`CAST` / `INTERRUPT` / `SWITCH` 纯函数 + 单测 | `gradlew test` 通过；4 个用例覆盖空闲/同法术/异法术/空 id |
| M5.2 客户端放行 | `GestureCastHandler.tryStart()` 不再因 `isCasting()` 拒绝；`shouldCancel()` 不再因施法取消；删除 `message.runic_gestures.casting` | 读条/引导中按 G 能开始绘制并显示轨迹；绘制中途读条结束不打断绘制 |
| M5.3 服务端语义 | `GestureCastPacket`：`SWITCH` 先 `canBeCastedBy` 预检再 `cancelCast(castType != LONG)`；`INTERRUPT` 交给 `attemptInitiateCast` 内部取消；朝向在取消后、施法前对齐 | §5.5 语义表全部成立；蓝不够时不放弃旧施法 |
| M5.4 验证 | 手动矩阵：读条/引导 × 同/异 × 蓝够/不够 × 延迟；recast 连续段；`SummonSwords` 打断不掉段 | 见 §10.2 第 7 条与 M5 验证清单 |

M5 手动验证清单：

1. 读条中画异法术 → 旧读条消失且不进冷却，新法术朝手势终点起手。
2. 读条中画同法术（读条未结束）→ 只中断，不扣蓝、不进冷却、不重放。
3. 引导中画同法术 → 中断并进冷却；画异法术 → 取消并进冷却后起手新法术。
4. 引导中画错（识别失败）或触 pitch 上限 → 引导继续；但**极短笔画（tap）= 主动中断**（见 §5.6）。
5. 目标法术蓝不够/冷却/未学 → 旧施法继续，出现原版报错。
6. `FlamingBarrage`/`EldritchBlast` 连画 N 次 = N 段；`SummonSwords` 读条中途打断不消耗段数、重画可续。
7. 100-200ms 延迟下重复 1/2；绘制中打开背包或按 V 换了法术。

### M6 — 极短笔画 = 重复施法（tap）

| 任务 | 产出 | 验收 |
|---|---|---|
| M6.1 解析逻辑 | `gesture/GestureLookup.findSlotForSpell`：按 spell id 找“法术匹配 + 模板存在”的最低槽位 + 单测 | `gradlew test` 通过；命中/无模板/过期/重复法术/空输入 5 个用例 |
| M6.2 客户端 tap 分支 | `tapMaxPathLength` 默认 5.0；`finish()` 在 `pitch_limit` 之后、形状识别之前分流；`lastGestureSpellId` 在成功识别时更新 | 3~4° 点按算 tap；6~10° 走识别；pitch 触界仍提示 `pitch_limit` |
| M6.3 目标解析 | 正在施法 → 该法术；否则上次手势法术；解析不到 `too_short`（施法中不回退） | tap 可中断读条/引导、可续 recast 段、可重复上次手势法术 |
| M6.4 验证 | 见下方清单 | 全部通过；`gradlew build` 通过 |

M6 手动验证清单：

1. LONG 读条中点 G → 中断，不扣蓝不进冷却，不重放。
2. CONTINUOUS 引导中点 G → 中断 + 原版冷却。
3. 引导卷轴（法术不在书里/无模板）时点 G → `too_short`，卷轴引导继续，绝不切换法术。
4. `FlamingBarrage` 段间点 G → 消耗下一段，不扣蓝不冷却。
5. 空闲时点 G → 重放上次手势法术（正常扣蓝/冷却）。
6. 换一本没有该法术的书后点 G → `too_short`；本次登录未画过手势就点 G → `too_short`。
7. 视角贴 ±90° 时点 G → `pitch_limit`（不当 tap）。
8. 100~200ms 延迟下重复 1/2/4 → 行为不变。

### 每项任务的统一完成标准

- 代码可编译，`gradlew build` 通过。
- 单元测试（M1）全部通过。
- 手动验收步骤写在任务说明里，测试后勾选。
- 不引入 mixin；如后续必须引入，单独评审并 pin 版本。
- 不修改 Iron's 源码。

### 建议的第一批提交

1. `chore: scaffold Runic Gestures addon project`
2. `feat: gesture data component + dollar-one recognition with tests`
3. `feat: rune drawing table block, menu, screen, save flow`
4. `feat: gesture casting keybind, trail, packet, server cast`
5. `chore: localization, config, docs, tuning`

### 首个可玩里程碑（建议对外演示的最小闭环）

完成 M0 + M1 + M3.1–M3.5（先不做绘制台，用调试命令或临时 GUI 写入一个模板），即可验证“按住 G 画手势 → 识别 → 服务端施法”。
之后再完成 M2，把绘制台补齐。