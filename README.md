# 戏神（Xishen）

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat-square)](https://www.minecraft.net/)
[![Mod Loader](https://img.shields.io/badge/Loader-Fabric-DBD0B4?style=flat-square)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-CC0--1.0-lightgrey?style=flat-square)](LICENSE)

灵感源自小说《我不是戏神》的 Minecraft 1.21.1 Fabric 模组，围绕**灰界维度**与**十四神道体系**构建玩法与世界观。

> 本项目目前处于早期持续开发阶段，核心维度地形、灰界方块/工具生态与十四神道成长框架已可用，传送门、原生生物与各神道具体技能效果将逐步迭代实装。

---

## 核心特性

### 1. 灰界维度（`xishen:gray_realm`）

灰界是一个**单维度、多区域随机布局**的永夜灰暗世界：每个新存档都会依据世界种子独立生成各区域的位置、大小与不规则轮廓，单个区域保持完整连通，区域之间由常规灰雾带隔开，并具备平滑边缘高度过渡与深层地下洞穴。

#### 区域与地貌

| 区域 | 群系 ID | 地貌与视觉特色 |
| --- | --- | --- |
| **禁忌之海** | `xishen:forbidden_sea` | 固定位于维度中心 `(0, 0)`；经灰砾石海岸平滑入海，含深海沟、零星荒岛与尖峭海蚀柱 |
| **鬼嘲深渊** | `xishen:ghost_abyss` | 抬升的暗岩裂崖台地、蜿蜒主大峡谷与分叉支裂隙、天然分层岩阶与谷底暗红浅池，独有暗红氛围雾色 |
| **苦肉浊林** | `xishen:rot_forest` | 起伏泥泞林丘与低洼黑水潭交错，生长 5 类不同形态的暗红血肉树木与低矮血肉灌木 |
| **叹息旷野** | `xishen:sigh_plain` | 辽阔风蚀丘陵与柔和阶地，间杂蜿蜒干涸风蚀沟壑、风化岩峰与散落巨石 |
| **虚妄山脉** | `xishen:vain_range` | 域扭曲脊状多分形高山、刀锋山脊与高山垭口，按坡度与海拔呈现灰草、砾石碎石坡与条带岩壁 |
| **灰雾带** | `xishen:gray_fog` | 实体区域之外、半径 `3000` 格内的连接荒原，微起伏的灰烬原野与零星露石 |
| **边界灰雾带** | `xishen:gray_fog_edge` | 超出半径 `3000` 格的破碎暗岩死境，视距极短且侵蚀致命 |

> 灰界遵循原著“无色”设定，除鬼嘲深渊的暗红氛围与苦肉浊林的血肉树木外，整体方块与水体均采用黑白灰单色阶；维度固定午夜、禁用床与岩浆生成，底层铺设基岩并包含受控深层洞穴。

#### 灰界环境侵蚀

| 地带 | 效果 | 伤害频率与强度 | 豁免规则 |
| --- | --- | --- | --- |
| **实体区域内** | 灰蚀 I（`amplifier=0`） | 每 2 秒 `1` 点（无视护甲与盾牌） | 灰界免疫实体 / 神道豁免标签 / 创造与旁观可免疫 |
| **常规灰雾带** | 灰蚀 II–IV + 失明 | 每 2 秒 `2–4` 点，离区域越远越强 | 同上 |
| **边界灰雾带** | 灰蚀：边界 I–V + 失明 + 黑暗 | 每 2 秒 `2–10` 点，无视护甲、抗性与附魔 | 仅创造 / 旁观模式豁免，其余生物一律强制侵蚀 |

为后续生物与神道领域预留了两套免疫钩子：
- **实体类型标签**：`data/xishen/tags/entity_type/gray_realm_immune.json`（`#xishen:gray_realm_immune`）
- **记分板标签**：为实体添加 `xishen_gray_immune`（例如 `/tag @s add xishen_gray_immune`）

---

### 2. 方块、工具与载具

- **基础方块**：灰草方块（支持精准采集）、灰土、粗灰土、灰石、灰砾石、血肉原木（支持三轴旋转）、血肉簇（标准树叶特性与自然凋落）
- **建筑家族**：
  - **灰石系**：灰石台阶 / 楼梯 / 墙 / 压力板 / 按钮、灰石砖及其台阶 / 楼梯 / 墙（均支持切石机）
  - **血肉系**：血肉木板 / 楼梯 / 台阶 / 栅栏 / 栅栏门 / 门 / 活板门 / 按钮 / 压力板
- **原版生态兼容**：已补齐 `#minecraft:planks`、`#minecraft:logs_that_burn`、`#minecraft:stone_crafting_materials`、`#minecraft:walls`、`#minecraft:fences`、`#minecraft:leaves`、`#minecraft:dirt` 等标签，可直接用于工作台、箱子、木棍、熔炉、烧木炭与原版工具合成
- **工具套装**：灰石工具（`Tiers.STONE`）与血肉工具（`Tiers.WOOD`）各全套 5 件（剑 / 镐 / 斧 / 锹 / 锄），完整接入附魔与修复标签
- **血肉船（`xishen:flesh_boat`）**：独立实体、物品与客户端渲染，按原版船配方以血肉木板合成

---

### 3. 十四神道系统（框架）

收录原著十四大道：**书、医、兵、黄、青、巧、弈、戏、偶、巫、力、卜、盗、娼**。

- **纯行为成长与唯一主修**：14 条职业熟练度完全通过日常行为积累（持久化保存、死亡不掉落、自动同步客户端）；每位玩家仅可择一神道作为**唯一主修神道**
  - 未觉醒前，各条职业熟练度上限为 `100`；任意神道首次满 `100` 时弹出**「神道星邀请」选择界面**
  - **接受邀请**：永久绑定该神道为主修并进入第 1 阶，之后每 `+100` 升 1 阶、最高 **9 阶（`900`）**；其余 13 条仅记录普通职业熟练度
  - **拒绝邀请**：直接扣除 `50` 点该职业熟练度，玩家可继续积累或等待其他神道星降临；按 `ESC` 暂关窗口可在神道面板随时点击「响应」重新打开
  - 生存模式不设自由加点，面板的「+」按钮仅在创造模式下显示以供调试
- **打开面板**：游戏中按 **`K`**（可在按键设置中修改），或在背包界面左侧点击「神道」按钮

#### 熟练度获取行为

| 神道 | ID | 获取方式（当前基础数值） |
| --- | --- | --- |
| 书 | `shu` | 使用附魔台（`+2`） |
| 医 | `yi` | 吃完食物（`+2`） |
| 兵 | `bing` | 普通击杀生物（`+3`） |
| 黄 | `huang` | 收割成熟作物（`+1`）、与村民交易（`+2`） |
| 青 | `qing` | 成功放置画作（`+3`） |
| 巧 | `qiao` | 合成取走成品（`+2`）、成功放置方块（`+1`） |
| 弈 | `yix` | 成功放置红石元件（`+1`） |
| 戏 | `xi` | 交互音符盒 / 唱片机（`+2`） |
| 偶 | `ou` | 成功驯服动物（`+2`） |
| 巫 | `wu` | 使用酿造台（`+2`） |
| 力 | `li` | 挖掘方块（`+1`） |
| 卜 | `bu` | 投掷末影之眼（`+3`）、进入新群系（`+2`） |
| 盗 | `dao` | 打开箱子 / 陷阱箱 / 木桶 / 潜影盒（`+1`） |
| 娼 | `chang` | 潜行状态下击杀生物（`+5`） |

> 数值统一定义在 `com.xishen.path.PathValues`，各神道升阶与被动效果入口预留在 `com.xishen.path.PathEffects`。

---

## 安装与使用

### 运行依赖

- **Minecraft**：`1.21.1`
- **Fabric Loader**：`>= 0.20.1`
- **Fabric API**：`0.116.18+1.21.1`（或兼容的 1.21.1 版本）
- **Java**：`21`

将构建产物 `xishen-<version>.jar`（非 `-sources.jar`）与 Fabric API 一起放入 `.minecraft/mods` 目录即可。

### 常用指令（需要 OP 权限）

| 指令 | 说明 |
| --- | --- |
| `/execute in xishen:gray_realm run tp @s 0 120 0` | 传送至灰界原点（禁忌之海） |
| `/xishen regions` | 列出当前世界灰界全部区域的 ID、中心坐标与半径 |
| `/xishen tp <region>` | 传送至指定区域中心的安全地表高度（支持 Tab 补全） |
| `/xishen path info` | 查看当前主修神道、待响应邀请与 14 条熟练度 |
| `/xishen path prof <path> <n>` | 为指定神道增加熟练度（满 100 时触发神道星邀请） |
| `/xishen path invite <path>` | 直接向自己发送指定神道的神道星邀请界面（未觉醒时可用） |
| `/xishen path choose <path>` | 直接绑定指定神道为唯一主修神道 |
| `/xishen path reset` | 重置全部神道与主修绑定 |

---

## 从源码构建

### 构建环境

- **模组编译目标**：Java 21（`options.release = 21`）
- **Gradle 运行时**：Java 25（本项目使用 Fabric Loom `1.19` + Gradle `9.8.2`，构建脚本需在 JDK 25 上运行；如本机默认 JDK 非 25，可在 `gradle.properties` 或命令行通过 `-Dorg.gradle.java.home=<JDK25路径>` 指定）
- **映射表**：Official Mojang Mappings

### 常用命令

```bash
# 编译并打包模组（产物位于 build/libs/xishen-<version>.jar）
./gradlew build

# 启动测试客户端 / 服务端
./gradlew runClient
./gradlew runServer

# 生成反编译的 Minecraft 源码以供 IDE 跳转阅读
./gradlew genSources
```

Windows PowerShell / CMD 中使用 `.\gradlew.bat` 替代 `./gradlew`。

### 项目结构

```text
src/
├─ main/
│  ├─ java/com/xishen/
│  │  ├─ XishenMod.java                  # 模组主入口与注册总控
│  │  ├─ block/XishenBlocks.java         # 灰界基础方块与建筑家族
│  │  ├─ item/                           # 灰石/血肉工具与血肉船物品
│  │  ├─ entity/                         # 血肉船实体与实体注册
│  │  ├─ effect/                         # 灰蚀 / 灰蚀：边界状态效果
│  │  ├─ world/                          # 灰界噪声、布局、群系源、地形生成器、环境驱动与指令
│  │  ├─ path/                           # 十四神道数据、附件、网络包、熟练度、反馈与效果接口
│  │  └─ mixin/                          # 合成、放块、进食、挂画、末影之眼与驯服钩子
│  └─ resources/
│     ├─ fabric.mod.json
│     ├─ assets/xishen/                  # 方块状态、模型、贴图与中英文语言文件
│     └─ data/                           # 维度、群系、地物、伤害类型、配方、战利品表与标签
└─ client/
   └─ java/com/xishen/client/
      ├─ XishenClient.java               # 客户端入口（按键绑定、背包入口、实体渲染注册）
      ├─ PathScreen.java                 # 十四神道总览与响应面板
      ├─ PathInviteScreen.java           # 「神道星邀请」觉醒选择界面
      └─ FleshBoatRenderer.java          # 血肉船渲染器
```

---

## 开发路线图

- [x] 灰界单维度随机区域布局与无缝过渡地形引擎
- [x] 五大灰界区域地貌、深层洞穴与环境侵蚀机制
- [x] 灰石 / 血肉方块家族、两套工具与血肉船
- [x] 十四神道唯一主修绑定、「神道星邀请」选择界面、九阶进阶与行为钩子框架
- [ ] 优化部分神道的专属熟练度获取操作与自定义交互
- [ ] 十四神道各阶被动加成与主动技能效果
- [ ] 灰界传送门与主世界接入机制
- [ ] 风暴孤岛区域
- [ ] 灰界原生生物、结构与探索奖励

---

## 许可

本项目模板与源码基于 [CC0-1.0](LICENSE) 发布。世界观灵感致敬小说《我不是戏神》，本项目为非商业同人模组。
