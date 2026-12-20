# 长夜 · 战斗智能 / THE LONG NIGHT · Combat Intelligence

原版的僵尸和骷髅，只会直愣愣地朝你走过来。这个模组想让它们打得更像一支队伍。

装上以后，怪物会各司其职：有的冲在最前面砍你，有的躲在后面放箭，有的专门缠住你的铁傀儡。它们会组队行动，由举着旗子的队长带着走。游戏越往后，它们换的装备越好，也越难对付；Boss 不再傻站着平砍，而是分阶段甩技能。有些怪会砸开挡路的玻璃、木门和栅栏门，会顺着梯子藤蔓爬上来，下水游得比你还快，恶魂能一次连喷三颗火球。遇到有职责的怪，看一眼它头顶的名字，就知道它是什么角色。

铁傀儡和雪傀儡也跟着一起变强了：各有八个主动技能，会互相配合，会嘲讽吸引仇恨，雪傀儡还能用雪球给重伤的铁傀儡回血，而且打起来不会误伤自己人。这套傀儡 AI 以前是单独一个模组，现在直接合了进来，你只装这一个就够。

安装上要注意几点：

- 适配 Minecraft 1.21.1，需要 NeoForge 21.1.x 和 Java 21。
- **装上即全部生效**：怪物那部分默认开启（想让它们不接管战斗，加 `-Dtln.ci.nativeLab=false`）；铁傀儡和雪傀儡那部分同样装好就生效，不喜欢可以在配置里关掉。
- 它只改怪物怎么打架，不会给整合包引入新的基础属性，也不会动原有的生成、任务和友方 AI，一般不会和别的模组起冲突。
- 仓库里放的是源码；想直接玩的话，把构建好的成品 JAR 放进 `mods/` 文件夹就行。

## 项目状态

仓库里有一条原生 NeoForge 模组主线（`neoforge/`，**已合并为一个模组**），以及一条历史 KubeJS 脚本线（`kubejs/`）；**同一世界中二者不能同时启用原生战斗接管**。原独立仓库 `guardian-combat-ai` 的源码也已并入这个模组（见 [`guardian/`](guardian/)，保留其提交历史与详细文档）。

| 模块 | 位置 | 形态 | 版本 |
|---|---|---|---|
| 原生 NeoForge 模组（含傀儡模块） | [`neoforge/`](neoforge/) | 单一 Java 模组 `tln_combat_ci` | native alpha.1 – alpha.25 |
| KubeJS 脚本 | [`kubejs/`](kubejs/) | 启动/服务器脚本（实验版，历史实现） | alpha.1 – alpha.6 |
| Guardian Combat AI (已并入) | [`guardian/`](guardian/) | 源码并入 `neoforge/`，此处保留历史与文档 | 1.0.0-alpha.14 |

- **原生版本**：`0.1.0-native-alpha.25`（`modId = tln_combat_ci`，displayName：`TLN Combat CI - Native Foundation`）。
- **可选依赖**：**GeckoLib**（`software.bernie.geckolib:geckolib-neoforge-1.21.1`，≥4.9.2）为**软依赖/可选**。装上时用于原版僵尸/骷髅的骨骼动画替换渲染（alpha.20 起）；**不装也能正常加载**，此时原版亡灵保留原版模型。若某整合包与该接管冲突，可用 `-Dtln.ci.undeadRig=false` 单独关闭。
- **KubeJS 版本**：alpha.6（历史实现，可独立运行）。
- **Guardian Combat AI**：原独立仓库 `guardian-combat-ai`（铁傀儡/雪傀儡技能）的源码已并入 `neoforge/src/main/java/dev/tln/guardian/`，与敌怪智能同属 `tln_combat_ci` 一个模组；其数据标签命名空间仍保留 `guardian_combat_ai` 以兼容旧存档。
- **CI**：GitHub Actions 已覆盖静态/模拟 Node 测试、傀儡数值自检，以及无头 NeoForge 构建与 GameTests。

> 本项目大量能力仍处于**原型**状态。仓库文档严格区分「静态检查 / 模拟测试 / 实机验收」，
> **CI 通过不等于实机可用**。发布前须对照[正式成品发布门槛](docs/status/RELEASE_GATE.md)。

## 完整设定清单

以下为**全部已实现设定**的完整规格（1–12 节），以及第 13 节的预估规划。

### 1. 工程与架构

- **技术形态**：独立 NeoForge Java 模组工程（`neoforge/`）；另一条并行路线为 KubeJS 脚本实现（`kubejs/`，alpha.6 历史版）。同一世界中两条路线的「原生战斗接管」不共存。
- **分层类结构**（`dev.tln.ci` 平铺包）：入口引导 `CombatBootstrap`、职业注册 `RoleRegistry`、状态 `MobState`、区域策略 `RegionPolicy`、装备策略 `EquipmentPolicy` / `NativeEquipment`、小队目标 `SquadGoals`、小队账本 `CombatWorldData`、军旗 `NativeBanners`、技能 `NativeSkills` / `NativeSpecialSkills`、战术 `NativeTactics` / `NativeBrainTactics`、移动 `NativeMobility`、Boss `NativeBosses` / `NativeBossActions`、弹射物防御 `NativeProjectileDefense`、突变体兼容 `NativeMutantCompat` / `NativeMutantArrows`、幻象 `NativeIllusions`、事件挂钩 `NativeRoleHooks`、兼容迁移 `NativeLegacyImport` / `NativeConversion`。
- **默认启用**：装上即安装原生 hooks，全部能力默认开启；可用 `-Dtln.ci.nativeLab=false` 关闭。若已安装 KubeJS 则原生 hooks 自动让出（保持单一接管）。
- **无头 GameTest 回归体系** + **GitHub Actions CI**（静态 Node 检查 + NeoForge 构建 + 64 个 GameTest）；本地 `runGameTestServer` **64/64 通过**。

### 2. 数据驱动职业体系（29 物种 × 146 职业）

- 全部职业数据集中在 `roles.json`，由 `RoleRegistry` 加载；不改动权重与 profile 路由。
- **29 个物种**（含中文名/首领属性）：

  | 生物 ID | 首领属性 | 阵营 | 生物 ID | 首领属性 | 阵营 |
  |---|---|---|---|---|---|
  | zombie 僵尸 | captain | 主世界敌对 | ravager 劫掠兽 | — | 袭击 |
  | husk 尸壳 | captain | 主世界敌对 | piglin 猪灵 | captain | 猪灵(中立) |
  | drowned 溺尸 | captain(水) | 主世界敌对 | piglin_brute 蛮兵 | captain | 猪灵 |
  | zombie_villager 僵尸村民 | captain | 主世界敌对 | wither_skeleton 凋灵骷髅 | captain | 下界亡灵 |
  | skeleton 骷髅 | captain | 主世界敌对 | blaze 烈焰人 | captain | 下界亡灵 |
  | stray 流浪者 | captain | 主世界敌对 | ghast 恶魂 | — | — |
  | bogged 沼骸 | captain | 主世界敌对 | hoglin 疣猪兽 | chief | — |
  | creeper 苦力怕 | — | 主世界敌对 | magma_cube 岩浆怪 | — | — |
  | spider 蜘蛛 | chief | 主世界敌对 | zoglin 僵尸疣猪兽 | chief | — |
  | cave_spider 洞穴蜘蛛 | chief | 主世界敌对 | zombified_piglin 僵尸猪灵 | captain | — |
  | witch 女巫 | — | 袭击 | guardian 守卫者 | captain(水) | 神殿 |
  | enderman 末影人 | — | 中立 | shulker 潜影贝 | captain | — |
  | pillager 掠夺者 | captain | 袭击 | breeze 旋风人 | captain | — |
  | vindicator 卫道士 | — | 袭击 | evoker 唤魔者 | — | 袭击 |
  | vex 恼鬼 | — | 袭击 | — | — | — |

- **职业数量**：28 物种各 5 职业 + 苦力怕 6 职业 = **146 职业**；每个物种含队长/首领 1 名。
- **每职业配置**：`tactic`（战术）、`main`（主手）、`off`（副手）、`armor`（护甲档 light/medium/heavy/none）、`weight`（权重）、`profile`（行为）。
  - 例：僵尸 5 职业 = 队长(sword,medium,rally,5) / 突击(axe,medium,advance,20) / 牵制(chain+lead,light,pull,15) / 护卫(sword+shield,heavy,shield,10) / 攻坚(pickaxe+axe,light,breach,10)。
- **职业类型（tactic）全集**：command、assault、control、guard、breach、sniper、suppress、flank、ranged_control、medic、support。

### 3. 战术与移动

**移动/指挥 maneuver（`NativeTactics`）**：
- 移动类：`advance`(前3) · `dust_advance` · `breach` · `retreat`(后3) · `flank`(前2侧3) · `ambush_flank`(前1侧4) · `hunter_flank`(前3侧2) · `cover`(侧2) · `decoy`(后2侧2)（以上为 profile 基础几何；`line(species,profile)` 再按物种缩放前向/侧向——劫掠兽前向×1.4/侧向×0.6 最直最窄、苦力怕前向×1.25/侧向×0.85、蜘蛛家族侧向×1.5/前向×0.95 最宽、骷髅家族前向×0.85/侧向×1.3、尸壳×1.1、唤魔者×0.9、卫道士侧向×1.15、其余 ×1.0）
- **profile 基础几何 `base(profile)`**：`line` 原先把每档 profile 的前向/侧向基准写成一段内联 switch，移退/诱敌/掩护/侧翼/伏击/猎杀六档共用同一匿名基准对后再由物种倍率缩放；现抽为纯 `base(profile)` 映射——移退直退（前-3/侧0）、诱敌边退边张（-2/2）、掩护守住并张（0/2）、侧翼切入且宽（2/3）、伏击在最大圈几乎不前（1/4）、猎杀冲得最前（3/2），advance 与未列名档保留前向基准（3/0）。纯几何，`line` 读一次后乘物种倍率；同一 `Line` 形状、`vector`/`destination`/MOVE Goal 链与全部区域/碰撞关闸不变，不写伤害/属性。
- 指挥类：`rally`(半径16/80t) · `mark`(半径12/100t) · `chain_signal`(半径8/120t)
- **指挥征兵上限 `commandMax(profile)`**：`issue` 原先对所有指挥档一律同一内联上限 8 人，rally/mark/chain_signal 召集人头数完全相同（半径却已各自不同）；现按指档案读取各自上限——`rally` 10 人最多、聚焦 `mark` 8 人基准、紧凑 `chain_signal` 6 人最少，其余档保留 8 基准。仅写原生订单键，不写伤害。
- 参数：优先级 3、offer 过期 `hold(species)`（基准 30t）、速度 `moveSpeed(species)`（基准 1.0）、cover 需 `partnerReach(species)` 格内 assault 友军（基准 12）。
- **掌握窗口 `hold(species)`**：`Maneuver.offer` 原先对所有移动物种固定 30t 过期；现按物种读取各自 offer 窗口——劫掠兽 44 最久、苦力怕 38、尸壳/僵尸村民与骷髅家族 34、卫道士 32、僵尸猪灵 28、蜘蛛家族 22 最短，其余物种保留 30 基准。仅持有同一原生 MOVE 请求，不写伤害/属性；碰撞与区域检查仍由 MOVE Goal 权威裁决。
- **到达阈值 `arrive(species)`**：`Maneuver.valid` 原先对所有物种以同一裸 1 平方格（`distanceToSqr(destination)>1`）判定机动是否抵达，劫掠兽与蜘蛛都冲到同一 1 格抵达；现按物种读取各自平方抵达——宽体劫掠兽从两格外（4.0）收束、疣猪兽/僵尸疣猪兽与苦力怕冲撞自一格半（2.25）、疾行者蜘蛛/洞穴蜘蛛直抵点上（0.25），未列名物种保留原始 1 平方格（1.0）。同一资格/距离/碰撞关闸与原生 MOVE 请求不变，仅改抵达距离，不写伤害/属性。
- **掩护伙伴搜索半径（`partnerReach(species)`）**：`hasAssaultPartner`（`cover` 职业掩护伙伴搜索）原先对所有物种固定 12 格网（`inflate(12)`/距离²≤144），劫掠兽与蜘蛛扫描同样远。现按物种读取各自搜索半径——劫掠兽 16 最远、疣猪兽/僵尸疣猪兽 15、掠夺者/卫道士 13、尸壳 10、蜘蛛家族 9 最近，其余物种保留 12 基准。仅改伙伴搜索网大小、assault 战术过滤器与 `ordered` 快捷路径不变、仍为原生移动请求。
- **机动速度 `moveSpeed(species)`**：`Maneuver.start` 原先让所有移动物种以同一裸导航速度因子（`moveTo(...,1)`）推进机动，僵尸的 advance、劫掠兽的 ram、蜘蛛的 flank 与骷髅的 kiting 都以自身基础速度的完全相同比例行进，尽管各自已拥有 `line`/`hold`/`arrive`；现按物种读取各自速度因子——重装劫掠兽 1.25 冲得最猛、疾行蜘蛛家族 1.3 闪得最快、苦力怕 1.2、卫道士 1.15、僵尸村民 1.1、凋灵骷髅 1.05、骷髅家族与唤魔者 .9 保持克制节奏、流浪者 .85 最收敛，僵尸与未知物种保留 1.0 基准。仅改自持 MOVE Goal 的速度因子，绝不改生物自身速度属性，资格/距离/碰撞关闸与全部区域检查不变、不写伤害/属性。

**水域移动 profile（`NativeMobility`）**：`water_advance` · `water_cover` · `water_retreat` · `water_flank`
**空中移动 profile**：`air_flank` · `air_cover` · `air_retreat`
- 水生物种：drowned、guardian；飞行物种：blaze、ghast、vex。
- 体积检查：包围盒内全为水/空气，最大 216 格（6×6×6），飞行另检 4 段中间体积防穿墙。
- SwimFly Goal：优先级 3、offer 过期按物种、速度按物种（见下）。
- **profile 基础几何 `base(profile)`**：`vector` 原先把每档水/空 profile 的前向/侧向基准写成裸三元链（`retreat?-2:flank?1:cover?0:2` 与 `flank||cover?2*side:0`），移退/侧翼/掩护/突进四档共用同一匿名基准对后再由物种倍率缩放；现抽为纯 `base(profile)` 映射——移退直退（前-2/侧0）、侧翼切入且张（1/2）、掩护守住并张（0/2），突进与其余水/空档保留前向基准（2/0）。纯几何，`vector` 读一次后乘物种倍率；同一 `Base` 形状、`destination`/`request`/SwimFly 链、区域/体积关闸与飞行中间体积检查不变，不写伤害/属性。
- **交战 leash `leash(species)`**：`SwimFly` 原先对所有水/空物种使用固定 16 格触发距离；现按物种读取各自交战 leash——ghast 28、guardian 22、blaze 20、drowned 16、vex 14，其余物种保留 16 基准。仅重写原生 swim/fly 移动请求，不写伤害/属性。
- **掌握窗口 `hold(species)`**：`SwimFly.offer` 原先对所有物种固定 20t 过期；现按物种读取各自 offer 窗口——ghast 28 最久、guardian 24、blaze 22、drowned 20 基准、vex 16 最短，其余物种保留 20 基准。仅持有同一原生 swim/fly 请求，不写伤害/属性。
- **到达阈值 `arrive(species)`**：`SwimFly.valid` 原先对所有水/空物种以同一裸半平方格（`distanceToSqr(pos)>.5`）判定订单是否抵达；现按物种读取各自平方抵达——ghast 2.25 从更宽处收束、guardian 1.0、vex 0.25 直抵点上、drowned/blaze 保留 .5 基准，其余物种保留 .5 基准。仅改门闸自身到达距离，不写伤害/属性。
- **竖直列 `column(species)`**：`SwimFly` 的前向/横向量已按物种分档、leash/hold/arrive 各自独立，但竖直分量仍共用同一裸 `Math.max(-1,Math.min(1,...))` 带，飘浮炮台、近战泳者与小骚扰者爬升/俯冲在同一列上；现按物种读取各自 `Column(down,up)` 竖直列——ghast 最高 ±1.35、guardian 宽 −1.15/1.05、blaze 回撤最陡 −1.25/1.10、drowned 更紧 ±.95、vex 最紧 −.75/.80，其余物种保留 ±1 基准。仅改同一原生 swim/fly 移动请求的竖直钳制，水/空控制与全部体积检查仍权威，不写伤害/属性。
- **移动速度 `speed(species)`**：`SwimFly.start` 原先让所有水/空物种以同一裸导航速度因子（`moveTo(...,1)` / `setWantedPosition(...,1)`）推进，泳者的突进、守卫的扫荡、烈焰人的回撤、恶魂的飘移与恼鬼的疾闪都以完全相同速度行进，尽管各自已拥有 leash/hold/arrive/column；现按物种读取各自速度因子——恼鬼 vex 1.25 最快、守卫 guardian 1.2、烈焰人 blaze 1.15、飘移恶魂 ghast 1.05 克制滑行、近战泳者 drowned 1.0 基准，其余物种保留 1.0 基准。仅改自持 SwimFly Goal 的速度因子，绝不改生物自身速度属性，同一原生 swim/fly 请求、体积检查、leash/hold/arrive/column 关闸与全部资格检查不变，不写伤害/属性。

