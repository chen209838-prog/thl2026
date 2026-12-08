# THE LONG NIGHT Combat Intelligence 开发状态

## 当前版本

职业开发正在推进 alpha.17 的各物种独立技能，沿用草稿 PR #1。本轮提交 `bd7f47dbc0d69b74ae8ebc1346d69e59de8d8550` 完成溺尸攻坚独立水下破障；NeoForge CI #106 的 Gradle 编译、bootstrap JAR 校验与 95/95 GameTest 通过，静态 CI #248 通过。目标环境为 Minecraft 1.21.1、NeoForge 21.1.265 和 Java 21。[NeoForge CI #106](https://github.com/chen209838-prog/thl2026/actions/runs/47959101166)、[静态 CI #248](https://github.com/chen209838-prog/thl2026/actions/runs/47959101176)、[PR #1](https://github.com/chen209838-prog/thl2026/pull/1)

## 功能与验收进度

| 阶段 | 已有实现或证据 | 剩余验收 |
|---|---|---|
| alpha.15 指挥官 | Linux CI #31 的 35 项必需 GameTest 覆盖征召与死亡回退、地面近卫、猪灵系 Brain、溺尸水下及中立僵尸猪灵近卫 | 独立专用服停服重启、旗帜客户端同步与第三方整合包待验收 |
| alpha.16 军团战斗 | 已有同种小队跟随和有限阵营命令。已有水、空、地面及 Brain 路径入口 | 跨种族编成、协同阵型、旧存档迁移、寻路预算和多人测试 |
| alpha.17–22 职业技能 | 保留 29 种生物、146 个职业及既有配置。14 项独立技能有服务端专项状态；溺尸攻坚本地 94/94 通过，远端 CI 待验 | 其余 132 个职业逐一实现。客户端、多人和整合包验收待完成。进度见 [技能矩阵](SKILL_MATRIX.json) |
| alpha.23 世界 BOSS | BOSS 阶段与紫红连续血条已通过服务端 GameTest；骨盾状态与弹射物事件、真实尖牙和幻象实体生命周期有专项覆盖 | 四阶段实战、第三方原包去重与原生行为、特殊生物机制完整验收 |
| alpha.24 职业视觉 | 已有职业装备定义和服务端军旗显示实体。29 种生物、146 个职业的静态轮廓、装备和动作设定已列入 [职业服饰设定](ROLE_OUTFITS.md) | 制作服饰模型与动作，接入服务端状态，完成客户端和多人验收 |
| beta 和 1.0 | Java 实验模式保留 KubeJS 存在时的接管隔离 | 多人、主要整合包依赖、存档迁移、性能及完整发行物验收 |

