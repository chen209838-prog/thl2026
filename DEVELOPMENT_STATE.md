# THE LONG NIGHT Combat Intelligence 开发状态

## 当前版本

职业开发正在实现 alpha.17 的普通僵尸职业，沿用草稿 PR #1 的开发分支。最新职业提交为 `18bdf9ee560c730a2dc5c1b3b6dc320fad8d45fb`，基于 `main` 的 `18c7cbe667e807aaf8b19cd3b51b375375c73b01`。目标运行环境为 Minecraft 1.21.1、NeoForge 21.1.265 和 Java 21。开发构建的 Gradle JAR 版本为 `0.1.0-native-alpha.14`。[PR #1](https://github.com/chen209838-prog/thl2026/pull/1)

## 功能与验收进度

| 阶段 | 已有实现或证据 | 剩余验收 |
|---|---|---|
| alpha.15 指挥官 | Linux CI #31 的 35 项必需 GameTest 覆盖征召与死亡回退、地面近卫、猪灵系 Brain、溺尸水下及中立僵尸猪灵近卫 | 独立专用服停服重启、旗帜客户端同步与第三方整合包待验收 |
| alpha.16 军团战斗 | 已有同种小队跟随和有限阵营命令。已有水、空、地面及 Brain 路径入口 | 跨种族编成、协同阵型、旧存档迁移、寻路预算和多人测试 |
| alpha.17–22 职业技能 | 保留 29 种生物、146 个职业及既有配置。普通僵尸突击、牵制、护卫、攻坚各有独立服务端技能及真实 GameTest | 其余职业逐一实现独立机制。已验证技能的客户端、多人和整合包验收待完成。进度见 [技能矩阵](SKILL_MATRIX.json) |
| alpha.23 世界 BOSS | BOSS 阶段与紫红连续血条已通过服务端 GameTest；骨盾状态与弹射物事件、真实尖牙和幻象实体生命周期有专项覆盖 | 四阶段实战、第三方原包去重与原生行为、特殊生物机制完整验收 |
| alpha.24 职业视觉 | 已有职业装备定义和服务端军旗显示实体。29 种生物、146 个职业的静态轮廓、装备和动作设定已列入 [职业服饰设定](ROLE_OUTFITS.md) | 制作服饰模型与动作，接入服务端状态，完成客户端和多人验收 |
| beta 和 1.0 | Java 实验模式保留 KubeJS 存在时的接管隔离 | 多人、主要整合包依赖、存档迁移、性能及完整发行物验收 |

普通僵尸突击职业用现有区域装备表生成的斧头发动冲锋。服务器锁定路线并举臂前摇，沿真实地面路径接近后调用一次原版近战。玩家可侧闪，受伤、失去目标或路径失效会结束冲锋并进入恢复。职业注册表和 KubeJS 接管条件沿用现有实现。开发提交 `e6e19a60caf961535907ebce23dc64b313bf953c` 的 Gradle 构建及 38 项必需 GameTest 通过。详见 [Linux CI #32](https://github.com/chen209838-prog/thl2026/actions/runs/47716029508)、[测试矩阵](TEST_MATRIX.md) 与 [阻断清单](BLOCKERS.md)。

普通僵尸牵制职业用现有锁链装备举臂预瞄，沿原瞄准方向挥链。命中当前敌对目标的真实碰撞箱后减速，有安全落脚处才向施术者施加短促的水平牵引，冰面按摩擦限制牵引速度。墙体、前方生物和侧闪均可避开技能，受伤会中断并保留已消耗的冷却。溺尸、僵尸村民和凋零骷髅的共享牵引保持现有路由。提交 `ce347013cd692fd08c9f65a1e9b2da31e08ff4d1` 的 Gradle 构建与 46 项必需 GameTest 通过。详见 [Linux CI #36](https://github.com/chen209838-prog/thl2026/actions/runs/47721934502) 与 [测试矩阵](TEST_MATRIX.md)。

普通僵尸攻坚遇到当前敌对目标前的可拆路障时，先检查原版寻路是否可绕行。确认后使用实际镐挥击并显示原版裂纹，单次移除一个许可的障碍方块，成功才消耗耐久。地形规则、NeoForge 保护事件和释放时的状态核对都可中止。发行标签默认为空，现有地形行为沿用旧设置。本地和 GitHub Actions #38 均通过 52 项必需 GameTest，Gradle 构建和 JAR 校验成功。详见 [Linux CI #38](https://github.com/chen209838-prog/thl2026/actions/runs/47741568155)、[测试矩阵](TEST_MATRIX.md) 与 [阻断清单](BLOCKERS.md)。启用条件见 [原生技能记录](neoforge/NATIVE_SKILL_COVERAGE.md#攻坚路障配置)。

普通僵尸护卫通过独立服务端 Goal 使用实际副手盾。面对合法敌对目标举盾，给原版五刻抬盾时序并维持 18 刻格挡窗口；方向和可格挡攻击交给原版判定，实际伤害会中断动作。每次启动持久化 140 刻技能冷却，卸载、失去角色或离开合法区域时放下盾牌。本地 Java 21 编译及 54 项 NeoForge GameTest 全部通过。GitHub Actions #40 的 `clean build`、JAR 校验和 `runGameTestServer` 均成功，产物及日志见 [测试矩阵](TEST_MATRIX.md)。