**Brain 协同（`NativeBrainTactics`）**：适用 piglin / piglin_brute / hoglin / zoglin / breeze；从 Brain 的 ATTACK_TARGET 读目标、写 WALK_TARGET 请求（不修改 anger）；无目标时按 `offset` 编队，距离 <9 不动，WALK_TARGET 过期 40t / 战术请求 20t，编队回检节拍**按物种**（`formationEvery(species)`，28–52t，基准 40t）。
- **步行订单窗口 `order(mode)`**：`NativeBrainTactics` 以两种方式写原生 `WALK_TARGET`——把队员停在队长席位的编队回退（`formation`，`40L`）与把队员重定位向猎物的受教机动（`request`，`20L`）——原先都以裸字面量写订单过期窗口（编队 40t / 机动 20t）。现经单一纯映射按用途读取——稳健编队持有 40t、快速机动 20t、未知订单回退 20t 基准；两处写入点共读该窗口，目标/速度/接近距离、`WALK_TARGET`-缺席/`AVOID_TARGET`-缺席关闸、区域/地面/碰撞检查与原生近战/怒气权威不变、不写属性/伤害。
- **步行订单抵达带 `order(mode).closeEnough`**：`order(mode)` 已承载订单过期窗口，但同一 `WALK_TARGET` 的第三个参数（抵达带——告诉 Brain 行走生物已就位的距离）仍以裸字面量给出——编队回退计两格内的席位停驻、受教机动一格内即释放，两处抵达带匿名；现随 `Order(expiry,closeEnough)` 同读——编队计数更宽的抵达带（2）、机动一经抵达即释放（1）、未知订单回退 1 基准。仅改同一原生 `WALK_TARGET` 的抵达带字段、绝不改生物自身速度属性，`WALK_TARGET` 记忆、编队/重定位原语与区域/地面/碰撞检查不变、不写伤害/属性。
- **编队停驻带 `park(species)`**：`formation` 原先对所有脑驱动物种以同一裸 9 平方格（`distanceToSqr(at)<9`）判定队员是否已停驻在队长席位；现按物种读取各自平方停驻带——zoglin 20.25 最宽、hoglin 16.0、piglin_brute 12.25、breeze 4.0 最紧，piglin 与家族外物种保留 9.0 基准。仅改门闸自身停驻距离，不写伤害/属性。
- **步行速度 `brainSpeed(species)`**：`NativeBrainTactics` 的两处原生 `WALK_TARGET` 写入——把队员停在队长席位的编队回退与把队员重定位向猎物的受教机动——原先都以裸字面量 `1.0f` 作速度。现按物种读取各自行走速度——迅捷恼风 breeze 1.3 最快、重装猪灵蛮兵 .95 比基准更慢、疣猪兽 hoglin 1.1 冲锋、僵尸疣猪兽 zoglin 1.15 冲得最猛，猪灵 piglin 与家族外物种保留 1.0f 基准。仅改自持 `WALK_TARGET` 请求的速度字段，绝不改生物自身速度属性，`WALK_TARGET` 记忆、编队/重定位原语、区域/地面/碰撞检查与原生近战/怒气权威不变、不写伤害/属性。
- **编队回检节拍 `formationEvery(species)`**：钩子原先对每个脑驱动物种在同一裸 40t 轮询（共享 `floorMod(tick+hash,40)` 门闸）上重跑 `formation` 编队回退，整队都在同一节拍重新集结、无一更快归位，现经单一纯映射按物种读取专属回检周期——breeze 最快 28、piglin_brute 略慢于基准 44、hoglin 48、zoglin 最慢 52，piglin 与家族外物种保留 40t 基准；`supports` 门闸、目标缺席/停驻判定、区域/地面/碰撞检查与原生 `WALK_TARGET` 写入均不变，仅改门闸自身轮询周期、不写伤害/属性。
- **剥离留边 `margin(profile)`**：`brainApproach` 的四个剥离职业原先共用同一裸离步——诱饵 `decoy` 与追猎 `hunter_flank` 都以同一裸 `reach-1` 内收、伏击 `ambush_flank` 与破阵 `breach` 都以同一裸 `reach+2` 外扩，撤离诱饵、收紧追猎、绕远伏击与直驱破阵给同一匿名量放宽/收缩；现经单一纯映射按角色读取各自 `Margin(pull,push)` 留边——`decoy` 内收最远 2.0、`hunter_flank` 内收 1.0、`ambush_flank` 外扩最宽 3.0、`breach` 外扩 2.0，其余档保留 1.0 内收基准；`WALK_TARGET` 记忆、原生近战/怒气权威与全部区域/地面/碰撞检查不变，仅改自身几何、不写属性/伤害。

**物种专属动作（`NativeDistinctActions`）**：creeper（native_charge/siege/ambush **三职业独立**：冲锋 `advance` 直冲、攻城 `breach` 5 格突进并在接近前抑制引信、伏击 `flank` 绕后侧翼并延迟引信；引信交还原生 `SwellGoal` 的站位经单一 `detonateStandoffSqr(profile)` 纯映射按角色读取——攻城从更宽触及 12.25（约 3.5 格）发起破阵、伏击直到贴身 6.25（约 2.5 格）才松开引信、冲锋/未知档保留 9.0（约 3 格）基准；交战包络经单一 `range(profile)` 纯映射按角色读取——攻城 144（12 格）最远、伏击 100（10 格）居中、冲锋 64（8 格）最近；未点燃，**原生爆炸与 mobGriefing 仍为权威**）· magma_cube（advance/flank 跳跃 hops，需在地面且不在水中；跃距经单一 `magmaLine()` 纯映射——jump 直扑 pounce 4、lava 侧跃 forward 2/lateral 4；跳跃速度经单一 `magmaSpeed(profile)` 纯映射——jump 1.15 直扑最快、lava .9 侧跃最缓、未知档保留 1.0 基准）· enderman/evoker/vex 幻象（POOF 粒子 + 退避/传送）· shulker（native_anchor，距离≤121，收起窥视 + 原生传送；锚点候选网格经单一 `anchor(species)` 纯映射读取——潜影贝以自身近-外距离环与竖向散布铺满两侧翼共 4×4×2 格，其余物种 0/0 不铺格）· 近战直冲/突进（`advance`/`breach` 直线距离按物种区分：僵尸 3.0/5.0、尸壳 4.5、僵尸村民 2.5/3.5、僵尸猪灵 3.5、卫道士 2.0/4.0、劫掠兽 4.0/5.5，均经原生 MOVE Goal 受检寻路）。

### 4. 战术小队与军旗

**小队生成（`NativeSquads`）**：
- 支队长必须是 leader 职业、非幼年、未尝试过；主世界**仅夜间**生成（白天 12000t 内不生成）。
- 同格过挤时由物种专属领土 `territory(species)` 阻止新队长；搜索在队长周围按物种 **muster ring** `ring(species)` 取值，并按物种 **muster 预算** `muster(species)` 决定尝试次数与最小间距。
- **小队集结环 `ring(species)`**：原先对所有物种使用固定 2.5–7.5 格环；现按物种读取各自集结带——重装兽疣猪兽/僵尸疣猪兽 4.0–8.5、守卫者 4.0–8.0、烈焰人 3.0–8.0、远程骷髅家族 3.5–7.5、猪灵/蛮兵/凋灵骷髅/僵尸猪灵 3.0–7.0、尸壳 2.5–6.0、蜘蛛/洞穴蜘蛛 2.0–5.0，其余物种保留 2.5–7.5 基准。区域/地面/体积检查与 2 格最小间隔不变，仍走全有或全无装配、不写属性。
- **小队集结探测预算 `muster(species)`**：`spots` 原先所有物种都用同一探测预算（96 次尝试、x/z 最小间隔 2 格），疣猪兽小队与蜘蛛小队以完全相同预算铺开；现按物种读取各自预算——笨重兽疣猪兽/僵尸疣猪兽 120/3.0 铺得最疏、劫掠兽 112/3.0、守卫者 104/2.8、远程骷髅家族 104/2.4、下界兵猪灵/蛮兵/凋灵骷髅/僵尸猪灵 96/2.2、尸壳 88/2.0、蜘蛛/洞穴蜘蛛 72/1.5 铺得最密，其余物种保留 96/2.0 基准。环/竖向散布/区域·地面·体积检查不变，仍走全有或全无装配、不写属性。
- 全局预算：小队成员上限 **64**；成员数 = 该物种除队长外的职业数。
- **队长集结显形 `musterGlow(species)`**：原先所有队长一律 GLOWING 600t；现按物种读取各自显形窗口——重装头目劫掠兽 900t，疣猪兽/僵尸疣猪兽/守卫者 800t，猪灵/蛮兵/凋灵骷髅/僵尸猪灵 700t，远程骷髅家族 650t，蜘蛛/洞穴蜘蛛 500t，其余物种保留 600t 基准。仅施加同一种原生限时效果，不写伤害/属性。
- **小队集结竖向散布 `rise(species)`**：`spots` 原先所有物种的集结点都用同一固定竖向步进（`-1..1`），疣猪兽小队与蜘蛛小队堆得一样高；现按物种读取各自竖向带——笨重兽疣猪兽/僵尸疣猪兽 `-1..2` 堆得最高、猪灵蛮兵 `0..2`、蜘蛛/洞穴蜘蛛 `0..0` 完全铺平，其余物种保留 `-1..1` 基准。96 次尝试、2 格最小间隔与区域/地面/体积检查不变，仍走全有或全无装配、不写属性。
- **小队集结领土 `territory(species)`**：`attempt` 原先对所有队长用同一拥挤门闸（裸 `inflate(48)` 邻近扫描 + `nearby>=2` 上限），疣猪兽集结与蜘蛛集结在完全相同距离与数量上被排挤；现按物种读取各自领土——重装兽最宽最疏 64 格/1 个队长、守卫者 60/1、远程骷髅家族 56/2、下界兵与烈焰人/溺尸 52/2、尸壳 50/2、蜘蛛/洞穴蜘蛛最密 36/3，未知物种保留 48/2 基准。区域/地面/体积检查、96 次尝试与全有或全无装配不变、仅写原生订单键、不写属性。
- 支持小队：全部陆地物种 + drowned/guardian（水）+ blaze。
- 区域判定 `withinRegion`：非主世界直接通过；主世界需半径 5000 内。
- 安全地面 `safeGround`：检查高度/区块加载/世界边界/上下为空气/排除岩浆块·仙人掌·营火·灵魂营火·凋灵玫瑰·流体/下方顶面坚固。

**跟随与共享（`SquadGoals`）**：
- `Follow`（优先级 6，MOVE）：按物种反应节拍判定（`react(species)`，基准 20t），无目标/非乘客，能找到队长，到目标点距离² >9；按两倍节拍重算路径（基准 40t）。
- `ShareTarget`（优先级 4，TARGET）：非中立物种共享队长目标；候选需存活/不同类型/非同盟/可攻击/距离在自身 leash 内/有视线；**护卫成员另需目标位于队长保护半径内**。
- **护卫保护半径 `withinGuardRadius`**：按舰长物种取值（`guard(species)` 纯映射）——重装头目劫掠兽 9 格、抬升 4；疣猪兽/僵尸疣猪兽/守卫者 8 格、抬升 4；中坚舰长（骷髅/流浪者/沼骸、猪灵/蛮兵、女巫/掠夺者/唤魔者/凋灵骷髅）7 格；低伏蜘蛛/洞穴蜘蛛 5 格、抬升 2；其余物种保留 6 格 / 抬升 3 基准。
- **共享目标 leash `focus(species)`**：`ShareTarget` 原先对所有物种使用固定 16 格；现按物种读取各自交战 leash——重装兽劫掠兽 22、疣猪兽/僵尸疣猪兽/守卫者 20、远程骷髅家族与猪灵/蛮兵 18、凋灵骷髅 17、僵尸村民 15、蜘蛛/洞穴蜘蛛 14、尸壳 13，其余物种保留 16 基准。仅采用队长已有目标，不写伤害/属性。
- **舰长链接 leash `leaderLeash(species)`**：`leader` 原先对所有小队成员都用固定 48 格确认其仍隶属队长（`member.distanceToSqr(captain)>48*48`），骷髅成员与劫掠兽成员在完全相同距离上脱离队长；现按物种读取各自集结链——重装兽劫掠兽/疣猪兽/僵尸疣猪兽/守卫者 64 最宽、远程骷髅家族 56、下界/中坚（猪灵/蛮兵/女巫/掠夺者/唤魔者/凋灵骷髅）52、蜘蛛/洞穴蜘蛛 40 最近，普通僵尸/尸壳与未知物种保留 48 基准。同物种/存活队长/已付席位检查与全部 `Follow`/`ShareTarget` 解析不变，仅只读成员判定，不写属性。
- **反应节拍 `react(species)`**：`Follow.canUse`/`ShareTarget.canUse` 原先以裸内联 `tickCount+20` 复检、`Follow.repath` 以裸内联 `tickCount+40` 重算，疾行侧翼对队长位移的反应与笨重兽一样慢；现按物种读取各自节拍——重装兽（劫掠兽/疣猪兽/僵尸疣猪兽）慢悠悠跟队长 30、远程家族（骷髅/流浪者/沼骸）稳稳跟随 18、疾行者（蜘蛛/洞穴蜘蛛/恼鬼）最先扑向队长 12，基础亡灵与未列名物种保留 20 基准、重算为复检的两倍。仅改目标自身的复检与重算时间戳，不写伤害/属性。
- **跟随停靠带 `dock(species)`**：`Follow.canUse`/`canContinueToUse` 原先对所有物种以同一裸 3 格触及（`distanceToSqr(destination)>9`）起步、以同一裸 1.5 格（`>2.25`）停驻，劫掠兽与蜘蛛在同一停靠带内起步与停驻；现按物种读取各自 `Dock(engage,settle)` 平方距离——重装兽劫掠兽 16.0/6.25（约 4 格起步、约 2.5 格停驻）最宽、疣猪兽/僵尸疣猪兽/守卫者 12.25/4.0、蜘蛛/洞穴蜘蛛 6.25/1.0（约 2.5 格入、约 1 格出）收得最紧，基准僵尸/尸壳与未列名物种保留 9.0/2.25（约 3 格入、约 1.5 格出）。同物种/已付席位/存活队长门闸、`offset`·`formation` 护卫几何、烈焰人与水域移动控制路径与 MOVE Goal 寻路行为均不变，仅改目标自身起步/停驻距离，不写属性。
- **舰长竖向席位带 `seatBand(species)`**：`Follow.destination` 原先让烈焰人与水域护卫（溺尸/守卫者）以同一裸内联竖向带（`(slot%3-1)*1.5`，每第三席下移 1.5 格）堆叠其护卫席位，三者扇出方式完全相同；现经单一纯映射按物种读取专属 `Band(span,step)`——烈焰人撑得最宽（span 5/step 1.2）、溺尸温和（3/1.35）、守卫者收得最紧（3/1.1），其余竖向护卫保留 3/1.5 基准。仅改护卫目标落点的竖向偏移、原生水/空移动控制（`NativeMobility.volume`）与全部区域/地面/体积检查不变、不写伤害/属性。
- **跟随速度 `followSpeed(species)`**：`Follow.repath` 原先让烈焰人的飞行控制（`setWantedPosition`）与所有行走物种的寻路（`moveTo`）都以同一裸速度 `1`/`1.0` 逼近队长席位，疾行侧翼、重装兽、远程家族与普通亡灵都以自身基础速度的完全相同比例收拢；现按物种读取各自跟随速度——疾行蜘蛛/洞穴蜘蛛/恼鬼 1.3 最快、重装劫掠兽/疣猪兽/僵尸疣猪兽/守卫者 1.2 冲得最猛、烈焰人 1.1、远程骷髅/流浪者/沼骸 1.05 稳步跟随，亡灵基准与未列名物种保留 1.0 基准。仅改目标自身 MOVE 请求速度、绝不改生物自身速度属性，同物种/存活队长/已付席位检查、护卫落点与全部区域/地面/体积关闸不变、不写伤害/属性。