普通僵尸突击职业用现有区域装备表生成的斧头发动冲锋。服务器锁定路线并举臂前摇，沿真实地面路径接近后调用一次原版近战。玩家可侧闪，受伤、失去目标或路径失效会结束冲锋并进入恢复。职业注册表和 KubeJS 接管条件沿用现有实现。开发提交 `e6e19a60caf961535907ebce23dc64b313bf953c` 的 Gradle 构建及 38 项必需 GameTest 通过。详见 [Linux CI #32](https://github.com/chen209838-prog/thl2026/actions/runs/47716029508)、[测试矩阵](TEST_MATRIX.md) 与 [阻断清单](BLOCKERS.md)。

普通僵尸牵制职业用现有锁链装备举臂预瞄，沿原瞄准方向挥链。命中当前敌对目标的真实碰撞箱后减速，有安全落脚处才向施术者施加短促的水平牵引，冰面按摩擦限制牵引速度。墙体、前方生物和侧闪均可避开技能，受伤会中断并保留已消耗的冷却。溺尸、僵尸村民和凋零骷髅的共享牵引保持现有路由。提交 `ce347013cd692fd08c9f65a1e9b2da31e08ff4d1` 的 Gradle 构建与 46 项必需 GameTest 通过。详见 [Linux CI #36](https://github.com/chen209838-prog/thl2026/actions/runs/47721934502) 与 [测试矩阵](TEST_MATRIX.md)。

普通僵尸攻坚遇到当前敌对目标前的可拆路障时，先检查原版寻路是否可绕行。确认后使用实际镐挥击并显示原版裂纹，单次移除一个许可的障碍方块，成功才消耗耐久。地形规则、NeoForge 保护事件和释放时的状态核对都可中止。发行标签默认为空，现有地形行为沿用旧设置。本地和 GitHub Actions #38 均通过 52 项必需 GameTest，Gradle 构建和 JAR 校验成功。详见 [Linux CI #38](https://github.com/chen209838-prog/thl2026/actions/runs/47741568155)、[测试矩阵](TEST_MATRIX.md) 与 [阻断清单](BLOCKERS.md)。启用条件见 [原生技能记录](neoforge/NATIVE_SKILL_COVERAGE.md#攻坚路障配置)。

普通僵尸护卫通过独立服务端 Goal 使用实际副手盾。面对合法敌对目标举盾，给原版五刻抬盾时序并维持 18 刻格挡窗口；方向和可格挡攻击交给原版判定，实际伤害会中断动作。每次启动持久化 140 刻技能冷却，卸载、失去角色或离开合法区域时放下盾牌。本地 Java 21 编译及 54 项 NeoForge GameTest 全部通过。GitHub Actions #40 的 `clean build`、JAR 校验和 `runGameTestServer` 均成功，产物及日志见 [测试矩阵](TEST_MATRIX.md)。

普通僵尸队长的 rally 保留原先给队员的目标标记，同时增加有账本约束的防御集结。真实挥剑前摇结束后，只给 8 格内仍登记在该队长席位账本中的友军与队长添加 80 刻吸收效果；无敌对目标、无队伍、无队员、无剑或前摇中受伤均不施放。施放冷却在前摇开始时写入实体数据。本地及 GitHub Actions #43 的 60 项 NeoForge GameTest 全部通过。#42 曾在僵尸猪灵近卫中立性断言失败；测试现只要求近卫不继承队长目标且不进入愤怒状态，#43 回归通过。

尸壳突击改用沙漠近战斧扫而不是共享 `dust_advance` 路径移动。持注册表斧头并锁定合法敌人后，尸壳原地举臂 14 刻，按前摇时锁定的方向挥出 110 度扇面，最多命中两名仍处于视线内、区域允许且属敌对阵营的实体。侧闪、墙体、阵营不符、装备错误、目标失效及受击中断均不产生额外命中；开始前摇即写入 220 刻持久冷却。真实服务端专项覆盖四项动作路径。本地 Java 21 直接编译的 60/60 和 GitHub Actions #43 的 `clean build`、JAR 内容检查及 60/60 全部通过，见 [测试矩阵](TEST_MATRIX.md)。

尸壳牵制不再走通用 `sand_zone` 区域效果，而使用注册表中的链和拴绳进行短距沙缚。确认 2–4.5 格合法敌人后原地举臂 16 刻，挥击锁定方向 104 度扇区内最多三名敌人；命中产生真实武器伤害、50 刻缓慢、30 刻失明及 80 刻跨技能控制保护。视线、阵营、区域和垂直距离逐目标核验；BOSS、侧闪、遮挡、目标丢失与受击中断不施放，冷却 240 刻。四项真实服务端专项测试和全套 64 项 GameTest 本地与 CI #46 通过，见[测试矩阵](TEST_MATRIX.md)。

尸壳护卫以持久技能冷却开始 5 刻举盾前摇。只响应来自已锁定敌人的真实 NeoForge 盾牌格挡事件，并校验入射方向；格挡后 3 刻挥注册表铁剑反击一次，目标仍须在视线、区域及 3.25 格内。背袭造成真实伤害并中断，目标失效、友军、BOSS、错误装备和不合法区域均不能触发。受击和目标丢失均进入 12 刻恢复。本地全套 68/68 GameTest 和四项服务端专项通过；CI 待复验。

尸壳攻坚独立使用镐斧两阶段破障，不调用普通僵尸攻坚 Goal。只有地图显式配置的标签路障、原版寻路不可达、`mobGriefing` 开启且保护事件同意时才拆除一个方块，不产生掉落。六项专项和本地、CI #59 全套 74/74 GameTest 通过，CI clean build 与 JAR 校验通过；客户端、多人及保护模组联动待验收。

尸壳队长号令通过独立 `NativeHuskCaptain` 实现：账本校验限制登记成员，20 tick 挥剑前摇后将合法敌人设为队员真实目标并写入限时指令；有效范围和席位在施放时复核，越界、受击会取消，260 tick 冷却写入实体 NBT。新加 3 项真实 NeoForge GameTest，本地和 CI #66 全套 77/77 通过，CI clean build/JAR 校验通过；[工作流](https://github.com/chen209838-prog/thl2026/actions/runs/47793744042)、[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47793744042/artifacts/16048143081)、[NeoForge 构建工件](https://github.com/chen209838-prog/thl2026/actions/runs/47793744042/artifacts/16047328171)；静态/策略 CI #129 通过。下一优先职业为溺尸突击。

溺尸队长已从通用 `rally` 路径接入 `NativeDrownedCaptain`：持三叉戟、全身处于水中并持有有效队伍账本才可号令；队员必须是登记的溺尸且仍在水中，开始和完成时用水导航验证可达性。24 tick 挥戟前摇，100 tick真实指令，300 tick持久冷却；目标/队员离水、无可达水路和受击均不发令。四项 GameTest 与全套 81/81 本地及 CI #75 均通过。见 [NeoForge CI #75](https://github.com/chen209838-prog/thl2026/actions/runs/47802854925)、[策略 CI #157](https://github.com/chen209838-prog/thl2026/actions/runs/47802854783)、[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47802854925/artifacts/16050354888)及 [bootstrap JAR 工件](https://github.com/chen209838-prog/thl2026/actions/runs/47802854925/artifacts/16052530790)。

溺尸突击新增 `NativeDrownedAssault`：仅当溺尸及合法目标均在水中、持注册表三叉戟且原生水路可达时蓄力；锁定方向后进行真实水下移动，逐步检查加载区域、整实体水体、横向闪避和真实近战碰撞，再施加一次原版伤害。受击/失去条件会中止，技能有恢复阶段及 NBT 持久冷却。新增三项 GameTest 覆盖冲锋真实伤害、规则/受击/冷却重载及前摇闪避；本地及 CI #88 全套 84/84 通过，clean build、JAR 校验通过；策略 CI #190 通过。CI 曾揭示队长测试把原版自然选敌误判为提前号令，改为核对真实指令标记后复验通过。下一项为溺尸牵制。

溺尸牵制新增水下锁线链刺，修复独立 Goal 原先要求三叉戟、与角色注册表链＋拴绳冲突的问题，并修复 `NativeSkills.begin` 中溺尸突击/牵制路由括号嵌套导致的 Java 编译错误。释放时重核锁定路径、目标阵营/水域和实体方块碰撞；实际造成链击伤害、缓慢 II 和共享控制冷却。5 项新增 NeoForge GameTest 覆盖真实伤害、装备/敌我/离水规则、侧闪、动态墙体遮挡、受击、NBT 冷却及溺尸导航所有权释放。全套本地及 CI #100 89/89 通过，clean build、JAR 校验通过；策略 CI #223 通过。客户端和多人待验收。下一轮转向溺尸攻坚。

溺尸攻坚新增 `NativeDrownedBreach`：仅对数据包/地图显式许可的可采掘路障进行水下破障，需注册表镐和副手斧、全身水体、合法敌对目标、近距离命中射线以及被路障封闭的可验证水路。穿墙时按敌对阵营而非可见性检查，拆除前仍重新核验目标、方块、装备、区域、区块、mobGriefing 与 NeoForge 保护事件；绕路存在时不拆除，成功不掉落并扣一次正确工具耐久。28 tick 前摇、14 tick 恢复及 280 tick 持久冷却。6 项 GameTest 覆盖破障、保护拒绝、绕行、规则、目标离水和真实受击中断。NeoForge CI #106 的 clean build、JAR 校验和全套 95/95 GameTest 通过；静态 CI #248 通过。工件：[GameTest 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47959101166/artifacts/16122187589)、[bootstrap JAR](https://github.com/chen209838-prog/thl2026/actions/runs/47959101166/artifacts/16122102624)。下一职业为溺尸护卫。
