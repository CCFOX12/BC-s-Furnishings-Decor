# 给下一个 AI

你在 **BC's Furnishings & Decor** 仓库里干活。这是独立 Fabric 内容模组，Git 根就是本文件夹。

用户会把本仓库**单独**开成一个 Cursor 窗口。不要去碰、不要去搜、不要把下列目录加成工作区根：`paper服务器`、`fabric内核`、`Fox's Original Enhancement`、`服务器vps迁移`、旧的 `paper插件.code-workspace`。那些是另一台机器上的别的工程。

## 先读

1. 本文件
2. [交接.md](交接.md)（换电脑、JDK、Gradle、远程）
3. [交接/功能.md](交接/功能.md)（每类内容的入口和禁区）
4. [开发流程/README.md](开发流程/README.md)、[开发流程/一期冻结.md](开发流程/一期冻结.md)、[开发流程/10-立项与版本节奏.md](开发流程/10-立项与版本节奏.md)
5. 改哪块就打开 `memory/` 里对应那份。改完行为**同一轮**写 [memory/修改记录.md](memory/修改记录.md)

铁律细则在 `.cursor/rules/`（`project-basics`、`no-real-delete`、`record-memory`、`github-push`）。

## 钉死

| 项 | 值 |
| --- | --- |
| Minecraft | 1.21.11 |
| Fabric Loader | 0.19.5 |
| Fabric API | 0.141.6+1.21.11 |
| 字节码 | Java 21 |
| Gradle / Loom 进程 | JDK 25 |
| Loom | 1.19.4，`net.fabricmc.fabric-loom-remap` |
| 映射 | `loom.officialMojangMappings()` |
| `mod_version` | **1.0.2+1.21.11**（二期 13 勾完之前不要改） |
| `FashionShipping.VISIBLE` | **true**（23 件接在「玩偶二期」末尾；一期扭蛋 `WEIGHT_FASHION` 仍是 0） |
| 远程 | https://github.com/CCFOX12/BC-s-Furnishings-Decor |

不要按 26.x 无混淆官方名写代码。不要把 Loader 升到 0.20。不要加 Cloth Config 当玩家前置。

## 开工时默认成立

- 用户说「删」= 挪到 `已删除文件/<原相对路径>`。不准 `Remove-Item` / Cursor Delete / `git rm` 工作区文件。唯一例外：Gradle 清 `build/`。
- 记忆只写本仓库 `memory/`。不要写到 AlloyInfant、paper 插件或其它工作区。
- 不要改 `NoticeContent` 的字段和网络包，除非用户这轮明文要改存档格式。
- 不要把烟花发射器接回模组。源码在本机 `已删除文件/`（不进 Git）。
- 家具（椅桌收纳厨房）等 `开发流程/13` 离开，入口是 `开发流程/06`。彩灯和展示台已经做了，走 `开发流程/20`，不是 06。
- 舞会：不要把自定义碟推进原版 `playingJukeboxSongs` 当舞会状态机；不要把 `DanceManager` 的区块检查改回已删除的 `hasChunkAt`。
- 雕像盔甲图集必须 `AtlasIds.ARMOR_TRIMS`，不要 `Sheets.ARMOR_TRIMS_SHEET`。6 格装备只在 BE，不进物品组件。专属装备 GUI 已做：不潜行右键打开，不要把世界直接点穿脱捡回来。
- 皮肤：已放置带签名的雕像/头颅锁定旧皮。不要 mixin `SkinManager`，不要让在线玩家代理下载。细则 `memory/玩家皮肤.md`。
- 盔甲纹饰：最多 3 层；顶层仍 `DataComponents.TRIM`；发光位掩码 1～7，0 层/未发光不写组件。不要改原版 2D 染色。细则 `memory/盔甲纹饰叠加.md`。
- 提交不要写 `Co-authored-by: Cursor`。不要 `git push --force`。用户没说提交就不要 commit。
- 密钥不准写进 `memory/`。

## 改完怎么验收

```powershell
.\gradlew.ps1 compileJava compileClientJava
```

跑游戏用 Cursor **F5**（配置名 `Minecraft Client`，挂在本仓库 `.vscode/launch.json` 的 `gradlew.ps1 runClient`）或直接 `.\gradlew.ps1 runClient`。窗口必须只打开本文件夹。不要用 Debugger for Java attach。先信 Gradle，再信问题栏。细则 `交接.md`「F5 跑测试客户端」。