**站位（seat + offset）**：
- `seat(role, species)` 是**(物种, 职业) 的确定性函数**（仅由注册表决定）：座位索引跨 release/re-claim 稳定，同战术成员释放或重新认领时其他成员不漂移。
- `offset(species, tactic, yaw, seat)`：先取物种环 `formation(species, tactic)`——战术基础席位 assault 前3；breach 侧-2前2；guard 侧-2后1；flank 侧3前1；control 侧3后1；sniper 后4；suppress 侧2后3；ranged_control 侧3后4；support 侧0后2；medic 侧-2后2；command 与未知战术侧2后2——再按物种缩放（劫掠兽 ×1.4、疣猪兽/僵尸疣猪兽 ×1.3、骷髅家族 ×1.2、蜘蛛家族 ×1.15、猪灵蛮兵 ×1.1、尸壳 ×0.9、僵尸村民 ×0.95，其余 ×1.0），因此同一战术各物种自成环形护卫圈。seat>0 时按 ±`seatFan(species)`×(seat+1)/2 扇出（基准 2.0：seat1:+2, seat2:-2, seat3:+4 …），再按队长朝向旋转。旧 `offset(tactic, yaw, seat)` 保留，等价于未知物种（基准环）。
- **席位扇出步距（`seatFan(species)`）**：`offset` 原先对所有物种用同一 ±2.0 步距扇出同战术兄弟席位（劫掠兽第二席与蜘蛛第二席张角完全相同）。现按物种读取各自步距——劫掠兽 2.8 最宽、疣猪兽/僵尸疣猪兽 2.5、骷髅家族 2.4、猪灵蛮兵 2.2、尸壳 1.7、蜘蛛家族 1.4 最紧，其余物种保留 2.0 基准。仅改护卫圈几何、席位索引/朝向旋转/职业归属不变、仍为 MOVE Goal 请求。

**军旗（`NativeBanners`）**：服务端 `EntityType.ITEM_DISPLAY`（不占装备栏、无掉落、客户端无需模组）；`item_display=fixed`、`billboard=fixed`；飘入时长与可视范围按物种（`display(species)`，基准 `teleport_duration=5` / `view_range=0.75`）；竖旗节拍按物种（`raiseEvery(species)`，14–28t，基准 20t）；跟随节拍按物种（`followEvery(species)`，3–8t，基准 5t）；旗杆底座按物种（`anchor(species)`）；位置在队长背后（`back=max(anchor(species).min, 宽度×anchor(species).scale)×stance.back`、`高 = Y+身高×stance.height`，底座与旗姿均按物种）；最多 64 面；owner 标签常量 `tln_ci_native_banner_owner`。
- **物种 → 旗色**：僵尸红 / 尸壳橙 / 溺尸青 / 僵尸村民红 / 骷髅白 / 流浪者淡蓝 / 沼骸绿 / 蜘蛛紫 / 洞穴蜘蛛紫 / 掠夺者灰 / 猪灵黄 / 蛮兵黄 / 凋灵骷髅黑 / 烈焰人橙 / 疣猪兽红 / 僵尸疣猪兽棕 / 僵尸猪灵棕 / 守卫者青 / 潜影贝品红 / 旋风人淡灰；默认灰。
- **物种 → 旗姿（`stance(species)`）**：`Stance(back, height)` 纯映射——原先每位舰长的旗杆位置共用同一形态（`back=max(0.34, 宽度×0.48)`、`高=身高×0.78`），现按物种读取专属旗姿（重装兽类如疣猪兽 back×1.30/高×0.94 旗杆最高最靠后、僵尸疣猪兽 ×1.28/×0.92、守卫者 ×1.20/×0.86、猪灵蛮兵 ×1.18/×0.88、凋灵骷髅 ×1.14/×0.90、潜影贝 ×1.12/×0.90、烈焰人 ×1.10/×0.92、僵尸猪灵 ×1.08/×0.84、猪灵 ×1.06/×0.82、女巫 ×1.05/×0.78、掠夺者 ×1.04/×0.82、唤魔者 ×1.02/×0.80、僵尸 ×1.00/×0.78 基准、溺尸 ×1.00/×0.76、尸壳 ×0.98/×0.80、僵尸村民 ×0.96/×0.78、骷髅 ×0.94/×0.86、流浪者 ×0.92/×0.88、沼骸 ×0.90/×0.84、旋风人 ×0.88/×0.82、蜘蛛 ×0.86/×0.62 最低伏、洞穴蜘蛛 ×0.84/×0.60，未知物种回退 1.00/0.78 基准），`pose` 读取该物种；仅移动展示实体位姿、不占装备栏/无掉落。
- **物种 → 旗面展示（`display(species)`）**：`DisplaySpec(glide, view)` 纯映射——`consider` 原先所有舰长的军旗都用同一 item-display NBT（裸 `teleport_duration=5` 与裸 `view_range=.75f`），疣猪兽的军旗飘入与可视距离与蜘蛛完全相同；现按物种读取专属展示签名（重装兽 疣猪兽 10/1.05、僵尸疣猪兽 10/1.02 飘入最慢可视最远，守卫者 9/1.00、猪灵蛮兵 9/0.98、凋灵骷髅 8/0.96、潜影贝 8/0.94、烈焰人 7/0.92、僵尸猪灵 7/0.90、猪灵 6/0.88、女巫 6/0.86、掠夺者 6/0.84、唤魔者 5/0.82、尸壳 4/0.80、僵尸村民 4/0.78、骷髅 4/0.76、僵尸 5/0.75 基准、溺尸 5/0.74、流浪者 3/0.72、沼骸 3/0.70、旋风人 3/0.68、蜘蛛 2/0.64、洞穴蜘蛛 2/0.62 最快最紧，未知物种回退 5/0.75 基准），`consider` 读取该物种；仅写展示实体自身 NBT、不占装备栏/无掉落/不写属性。
- **物种 → 竖旗节拍（`raiseEvery(species)`）**：`consider` 原先让每位舰长在同一裸 20t 轮询（共享 `floorMod(tick,20)` 门闸）上尝试竖旗，疣猪兽的军旗与蜘蛛的军旗在同一节拍首次升起、无一更快立旗；现按物种读取专属竖旗节拍——重装兽 疣猪兽/僵尸疣猪兽 28 最慢、守卫者 26、蜘蛛/洞穴蜘蛛 14 最快，其余/未知舰长保留 20t 基准。仅改门闸自身的轮询周期，`captain` 归属判定、存活/`NativeEquipment.DONE` 关闸、64 面上限、旗色/旗姿/展示签名、跟随节拍与同一展示实体创建均不变，不占装备栏/无掉落/不写属性。
- **物种 → 跟随节拍（`followEvery(species)`）**：`tick` 原先让每位舰长已升起的军旗在同一裸 5t 轮询（共享 `tick%5` 门闸）上重新贴合其背，疣猪兽的军旗与蜘蛛的军旗在同一节拍被拖回队长背后、无一更快跟随；现按物种读取专属跟随节拍——蜘蛛/洞穴蜘蛛 3 最快、远程骷髅家族 4、猪灵/蛮兵/凋灵骷髅/僵尸猪灵/烈焰人 6、守卫者 7、重装兽 疣猪兽/僵尸疣猪兽 8 最慢，其余/未知舰长保留 5t 基准。仅改军旗自身的重新贴合轮询周期，`captain` 归属判定、存活/跨维度/区块加载关闸、64 面上限、旗色/旗姿/展示签名、竖旗节拍与同一展示实体创建均不变，不占装备栏/无掉落/不写属性。
- **物种 → 旗杆底座（`anchor(species)`）**：`pose` 原先让每位舰长的旗杆以同一裸内联底座立于队长背后（共享 `max(.34, 宽度×.48)` 立足点），疣猪兽的旗杆与蜘蛛的旗杆立在完全相同立足点、不随体型张开，尽管同文件的旗姿（`stance`）、展示（`display`）、竖旗（`raiseEvery`）与跟随（`followEvery`）节拍均已按物种授权；现按物种读取专属 `Anchor(min, scale)` 底座（重装兽 疣猪兽 .44/.66 底座最宽、僵尸疣猪兽 .43/.64、守卫者 .42/.62、猪灵蛮兵 .41/.60、凋灵骷髅 .40/.58、潜影贝 .39/.56、烈焰人 .38/.54、僵尸猪灵 .37/.52、猪灵 .365/.50、女巫 .36/.49、掠夺者 .355/.47、唤魔者 .35/.46、僵尸 .34/.48 基准、溺尸 .335/.45、尸壳 .33/.44、僵尸村民 .325/.43、骷髅 .32/.42、流浪者 .315/.41、沼骸 .31/.40、旋风人 .30/.39、蜘蛛 .28/.36、洞穴蜘蛛 .27/.35 最紧最低伏，未知物种回退 .34/.48 基准），`pose` 读取该底座；仅移动展示实体位姿、不占装备栏/无掉落。

**小队账本（`CombatWorldData`，SavedData 名 `tln_ci_native`）**：
- 字段：`stage`（全局阶段）、`squads`（队长 UUID → role→成员 UUID）、`retired`（退役标记）；上限 `MAX_SQUADS=2048`。
- 生命周期：`open`（开启，满额失败）· `claim`（认领，防重复注册/防一人多座）· `transfer`（转移，队长退役后仍可转）· `release`（释放，空且退役则关闭）· `retire`（退役标记，存活成员继续占用预算）· `close`（彻底移除）· `vacant`（座位空缺）· `memberCount`（全局计数）· `advance`（阶段只进不退）。
- **阶段推进节拍（`advanceEvery(dimension)`）**：全局阶段步进按维度独立——末地（+2）推进最快（16t）、下界（+1）最慢（24t）、主世界与未知维度不推进且保留 20t 基准（原先所有维度共用同一裸 `getTickCount()%20==0` 门闸、末地/下界同拍推高阶段、主世界玩家共用该节拍）。由 `NativeRoleHooks.tick` 读取，单调 `advance` 与其 0–2 上限、移除清扫与小队尝试不变，不写方块/物品/属性/伤害。

### 5. 区域与装备策略

**区域策略（`RegionPolicy`）**：以原点为中心，区域半径 <900 / <1800 / <3000 / <4100 / ≤5000（区域 1–5），超出返回 -1；装备层级=区域编号。
- **群系层级**：Tier2（17：白桦林/寒冷海洋/深海/沙漠/冻洋/冻河/温水海洋/下界荒地/热带草原/雪原/雪林/沼泽/针叶林/暖洋/风吹森林/风吹丘陵）· Tier3（22：绯红森林/黑森林/深冷洋/深温水洋/钟乳洞/末地中部/林地/丛林/繁茂洞穴/草甸/原始白桦林/原始松林/原始云杉林/热带高原/雪滩/雪坡/稀疏丛林/石岸/末地/诡异森林/风吹砂砾丘陵/风吹热带草原）· Tier4（13：恶地/竹林/樱花林/深冻洋/末地荒地/末地高地/繁花森林/冰封山峰/尖峭山峰/红树林沼泽/灵魂沙谷/石峰/向日葵平原/繁茂恶地）· Tier5（6：玄武岩三角洲/深暗之域/风蚀恶地/冰刺/蘑菇岛/末地小岛）；未列出默认 Tier1。

**装备策略（`EquipmentPolicy` / `NativeEquipment`）**：
- 阶段 stage 0–2：0=铁级及以下、1=钻石级及以下、2=下界合金级及以下。
- **品质权重（普通/优质/顶级）**：T1 80/18/2 · T2 65/30/5 · T3 45/40/15 · T4 25/45/30 · T5 10/40/50（%）。
- **武器材质表**：stage0：木/石/铁；stage1：石/铁/钻石；stage2：铁/钻石/下界合金。
- **护甲材质表**：stage0：皮革/锁链/铁；stage1：锁链/铁/钻石；stage2：铁/钻石/下界合金。
- **护甲装备概率（头/胸/腿/脚）**：T1 0.2/0.1/0.1/0.1 · T2 0.4/0.3/0.25/0.25 · T3 0.6/0.5/0.45/0.45 · T4 0.85/0.75/0.7/0.7 · T5 全 1.0。
- **护甲档修正**：heavy 概率 +0.18（封顶 1.0）；light 概率 ×0.75 且品质锁 ≤优质；none 不装备。
- **物种护甲偏好（`plating(species)`）**：在护甲档修正之前对概率加偏移 —— 猪灵/猪灵蛮兵 +0.14、僵尸/尸壳/溺尸/僵尸村民 +0.08、卫道士/掠夺者 +0.05、骷髅/流浪者/沼骸 −0.10，其余物种 0（原本所有物种按 tier+护甲档得同一概率）。
- **降级替换**：三叉戟在 stage0 → 铁剑；netherite_* 需 stage≥2（否则降钻石/铁）；diamond_*/golden_* 需 stage≥1（否则降铁）；骷髅的弩强制换弓（AI 未迁移）。
- **掉落与拾取**：装备掉落概率全设 0；有装备生物 `setCanPickUpLoot(false)`；`tln_ci_native_equipment_done` 防重复装备。
- **超额装备回检节拍（`auditEvery(species)`）**：周期性回检（`enforceCap`）按物种独立 —— 骷髅族 160t 最先回检、猪灵/猪灵蛮兵 170t、尸壳 240t 最慢，其余物种 200t（原本所有物种共用一个裸 200t 轮询）。

