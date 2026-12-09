# 手势施法（Runic Gestures）

[English](README.md) | **简体中文**

**Iron's Spells 'n Spellbooks（铁魔法）** 的附属模组：**转动视角在空中画出符文笔画来施法**。

不用滚轮翻法术槽 —— 按住手势键，转头画出勾、圆圈、折线之类的笔画，松手即施放与你画的手势匹配的那个法术。

- **Minecraft** 1.21.1
- **加载器** NeoForge 21.1.200+
- **前置** Iron's Spells 'n Spellbooks `1.21.1-3.16.4` 或更新（Curios 随其自带）

## 特性

- **手势施法** —— 按住 `G`（可重绑定），用视角画一笔，松手施法。识别在客户端用 $1（Dollar One）单笔画识别器完成；服务端在真正施法前校验槽位、法术与手势模板。
- **符文绘制台** —— 新增方块，带一个法术书槽。选中法术槽位、用鼠标画出该槽位的手势、保存即可。每槽位一个手势，重画即覆盖。
- **手势随法术书存储** —— 手势以数据组件形式存在法术书物品上，跟着书走。若某槽位的法术变了，该槽位的手势会被标记为“已过期”并忽略，直至重画。
- **粒子轨迹** —— 绘制时在视野前方用附魔粒子显示出笔画。仅客户端可见，其他玩家看不到。
- **轻点快捷施法** —— 笔画短于数度（“轻点”）不会被判为失败，而是重复正在施放的法术（相当于中断）或上一次用手势施放的法术。
- **与铁魔法施法流程兼容** —— 施法中也可以画：同一手势是中断当前施法，另一手势是切换。施法失败不扣蓝、不进冷却。

## 安装

1. 安装 Minecraft 1.21.1 与 NeoForge 21.1.200 或更新版本。
2. 安装 **Iron's Spells 'n Spellbooks** `1.21.1-3.16.4` 或更新版本（及其所需前置）。
3. 把 `runic_gestures-<版本>.jar` 放进 `mods/` 文件夹。
4. 启动游戏。

按键输入只在客户端处理，但模组需在**客户端与服务端同时**安装（施法由客户端请求、服务端校验）。

## 使用方法

1. 从创造模式物品栏的 *Runic Gestures / 符文手势* 标签页取得 **符文绘制台**（暂无合成配方）。
2. 放置后右键打开，把法术书放进槽位。
3. 选中一个法术槽位，用鼠标在画布上画出该法术的手势，点击 **保存**。
4. 取回法术书，装备到 Curios 的法术书槽位。
5. 按住手势键（默认 `G`），用视角照着手势画一遍 —— 形状越接近，匹配分数越高。松手施法。

注意事项：

- 画布上「上 = 抬头，右 = 右转」。绘制过程中视角接近正上或正下会作废本次笔画。
- 打开任意界面或铁魔法的法术轮盘会取消本次绘制，不会施法。
- 绘制期间攻击/使用键会被屏蔽，甩手势时不会误挥拳或右键。

## 配置

`config/runic_gestures-client.toml`（客户端配置，改后即时生效）：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `scoreThreshold` | `0.1` | 手势被接受所需的最低 $1 分数。 |
| `scoreMargin` | `0.00` | 相对第二名槽位所需的最低领先分数。 |
| `directionGateDegrees` | `45.0` | 绘制手势与模板之间允许的最大角度差。 |
| `tapMaxPathLength` | `5.0` | 笔画短于该值（视角角度）即视为轻点而非形状；短甩识别不出来时可调大。 |
| `trailRadius` | `2.5` | 轨迹粒子生成处距眼睛的距离（格）。 |
| `trailParticleDensity` | `1` | 每个采样点生成的粒子数。 |
| `debug` | `false` | 在日志中输出手势分数与匹配细节。 |

## 从源码构建

```bash
./gradlew build     # 产物在 build/libs/
./gradlew runClient # 带铁魔法的开发客户端
./gradlew test      # 识别器、匹配器、施法切换策略、手势查找的单元测试
```

需要 JDK 21。`gradle.properties` 里 `org.gradle.java.home` 被固定成了本机的 JDK 路径，请改成你自己的 JDK 21 安装路径。开发运行时需要从 redspace、Curios、GeckoLib、PlayerAnimator 的 Maven 仓库下载铁魔法及其依赖，首次启动需要联网。

## 致谢

- **$1 Unistroke Recognizer** —— 识别思路参考 Wobbrock, J.O., Wilson, A.D. and Li, Y. (2007).
  *Gestures without libraries, toolkits or training: A $1 recognizer for user interface
  prototypes.* UIST '07, ACM Press, pp. 159–168.
  <https://dl.acm.org/doi/10.1145/1294211.1294238>
  本模组是该论文所述算法的**独立 Java 实现**（归一化步骤有改动：按最长边等比缩放，而非拉伸到正方形），**未包含**原作者参考实现的任何代码。
- **[Iron's Spells 'n Spellbooks](https://www.curseforge.com/minecraft/mc-mods/irons-spells-n-spellbooks)**（Iron431 / redspace）—— 本模组是其附属模组，通过其公开 API 施法；法术、资源与玩法版权归其作者所有。
- **NeoForge、Curios、GeckoLib、PlayerAnimator** —— 上述模组的运行依赖。

## 开源协议

[MIT](LICENSE) © 2026 Globear

代码与资源可自由使用、修改、再分发，包括用于整合包，无需另行授权。欢迎提交 PR。