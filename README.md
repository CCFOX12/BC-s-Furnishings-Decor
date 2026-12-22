# BC's Furnishings & Decor

<p align="center">
  <img src="src/main/resources/assets/bcs_furnishings/icon.png" width="180" alt="BC's Furnishings & Decor">
</p>

<p align="center">
  <img alt="Minecraft 1.21.11" src="https://img.shields.io/badge/Minecraft-1.21.11-52a535">
  <img alt="Fabric Loader 0.19.5" src="https://img.shields.io/badge/Fabric-0.19.5-db6e3b">
  <img alt="License MIT" src="https://img.shields.io/badge/License-MIT-blue">
</p>

小型方块玩偶，再加一点家用小物件。Minecraft **1.21.11**，Fabric。家具以后再做。

换电脑、搭开发环境看 [交接.md](交接.md)。下一个 AI 看 [AGENTS.md](AGENTS.md)。功能总表 [交接/功能.md](交接/功能.md)。

模组 id：`bcs_furnishings` · 当前版本：**1.0.2+1.21.11**

作者 BCS23、CCFOXCOM。模型 AaBo duck。

[中文](#中文) · [English](#english)

---

## 中文

### 内容

- **玩偶**：纯方块摆件，放下后四向朝向，破坏收回。可以戴进 Cosmetic Armor 的外观头槽，真头盔防御还在。坐姿玩偶能用切石机切成对应玩家头。
- **球**：自定义头颅装饰（创造栏「玩偶二期」）。同种朝上摆满 27 格会合成巨大化头颅。八只围原版唱片机时，放入自制碟会按曲谱跳舞。
- **彩灯 / 展示台**：四色贴面彩灯；二十种材质展示台，台上物品转圈。
- **扭蛋机**：欧欧币点机弹出扭蛋，放下打破才开奖。欧欧币用 8 个钻石围任意头颅合成，也可能从不详宝库、钓鱼宝藏、考古里额外掉到。
- **告示纸**：纸和墨囊合成。手里写完锁定，再贴到墙上给别人看。
- **木匠工艺 / 石匠工艺**：八种不同木板或石料围一颗下界之星，做成附魔书。副手拿附过的斧或镐，可以改原版建筑件的连接状态。
- **玩家雕像**（实验）：切石机用玩家头做成粗臂或细臂雕像。染料叠色、姿势、盔甲和手持物都能改；不算卖点。
- **头颅生成器**：创造栏功能方块。只有 OP 能写正版玩家名，红石弹出该玩家的头。

时装代码还在，这一版不对玩家开放。背包里头盔槽旁边可以开关真盔甲显示。

### 安装

Minecraft **1.21.11**，Fabric Loader **0.19.5**，Java **21**。把模组 jar 放进 `mods`。

必装：

| 模组 | 版本 |
| --- | --- |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 0.141.6+1.21.11 |
| [GeckoLib](https://modrinth.com/mod/geckolib) | 5.4.5 |
| [Trinkets Updated](https://modrinth.com/mod/trinkets-updated) | 3.11.0-beta.2+1.21.11（游戏内 id 仍是 `trinkets`） |
| [Cosmetic Armor Updated](https://www.curseforge.com/minecraft/mc-mods/cosmetic-armor-updated) | 1.7.0（1.21.11） |
| [Cardinal Components API](https://modrinth.com/mod/cardinal-components-api) | 7.3.2 |

JEI、玉（Jade）、Mod Menu 可选。装了的话，合成、掉落和方块信息会对上。

### 编译

Gradle 需要 **JDK 25** 才能跑 Loom 1.19。模组字节码仍是 **Java 21**。本机路径写进 `gradle.local.properties`（已 gitignore），可参考 `gradle.local.properties.example`。

```powershell
.\gradlew.ps1 remapJar
```

产物：`build/libs/bcs-furnishings-decor-1.0.2+1.21.11.jar`

```powershell
.\gradlew.ps1 runClient
```

开发客户端会带上 JEI、玉和 Mod Menu，不会写进玩家的 `depends`。

### 许可

[MIT](LICENSE)

---

## English

Placeable block dolls and a few household extras for **Minecraft 1.21.11** on Fabric. Furniture comes later.

Mod id: `bcs_furnishings` · Version: **1.0.2+1.21.11**

Authors: BCS23, CCFOXCOM. Models: AaBo duck.

### Features

- **Dolls** — block decorations with four-way facing. Break to pick them back up. They fit Cosmetic Armor’s cosmetic head slot; real helmet protection is unchanged. Sitting dolls can be stonecut into the matching player head.
- **Ball heads** — custom skull decorations (creative “Dolls II”). Twenty-seven of the same upright head assemble into a giant. Eight around a jukebox dance when you play a custom disc.
- **Fairy lights / display stands** — four colored wall lights; twenty material stands that spin a displayed item.
- **Gacha machine** — spend an OO Coin to eject a capsule; place it and break it to roll. Craft coins with eight diamonds around any skull, or find extras in ominous vaults, fishing treasure, and archaeology.
- **Notice paper** — craft with paper and an ink sac, write it in hand, lock it, then stick it on a wall.
- **Carpentry / Masonry** — eight different planks or stones around a nether star make an enchanted book. An enchanted axe or pickaxe in the off-hand can change vanilla building-block connections.
- **Player statues** (experimental) — stonecut a player head into a wide-arm or slim-arm statue. Dyes, poses, armor, and held items can be changed. Not a sellable feature.
- **Head generator** — creative utility block. Operators can set a Java edition player name; redstone ejects that player’s head.

Fashion items exist in the codebase but are hidden in this release. Survival/creative inventory has a helmet-slot button that toggles real armor visibility.

### Install

Minecraft **1.21.11**, Fabric Loader **0.19.5**, Java **21**. Drop the jar into `mods`.

Required:

| Mod | Version |
| --- | --- |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 0.141.6+1.21.11 |
| [GeckoLib](https://modrinth.com/mod/geckolib) | 5.4.5 |
| [Trinkets Updated](https://modrinth.com/mod/trinkets-updated) | 3.11.0-beta.2+1.21.11 (in-game id is still `trinkets`) |
| [Cosmetic Armor Updated](https://www.curseforge.com/minecraft/mc-mods/cosmetic-armor-updated) | 1.7.0 (1.21.11) |
| [Cardinal Components API](https://modrinth.com/mod/cardinal-components-api) | 7.3.2 |

JEI, Jade, and Mod Menu are optional. If they are present, recipes, drops, and block info should match in-game.

### Build

Loom 1.19 needs **JDK 25** to run Gradle. The mod still compiles to **Java 21**. Put machine-specific JDK paths in `gradle.local.properties` (gitignored); see `gradle.local.properties.example`.

```powershell
.\gradlew.ps1 remapJar
```

Output: `build/libs/bcs-furnishings-decor-1.0.2+1.21.11.jar`

```powershell
.\gradlew.ps1 runClient
```

The development client pulls in JEI, Jade, and Mod Menu. Those are not player `depends`.

### License

[MIT](LICENSE)