### 6. 世界 Boss（4 个）

**Boss 与中文名**：`mutantmonsters:mutant_zombie` 尸骸暴君 · `mutantmonsters:mutant_skeleton` 白骨君王 · `minecraft:warden` 深渊守望者 · `minecraft:elder_guardian` 深海君主。

**阶段与血条**：
- 4 阶段；`phase(species,ratio)`（**每个 Boss 专属阈值**，`threshold(species)` 给出阶段 2/3/4 的边界）：深渊守望者基准 ≤0.75→2、≤0.5→3、≤0.25→4；深海君主最早（≤0.85/≤0.6/≤0.35）；尸骸暴君居中（≤0.8/≤0.55/≤0.3）；白骨君王最迟（≤0.7/≤0.45/≤0.2）；取 NBT/血量比最大值，**只进不退**（治疗不回退）。
- 血条：`BossEvent.BossBarColor.PINK`（末影龙式）+ `PROGRESS` 覆盖；标题 `中文名 · 阶段 X/4`；进度 = 血量比；最多 32 条；可见范围**按 Boss**（`barRange(species)`，见下）。
- **Boss 血条广播半径（`barRange(species)`）**：原先所有 Boss 一律向 48 格内非旁观玩家广播血条、四位 Boss 触达同一受众，现每 Boss 持有自己的半径——深海君主最宽 64、深渊守望者 56、尸骸暴君 52、白骨君王最近 44，未知 Boss 保留 48 基准。血条生命周期、32 条上限与存活/非旁观过滤不变，仅更新同一 `ServerBossEvent` 玩家集、不写伤害/属性。
- 深海君主优先复用 Boss AI Tweaks 注入的血条字段（反射），找不到则保留原血条不重复创建。

**Boss 技能选择（`NativeBosses.options`，phase≥2 起）**：
- **提供门槛（`offer(species,profile)`）**：原先 `options` 对四个技能（`repel`/`mark`/`frost_zone`/`boss_illusion`）使用内联字面量，其余技能已读取各自授权距离；现**全部**提供门槛统一经 `offer` 纯映射读取（列名字面量技能给出各自距离，其余委托 `NativeBossActions.range`）。因此两个幻象师（白骨君王与深海君主）原先共用同一 `boss_illusion` 144、两个震荡手（尸骸暴君与深渊守望者）原先共用同一 `repel` 64，现各自独立。
- 每个 Boss 技能的**交战距离各自独立**（`NativeBossActions.range(profile)`，平方格数）：原先深渊守望者四技能与深海君主四技能全部在同一个 d≤100 触发、彼此无法区分，现各技能持有自己的施放距离（见下）。
- 尸骸暴君：phase≥2 且 d≤16 → `mutant_grab`；phase≥3 且 d≤100 → `mutant_guard_call`；phase≥3 且 d≤144 → `mutant_horde`；phase≥4 且 d≤64 → `mutant_consume`；phase≥4 且 d≤49 → `repel`；恒有 `rally`。
- 白骨君王：phase≥3 且 d≤144 → `mark`；phase≥4 且 d≤100 → `frost_zone`；phase≥3 且无骨盾 → `bone_shield`；phase≥4 且 d≤100 → `boss_illusion`；恒有 `rally`。
- 深渊守望者：phase≥2 且 d≤169 → `warden_darkness`；phase≥2 且 d≤225 → `warden_sniff`（最远嗅探）；phase≥3 且 d≤64 → `warden_roar`（近身咆哮）；phase≥3 且 d≤81 → `warden_dig`；phase≥4 且 d≤100 → `repel`；恒无 `rally`。
- 深海君主（默认启用，`tln.ci.elderUtility=false` 可关）：phase≥2 且 d≤196 → `elder_pressure`（最宽压力场）；phase≥2 且 d≤144 → `elder_ray`；phase≥3 且 d≤100 → `elder_reverse`；phase≥4 且 d≤196 → `boss_illusion`；phase≥4 且 d≤49 → `elder_cage`（近身禁锢）；恒有 `rally`。
- 轮换：按列表顺序取下一个；每 tick 最多开始 2 个；Boss 技能冷却**按 Boss**（`bossCooldown(species)`）、施法延迟 30t。
- **Boss 技能冷却（`bossCooldown(species)`）**：原先四个 Boss 共用同一 300t 冷却、技能循环完全同步，现每 Boss 持有自己的再充能窗口——白骨君王最快 260t、尸骸暴君 280t、深渊守望者最久 320t，深海君主与未知 Boss 保留 300t 基准。
- **Boss 考量节拍（`considerEvery(species)`）**：`consider` 原先让每个已识别 Boss 在同一裸 10t 轮询（共享 `floorMod(tick+hash,10)` 门闸）上醒来重读阶段并扫描下一个技能，四位 Boss 都在同一节拍醒来、无一反应更快，现经单一纯映射按 Boss 读取专属节拍——深渊守望者最先读场 8、白骨君王次之 9、尸骸暴君更慢 11、深海君主最慢 12，未知 Boss 保留 10t 基准；存活/移除与识别门闸、深海君主恒跑旁路、阶段/血条更新、`starts` 预算、`NEXT` 再武装门闸、目标/敌人检查、`options` 提供与同一 `beginBoss` 施法均不变，仅改门闸自身轮询周期、不写伤害/属性。
- **Boss 集结（`rally`）**：`NativeTactics.order(species,rally)` 为三只带 `rally` 的 Boss 各自给半径/时长——尸骸暴君 24 格 / 72t（扫荡尸群、短促）、白骨君王 18 格 / 120t（召唤物最久）、深海君主 28 格 / 96t（最宽）；原先三者都回退到基础舰长集结（16 格 / 80t）因而完全一致，现各自独立；仅写原生订单键。

**Boss 技能效果（`NativeBossActions`）**：
- 每个 Boss 技能的**原生效果持续窗口各自独立**（`NativeBossActions.duration(profile)`）：原先各技能以内联魔法数字写效果（守望者黑暗与潜地外壳都 60t、咆哮与两次抓取共 40t、嗅探与禁锢笼恰好都 100t），现各技能持有自己的窗口。
- `warden_darkness`：黑暗 70t（range 169）。
- `warden_sniff`：发光 110t（最久，标记猎物）+ SCULK_SOUL 粒子（range 225）。
- `warden_roar`：缓慢 34t（最短的一次性踉跄）+ 击退(0.6) + SONIC_BOOM 粒子（range 64）。
- **咆哮击退（`roar(profile)`）**：`warden_roar` 原先以裸内联字面量写原生击退（`.45`），而同文件两处抓取技能（`elder_reverse`/`mutant_grab`）已从 `grip(profile)` 读取其推离，咆哮遂成为 Boss 技能中最后一处匿名击退；现经单一纯映射按技能读取专属向外爆散——守望者咆哮向外推得最重 0.6、其余技能 0 不震荡；由咆哮执行点读取，身份关闸、`MOVEMENT_SLOWDOWN`（按其自身 `duration`）、`isPassenger` 守卫、向外方向与 `SONIC_BOOM` 粒子均不变，仅施加同一原生击退、不写伤害/属性。
- **咆哮散开粒子（`roarBurst(profile)`）**：`warden_roar` 的 SONIC_BOOM 散开原先仍以裸内联字面量发射（`getY()+getBbHeight()*.7`、1 粒子），其击退早已读取 `roar(profile)`、周遭的禁锢笼 `cage`/射线 `ray`/灵魂爆散 `soulBurst`/召唤显形 `muster` 均已读取各自授权记录，咆哮遂成为 Boss 技能中最后一处匿名粒子发射；现经单一纯映射按技能读取 `RoarBurst(motes,height)`——守望者自胸口高度掷出 1 粒子（.7）、其余技能 0/0 不咆哮散开；由咆哮执行点读取，同一原生 `SONIC_BOOM` 粒子、`roar(profile)` 推离、按其自身 `duration` 的缓慢、`eligible` 身份关闸与 `range(profile)` 交战均不变，仅改同一粒子计数与发射高度、不写伤害/仆从/属性。
- `warden_dig`：隐身 54t + 加速 54t（潜地）+ SCULK_SOUL 粒子（range 81）。
- **灵魂爆散（`soulBurst(profile)`）**：守望者两条显形技能（嗅探揭示与潜地挖掘）原先都汇入同一次 SCULK_SOUL 粒子调用、仅靠匿名内联字面量区分，两个状态读起来一样；现经单一纯映射按技能读取专属粒子数——嗅探揭示铺得最宽 14、潜地散布更紧 10，未知状态回退 12 基准；粒子类型（SCULK_SOUL）、高度与散布不变，仅发送同一原生粒子、不写伤害/属性。
- **潜地单点灵魂密度（`soulMote(profile)`）**：守望者潜地（`warden_dig`）在每个发射点恒以裸内联 `1` 掷出一枚 SCULK_SOUL，而深海君主射线与白骨君王骨盾轨道已分别读取其单步/单层密度；现经单一纯映射按技能读取专属单点灵魂密度——潜地每个发射点 1、其余技能 0 只发单次受限爆散；由潜地循环读取，同一 SCULK_SOUL 粒子、`soulBurst` 点数、`scatter`/`jitter`/`anchorRise` 与两条自身增益均不变，仅改同一粒子密度、不写伤害/仆从/属性。
- **重甲/轻甲护甲修正（`armorClass(armor)`）**：出生装备的护甲掷点原先以裸内联按护甲定位加成（重甲 `chance+.18` 封顶、轻甲 `chance*=.75` 且品质封顶 `q=Math.min(q,1)`），所有同定位角色读同一修正，而物种护甲偏置已按 `plating(species)` 分档；现经单一纯映射按护甲定位读取专属 `ArmorClass(bias,scale,qualityCap)`——重甲 +.18/×1/品质 2、轻甲 0/×.75/品质 1、其余 0/×1/品质 2；由 `plan` 护甲循环读取，同一随机掷点、材质表、阶段封顶与掉落均不变，仅改护甲概率与品质上限、不写槽位/属性/伤害。
- **苦力怕三职业近距开门（`engageSqr(profile)`）**：冲锋/攻城/伏击三个 creeper 职业原先在裸内联平方三格门闸（`distance>=9`）上开放交战，三者自完全相同距离起步，而各职业早已按 `detonateStandoffSqr(profile)` 持有专属引信释放站位；现经单一纯映射按职业读取专属近距门闸——攻城需要最多助跑 9.0、伏击自中间 6.25 环绕、冲锋自贴身 4.0 直入，未知档保留 9.0 基准；由 `eligible` 读取，未点燃/引信方向/身份/敌我/乘骑等其余资格检查与各 MOVE 原语均不变，仅改近距门闸、不写伤害/属性。
- **发射带（`emitBand(profile)`）**：深海君主射线与深渊守望者嗅探原先都把原生粒子工作锚在同一 `.6` 身高分带（射线从施法者胸口连到猎物、嗅探从猎物身形脉冲显形），两个不同 Boss 技能读起来同一发射高度；现经单一纯映射按技能读取专属锚带——深海君主射线在其身形上略高（.64）、深渊守望者显形略低（.56），其余技能保留 `.6` 基准；由射线的 from/瞄准锚点与嗅探的灵魂脉冲共读，同一原生 ELECTRIC_SPARK 束与 SCULK_SOUL 显形、`ray` 束分辨率、`soulBurst` 粒子数与全部定时效果均不变，不写伤害/属性。
- `mutant_consume`：献祭 5 格内最近仆从回血 2（range 64，需未着火/未满血/有仆从）。
- `mutant_grab`：缓慢 36t + 向施法者拉拽击退(0.45)（range 16）。
- `elder_reverse`：缓慢 44t + 远离施法者推离击退(0.35)（range 100）。
- `mutant_guard_call`：8 格内最近 4 个同目标仆从集结 100t + ENCHANT 粒子（range 100）。
- `mutant_horde` / `mutant_guard_call`：尸群召唤半径 12、最多 8 个、持有 120t（含闲置仆从，range 144）；护卫呼唤半径 8、最多 4 个、持有 100t（仅在场同目标僵尸类，range 100）；两职业召唤签名经单一 `call(profile)` 纯映射读取。
- **召唤显形（`muster(profile)`）**：尸骸暴君的两条召唤技能原先都以同一 6 个 ENCHANT 粒子标记每个被重新下令的仆从，二者在仆从处读起来完全一致；现经单一纯映射按技能读取专属标记——尸群召唤（广域）最亮 8、护卫呼唤（贴身）最淡 4，未知技能回退 6 基准；`NativeBossActions` 与 `NativeMutantCompat.horde` 均读取该签名，仅发送同一原生 ENCHANT 粒子类型、不写伤害/召唤/属性。
- **召唤标记包络（`musterMark(profile)`）**：尸骸暴君的两条召唤技能虽已各持专属粒子数，却都以同一 `+1` 身高偏移、同一 `.3` 宽散开、同一 `.02` 速度标记每个被重新下令的仆从，护卫呼唤与尸群召唤在仆从处仍读得一样；现经单一纯映射按技能读取 `MusterMark(height,spread,speed)`——尸群召唤（广域）散得更宽更快（1.0/.34/.024）、护卫呼唤（贴身）点得更淡（.85/.24/.016），未知技能回退基准（1.0/.3/.02）；`NativeBossActions` 循环与 `NativeMutantCompat.horde` 均读取该包络，仅发送同一原生 ENCHANT 粒子类型、不写伤害/召唤/属性。
- **仆从扫描半径（`musterReach(profile)`）**：`mutant_horde`/`mutant_consume` 原先在 `NativeBossActions.eligible` 中以裸内联半径扫描自身仆从（尸群 12、献祭 5），且尸群的 12 又重复了自身 `call` 半径、献祭的 5 又重复了 `NativeMutantCompat.sacrifice` 的 `minions(boss,5)`；现经单一纯映射按技能读取专属扫描半径——尸群 12、献祭 5、非仆从技能 0 不扫描；`call("mutant_horde")` 与 `NativeMutantCompat.sacrifice` 亦从同一映射取值，使该技能半径在门槛与动作间只授权一次，仅只读成员判定、不写属性/伤害/Lives。
- `elder_pressure`：缓慢 40t（range 196）。
- `elder_ray`：挖掘疲劳 84t + 从胸到胸的 ELECTRIC_SPARK 粒子束（步数经 `ray(profile)` 读取）（range 144，默认启用，`tln.ci.elderUtility=false` 可关）。
- **射线粒子束（`ray(profile)`）**：`elder_ray` 原先以裸内联字面量计算粒子束步数（`min(24, max(4, 距离×2))`），而同属深海君主技能包、紧邻的禁锢笼（`cage(profile)`）与唤魔者尖牙环（`fangRing`）均已参数化，唯射线束分辨率匿名；现经单一纯映射按 profile 读取 `Ray(floor,cap,perBlock)`——深海君主 4/24/2（至少四步、至多二十四步、每格两步），其余技能 0/0/0 不绘束；由射线执行点读取，仅发送同一原生 ELECTRIC_SPARK 粒子、不写伤害/属性。
- `elder_cage`：缓慢 100t（笼式禁锢，久于 `elder_pressure`）+ 目标周围半径 2 的 12 点 BUBBLE 粒子笼（range 49）。
- **禁锢笼环（`cage(profile)`）**：`elder_cage` 原先内联硬编码十二点两格 BUBBLE 环（`for(i<12)`、半径 2、每点 4 粒子），与唤魔者已参数化的尖牙环 `NativeSpecialSkills.fangRing` 同型却唯独未参数化；现经单一纯映射按 profile 读取 `Cage(points,radius,motes)`——深海君主 12/2.0/4，其余技能 0/0/0 不铺环；仍仅发同一原生 BUBBLE 粒子、不放置方块、不传送玩家、不写伤害。
- **粒子锚高（`anchorRise(profile)`）**：`elder_cage` 的 BUBBLE 笼环与 `warden_dig` 的 SCULK_SOUL 潜地散布是 Boss 技能里最后两处仍以裸内联上升量锚定粒子的发射点（笼环在猎物足上恒定 `.7`、潜地散布仅离地 `.2`），而其余发射（咆哮、射线、灵魂爆散、召唤标记）均已读取授权记录；现经单一纯映射按技能读取专属锚高——禁锢笼环升至胸口（.7）、潜地散布贴地铺开（.2），未知技能回退 0；仅发同一原生 BUBBLE 与 SCULK_SOUL 粒子、不写伤害/仆从/属性。
- **粒子散布包络（`scatter(profile)`）**：`elder_cage` 的 BUBBLE 笼环与守望者两条 SCULK_SOUL 魂发射原先都以裸内联字面量定粒子散布/速度（笼环仅纵向 `.4`、嗅探揭示均匀 `.4/.4/.4`@`.02`、潜地散布近乎平的 `.05`@`.01`），导致禁锢笼环与嗅探揭示这两个不同技能共用同一 `.4` 散布、潜地紧凑散布匿名；现经单一纯映射按技能读取专属 `Scatter(x,y,z,speed)`——笼环仅纵向抖动、嗅探揭示在猎物周身均匀散开、潜地铺开更紧更慢，未知技能回退 0 只发单点受限粒子；仅发同一原生 BUBBLE 与 SCULK_SOUL 粒子、不写伤害/仆从/属性。

