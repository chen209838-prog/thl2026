# THE LONG NIGHT Combat Intelligence 开发状态

## 当前版本

职业开发正在实现 alpha.17 的普通僵尸及衍生种族职业，沿用草稿 PR #1。最新专项实现基线 `0ad21a1f1fcec94e5b9bff871850f71c52cc870f` 已通过 CI #75：Gradle 构建、JAR 校验和 81/81 GameTest 全部成功；静态/策略 CI #157 成功。目标运行环境为 Minecraft 1.21.1、NeoForge 21.1.265 和 Java 21。开发构建的 Gradle JAR 版本为 `0.1.0-native-alpha.14`。[PR #1](https://github.com/chen209838-prog/thl2026/pull/1)

## 功能与验收进度

| 阶段 | 已有实现或证据 | 剩余验收 |
|---|---|---|
| alpha.15 指挥官 | Linux CI #31 的 35 项必需 GameTest 覆盖征召与死亡回退、地面近卫、猪灵系 Brain、溺尸水下及中立僵尸猪灵近卫 | 独立专用服停服重启、旗帜客户端同步与第三方整合包待验收 |
| alpha.16 军团战斗 | 已有同种小队跟随和有限阵营命令。已有水、空、地面及 Brain 路径入口 | 跨种族编成、协同阵型、旧存档迁移、寻路预算和多人测试 |
| alpha.17–22 职业技能 | 保留 29 种生物、146 个职业及既有配置。普通僵尸五项、尸壳五项及溺尸队长新增独立服务端技能。尸壳队长 CI #70 的 77/77 通过；溺尸队长本地与 CI #75 完整 headless GameTest 81/81 通过，CI clean build/JAR 校验通过 | 其余职业逐一实现。已验证技能的客户端、多人和整合包验收待完成。进度见 [技能矩阵](SKILL_MATRIX.json) |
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