### 7. 技能系统

**区域控制（`NativeSkills`，半径/持续时间按 profile（`zoneField(profile)`，基准 3 格/80t）/最多 32 个）**：`poison_zone`(中毒) · `mist_zone`(虚弱) · `sand_zone`(失明) · `fire_zone`(点燃 30t) · `web_zone`(挖掘疲劳) · `frost_zone`(缓慢) · `void_zone`(漂浮)；对主目标 + 友军目标生效（上限按 profile（`zoneGather(profile)`，基准 4）。
- **区域场地（`zoneField(profile)`）**：原先所有区域职业共用同一战场足迹（3 格半径 / 80t 存在时间），现按 profile 各自读取 `ZoneField(radius,lifetime)`——`fire_zone` 铺得最宽（4.0）但熄灭最快（60t）、`void_zone` 更宽更久（3.5/100t）、`web_zone` 稍紧却缠得最久（2.5/120t）、`poison_zone` 收得最紧（2.5/90t）；`sand_zone`（3.7/75t，沙漠沙墙铺得宽散而短促）与 `mist_zone`（2.8/110t，迷雾收得最紧却最久）原先都回退到基准、二者读起来完全相同，现各自独立；`frost_zone` 与未知 profile 保留 3.0/80t 基准。脉冲窗口（`zonePulse`）与效果 holder 不变。
- **区域溢集（`zoneGather(profile)`）**：原先所有区域在把附近友军的目标拉进场时共用同一 14 格搜索网与同一 4 目标上限，现按 profile 各自读取 `ZoneGather(reach,max)`——`fire_zone` 溢得最广（16）且拉得最多（5）、`void_zone` 更宽（15/4）、`web_zone`（13/3）与 `poison_zone`（12/3）收得最紧；`sand_zone`（15/5，沙暴拉得几乎与火焰一样多）与 `mist_zone`（11/3，迷雾拉得最少）原先都回退到基准、二者读起来完全相同，现各自独立；`frost_zone` 与未知 profile 保留 14/4 基准。场的成员判定、盟友检查、效果 holder 与脉冲窗口不变。
- **区域回脉节拍（`zoneEvery(species)`）**：所有挥之不去的区域原先都按同一裸 `tick%10` 节拍回脉并做回收（蜘蛛毒液、尸壳沙墙、守望者洪流全在同一拍点苏醒），现按物种读取各自回脉节拍——蜘蛛/洞穴蜘蛛 8t 回脉最快、旋风人/沼骸/流浪者 9t、岩浆怪 11t、烈焰人/末影人 12t、恶魂/潜影贝 13t、唤魔者/尸壳 14t、女巫迷雾 15t、远古守卫者 16t、守望者洪流最慢 18t，僵尸等基础亡灵保留 10t 基准（未知物种回退基准）。仅同一效果 holder/场地/溢集/脉冲窗口照旧，不写伤害/属性。

**支援**：`medic`(治疗 2，目标 <75% 血) · `support`(火焰抗性 100t) · `ward`(吸收 100t)。
- **支援搜索范围（`aid(profile)`）**：三个支援职业原先都在同一 8 格搜索网上寻找盟友、三者搜索范围完全相同；现经单一纯映射按职业读取专属支援半径——守护法师护盾铺得最宽 10、医疗兵只够到贴身 6，支援瓶与其他职业保留 8 基准；`NativeSkills.select` 读取该半径，同一盟友过滤/视线/`supportTarget` 关闸不变，不写回血/效果/伤害/属性。
- **受伤门闸 `wounded(profile)`**：医疗兵原先以裸内联 `0.75` 作受伤判定——只奔向生命低于最大值 75% 的盟友，而支援瓶/护盾则改以「缺失效果」判定而非生命，三者的受伤门闸混为一枚匿名魔数；现经单一纯映射按职业读取各自受伤线——`medic` 0.75 三档为界、`support`/`ward` 无生命门闸（0）、未知职业 0；`supportTarget` 读取该线，同一盟友过滤/视线关闸不变、不写回血/效果/伤害/属性。

**控制/防御**：`weakness`(虚弱 40t) · `pull`(缓慢 40t + 拉近 0.35) · `repel` / `protect`(缓慢 + 推开 0.45) · `shock`(同 repel) · `shield`(举副手盾 20t) · `bone_shield`(升骨盾) · `boss_illusion` / `decoy`(幻象)。
- **推离（`repel(species,role)`）**：`repel` 技能按物种读取专属推离签名——末影人 34t/0.52、岩浆怪（默认 26t/0.60，围堵 30t/0.48，震荡 24t/0.66）、僵尸疣猪兽 30t/0.72、旋风人 38t/0.40，未知物种回退基础推离 30t/0.45；两只同样携带 `repel` 的 Boss（深渊守望者、尸骸暴君）原先都回退到该基础推离、二者读起来完全一致，现各自独立——深渊守望者怒吼散开推得最远 46t/0.62、尸骸暴君是快速重击 26t/0.68；经单一 `shoveFor` 读取分发，仅施加原生缓慢与击退，不写伤害。

**距离表**：boss_illusion 144 · bone_shield 256 · 区域 100 · 支援 64 · pull 16 · shield 100 · weakness/repel/protect 64 · shock 36 · advance/dust_advance/breach 100 · retreat 64 · flank/decoy/ambush_flank/hunter_flank 144 · cover/rally/mark/chain_signal 256。
- **技能距离表（`profileReach(profile)`）**：技能引擎对普通技能的施法者距离原先在 `range` 内以裸 `switch(profile)` 内联字面量写死（pull/shield/weakness/repel/protect/shock/advance/dust_advance/breach/retreat/flank/decoy/ambush_flank/hunter_flank/cover/rally/mark/chain_signal），尽管冷却、前摇、粒子、散布、免疫、节拍、宽限与区域/击退/咒术/护卫/支援签名均早已按物种或职业授权；现抽为单一纯映射按 profile 读取各自距离——pull 最近 16、shield 与推进技能次之 100、weakness/repel/protect 控制族中距 64、shock 贴身 36、flank 族最远 144、cover/rally/mark/chain_signal 支援信号最广 256，未知 profile 回退 −1；`range` 读取该表而其余 boss/distinct/special/mobility 委托、区域/支援宽近分支、`supports`/`begin`/`tick` 施法管线与全部资格关闸不变，不写伤害/属性。

**施法系统参数**：最大同时施法 64 · 每 tick 最多开始 8 · 普通技能冷却**按物种**（`cooldown(species)`，160–260t，基准 200t） · Boss 冷却**按 Boss**（`bossCooldown(species)`，260–320t，基准 300t） · 施法前摇**按物种**（`windup(species)`，14–36t，基准 20t） · 考量节拍**按物种**（`considerEvery(species)`，12–26t，基准 20t） · Boss 考量节拍**按 Boss**（`NativeBosses.considerEvery(species)`，8–12t，基准 10t） · 施法丢弃宽限**按物种**（`castGrace(species)`，6–18t，基准 10t） · 开始 ENCHANT / 完成 POOF 粒子**按物种**（`flourish(species)`，8–20，基准 12）· 粒子扩散**按物种**（`castSpread(species)`，基准 `.5×.35×.5`）· 最大守卫 64。
- **技能冷却（`cooldown(species)`）**：原先所有职业共用同一 200t 冷却、施法节奏完全同步，现每物种持有自己的再充能窗口——快速侧翼最先就绪（恼鬼 165、蜘蛛/洞穴蜘蛛 170、旋风人 175、猪灵/末影人 180），重装头目最久（劫掠兽 260、恶魂 245、唤魔者 240、潜影贝 235），基础亡灵保留 200 基准。
- **施法前摇（`windup(species)`）**：`begin` 原先对每个职业的施法一律以裸内联 `tick+20` 入队、`beginBoss` 对每个 Boss 一律以裸内联 `tick+30` 入队，所有施法者在同一节拍落招、前摇为全场共用的匿名常量，现经单一纯映射按物种读取专属前摇——深海君主洪流蓄得最久 36、深渊守望者支撑最久 34、尸骸暴君 32、白骨君王 30 为生者最慢，重装兽（劫掠兽/疣猪兽/僵尸疣猪兽）出击前先扎稳 26、远程家族（骷髅/流浪者/沼骸）拉弓最快 18、疾行者（蜘蛛/洞穴蜘蛛/恼鬼）落招最早 14，基础亡灵与未知物种保留 20 基准；仅改排入施法的生效 tick，不写伤害/属性。
- **施法粒子（`flourish(species)`）**：原先所有职业一律 12 个 ENCHANT/POOF 粒子、各物种施法完全相同，现经单一纯映射按物种读取专属粒子数——Boss 与重装炮兵最亮（深渊守望者 20、深海君主 18、劫掠兽/凋灵 16、恶魂 15、唤魔者 14、潜影贝/守卫者 13），灵巧侧翼最淡（蜘蛛/洞穴蜘蛛 9、恼鬼 8），基础亡灵与未知物种保留 12 基准；仅发送同一原生粒子类型，不写伤害/属性。
- **粒子扩散（`castSpread(species)`）**：原先所有物种的施法粒子共用同一 `.5×.35×.5` 散布与速度 `.02`，臃肿的劫掠兽与轻捷的蜘蛛以完全相同的扩散抛洒粒子，尽管同一方法早已按 `flourish` 给每个物种不同粒子数；现经单一纯映射（`Spread(x,y,z,speed)`）按物种读取专属散布——监守者抛得最广（1.2/.032）、深海君主次之（1.05）、重装野兽（劫掠兽/凋灵）.95、恶魂 .85、唤魔者 .78、潜影贝/守卫者 .7，轻捷蜘蛛（.42）与恼鬼（.32）收得最紧，基础亡灵与未知物种保留 `.5×.35×.5`/`.02` 基准；粒子类型（施法 ENCHANT、其余 POOF）、`flourish` 粒子数与全部施法路径不变，不写方块/物品/属性/伤害。
- **诱饵粒子扩散（`decoySpread(species)`）**：`NativeDistinctActions.execute` 原先让三种诱饵物种的退场 POOF 共用同一 `.6×.5×.6` 散布与速度 `.02`，末影人的闪现、唤魔者的后撤与恼鬼的溜走以完全相同的扩散抛洒粒子，尽管同一次调用早已按 `decoyBurst` 给每个物种不同粒子数；现经单一纯映射（复用 `Spread(x,y,z,speed)`）按物种读取专属散布——末影人抛得最广（.85/.028）、唤魔者一整扇（.7/.023）、恼鬼收得最紧（.45/.016），未知物种保留 `.6×.5×.6`/`.02` 基准；粒子类型（始终 POOF）、`decoyBurst` 粒子数与各物种退场动作（`decoyMove`）不变，不生成实体/掉落/伤害。
- **侧翼几何（`flankLine(species)`）**：`NativeDistinctActions.creeperDestination`、`pillagerApproach` 与 `spiderApproach` 三条侧翼分支原先都落在同一 `2`-前向 × `3`-侧向 格，苦力怕伏击、掠夺者侦察兵与蜘蛛结网者三种物种以同一落点收束，尽管各自早已跑独立 MOVE 原语；现经单一纯映射（`Flank(forward,lateral)`）按物种读取专属侧翼——苦力怕收得最近（2,3）、掠夺者绕得最广（3,5）、蜘蛛切得最平（2.5,2），未知物种保留 2×3 基准；卫道士刽子手（`vindicatorApproach`）与僵尸猪灵复仇猎手（`zombifiedPiglinApproach`）两条近战侧翼原先也落在同一 `1`-前向 × `4`-侧向 格、两物种以同一落点收束，现亦从同一表读取专属侧翼（卫道士 1,4、僵尸猪灵 2,5），二者不再共用一格；蜘蛛家族结网者（`spider`，读表 2.5,2）与洞穴蜘蛛（`cave_spider`）两条侧翼中，洞穴蜘蛛原先仍以裸内联 `3,1` 逼近、唯有它未参数化，现亦改读同一 `flankLine(species)` 表的专属侧翼（洞穴蜘蛛 3,1），两物种均无匿名字面量；凋灵骷髅灵魂剑士（`witherSkeletonApproach`）原先仍以裸内联 `3,4` 逼近、唯它未参数化，现亦改读同一 `flankLine(species)` 表的专属侧翼（凋灵骷髅 3,4），至此全部近战侧翼均出自这一张表；`handles` 路由、原生近战、原生引信策略与原生弩充能保持不变，仅改 MOVE Goal 落点，不写伤害/属性。
- **宽对角线（`diagonalCut(species)`）**：`infantryApproach` 的 husk 尘暴突袭（`dust_advance`）与 `zombifiedPiglinApproach` 的僵尸猪灵灵魂猎手（`hunter_flank`）两条宽切原先都落在同一 `3`-前向 × `2`-侧向 对角线，两物种以同一落点收束，尽管各自早已跑独立 MOVE 原语；现经单一纯映射（复用 `Flank(forward,lateral)`）按物种读取专属对角线——husk 3,2、僵尸猪灵 4,2.5，未知/未列物种保留 3,2 基准；正面 `advance`/`breach` 分支、原生近战与原生怒火均不变，仅改 MOVE Goal 落点，不写伤害/属性。
- **掠夺者撤离/掩体线（`pillagerLine()`）**：`pillagerApproach` 的 `retreat` 分支原先以裸内联 `-fx*4`、`cover` 分支以裸内联 `-fz*3*side` 写出，二者与骷髅家族 `ranging()` 默认基准 `Ranging(4,3,3)` 的 back/cover 字节相同，弩手与弓手以同一落点脱离接触，尽管 `flank` 分支早已读取 `flankLine("minecraft:pillager")`；现经单一纯映射（`PillagerLine(back,cover)`）读取专属撤离/掩体线（5,4）——比弓手基准退得更远、侧移更宽，`flank` 分支仍读 3,5；原生弩充能保持（`pillagerHoldsCharge`）、各 MOVE 原语与原生近战均不变，不生成箭矢/不写伤害/属性。
- **苦力怕直线（`creeperLunge()`）**：`creeperDestination` 的 `advance`/`breach` 分支原先以裸内联 `fx*3`/`fx*5` 写出、与近战家族 `straightReach` 默认基准（`breach?5.0:3.0`）字节相同，苦力怕冲锋与攻城突进落在任一通用亡灵完全相同的落点，尽管它早已持有专属侧翼格（`flankLine`）与专属引信站位（`detonateStandoffSqr`）；现经单一纯映射（`CreeperLunge(charge,siege)`）读取专属直线（1.5/4.8）——冲锋贴身处引爆、攻城自更长的突进发起，`flank` 分支仍读 2,3；`handles` 路由、原生引信策略与各 MOVE 原语均不变，仅改 MOVE Goal 落点，不写伤害/属性。
- **岩浆怪跃袭线（`magmaLine()`）**：`magmaLeap` 的 `advance`（jump 直扑）与 `flank`（lava 侧跳）两分支原先各写裸内联 `fx*4` 与 `fx*2-fz*4*side`，是全部专属动作（苦力怕/掠夺者/劫掠兽/卫道士/骷髅家族/蜘蛛家族···均已读取各自 record）中最后一处未参数化的跃袭几何；现经单一纯映射（`MagmaLeap(pounce,forward,lateral)`）读取专属直线（jump 前向 4、lava 前向 2/侧向 4）——未列 profile 回退直扑；受检 hop 仍走原生移动/跳跃控制与同一区域/地面/体积检查，不改速度/跳跃属性、不写伤害。
- **劫掠兽战/卫线（`ravagerLine()`）**：`ravagerApproach` 的 `cover`（war，短促压制小跑）与 `protect`（guard，护卫侧翼）两分支原先各写裸内联 `fx*1` 与 `fx*1-fz*2*side`，是劫掠兽五角色（`RAVAGER_PROFILES` = advance/breach/cover/repel/protect）中最后两处未参数化的几何（其 `advance`/`breach` 早已读取 `straightReach("minecraft:ravager",...)` 的专属直线 4.0/5.5）；现经单一纯映射（`RavagerLine(lope,brace,braceLateral)`）读取专属战/卫线（1/1/2）——war 只逼近到接触前沿、guard 外撑到一宽侧格，`repel` 引爆原生 `handleEntityEvent((byte)39)` 怒吼不变；仅改 MOVE Goal 落点，不写伤害/属性/爆炸。
- **骷髅家族游击线前向（`ranging(species)`）**：`rangedApproach` 的 `flank`（游击）分支原先仍以裸内联 `fx*2` 写出前向，而其 `back`/`wide`/`cover` 早已按物种从 `Ranging(back,wide,cover)` 读取专属偏差（流浪者 6/4/5、沼骸 2/2/1、骷髅 4/3/3），唯有游击前向是全场共用的匿名常量；现把该前向并入同一 `Ranging(back,wide,cover,forward)` 记录——寒霜游走者领前更远（2.5）、腐毒游走者收得更近（1.5）、基准保留 2，三条线（撤退/掩护/游击）至此全部按物种区分；原生弓拉弓/箭矢/伤害权威、各 MOVE 原语不变，不写伤害/属性。
- **脑驱动侧翼前向（`lead(profile)`）**：`NativeBrainTactics.brainApproach` 的三条侧翼 profile（`flank`/`ambush_flank`/`hunter_flank`）原先各以裸内联 `fx*2`/`fx*1`/`fx*3` 写出前向，令猪灵、蛮兵、疣猪兽、僵尸疣猪兽与旋风——轻捷与重装——以完全相同的匿名前向逼近，尽管同一分支早已按物种从 `brainReach(species)` 读取侧向；现经单一纯映射（`Lead(forward)`）按 profile 读取专属前向——`flank` 怒火线保留基准 2、`ambush_flank` 伏击线收得更短更宽 1、`hunter_flank` 猎人线领前最远 3，未列 profile 回退基准 2；`retreat`/`decoy`/`cover`/`breach` 仍读 `brainReach`，原生 `WALK_TARGET`、原生近战与怒火权威，不写伤害/属性。
- **潜地散射横向抖动（`jitter(profile)`）**：`NativeBossActions` 的 `warden_dig` 潜地散射原先以裸内联 `(nextDouble()-.5)*1.5` 抖动每一枚 SCULK_SOUL 的横向落点——一宽半格的潜地口——而同文件的压力笼、嗅探揭示及其余发射都经纯 `Scatter`/`Cage`/`Ray`/`SoulBurst` 记录把每一枚粒子精确落于专属环/点；现把该横向宽度并入单一纯映射（`Jitter(lateral)`）——`warden_dig` 读取专属 1.5，其余技能读取 0（精确落点），未列 profile 回退 0；仅改同一 `ParticleTypes.SCULK_SOUL` 的抖动宽度，不写伤害/属性/地形。
- **射线束单步粒子密度（`ray(profile)`）**：`NativeBossActions` 的 `elder_ray` 射线束早已读取 `Ray(floor,cap,perBlock)` 的步长分辨率，却仍以裸内联 `1` 每步发射一枚 ELECTRIC_SPARK——束密度遂是全场仅存的匿名粒子常量，而同文件的压力笼、灵魂爆散、召唤显形与潜地抖动均已读取各自授权记录；现把该单步密度并入同一 `Ray(floor,cap,perBlock,motes)` 记录——`elder_ray` 读取专属单步密度 1，其余技能读取 0（不绘束），未列 profile 回退 0；仅改同一 `ParticleTypes.ELECTRIC_SPARK` 束的每步粒子数，不生成弹射物/不改地形/不写伤害。
- **骨盾轨道单层粒子密度（`boneOrbit(species)`）**：`NativeProjectileDefense` 的骨盾轨道碎块早已读取 `Orbit(rise,radius,spin)` 的环带/半径/角速度，却仍以裸内联 `1` 每层发射一枚 CRIT——碎块密度遂是防御模块仅存的匿名粒子常量，而同模块的反馈爆散、其散布与拦截签名均已读取各自授权记录；现把该单层密度并入同一 `Orbit(rise,radius,spin,motes)` 记录——白骨君王读取专属单层密度 1，其余/未知物种读取 0（不铺轨道）；仅改同一 `ParticleTypes.CRIT` 碎块的每层粒子数，不占装备栏/不掉落/不写伤害/属性。
- **骨盾轨道环步长（`boneOrbit(species)`）**：`NativeProjectileDefense` 的骨盾轨道碎块早已读取 `Orbit(rise,radius,spin,motes)` 的环带/半径/角速度/单层密度，却仍以裸内联 `Math.PI*2/3` 把碎块绕满一整圈平均分相位——相位是该记录里仅存的匿名形态，而同模块其余发射（反馈爆散、其散布、拦截签名）均已授权；现把该环步长并入同一 `Orbit(rise,radius,spin,motes,stride)` 记录——白骨君王读取专属相位步长 2π/3（碎块绕三分之一圈就位），其余/未知物种读取 0（不铺轨道）；仅改同一 `ParticleTypes.CRIT` 碎块的相位，不占装备栏/不掉落/不写伤害/属性。
- **施法发射带（`castHeight(species)`）**：`begin`/`beginBoss`/`execute` 三处原先让所有物种从同一胸口高 `.65` 分数带抛出施法/起手粒子，一身高的监守者与矮小的蜘蛛以相同相对高度施法，尽管 `castSpread` 早已给每个不同散布；现经单一纯映射按物种读取专属发射带——漂移炮台最高（.8）、监守者 .78、小型骚扰者 .74、重装兽 .7、深海守卫者 .62、潜影贝 .58、低伏疾行者 .55，基础亡灵与未知物种保留 `.65` 带；粒子类型（施法 ENCHANT、其余 POOF）、`flourish` 粒子数与 `castSpread` 散布不变，不写伤害/属性。
- **控制免疫窗口（`protect(species)`）**：`protectControl` 原先对每个被控制命中的目标一律以裸内联 `getGameTime()+100` 盖章，疾行侧翼的短暂缠身与深海强权的碾压握持给受害者的再控保护完全相同，现经单一纯映射按施法者物种读取专属宽限——深海君主握持锁心最久 150、深渊守望者 135、尸骸暴君 130、白骨君王 125，重装兽（劫掠兽/疣猪兽/僵尸疣猪兽）锁心 118、远程家族（骷髅/流浪者/沼骸）短暂缠身 88、疾行者（蜘蛛/洞穴蜘蛛/恼鬼）最早释放 72，基础亡灵与未知物种保留 100 基准；仅改受害者的免疫时间戳，不写伤害/属性。
- **考量节拍（`considerEvery(species)`）**：`consider` 原先让每个职业在同一裸 20t 轮询（共享 `floorMod(tick+hash,20)` 门闸）上醒来扫描下一个技能，笨重兽、远程游走与疾行侧翼在同一节拍醒来、无一反应更快，现经单一纯映射按物种读取专属轮询周期——重装兽（劫掠兽/疣猪兽/僵尸疣猪兽）轮询最慢 26、守卫者 24、下界兵（猪灵/猪灵蛮兵/凋灵骷髅/僵尸猪灵）22、远程家族（骷髅/流浪者/沼骸）拉得较快 16、疾行者（蜘蛛/洞穴蜘蛛/恼鬼）扫描最早 12，基础亡灵与未知物种保留 20t 基准；仅改考量门闸自身的轮询周期，不写伤害/属性。
- **施法丢弃宽限（`castGrace(species)`）**：`tick` 原先对每个已排队施法一律在 `due+10` 之后才放弃（共享裸内联 `tick>due+10` 门闸），疾行者落空的快招与重装兽扎稳的重招在完全相同的节拍退出战场，现经单一纯映射按物种读取专属丢弃宽限——深海君主洪流滞留最久 18、深渊守望者 16、尸骸暴君 15、白骨君王 14、重装兽（劫掠兽/疣猪兽/僵尸疣猪兽）14，远程家族（骷髅/流浪者/沼骸）放弃最快 8、疾行者（蜘蛛/洞穴蜘蛛/恼鬼）最先丢弃 6，基础亡灵与未知物种保留 10 基准；同一 `eligible`/目标复检、到期结算与同一 `execute` 不变，仅改排队施法的滞留窗口，不写伤害/属性。

**阵营（`faction`）**：overworld_hostile（僵尸系/骷髅系/蜘蛛系/苦力怕 + 突变僵尸/骷髅）· raid（掠夺者/卫道士/唤魔者/恼鬼/劫掠兽 + 参与袭击女巫）· piglin（猪灵/蛮兵）· nether_undead（凋灵骷髅/烈焰人）· temple（守卫者/远古守卫者）· 其他=实体 ID。
- `enemy` 判定：双方存活同世界、非同阵营、可攻击、目标非创造/旁观、有视线。

**特殊技能（`NativeSpecialSkills`）**：`charge_power`（苦力怕充能：进入 5 格自充能并以原生 `setSwellDir(1)` 自武装引信，与攻城/伏击的抑制相反）· `teleport_flank`（末影人传送至目标侧 3 格）· `mount`（蜘蛛骑乘骑士）· `fang_zone`（唤魔者完整尖牙环 8 向）。四个动作原先共用同一平方十二格包络（`144`）被提供，苦力怕从与末影人相同距离起充能；现经单一 `range(profile)` 纯映射各自读取专属提供包络——`charge_power` 81（9 格）、`teleport_flank` 144（12 格）、`mount` 64（8 格）、`fang_zone` 100（10 格），未知 profile 报 −1。`shock` 苦力怕爆炸清方块但**不破坏地形**。
- **充能签名（`charge(profile)`）**：`charge_power`（苦力怕充能）的角色签名原先以裸工厂 `charge()` 恒定返回同一对（`powered` 真、5 格 `armRange`），与紧邻已按 profile 授权的尖牙环（`fangRing(profile)`）同型却唯独未参数化；现经单一纯映射按 profile 读取专属签名——`charge_power` 自充能并以 5 格 arming 距离自武装原生引信，其余技能读取空转签名（`false`/0，不引信）；`power`/`commit` 与 `execute` 读取该签名，仅驱动原生 `powered` 状态与原生引信方向（`setSwellDir`），爆炸与 `mobGriefing` 仍为权威，不写伤害/属性。
- **尖牙环（`fangRing(profile)`）**：`fang_zone` 原先以裸工厂 `fangRing()` 恒定返回单一个八点、半径 1.5 的尖牙环，且所有尖牙都以裸内联 8 刻引信同时武装——与紧邻已按 profile 授权环形的长者禁锢笼（`cage(profile)`，含点数/半径/粒子）同型却唯独未参数化；现经单一纯映射按 profile 读取 `FangRing(count,radius,warmup)`——`fang_zone` 铺 8 点、半径 1.5、按自身 8 刻节拍武装，其余技能回退 0/0/0 不铺环；仍仅生成同一原生 `EvokerFangs`、逐扇区朝向环心、region/地面检查不变，不写伤害/属性。

**幻象（`NativeIllusions`）**：支持 enderman/evoker/vex/白骨君王/深海君主；白骨君王→普通骷髅、深海君主→普通守卫者、其余同型；每个物种（含两类 Boss）各有专属幻象形态与寿命——末影人侧翼 2.5、唤魔者前扇 2.5/1.5、恼鬼头顶 1.5、白骨君王前扇 2.0/2.5、深海君主侧翼 4.0，寿命末影人 80t / 唤魔者 140t / 恼鬼 60t / 白骨君王 120t / 深海君主 160t（其余默认 100t）；单侧按物种 **影分身数量** `volley(species)` 生成（基准 1 个）、最多 32；无 AI/无声/空中无重力/空装备/掉率 0；不吃伤害（受击即消）、不参与战斗。消散爆散（`poofBurst(species)`）按物种给出 POOF 粒子数——深海君主最亮 24、白骨君王 20、唤魔者 18、末影人 16 基准、恼鬼最淡 12（未知 16），粒子类型/散布/丢弃不变、不写伤害/掉落/属性。
- **诱饵撤离爆散（`decoyBurst(species)`）**：三个诱饵物种（末影人/唤魔者/恼鬼）各自以专属线路撤离，但原先都在原地留下同一 32 个 POOF 粒子，三者撤离读起来完全相同；现经单一纯映射按物种读取专属粒子数——末影人最宽 36、唤魔者 28、恼鬼最淡 20，未知物种回退 32 基准；`NativeDistinctActions.execute` 读取该签名，仅发送同一原生 POOF 粒子类型、不生成生物/掉落/不写伤害。
- **消散爆散散布（`poofSpread(species)`）**：`remove` 原先让长者水影、骨phantom、唤魔者、末影人与恼鬼都以同一 `.4×.5×.4` 散布、速度 `.02`、从同一胸口高 `.5` 带抛出消散 POOF，尽管 `poofBurst` 早已给每个不同粒子数；现经单一纯映射读取专属 `PoofSpread(x,y,z,speed,height)`——深海君主水影抛得最广最快（.55/.026，带 .56）、骨phantom次之（.46/.023，带 .6）、唤魔者整扇（.42/.021，带 .52）、末影人基准、恼鬼最淡（.26/.015，带 .42），未知施法者保留 `.4/.5/.4`/`.02` 与 `.5` 带；单一 POOF 粒子类型、`poofBurst` 粒子数与 discard 不变，不写伤害/掉落/属性。
- **影分身数量（`volley(species)`）**：`createChecked` 原先以裸 `for(int side:new int[]{-1,1})` 让所有施法者每侧恒生成 1 个影分身（共 2），唤魔者的幻象整扇、深海君主的宽抛与恼鬼的头顶群都与末影人一样只是那同一对，尽管形态/寿命/消散早已按物种分档；现经单一纯映射按物种读取各自 `Volley(perSide)`——深海君主抛得最宽每侧 3、唤魔者与恼鬼各 2、末影人与骨phantom 每侧 1 基准，未知施法者回退每侧 1；`createChecked` 在每个侧翼按序展开作者 volley（额外影分身沿横向按 rank 外移，基准单体不变），无 AI/无声/无重力/空装备与 region/地面/体积检查不变，不写伤害/掉落/属性。
- **诱饵发射带（`decoyEmit(species)`）**：末影人/唤魔者/恼鬼原已各自拥有粒子数（`decoyBurst`）与散布（`decoySpread`），却仍都从同一 `.5` 身高分带喷出诱饵 POOF，高大身形与矮小身形以相同相对高度炸开；现经单一纯映射按物种读取专属发射带——高个末影人闪烁在其身形高处（.62）、唤魔者从胸口撤出（.46）、小型恼鬼滑走贴近其头顶（.68），未列物种保留 `.5` 带；`NativeDistinctActions.execute` 读取该签名，粒子类型（始终 POOF）、`decoyBurst` 粒子数、`decoySpread` 散布与各物种逃脱路径（`decoyMove`）均不变，不造实体/战利品/伤害。

### 8. 弹射物防御（`NativeProjectileDefense`）

- **骨盾（白骨君王）**：NBT `tln_ci_native_bone_count` / `tln_ci_native_bone_until`；最多 **3 层**、持续 160t、到期需重建；每挡一支普通箭（arrow / spectral_arrow）消耗 1 层；仅在层数=0 时可升起。
- **骨盾形态（`boneShield(species)`）**：原先层数（3）与持续（160t）为内联字面量、仅硬编码给唯一升盾物种；现经单一纯映射按物种读取 `BoneShield(layers,ticks)`——白骨君王 (3,160)，其余/未知物种为 (0,0) 无盾；`raise` 读取该签名，仅写同一原生充能账本，不写伤害/属性。
- **雪球击破**：投射物为雪球或 `mutantmonsters:throwable_block`(ICE) 且所有者是突变雪傀儡且目标为该 Boss → 骨盾直接清零。
- **骨盾持久视觉 `visual()`**：每 tick 每个剩余层一个环绕轨道碎块（`CRIT` 粒子），供玩家读层数（纯视觉、无玩法改动）。
- **骨盾轨道形态（`boneOrbit(species)`）**：`visual` 原先以裸内联字面量铺轨道（半径 0.7、高 = Y+身高×0.6、角速度 0.2/t、每层相位 2π/3），与深海君主已参数化的 `cage(profile)`/`ray(profile)` 和尸骸暴君 `corpseShield(species)` 同型却唯独未参数化；现经单一纯映射按物种读取 `Orbit(rise,radius,spin)`——白骨君王 .6/.7/.2，其余/未知物种 0/0/0 不铺轨道；仅发同一原生 `CRIT` 粒子、不写伤害/属性。
- **雪傀儡拦截**：半径 **6 格**、冷却 **80t**（`tln_ci_native_snow_next`），取消事件 + 丢弃箭 + SNOWFLAKE 粒子。
- **拦截位形（`intercept(species)`）**：原先拦截半径（6）与冷却（80t）为内联常量、任何保护者共用；现经单一纯映射按保护者物种读取 `Intercept(radius,cooldown)`——突变雪傀儡 (6.0,80)，普通雪傀儡 (4.0,60) 收窄、冷却更短，未知保护者回退 (4.0,60) 基准；`impactChecked` 以最宽射程搜索、逐候选按自身射程过滤并按其自身冷却加戳，仅取消同一原生箭矢，不写伤害/属性。
- **防御反馈爆散（`feedback(species)`）**：`tell` 原先对任何保护者一律 12 个粒子——骨盾格挡、尸骸盾献祭与雪傀儡拦截反馈计数完全相同，两个 Boss 的盾读起来一样；现经单一纯映射按保护者物种读取专属粒子数——雪傀儡拦截最亮 14、骨盾碎裂 10、尸骸献祭最淡 8，未知保护者回退 12 基准；`tell` 读取该签名，粒子类型（SNOWFLAKE/POOF）与散布不变，仅发送同一原生粒子、不写伤害/属性。
- **防御反馈散布（`feedbackSpread(species)`）**：`tell` 原先让三个保护者的爆散共用同一 `.5×.35×.5` 散布、速度 `.02`，从同一胸口高 `.65` 带抛出，雪傀儡拦截、骨盾碎裂与尸骸献祭散布完全相同，尽管 `feedback` 早已给每个不同粒子数；现经单一纯映射按保护者物种读取专属 `FeedbackSpread(x,y,z,speed,height)`——雪傀儡抛得最广最快（.6/.024，带 .62）、骨盾碎裂更紧（.48/.021，带 .68）、尸骸献祭最小（.38/.018，带 .6），未知保护者保留 `.5×.35×.5`/`.02` 与 `.65` 带；粒子类型（雪傀儡 SNOWFLAKE、其余 POOF）、`feedback` 粒子数与全部拦截/冷却取消路径不变，仅发送同一原生粒子、不写伤害/属性。
- **友好单位集合**：player / villager / iron_golem / snow_golem / 突变雪傀儡；三叉戟、非目标、友军不消耗骨盾。
- **尸盾（尸骸暴君）**：冷却 120t，在 4 格内、来袭方向（点积 >0.5）找最近仆从 discarding 挡箭。
- **尸骸盾形态（`corpseShield(species)`）**：原先 4 格搜索、半角前锥（`.dot(incoming)>.5`）与 120t 重新武装均为内联字面量，与雪傀儡拦截 `intercept(species)`、白骨君王骨盾 `boneShield(species)` 同型却唯独未参数化；现经单一纯映射按物种读取 `CorpseShield(radius,front,cooldown)`——尸骸暴君 (4.0,.5,120)，其余物种 (0,1,0) 无盾；`corpseShield` 执行点读取该签名，身份/`boss.getTarget()==owner`/`NativeSkills.enemy` 关闸、最近前向仆从选取、丢弃与同一冷却戳不变，仅取消同一原生弹射物、不写伤害/属性/Lives。

### 9. 突变体兼容（`NativeMutantCompat`）

- 兼容类型：突变僵尸 / 突变骷髅 / 突变箭 `mutantmonsters:mutant_arrow` / 可投掷方块 `mutantmonsters:throwable_block` / 突变雪傀儡。
- **仆从识别**：对 zombie/husk/zombie_villager 反射读取 `TrackSummonerGoal.mutantZombie`，标记 `tln_ci_native_mutant_summoner`、`tln_ci_native_no_reward`，并将装备掉率清 0。
- **生命周期**：只读上游 `Lives`；Boss 死亡且 Lives>0 → 标记 `tln_ci_native_downed`，8 格内无目标仆从回归；复活时清标记 + ENCHANT 粒子 24 个。
- **复活协同（`reviveSurge(species)`）**：原先复活时所有存活仆从共用同一 100t 加速窗口与 100t 订单，现按小兵物种各自读取——尸壳最久 140t、普通僵尸保留 100t 基准、僵尸村民最短 70t；仅写原生定时 `MOVEMENT_SPEED` 与既有订单键，不写属性/伤害/Lives。
- **复活征募与回魂爆散（`revive(species)`）**：原先复活天赋以裸内联 `minions(boss,8)` 两处扫描仆从（压制守卫与复活提振）、并以裸内联 24 ENCHANT 粒子回魂，而同召唤师的召唤技能早已读取各自授权半径与显形；现经单一 `revive(species)` 纯映射读取 `Revive(reach,motes)`——尸骸暴君守卫征募 8 格、回魂爆散 24 粒子，其余物种 0/0 不征募；仅写原生定时 `MOVEMENT_SPEED` 与既有订单键、不写属性/伤害/Lives。
- **回魂爆散包络（`reviveFlare(species)`）**：复活回魂的守卫半径与粒子数已读取 `revive(species)`，但回魂爆散本身仍以裸内联 `+1` 身高偏移、`.8` 宽散布、`.03` 速度抛出，是同召唤师召唤标记已参数化（`musterMark`）之外最后一处匿名回魂爆发；现经单一 `reviveFlare(species)` 纯映射读取 `ReviveFlare(height,spread,speed)`——尸骸暴君回魂铺得宽而快（1.0/.8/.03），其余物种 0/0/0 不回魂；仅发送同一原生 ENCHANT 粒子、不写属性/伤害/Lives。
- **倒地守卫贴近带（`guardClose(species)`）**：倒地时无目标仆从的贴近阈值原先为所有存活小兵共用的裸内联 9 平方格（`guard.distanceToSqr(boss)>9`），而同槽位的复活协同（`reviveSurge`/`revive`/`corpseShield`）均已按小兵物种授权；现经单一映射按物种读取——尸壳守得最宽 12.25、普通僵尸保留 9.0 基准、僵尸村民收得最紧 4.0，未知小兵回退 9.0；仅下发同一原生 MOVE Goal 请求，不写属性/伤害/Lives。
- **倒地守卫贴近速度（`guardSpeed(species)`）**：倒地守卫的回防行军原先以裸内联 `1` 速度下发（`guard.getNavigation().moveTo(boss,1)`），尸壳、普通僵尸与僵尸村民以完全相同速度逼近；现经单一映射按物种读取——僵尸村民 1.15 回得最快、尸壳 .9 拖着更宽的警戒最慢，普通僵尸与未知小兵回退 1.0 基准。仅改同一原生 MOVE Goal 请求的速度因子、绝不改生物自身速度属性、贴近带与复活天赋全部不变，不写属性/伤害/Lives。
- **献祭**：5 格内最近仆从被 discard，Boss 回血 2（不增 Lives）。
- **突变箭（`NativeMutantArrows`）**：突变骷髅 phase≥2 发射，最多 48 支；mode 由阶段决定（phase2→0、phase3→0/1、phase4→0/1/2）。每个 mode 的弹道经单一纯映射 `arc(mode)` 读取 `Arc(hold,guide,drift,launch,from,to)`，各自拥有独立弧线：模式 1 在自身窗口内以发射速度的 1/4 低速漂浮、到提交 tick 直冲目标；模式 2 在自身窗口内按 .55/.45 强引导；模式 0 全程以最宽的侧向漂移（.85/.15/.12）绕行；未知 mode 回退基础 weave。终止条件：超出 `leash(mode)` 的寿命或系链距离或速度过低。
- **突变箭系链（`leash(mode)`）**：三箭道已各有弧线，但此前仍共用同一裸 32t 寿命与 32 格系链，本箭道/追踪箭/默认箭道在完全相同刻与距离耗尽并断链；现经单一纯映射 `leash(mode)` 读取 `Leash(age,reach)`——本箭道快速直冲、系链最紧最短（24t/24），追踪箭猎持适中（28t/28），默认箭道漂移最宽、飞得最久（40t/40），未知 mode 回退 32t/32 基准。仅改箭自身过期寿命与系链距离，不写伤害/箭数。
- **突变箭速度钳制（`speed(mode)`）**：三箭道已各有弧线与系链，但此前仍共用同一裸内联速度钳制（`Math.min(2.8,Math.max(.2,…))`，同时作用于实时速度与直冲提交速度），三箭被钳在同一上下界内；现经单一纯映射 `speed(mode)` 读取 `Speed(cap,floor)`——本箭道直冲最快（上限 3.0/下限 .25）、追踪箭适中（2.6/.16）、默认箭道最缓（2.2/.1），未知 mode 回退 2.8/.2 基准。仅改箭自身转向后的速度上下界，不写伤害/箭数。
- **突变箭发射提交下限（`launchFloor`）**：三箭道已各有弧线/系链/速度钳，但直冲提交时的速度下限此前折在 `steer` 内以裸内联 `.2`（`Math.max(.2,launch*initial.length())`）给出，本箭道/追踪箭/默认箭道均以同一下限收束发射；现随 `Arc.launchFloor` 按 mode 读取——仅追踪 mode 1 以发射速度的 1/5（.2）保底提交、本箭道 mode 0 与默认 mode 2 无需下限（0），未知 mode 回退含基础 weave 的默认弧线其下限 0。同一 blend/速度钳/leash 关闸与 `setDeltaMovement` 直冲提交不变，不写伤害/箭数。
- **箭矢附效（`NativeArrowEffects`）**：ranged_control 战术的箭命中附带——三种狙击物种各有专属时长与冷却：骷髅虚弱 44t/冷却 220t、流浪者缓慢 60t（最久）/冷却 240t、沼骸中毒 30t/冷却 260t；效果 holder 仍按物种区分（弱点/缓慢/中毒）。

### 10. 转换与继承（`NativeConversion` / `NativeLegacyImport`）

- **同角色转化（role 不变）**：husk→zombie · zombie→drowned · skeleton→stray · zombie_villager→zombie。
- **角色映射**：piglin→zombified_piglin（captain→captain/assault→blood/crossbow→hunter/heavy→guard/hunter→revenge）· piglin_brute→zombified_piglin · hoglin→zoglin。
- **继承规则**：跨维度不继承；原队长退役；目标物种存在则映射 role、转移座位、写入新 MobState、标记 DONE/ATTEMPTED、强制装备上限、保留转化自带装备仅降级禁用装备。
- **旧存档导入（`NativeLegacyImport`）**：识别 `tln_ci1_` 前缀标签，解析 stage/tier/role/extra，写入新 MobState 并保留原标签作回滚证据，不重建旧小队/旧装备；受 `tln.ci.importLegacy` 控制。

### 11. 配置开关（JVM 系统属性）

| 属性 | 默认 | 作用 |
|---|---|---|
| `tln.ci.nativeLab` | true | 安装原生 hooks、开启全部能力（默认开）；已装 KubeJS 时自动让出 |
| `tln.ci.importLegacy` | false | 启用 `tln_ci1_` 旧状态导入；关闭时才尝试组建小队 |
| `tln.ci.disableBossSkills` | false | 禁用 Boss 技能 |
| `tln.ci.elderUtility` | true | 启用远古守卫者额外技能（boss_illusion / elder_pressure / elder_reverse / elder_cage / **elder_ray**）（默认开） |

### 12. 测试与 CI

- **无头 GameTest（54 个，全部通过）**：nativeSkillCasting / nativeSkillZoneAndSupport / nativeZonePrototypes / nativeZoneRoles / nativeZoneTwinRoles / nativeDuplicateFlankRoles / nativeControlRoles / nativeCurseRoles / nativeCommandRoles / nativeGuardRoles / nativeCaptainRoles / nativeMarkRoles / nativeSupportRoles / nativeMountRoles / nativeProtectRoles / nativeRepelRoles / nativePullRoles / nativeLegacyImport / nativeIllusionLifecycle / nativeIllusionRoles / nativeOrders / nativeManeuver / nativeBrainFamilies / entityPersistence / combatTarget / nativeRegistry / nativePersistence / nativeSquadGoals / nativeEscortSeats / nativeConversion / nativeWaterVolume / nativeAirVolume / nativeMobilityFamilies / nativeBossPhases / nativeBossBar / nativeProjectileDefense / nativeElderRay / nativeWardenStates / nativeChargeAndMount / nativeFangsAndArrow / nativeCreeperRoles / nativeAnchorRoles / nativeMagmaRoles / nativeRavagerRoles / nativePillagerRoles / nativeVindicatorRoles / nativeRangedRoles / nativeZombifiedPiglinRoles / nativeInfantryRoles / nativeSpiderRoles / nativeWitherSkeletonRoles / nativeEquipment / nativeSquad / nativeHostileLoad。
- **Node 静态/模拟测试（8 个）**：check_registry / check_scheduler / check_policy / check_policy_core / check_tactics / check_safety / check_native_registry_parity / check_kubejs_remaps（后者防 KubeJS JS 方法名映射回归）。
- **软依赖守卫回归（1 个 bash 检查）**：`tests/check_optional_deps.sh` 钉住「可选依赖 + 守卫 + 开关」范式——GeckoLib 必须声明为 `optional`，客户端入口类 `UndeadRigEvents` 必须同时保留 `-Dtln.ci.undeadRig` 开关与 `ModList` 判定、且**不含任何 GeckoLib 引用**（GeckoLib 类型只许出现在被委派的 `UndeadRenderers`），防止把软依赖悄悄改回硬依赖。
- CI：GitHub Actions 覆盖静态 Node 检查 + NeoForge 构建 + GameTest（每个测试断言 `TLN_GAMETEST_PASS <name>` 标记）。

### 13. 预估要实现（规划）

- **P1 完整技能**：逐一对照 146 职业验收；补齐真实双持、特殊弹药、尖牙、破障、试炼预算（当前多为通用行为原型 / 区域控制原型 / 可选移动默认关闭）。幻象三物种（末影人/唤魔者/恼鬼 `decoy`）与潜影贝 `native_anchor` 已独立化原型并有 GameTest；岩浆怪跃袭/熔岩、劫掠兽冲撞/攻城/战争/震荡/护卫五职业亦已独立化原型并有 GameTest；掠夺者神射手/火力手/侦察兵三职业已独立化（各自撤离/掩体/侧翼接近线与原生弩装填握持策略，不写箭矢/伤害）；卫道士狂战士/刽子手/工程师三职业已独立化（各自直冲/侧翼处决/破阵接近线，仅走原生近战）；骷髅家族狙击/压制/游击三职业已独立化（骷髅/流浪者/沼骸各自撤退/掩护/侧翼三条线的物种偏差均不同——寒霜最远、腐毒最近，掩护线亦按物种区分，仅走原生弓）；僵尸猪灵嗜血/复仇·猎杀职业已独立化（直冲击杀 vs 宽幅侧翼包抄，仅走原生近战）；亡灵步兵（僵尸/尸壳/僵尸村民）突击/扬尘·突进职业已独立化（直冲 3 / 旋绕 3+侧 2 / 突进 5 三条互异接近线，仅走原生近战，此前 `dust_advance` 与 `advance` 几何重复的问题已修复）；蜘蛛家族（蜘蛛/洞穴蜘蛛）猎杀职业已独立化（蜘蛛宽幅结网包抄 vs 洞穴蜘蛛紧贴突进两条互异侧翼线，仅走原生近战/毒液）；水域家族（溺尸/守卫者）与空中家族（烈焰人/恶魂/恼鬼）的移动职业已独立化（溺尸突进最远+紧凑掩体、守卫者最宽侧翼+深掩体、烈焰人陡直后撤+最紧掩体、恶魂最宽掩体+侧翼、恼鬼中距侧翼，各走原生水/空控制且保留全部体积检查）；脑驱动下界家族（猪灵/猪灵蛮兵/疣猪兽/僵尸疣猪兽/旋风人）的移动职业已独立化（各自冲锋/侧翼/掩体接近线按物种"触及距离"区分——旋风人短促疾风、猪灵基准、蛮兵更重、疣猪兽更远、僵尸疣猪兽最远，猪灵蛮兵破阵线长于其突击线；走 `WALK_TARGET` 记忆，原生近战/怒气权威）；七个区域原型已各自独立（`poison_zone`/`mist_zone`/`sand_zone`/`fire_zone` 之外，`web_zone` 改为挖掘疲劳、`frost_zone` 缓慢、`void_zone` 漂浮，此前三者共用同一缓慢效果的问题已修复）；凋灵骷髅（`flank` 灵魂剑士）职业已独立化（更长更宽的斜切接近线，与通用 `flank` 区分，仅走原生近战）；控制原语 `pull`/`repel`/`protect`/`shock` 四职业已各自独立（拉扯/基准推离/长时间钉身/短促重击四种互异原生签名，仅用原生缓慢+击退、不写伤害）；诅咒类 `weakness` 亦已各自独立（女巫长虚弱 / 凋灵骷髅原生凋零效果 / 恼鬼短虚弱三种互异原生签名，仅写原生定时状态效果）；命令类 `rally`/`mark`/`chain_signal` 亦已各自独立（最宽集结 / 聚焦标记 / 最紧最长协同三种互异原生订单签名，仅写原生订单键）；格挡类 `shield` 亦已各自独立（九物种各自举盾自助衡时长 18–34t，仅走原生副手用盾）；舰长类 `rally` 亦已各自独立（22 个舰长物种各自以专属半径 11–23 格 / 时长 68–90t 集结，`mark`/`chain_signal` 保持基础订单、未知舰长回退基础集结，仅写原生订单键）；支援类 `medic`/`support`/`ward` 亦已各自独立（医疗回血 / 女巫支援瓶原生抗火 / 守护法师更强更久吸收三种互异签名，仅写原生回血与定时效果）；蜘蛛/洞穴蜘蛛 `mount`（寄生）亦已各自独立（两物种各有专属骑乘抓取半径，仅走原生 `startRiding`、不生成额外坐骑）；钉身类 `protect` 亦已各自独立（末影人/恼鬼/烈焰人/疣猪兽/守卫者/潜影贝/旋风人七物种各自以专属钉身时长与击退 58–72t、0.24–0.36 控制，`pull`/`repel`/`shock` 保持各自签名、未知物种回退基础钉身，仅用原生缓慢+击退）；推离类 `repel` 亦已各自独立（末影人/岩浆怪/僵尸疣猪兽/旋风人四物种各自以专属推离时长与击退 26–38t、0.40–0.72 控制，`pull`/`protect`/`shock` 保持各自签名、劫掠兽 `repel` 仍走原生咆哮、未知物种回退基础推离，仅用原生缓慢+击退）；牵制类 `pull` 亦已各自独立（僵尸/溺尸/僵尸村民/凋灵骷髅四物种各自以专属牵制时长与击退 34–46t、0.30–0.42 向施法者拉拽，`repel`/`protect`/`shock` 保持各自签名、未知物种回退基础牵制，经单一 `shoveFor` 读取分发、仅用原生缓慢+击退）；聚焦标记类 `mark` 亦已各自独立（骷髅战术/掠夺者爆破手/潜影贝追踪者三物种各自以专属半径与时长 12 格/100t、14 格/96t、10 格/104t 聚焦标记，`rally` 保持舰长专属映射、未知物种回退基础标记，仅写原生订单键）；物种共享区域类 `poison_zone`/`web_zone`/`void_zone`/`fire_zone` 亦已各自独立（原先任一施法者恒 30t，现按物种给出专属脉冲时长——蜘蛛毒液 36t/洞穴蜘蛛 24t、蜘蛛 30t/洞穴蜘蛛 22t/唤魔者 40t、末影人 34t/潜影贝 44t/旋风人 26t、烈焰人 36t/恶魂 44t/岩浆怪 24t，效果 holder 保持不变、仅写原生定时效果或火焰刻）；重复侧翼类亦已各自独立（疣猪兽狂暴/伏击、僵尸疣猪兽狂乱/猎杀、僵尸猪灵复仇者/灵魂猎手三物种各自两条 `flank` 职业原先共用同一裸 `flank` 线，现 `ambush_flank` 更紧贴近切、`hunter_flank` 更长更宽横扫承载专属几何，狂暴/复仇角色保留基础 `flank`，仅写 `WALK_TARGET` 记忆与原生近战/怒气）；物种内双区域职业亦已各自独立（流浪者/沼骸的压制 suppress 与远程控制 ranged_control 双胞胎原先共用同一物种脉冲，现脉冲按角色区分——寒霜压制 30t/寒霜战术 44t、腐毒压制 36t/腐毒战术 24t，效果 holder 保持不变、仅写原生定时效果）；物种内双盾职业亦已各自独立（卫道士重装兵/禁卫兵两职业原先共用同一物种格挡窗口，现按角色区分——重装兵 30t/禁卫兵 22t、物种默认 26t 保留，仅走原生副手用盾）；物种内双推离职业亦已各自独立（岩浆怪围堵/震荡两职业原先共用同一物种推离签名，现按角色区分——围堵 30t/0.48、震荡 24t/0.66、物种默认 26t/0.60 保留，经单一 `shoveFor` 读取分发、仅用原生缓慢+击退）；物种内双后撤职业亦已各自独立（恶魂狙击/反击两职业原先共用同一空中后撤线，现按角色区分——狙击前向×2.5 最远、反击前向×1.25 更短、物种默认 ×2 保留，仅改飞行几何、原生飞行控制与全部体积检查权威）；物种内双闪现职业亦已各自独立（末影人追猎 `teleport_flank` 与幻影 `decoy` 原先共用同一猎物相对侧翼闪现线——目标外侧 3 格，现按角色区分：追猎横切更宽并略前压 flank 5/back 1、幻影贴身短滑向后侧翼 flank 2/back −2、物种默认 flank 3/back 0 保留，两处调用点经 `NativeSkills.roleOf` 读取角色，仅改目标落点、原生 `randomTeleport` 与全部区域/地面/体积检查权威），均仍待实机。
- **Boss / 友方完整机制**：突变僵尸**尸群 / 复活协同**、**监守者完整技能状态**、**突变雪傀儡保护完整覆盖**（骨盾视觉与 elder_ray 已落地并有 GameTest）。
- **军旗完善**：不占装备栏 / 无掉落 / 位置正确 / 重载不残留 / 跟随多形态的完整实机验证。
- **Java 独立发行**：打包独立模组 JAR、依赖解析、客户端 / 专用服务器实机运行，与 KubeJS「唯一接管」。
- **实机验收（对照发布门槛）**：完整启动、模组兼容（Enhanced AI / Improved Mobs）、职业装备逐阶段逐区域、小队生命周期、游戏经济、骨盾/箭矢、雪傀儡、旧存档升级、排除项核对。
- **性能验收**：持续 100+ 敌怪、多人跨区块/维度下的基线 MSPT / TPS、内存与日志增长观测。

> 当前进度为**静态检查 + 无头模拟测试通过（64/64 GameTest）**；**实机客户端 / 专用服务器验收仍待完成**。项目文档严格区分「静态检查 / 模拟测试 / 实机验收」，**不以 CI 通过等同实机可用**。

## 仓库结构

```text
.
├── kubejs/                    # KubeJS 实现（alpha.6 实验版）
│   ├── startup_scripts/       #   职业数据、策略、战术与安全配置
│   └── server_scripts/        #   战斗智能执行逻辑
├── neoforge/                  # 原生 NeoForge Java 模组工程（单一模组 tln_combat_ci）
│   ├── src/main/java/dev/tln/ci/       #   敌怪智能：入口、职业/装备/战术/Boss/Skills 等
│   ├── src/main/java/dev/tln/guardian/ #   傀儡智能：铁傀儡/雪傀儡技能（原 Guardian Combat AI）
│   ├── guardian-tests/                 #   傀儡数值纯函数自检（CI 运行）
│   └── src/main/java/dev/tln/ci/*Tests.java  #   同包无头 GameTests（构建/行为回归）
├── guardian/                  # 原 guardian-combat-ai 的历史与文档（源码已并入 neoforge/）
├── tests/                     # Node 静态与模拟回归测试
├── docs/                      # 项目文档（历史 / 原生 / 状态）
├── patches/                   # 旧版 KubeJS 迁移补丁（历史）
├── tools/                     # 一次性迁移脚本（历史）
└── .github/workflows/         # CI：静态检查 + NeoForge 构建与 GameTests
```

## 运行环境

| 组件 | 版本 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.265 |
| Java | 21 |
| Gradle | 9.2.1 |
| ModDevGradle | 2.0.149 |
| 母包基线 | `TLN_0.5.3-rc38`（Enhanced AI 4.2.6.0、Improved Mobs 1.16.0.b） |

## 快速开始

### KubeJS（alpha.6 实验版）

1. 将 [`kubejs/`](kubejs/) 覆盖进已安装 rc38 母包的测试实例对应目录；
2. **完整重启**客户端与服务端（不要用 `/reload` 替代）；
3. 通过启动脚本中的 `enabled` / `equipment` / `squads` / `tactics` / `bossMonitor` 等开关独立启停模块。

> 请勿覆盖正式存档；不同 alpha 版本的脚本不要同时保留。

### 原生 NeoForge（构建探针）

```bash
# 编译并打包探针 JAR
gradle -p neoforge build

# 运行无头 GameTests
gradle -p neoforge runGameTestServer
```

原生运行时默认启用（全部能力默认开，`-Dtln.ci.nativeLab=false` 可关）；
若同时安装 KubeJS，则原生接管会被屏蔽。详见 [原生迁移文档](docs/native/NATIVE_MIGRATION.md)。

## 测试

```bash
# 静态语法检查 + 模拟回归（Node）
node --check kubejs/startup_scripts/*.js
node tests/check_registry.js
node tests/check_scheduler.js
node tests/check_policy.js
node tests/check_policy_core.js
node tests/check_tactics.js
node tests/check_safety.js
node tests/check_native_registry_parity.js
node tests/check_kubejs_remaps.js
bash tests/check_optional_deps.sh
```

```bash
# 真实无头 GameTests（NeoForge）
gradle -p neoforge runGameTestServer
```

Node 测试依赖 mock，与 NeoForge 实机运行不等价。

## 文档

| 分类 | 内容 |
|---|---|
| [docs/kubejs/](docs/kubejs/) | KubeJS 实现 alpha.1 – alpha.6 的变更、状态与审计记录 |
| [docs/native/](docs/native/) | 原生 NeoForge 迁移记录（alpha.1 – alpha.21）与技能覆盖清单 |
| [docs/status/](docs/status/) | 方向总纲、发布门槛、职业覆盖、远程/仓库与开发状态 |
| [guardian/](guardian/) | 已并入的 Guardian Combat AI（源码进入 `neoforge/`），保留其独立 README 与提交历史 |

## 边界与排除项

- 幻翼、史莱姆、蠹虫、末影螨**不修改**；
- 不恢复可破坏部位与冰封尸骸；
- 不含枪械声音感知、换弹事件及其专属监听（仅保留远程伤害结算兼容）；
- 不新增基础属性倍率，不改动母包任务、生成与经济；保留与 Enhanced AI、Improved Mobs 的兼容方向。

## 许可证

All Rights Reserved.

## 联合实机验收

[双模组测试记录、截图与复现步骤](docs/joint-client/README.md)

## 整合包 v17 本地验收

[漫漫长夜 0.5.3-rc38 单人验收记录（KubeJS 路线，含截图）](docs/pack-v17/README.md)。未应用 `compat.patch`，不改变[发布门槛](docs/status/RELEASE_GATE.md)状态。
