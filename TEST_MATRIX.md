# 测试矩阵

## 已复核基线

| 测试 | 结果 | 证据 |
|---|---|---|
| `main` 基线 | Java 构建、JAR 校验、21 项必需 NeoForge GameTest 通过 | [NeoForge CI #21](https://github.com/chen209838-prog/thl2026/actions/runs/47543036637) |
| PR #1 征召基线 `2530aa9a6a49390406698af8314f33aaafd2d416` | Linux Java 21 和 Gradle 9.2.1 的 `clean build`、JAR 校验、22 项必需 NeoForge GameTest 通过 | [NeoForge CI #23](https://github.com/chen209838-prog/thl2026/actions/runs/47580042901)、[构建及 GameTest 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47580042901/job/145862177395) |
| PR #1 死亡和归属账本 `b2f9e969b62a68615c234fe0b3c4c371131dc982` | Linux Java 21 的 `clean build`、JAR 校验、23 项必需 NeoForge GameTest 通过 | [NeoForge CI #24](https://github.com/chen209838-prog/thl2026/actions/runs/47587313462)、[构建及 GameTest 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47587313462/job/145885272568) |
| PR #1 静态及模拟回归 | JavaScript 语法及现有模拟回归通过，包括职业注册表一致性 | [静态和模拟 CI #22](https://github.com/chen209838-prog/thl2026/actions/runs/47580042819) |

## 普通僵尸突击视觉

本地 Java 21 编译及 NeoForge 21.1.265 GameTest 共 104/104 通过。扩展 `nativeZombieAssaultCharge` 和 `nativeZombieAssaultInterrupt`，核对装备职业、真实前摇、起跑和受击后的同步状态。客户端完整动作、多视角及多人待验收。

## 普通僵尸护卫、牵制与攻坚服饰

三套新皮肤及全套盔甲纹样已装入开发 JAR，并在 NeoForge 单人客户端对照试穿。本地 Java 21 编译与真实 NeoForge GameTest 104/104 通过。首次独立注册场景时，两条既有用例失败。将新增断言并入现有快照场景并保持用例布局后，全套通过。服饰快照断言覆盖现有 GameTest 场景，覆盖三职业切换、跨种族拒收和幼体排除。完整动作、多角度及多人待验收。

## 尸壳五职业服饰

本地 Java 21 编译与真实 NeoForge GameTest 104/104 通过。现有快照场景核对尸壳五职业切换、同种接收、普通僵尸和溺尸拒收，以及失效职业清除。完整战斗动作、多视角和多人同步待验收。

## 骷髅五职业服饰

本地 Java 21、Gradle 和 NeoForge 21.1.265 GameTest 104/104 通过，包含五职业快照、跨种族拒收与回退清除。JAR 包含五张皮肤。真实单人客户端正面对照通过无甲、混穿、全甲和队长头旗显示。静态检查核对角色映射、贴图唯一性、PNG 尺寸及甲纹图集行数。完整战斗动作、多视角及多人同步待验收。

## 蜘蛛与洞穴蜘蛛体色、眼色

Java 21 本地 Gradle 构建及 NeoForge GameTest 104/104 通过。快照断言覆盖两种蜘蛛的五个职业、跨模型拒收与无效职业清除。单人客户端确认两种蜘蛛独立体色和发光眼色，普通蜘蛛五组颜色同屏展示。多人、第三方渲染与光照条件待验收。

## 流浪者五职业服饰

本地 Gradle 构建及 NeoForge GameTest 104/104 通过。现有快照场景核对流浪者五职业切换、骷髅拒收和角色清除。JAR 包含五张皮肤。对比上一提交，已有甲纹图集 40,960 个像素一致。甲纹模型只给穿甲职业分配图集行，避免蜘蛛配色占用行而造成 UV 偏移。完整战斗动作、多角度及多人待验收。

## 沼骸五职业服饰

沼骸专项断言通过，覆盖五职业切换、流浪者拒收、真实剪除与职业清除后保留剪除状态。Gradle JAR 包含五张皮肤，原图集 51,200 个像素精确保留。首次本地全量 103/104，既有僵尸村民队长撤退失败。相同源码本地重跑 104/104 通过。完整战斗动作、多角度及多人待验收。

## 凋零骷髅五职业服饰

本地 Gradle 构建与真实 NeoForge GameTest 104/104 通过。现有快照场景覆盖凋零骷髅五职业切换、普通骷髅拒收和职业清除。JAR 包含五张皮肤，原有甲纹 61,440 个像素与上一提交一致。完整战斗动作、多视角及多人同步待验收。

## 僵尸村民五职业服饰

本地 Gradle 编译、JAR 检查和两组专项通过。现有快照场景核对五职业切换及普通僵尸拒收。真实金苹果治愈场景核对转换前清除职业外观和治愈后的村民拒收旧快照。最终源码本地首轮 103/104，既有僵尸村民队长撤退用例复现偶发失败，见阻断清单。完整战斗动作、多角度及多人待验收。

## 僵尸猪灵五职业服饰

本地 Gradle 构建、JAR 检查及 NeoForge GameTest 104/104 通过。快照场景覆盖五职业切换、普通猪灵拒收、职业清除及同步服饰期间保持无仇恨。甲纹图集已有 81,920 个像素与上一提交一致。完整战斗动作、多角度及多人待验收。

## 猪灵五职业服饰

本地 Gradle 构建、JAR 检查及真实 NeoForge GameTest 104/104 通过。快照场景覆盖猪灵五职业切换、僵尸猪灵拒收及幼体清除成年职业外观。甲纹图集已有 92,160 个像素与上一提交一致。完整战斗动作、多角度与多人待验收。

## 猪灵蛮兵五职业服饰

JAR 检查确认五张职业皮肤，原甲纹 102,400 个像素逐一保留。快照场景覆盖五职业切换、普通猪灵拒收和错误物种数据清除。首次本地运行发现蛮兵缺少同步入口，已补入支持物种。完整战斗动作、多角度与多人待验收。

## 掠夺者五职业服饰

本地 NeoForge GameTest 104/104 通过，含五职业快照、有效角色清除和跨种族拒收。Gradle JAR 内含五张新皮肤，原图集 112,640 个像素与上一提交一致。独立灾厄村民渲染入口从原模型复制姿态后按真实装备显示盔甲和职业甲纹。完整战斗动作、多视角及多人待验收。

## 卫道士五职业服饰

本地 Gradle 构建、JAR 检查及 NeoForge GameTest 104/104 通过。快照场景覆盖五职业切换、掠夺者拒收和职业清除。原甲纹图集 122,880 个像素与上一提交一致。灾厄村民服饰渲染复用原版手臂可见性，避免抱臂时在身侧重复显示袖甲。完整战斗动作、多视角及多人待验收。

## 唤魔者五职业服饰

本地 Java 21 Gradle 构建及 NeoForge GameTest 104/104 通过。快照断言覆盖五职业、卫道士拒收和职业清除。护甲代理同步原版模型年龄、骑乘和攻击状态，修复护甲底材按幼体缩放而与成年甲纹错位。完整施法动作、多角度和多人待验收。上一提交 CI #137 的僵尸村民撤退用例再次偶发失败。

## 骷髅狙击与外观暂停

本地 Java 21 Gradle 构建与 NeoForge GameTest 105/105 通过。新增专项覆盖友军遮挡阻止起手、实持弓前摇、原版箭矢生成和重复发射阻止。外观渲染与网络同步默认关闭，保留现有快照逻辑供恢复时使用。单人客户端开关和多人战斗表现仍待验收。

## 骷髅压制技能

本地 Java 21 Gradle 构建和 NeoForge GameTest 106/106 通过。新增专项验证拉弓阶段无减速、真实箭矢命中扣血后才施加减速，以及冷却阻止再次起手。原骷髅狙击专项通过。完整客户端、多人和整合包仍待验收。

## 骷髅游击技能

本地 Gradle 构建及 NeoForge GameTest 107/107 通过。首轮场景在实体落地前就尝试寻路，等待原版重力落地后通过。专项核对禁行区域、实际侧移后射出真实箭矢和恢复期限频。客户端动作、多人和整合包待验收。

## 基线 GameTest 覆盖

| 项目 | 已通过的专项测试 | 验证边界 |
|---|---|---|
| 通用实体数据、目标和注册表 | `entityPersistence`、`combatTarget`、`nativeRegistry`、`nativePersistence` | NBT、真实实体目标与职业表结构 |
| 队伍、职业与装备 | `nativeRecruitment`、`nativeRecruitmentLifecycle`、`nativeSquad`、`nativeSquadGoals`、`nativeEquipment`、`nativeConversion`、`nativeLegacyImport` | 服务器测试场景的补员、双席、实体与账本 NBT 往返、回退及装备。完整专用服重启及跨区块待验证 |
| 战术与技能 | `nativeSkillCasting`、`nativeSkillZoneAndSupport`、`nativeOrders`、`nativeManeuver`、`nativeWaterVolume`、`nativeAirVolume` | 部分动作、共享逻辑与介质判定 |
| BOSS 和特殊生物 | `nativeBossPhases`、`nativeBossBar`、`nativeProjectileDefense`、`nativeChargeAndMount`、`nativeFangsAndArrow`、`nativeIllusionLifecycle` | 部分原生行为及血条。第三方模组去重、完整阶段实战与客户端视觉待验证 |

## 上一轮征召归属与死亡账本

| 测试 | 结果与范围 |
|---|---|
| Java 21、NeoForge 21.1.265、Gradle 9.2.1 | 本地 Windows 使用 NeoForm 二进制补丁模式执行 `clean build runGameTestServer`，构建成功，23 项必需 GameTest 全部通过 |
| `nativeRecruitment` | 双近卫上限、世界或实体任一侧的存档快照领先、旧 NBT 归属迁移、回退和装备耐久 |
| `nativeRecruitmentLifecycle` | 真实伤害死亡流程与 NeoForge 实体离开事件。覆盖取消死亡、卸载原因、同 UUID 的实体重载、`KILLED` 确认、世界账本序列化和一次性回退。核对生命、位置及装备耐久 |
| JavaScript 回归 | KubeJS 脚本语法与 7 个 `tests/check*.js` 全通过，职业注册表保留 29 种生物和 146 个职业 |

本地和 Linux CI #24 的最终日志均包含 `All 23 required tests passed :)` 和 `BUILD SUCCESSFUL`。GameTest 模拟卸载原因并实际重载实体，完整专用服两个区块分别卸载、停服与重启见下表。

## 上一轮近卫专项

| 测试 | 结果与范围 |
|---|---|
| Java 21、NeoForge 21.1.265、Gradle 9.2.1 | 本地 Windows 和 [Linux CI #25](https://github.com/chen209838-prog/thl2026/actions/runs/47636321258) 均通过构建、JAR 校验和 25 项必需 GameTest |
| `nativeGuardIntercept` | 僵尸双近卫、目标 Goal 调度、同阵营与高度过滤、实际盾牌条件、追击和回援距离、卸载目标清理 |
| `nativeGuardFormation` | 僵尸真实可达寻路，开阔地左右站位，单格走廊前后站位 |
| `nativeRecruitment` | 在其他职业也空缺时先补第二个近卫席，既有装备保护及存档断言通过 |
| JavaScript 回归 | KubeJS 语法及 7 个回归脚本全部通过 |

## 上一轮旗帜征召专项

| 测试 | 结果与范围 |
|---|---|
| 本地 Windows 和 Linux `clean build runGameTestServer` | Java 21、NeoForge 21.1.265、Gradle 9.2.1。27 项必需 GameTest 全部通过。见 [Linux CI #27](https://github.com/chen209838-prog/thl2026/actions/runs/47681764808) |
| `nativeRecruitmentSignal` | NeoForge 加载并生成服务端配置。真实红旗显示实体举起，前摇期间保留空席，结束按批次上限补入双近卫，两次结算调用不会重复分配 |
| `nativeRecruitmentSignalCancellation` | 真实伤害事件取消信号，保持冷却。候选超出范围、席位竞争和队长卸载均会使待定征召失效。冷却通过实体 NBT 往返 |
| `nativeSquadGoals` | 保留并运行主分支新增的近卫目标共享断言，覆盖距离边界和高度差。见 [主分支 CI #26](https://github.com/chen209838-prog/thl2026/actions/runs/47651625093) |
| JavaScript 回归 | KubeJS 语法和 7 个既有回归脚本全部通过 |

## 上一轮死亡动画与区块卸载专项

| 测试 | 结果与范围 |
|---|---|
| 本地 Windows 和 Linux 构建 | 29 项必需 GameTest 全部通过，Linux 同时通过 JAR 校验。见 [Linux CI #28](https://github.com/chen209838-prog/thl2026/actions/runs/47683623543) |
| `nativeCommanderDeathObserve` | 致死事件回调本身仍可取消。实际死亡在动画移除前入账，即使掉落事件被取消。掉落观察过程保留原版掉落清单 |
| `nativeCommanderDeathUnload` | 队长和战地成员位于不同已加载区块。取消致死后的零生命状态与普通卸载保留队伍。实际确认死亡后动画期间卸载，账本经 NeoForge 异步写盘与重新打开后仍保留死亡记录。成员先加载，只恢复一次，保持 UUID、生命值、位置、装备与耐久 |
| JavaScript 回归 | KubeJS 语法和 7 个既有回归脚本全部通过 |

卸载专项以实体的 `UNLOADED_TO_CHUNK` 移除原因触发离开事件，使用真实磁盘账本和实体 NBT 重开。实际区块票据回收以及整合包独立进程的停服和重启见下表。

## 上一轮猪灵系 Brain 近卫专项

| 测试 | 结果与范围 |
|---|---|
| 本地 Java 21 与 NeoForge GameTest | 本地和 Linux 均通过 31 项必需测试。Linux 同时通过 Gradle 构建和 JAR 校验。见 [Linux CI #29](https://github.com/chen209838-prog/thl2026/actions/runs/47704941873) |
| `nativePiglinGuardBrain` | 队长接敌时保持护卫站位。原版 StartAttacking 事件受距离、高度和回位范围限制，超距清理追击。保留原有仇恨和赏物记忆 |
| `nativePiglinBruteGuardBrain` | 两席左右路径、单格走廊前后站位和卸载清理。第三方或原版写入的其他行走目标保留 |
| JavaScript 回归 | KubeJS 语法和 7 个既有回归脚本全部通过 |

## 上一轮溺尸水下护卫专项

| 测试 | 结果与范围 |
|---|---|
| 本地 Java 21 与 NeoForge GameTest | 本地和 Linux 的 33 项必需测试均通过。Gradle 默认构建和 JAR 校验见 [Linux CI #30](https://github.com/chen209838-prog/thl2026/actions/runs/47709540786) |
| `nativeDrownedGuardFormation` | 真实原版游泳导航。左右两条可达路线及单格水道前后站位。浅水不能容纳实体时恢复普通导航。夜间普通溺尸可上浮，执勤近卫保持水下 |
| `nativeDrownedGuardIntercept` | 同阵营与高度过滤。敌人位于水中时可拦截，离水后停止追击。游戏运行中实际游向原护卫席 |
| JavaScript 回归 | KubeJS 语法和 7 个既有回归脚本全部通过 |

## 上一轮中立僵尸猪灵专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge GameTest | 本地和 Linux 的 35 项必需测试通过。Gradle 默认构建及 JAR 校验见 [Linux CI #31](https://github.com/chen209838-prog/thl2026/actions/runs/47713106494) |
| `nativeZombifiedPiglinGuardNeutral` | 双席可达路径。队长选中附近的测试玩家时，平静近卫保持原状。玩家实际打击后，原版受击目标选择确立近卫的合法目标 |
| `nativeZombifiedPiglinGuardReturn` | 怪物实际打击和原版仇恨计时。追击越界后护卫回位目标接管移动，保留当前目标与仇恨。回援范围内恢复接敌，队长卸载后释放护卫任务。原版仇恨自然清除 |
| JavaScript 回归 | KubeJS 语法和 7 个既有回归脚本全部通过 |

## 普通僵尸突击职业专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge GameTest | 本地直接编译并运行，Linux 使用 Gradle 9.2.1 执行 `clean build` 和 `runGameTestServer`。两边均通过 38 项必需测试。CI 校验并上传开发 JAR、内容清单和 SHA256。见 [CI 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47716029508/job/146292355470) 和 [构建产物](https://github.com/chen209838-prog/thl2026/actions/runs/47716029508/artifacts/16015900946) |
| `nativeZombieAssaultCharge` | 既有角色调度与原生装备生成提供斧头。验证举臂前摇、实际寻路、位移后原版近战伤害及恢复期间阻止普通近战重复接管 |
| `nativeZombieAssaultInterrupt` | 目标阵营、装备、区域、高度差和有缺口的地面过滤。真实受伤事件中断，目标未受伤，技能冷却经实体 NBT 恢复 |
| `nativeZombieAssaultDodge` | 启动真实寻路后目标侧移，僵尸沿原路线前进并进入恢复，目标无伤 |
| JavaScript 回归 | KubeJS 脚本语法和 7 个既有回归脚本通过。注册表仍含 29 种生物和 146 个职业 |

## 普通僵尸牵制职业专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge 21.1.265 | 本地直接编译及 Linux Gradle 9.2.1 构建均通过。46 项必需 GameTest 全部通过，CI 校验并上传开发 JAR。见 [CI 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47721934502/job/146311330936) 与 [构建产物](https://github.com/chen209838-prog/thl2026/actions/runs/47721934502/artifacts/16018440131) |
| `nativeZombieControlHit` | 通过原有角色分配和真实锁链装备触发，验证前摇、主手挥动、实际减速与移动、共享保护冷却及恢复期间的移动控制 |
| `nativeZombieControlDodge`、`nativeZombieControlCover`、`nativeZombieControlWall` | 瞄准线固定，目标侧步可以躲避。中间友军拦下链条时双方无伤无控制，前摇中增加墙体可阻挡技能 |
| `nativeZombieControlGap` | 减速可以沿开放视线命中，有缺口的地面阻止牵引位移 |
| `nativeZombieControlIce` | 目标站在蓝冰上，前方有缺口。牵引会产生实际位移，检查范围为 1.2 格并按表面摩擦限制速度 |
| `nativeZombieControlInterrupt` | 阵营、高度、真实锁链装备及控制免疫检查。真实受伤事件中断前摇，保留已消耗并持久化的冷却 |
| `nativeZombieControlLegacyPull` | 僵尸村民的同名配置仍沿用共享牵引路线和原有距离规则 |
| `nativeCommanderDeathUnload` | 随机生成测试坐标下，夹具选择真实追踪实体的相邻区块，核对保留原有跨区块卸载、账本持久化和只回退一次的断言 |
| JavaScript 回归 | KubeJS 语法检查和 7 个既有回归脚本通过，保留 29 种生物、146 个职业 |

## 普通僵尸攻坚职业专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge 21.1.265 | 本地直接编译运行以及 Linux Gradle 9.2.1 `clean build`、`runGameTestServer` 均通过。52 项必需测试全部通过，CI 校验并上传开发 JAR、SHA256 和内容清单。见 [CI 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47741568155/job/146373713486) 与 [开发 JAR](https://github.com/chen209838-prog/thl2026/actions/runs/47741568155/artifacts/16024994952) |
| `nativeZombieBreachOpening` | 从注册表获得实际镐。真实 Goal 前摇后只拆一块，邻块保留，无路障掉落，镐耗损一次，恢复后原版寻路穿过缺口 |
| `nativeZombieBreachProtection`、`nativeZombieBreachReplacement` | 真实 NeoForge 保护事件可拒绝拆除。事件中替换为容器时，新方块保留，镐耐久不会损失 |
| `nativeZombieBreachInterrupt` | 真实伤害中断攻坚、清理状态。实体 NBT 往返保留已用冷却，恢复后释放 Goal |
| `nativeZombieBreachRules`、`nativeZombieBreachDetour` | 发布标签默认空。关闭 `mobGriefing`、无镐、友军、跨高度、区域拒绝和容器均不能触发破障。有真实侧路时改用既有寻路体系 |
| JavaScript 回归 | KubeJS 语法和 7 个既有回归脚本通过，保留 29 种生物和 146 个职业 |

可拆路障专项使用测试许可表和区块坐标许可。实际方块、路径、保护事件及装备消耗由 NeoForge 执行。整合包采用的具体路障标签与第三方领地保护还需专用服验证。

## 普通僵尸护卫职业专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge 21.1.265 | 本地 Java 21 直接编译及真实 headless GameTest 的 54 项必需测试全部通过。Linux GitHub Actions #40 的两次 Gradle 构建和 54 项 GameTest 成功，见[完整构建日志](https://github.com/chen209838-prog/thl2026/actions/runs/47744977550/job/146384599990)、[工作流](https://github.com/chen209838-prog/thl2026/actions/runs/47744977550)及[构建 JAR](https://github.com/chen209838-prog/thl2026/actions/runs/47744977550/artifacts/16027762320) |
| `nativeZombieGuardShieldBlock` | 通过职业 Goal 举起真实副手盾。等待原版 5 刻抬盾后，正面近战伤害被原版判定挡下；背后攻击造成实际伤害，并经真实 NeoForge 伤害事件中断技能 |
| `nativeZombieGuardRulesAndRecovery` | 无盾不触发，同阵营目标不触发。有效目标进入盾牌姿态时记录 140 刻持久冷却；受伤中断会立即放盾，冷却期间不能重复触发 |
| JavaScript 回归 | 7 个 `check_*.js` 注册表、策略和调度脚本及 5 个 KubeJS 语法检查通过 |

护卫状态只对普通僵尸 `guard` 职业生效。服务器端和两近卫共用同一实盾判定；客户端动作、多玩家一致性及完整整合包仍待实机验证。

## 普通僵尸队长号令专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge 21.1.265 | 本地直接编译及真实 headless GameTest 的 60 项必需测试全部通过。GitHub Actions #43 的 `clean build`、JAR 校验及全套 GameTest 均通过；日志与工件链接见尸壳突击专项 |
| `nativeZombieCaptainRally` | 无活动队伍或无登记队员时拒绝施放；友军目标与无剑时拒绝。有效队伍完成 16 刻前摇后，队长和已登记近队员获得 80 刻真实吸收效果，队伍外同阵营实体不受影响，既有 rally 目标标记保留 |
| `nativeZombieCaptainInterrupt` | 真实 NeoForge `LivingDamageEvent.Post` 伤害中断前摇；效果不落地，已消耗冷却不退回。实体 NBT 往返保留冷却时间 |
| JavaScript 回归 | 7 个 `check_*.js` 注册表、策略和调度脚本及 5 个 KubeJS 语法检查通过 |

队长效果只处理当前服务器账本中仍占有合法席位的实体，不通过临时改写职业制造新队员。客户端挥剑同步、多玩家一致性和整合包存档均待实机验证。

## 尸壳沙漠突击专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge 21.1.265 | 本地 Java 21 直接编译及真实 headless GameTest 60 项通过。GitHub Actions #43 的 `clean build`、JAR 内容检查与 `runGameTestServer` 均通过。详见[工作流](https://github.com/chen209838-prog/thl2026/actions/runs/47749855547)、[Gradle 与 GameTest 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47749855547/job/146399944659)、[开发 JAR 工件](https://github.com/chen209838-prog/thl2026/actions/runs/47749855547/artifacts/16029717708)及[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47749855547/artifacts/16030320150) |
| `nativeHuskAssaultSweep` | 实际装备注册表斧头；14 刻原地举臂前摇结束后，主目标与一个斜前方敌人受真实近战伤害，背后敌人不受影响；冷却写入实体 NBT，攻击后进入恢复 |
| `nativeHuskAssaultRulesAndInterrupt` | 同阵营、错误武器、垂直间距、拒绝区域及实际墙体 LOS 均拒绝启动；真实 NeoForge 伤害事件中断前摇且不结算伤害 |
| `nativeHuskAssaultDodge`、`nativeHuskAssaultTargetLoss` | 侧闪离开锁定扇区会让挥击落空；失去当前目标会中止技能，不造成伤害 |
| JavaScript 回归 | 本地 7 个 `check_*.js` 回归脚本和 5 个 KubeJS 文件语法检查通过；GitHub Actions #61 政策工作流通过；维持 29 种生物和 146 个职业 |

本地 `All 60 required tests passed` 来自 Java 21 直接编译的 NeoForge 21.1.265 headless GameTest。先前 CI #42 在中立近卫检查上有一次失败；近卫断言已改为检查目标继承和愤怒状态，CI #43 相同回归测试通过。客户端动作、多人和完整整合包仍未验收。

## 尸壳沙漠牵制专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge 21.1.265 | 本地 Java 21 直接编译并运行真实 headless GameTest，全套 64 项通过。GitHub Actions #46 对提交 `b5a29c9d0d305fb2f2ffdb9b4e86559f2be44916` 的 `clean build`、JAR 校验和 64/64 GameTest 通过；静态/策略 CI #67 通过。见[NeoForge CI #46](https://github.com/chen209838-prog/thl2026/actions/runs/47752655417)、[静态 CI #67](https://github.com/chen209838-prog/thl2026/actions/runs/47752655352)、[构建工件](https://github.com/chen209838-prog/thl2026/actions/runs/47752655417/artifacts/16031006911)和[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47752655417/artifacts/16030538502) |
| `nativeHuskControlSandBind` | 注册表中的链和拴绳缺一不可；16 刻举臂前摇之后，正前及斜前敌人受真实近战伤害并获得缓慢、失明；背后实体及友军不受影响。冷却经实体 NBT 往返保留 |
| `nativeHuskControlRulesAndInterrupt` | 同阵营目标、错误装备、垂直越界、区域拒绝与实际墙体均不能启动；真实 NeoForge 伤害事件中断前摇，不产生伤害或控制 |
| `nativeHuskControlDodge`、`nativeHuskControlTargetLoss` | 侧闪离开前向扇区与失去当前目标均使攻击落空，目标没有受到控制 |
| JavaScript 回归 | 本地 7 个 `check_*.js` 回归脚本及 5 个 KubeJS 语法检查通过；职业数仍为 29 种生物、146 个职业 |

本地完整 GameTest 有一次旧 `nativeZombieControlCover` 并行场景失败，立即再次运行全套 64 项全部通过；尸壳友军断言最初由测试僵尸日照自伤造成，夹具添加铁头盔并隔离原版攻击后，本地与 CI #46 全套 64 项通过。客户端动作、多人和整合包兼容未验收。

## 尸壳护卫盾牌反击专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 与 NeoForge 21.1.265 | 本地 Java 21 直接编译并运行真实 headless GameTest，全套 68 项必需测试通过。GitHub Actions #48 对提交 `d81eec4f30c669ddcf4c88741c2fc541c564954c` 的 `clean build`、JAR 校验及 68/68 GameTest 通过；静态/策略 CI #71 通过。见[NeoForge CI #48](https://github.com/chen209838-prog/thl2026/actions/runs/47756177223)、[静态 CI #71](https://github.com/chen209838-prog/thl2026/actions/runs/47756177220)、[构建工件](https://github.com/chen209838-prog/thl2026/actions/runs/47756177223/artifacts/16032027317)和[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47756177223/artifacts/16032560577) |
| `nativeHuskGuardParryRiposte` | 注册表生成剑盾；真实正面盾牌格挡事件触发铁剑反击并造成原版近战伤害；核验冷却持久化、恢复与附近友军不受伤 |
| `nativeHuskGuardRulesAndAlly` | 同阵营、BOSS、缺失剑盾、垂直越界及拒绝区域不启动 |
| `nativeHuskGuardDirectionalBlock` | 背后真实攻击绕过盾牌并造成伤害，中断盾卫动作；恢复期间不能重复启动 |
| `nativeHuskGuardTargetLoss` | 前摇中失去目标后盾牌放下进入恢复，冷却不能绕过 |

尸壳护卫使用独立 Goal 和 NeoForge `LivingShieldBlockEvent` 触发反击，不复用普通僵尸的定时举盾逻辑。GitHub Actions #48 已验证真实 Gradle clean build、JAR 校验、4 项专项及全套 68 项 GameTest。客户端动作和多人验收仍未完成。

## 尸壳攻坚镐斧破障专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 / NeoForge 21.1.265 | 本地直接编译源码并运行真实 headless `GameTestServer`，六项尸壳攻坚专项与既有测试全套 74/74 通过。GitHub Actions #59 对 PR head `90757062547222f6f8f63b972619b9fcd45872c0` 的 Gradle clean build、bootstrap JAR 校验及 74/74 GameTest 通过；策略 CI #103 通过。见 [NeoForge CI #59](https://github.com/chen209838-prog/thl2026/actions/runs/47759399966)、[策略 CI #103](https://github.com/chen209838-prog/thl2026/actions/runs/47759400048)、[JAR 工件](https://github.com/chen209838-prog/thl2026/actions/runs/47759399966/artifacts/16033373590)和 [GameTest 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47759399966/artifacts/16033537246) |
| `nativeHuskBreachOpening` | 注册表镐和副手斧交替前摇；只有标记许可且无可达绕路时破除单块真实墙体，正确工具耐久减一、无方块掉落，原版寻路随后通过缺口 |
| `nativeHuskBreachProtection` / `nativeHuskBreachReplacement` | NeoForge 实际保护取消保留墙体与装备；保护回调替换方块后替换物保留，技能不消耗工具 |
| `nativeHuskBreachInterrupt` | 前摇受真实伤害后结束攻击、进入恢复；技能冷却写入实体 NBT，重新加载保留截止刻 |
| `nativeHuskBreachRules` | 默认空标签、`mobGriefing=false`、缺少副手斧、同阵营目标及垂直越界均拒绝破障 |
| `nativeHuskBreachDetour` | 实际可达绕路存在时不安装攻坚 Goal、不移除障碍 |

所有自动测试使用 GameTest 专属的墙体许可谓词。发行内置标签仍为空；实际地图只有通过自己的数据包显式添加专用消耗性路障后才可启用破障。CI #59 日志记录六项新测试标记和全套 74 项通过。客户端动作、多人同步及整合包保护模组兼容尚未验收。

## 职业服饰设定核对

本地静态检查逐行对照 [职业服饰设定](ROLE_OUTFITS.md) 与原生注册表。29 种生物、146 个唯一职业的 ID、名称、主副手和护甲一致。每行具备独立的静态轮廓和动作描述，文档内相对链接均可解析。7 个既有 JavaScript 回归脚本通过。模型可加载性、动作和多人同步仍待实机验收。

## 待实机验收

| 测试 | 条件及证据要求 |
|---|---|
| 客户端 | 职业轮廓、装备、旗帜与动作、BOSS 血条。保留战斗录屏和客户端日志 |
| 多人专用服 | 双区块卸载、跨重启、击杀及回退、并发补员、死亡掉落。保留服务端日志及存档副本 |
| 第三方集成 | Enhanced AI、Improved Mobs、Mutant Monsters、Boss AI Tweaks、KubeJS 的实际版本、安装组合和冲突复现记录 |
| 性能与旧档 | 记录 100+ 实体负载下的 MSPT、TPS、实体与内存数据。备份并升级实际旧存档，核对任务、装备、位置、战利品与队伍状态 |


## 尸壳队长账本号令专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 / NeoForge 21.1.265 | 本地真实 headless `GameTestServer` 与 GitHub Actions #66 均通过 3 项新专项及全套 77/77 测试。CI 对 `7efe50dd7b74d19997c966250175fea350949ef0` 执行 Gradle 构建、bootstrap JAR 校验、GameTest 均成功；静态/策略 CI #129 通过。见 [NeoForge CI #66](https://github.com/chen209838-prog/thl2026/actions/runs/47793744042)、[策略 CI #129](https://github.com/chen209838-prog/thl2026/actions/runs/47793744143)、[JAR 工件](https://github.com/chen209838-prog/thl2026/actions/runs/47793744042/artifacts/16047328171)、[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47793744042/artifacts/16048143081)，本地日志：`work/breach-direct-gametest.log`。 |
| `nativeHuskCaptainSandSignal` | 拒绝无有效成员的队伍；只命令登记席位成员；挥剑前摇结束后成员获得真实目标和限时指令；重复施令拒绝，冷却 NBT 重载保留；无僵尸队长吸收效果。 |
| `nativeHuskCaptainMemberBoundary` | 成员在前摇中离开 8 格队伍范围则取消号令，不写队员目标，已消耗冷却不返还。 |
| `nativeHuskCaptainInterrupt` | 前摇受真实伤害中断，不写队员目标，持久冷却保留。 |

客户端动作、多人同步以及完整整合包 AI 共存尚未验收。


## 溺尸队长水下潮汐号令专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 / NeoForge 21.1.265 | 本地及 GitHub Actions #75 的真实 headless `GameTestServer` 均通过 4 项溺尸队长专项和全套 81/81 测试。CI 对 `0ad21a1f1fcec94e5b9bff871850f71c52cc870f` 执行 Gradle build、bootstrap JAR 校验、GameTest 均成功；静态/策略 CI #157 通过。见 [NeoForge CI #75](https://github.com/chen209838-prog/thl2026/actions/runs/47802854925)、[策略 CI #157](https://github.com/chen209838-prog/thl2026/actions/runs/47802854783)、[JAR 工件](https://github.com/chen209838-prog/thl2026/actions/runs/47802854925/artifacts/16052530790)、[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47802854925/artifacts/16050354888)，本地日志：`work/breach-direct-gametest.log`。 |
| `nativeDrownedCaptainTidalSignal` | 仅真实登记且可达的水下溺尸队员收到目标和指令标记；无席位、非账本同类、重复施令无效，验证三叉戟动作、前摇和冷却 NBT。 |
| `nativeDrownedCaptainWaterBoundary` | 干燥队长、目标或前摇中离水队员均不能完成号令，已消耗冷却不返还。 |
| `nativeDrownedCaptainUnreachableSquad` | 用封闭石墙截断水路；水下队员无可达路径时号令不能启动且不消耗冷却。 |
| `nativeDrownedCaptainInterrupt` | 真实受击事件打断前摇，不写号令标记，冷却在保存/读取后保持。 |

客户端动作、多人同步和整合包寻路共存仍未验收。

## 溺尸突击水下三叉戟冲锋专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 / NeoForge 21.1.265 | 本地与 GitHub Actions #88 真实 headless `GameTestServer` 均通过 84/84；NeoForge CI 的 Gradle clean build、bootstrap JAR 校验成功，策略 CI #190 通过。见 [NeoForge CI #88](https://github.com/chen209838-prog/thl2026/actions/runs/47922370512)、[策略 CI #190](https://github.com/chen209838-prog/thl2026/actions/runs/47922370469)、[构建工件](https://github.com/chen209838-prog/thl2026/actions/runs/47922370512/artifacts/16105992880)、[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47922370512/artifacts/16106690373)，本地日志：`work/breach-direct-gametest.log` |
| `nativeDrownedAssaultTidalCharge` | 在水中使用真实三叉戟和锁定航线突进，验证实体位移、真实近战伤害、前摇不造成伤害、恢复和冷却 NBT 重载。 |
| `nativeDrownedAssaultWaterRulesAndInterrupt` | 无三叉戟、干燥目标均拒绝技能；真实受击中断前摇，不产生输出伤害；冷却跨保存/加载保留。 |
| `nativeDrownedAssaultDodge` | 前摇期间横向闪避，未受冲锋伤害，技能及时取消并进入有限恢复。 |

完整服务端专项尚未覆盖客户端动作、联机同步及 Enhanced AI/Improved Mobs 的寻路共存；这三项仍须实机验收。

## 溺尸牵制水下链刺专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 / NeoForge 21.1.265 | 本地和 GitHub Actions #100 的真实 headless `GameTestServer` 全套 89/89 必需测试通过；CI Gradle clean build、bootstrap JAR 校验成功，策略 CI #223 通过。见 [NeoForge CI #100](https://github.com/chen209838-prog/thl2026/actions/runs/47953206260)、[策略 CI #223](https://github.com/chen209838-prog/thl2026/actions/runs/47953206273)、[构建工件](https://github.com/chen209838-prog/thl2026/actions/runs/47953206260/artifacts/16119583754)、[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47953206260/artifacts/16119189966)，本地日志：`work/breach-direct-gametest.log` |
| `nativeDrownedControlChainJab` | 注册表主手链/副手拴绳锁定水下攻击线；核验前摇无伤害、真实命中伤害、缓慢效果、释放导航恢复和冷却 NBT 保存/读取。 |
| `nativeDrownedControlWaterAndAllyRules` | 缺失拴绳、干燥目标和同种溺尸均拒绝；有效水下敌人可启动且不可重复施放。 |
| `nativeDrownedControlOcclusionAndDodge` | 目标在蓄力中横移出已锁定攻击线，真实碰撞不命中，技能进入恢复。 |
| `nativeDrownedControlWall` | 真实蓄力期间放置实体碰撞方块，释放时复核射线阻止穿墙伤害及控制。 |
| `nativeDrownedControlInterrupt` | 真实受击取消前摇，已消耗冷却持久化，之后无迟到伤害/效果。 |

多人同步、客户端动作和第三方模组导航互操作仍需实机验收。

## 溺尸攻坚水下路障破拆专项

| 测试 | 结果与范围 |
|---|---|
| Java 21 / NeoForge 21.1.265 | 本地直接编译全部 Java 源码并运行真实 headless `GameTestServer`，完整 95/95 通过。GitHub Actions NeoForge CI #106 的 Gradle clean build、bootstrap JAR 校验及 95/95 GameTest 全部通过，静态 CI #248 通过。见 [NeoForge CI #106](https://github.com/chen209838-prog/thl2026/actions/runs/47959101166)、[静态 CI #248](https://github.com/chen209838-prog/thl2026/actions/runs/47959101176)、[bootstrap JAR](https://github.com/chen209838-prog/thl2026/actions/runs/47959101166/artifacts/16122102624)、[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47959101166/artifacts/16122187589)，本地日志：`work/breach-direct-gametest.log` |
| `nativeDrownedBreachOpening` | 封闭水路中等待真实挥镐前摇，只拆一个地图许可方块，验证注册表镐扣耐久一次、无掉落、游泳意图/导航释放和冷却 NBT 往返。 |
| `nativeDrownedBreachProtection` | NeoForge `LivingDestroyBlockEvent` 真实取消破障，保持方块和工具耐久。 |
| `nativeDrownedBreachDetour` | 原生水导航存在侧向通路时拒绝破障且不安装 Goal。 |
| `nativeDrownedBreachRules` | 验证 `mobGriefing`、主副手注册装备、区域策略和干燥目标规则。 |
| `nativeDrownedBreachInterrupt` | 目标离开水体后中断蓄力、释放水导航意图，保留已消耗冷却且不拆方块。 |
| `nativeDrownedBreachDamageInterrupt` | 真实伤害事件中断前摇，验证释放游泳意图、保持持久冷却且不拆方块。 |

完整客户端动作、多人同步和第三方寻路互操作仍需实机验收。

CI #87 曾因既有溺尸队长测试要求“信号前目标为空”而失败；原版 AI 可在此时自然选敌。测试已修正为检查是否存在真正的队长指令标记，CI #88 和本地 84/84 均通过。

## 深海护卫盾击

本地用 Java 21 直接编译源码并运行 NeoForge 21.1.265 GameTestServer，98/98 项必需测试通过。本轮增加 3 项专项。提交对应的 Gradle 构建、JAR 校验和服务器日志见 [PR #1 检查](https://github.com/chen209838-prog/thl2026/pull/1/checks)。

| 测试 | 范围 |
|---|---|
| `nativeDrownedShieldBash` | 从职业调度起手，观察盾牌前摇与原版格挡。检查延迟后的实际击退、无额外伤害、阵型游泳状态保留及冷却 NBT 往返 |
| `nativeDrownedShieldRearDamage` | 后方伤害绕过格挡，触发受击中断。检查盾牌放下、盾击未触发及冷却生效 |
| `nativeDrownedShieldWaterRules` | 验证水下威胁、阵营、剑装备和区域条件。目标离水后取消举盾 |

客户端动作、多人同步和整合包兼容仍待实机验收。
## 僵尸村民队长伤员撤回号令

本地 Java 21 源码编译通过，NeoForge 21.1.265 GameTest 全套 102/102 通过。4 项专项纳入 CI 必需断言。[PR #1 检查](https://github.com/chen209838-prog/thl2026/pull/1/checks)

| 测试 | 范围 |
|---|---|
| `nativeVillagerCaptainWithdrawal` | 从职业调度起手，验证前摇、最重伤队员选择、实际走到队长身后和冷却 NBT 读写 |
| `nativeVillagerCaptainBoundaries` | 护卫、伪造席位及友军目标不能触发撤回。有效号令也不能越过地区边界 |
| `nativeVillagerCaptainInterrupt` | 真实伤害中断准备动作，不发出延迟号令，冷却保持 |
| `nativeVillagerCaptainCuring` | 用虚弱与金苹果启动原版治愈，验证撤回导航取消。GameTest 缩短治愈计时，观察真实转换事件，并调用生产转换处理验证村民状态及队伍退役 |

客户端、多人服务端和整合包兼容仍待实机验收。
## 深海护卫服饰与盾臂动作

| 检查 | 证据与范围 |
|---|---|
| 服务端 GameTest | Java 21 本地编译，NeoForge 21.1.265 全套 103/103 项通过。新增 `nativeDrownedGuardVisualSnapshot` 验证封包、实体 ID 复用保护、接收时钟及职业切换去除服饰。原盾击和背袭测试核对真实格挡、盾击与中断的同步阶段 |
| 单人客户端静态渲染 | `gradle -p neoforge runClient` 启动 Minecraft 1.21.1 / NeoForge 21.1.265。进入单人测试世界后，正面观察同持剑盾的两只溺尸，深海护卫有独立的双层护肩，非护卫显示原版轮廓 |
| 完整视觉验收 | 待检查水下及各光照的模型穿插、各类真实护甲、动作连接、多人观察和客户端性能 |

持续集成同时检查服饰纹理和客户端类是否进入构建 JAR。[PR #1 检查](https://github.com/chen209838-prog/thl2026/pull/1/checks)

## 深海突击服饰与冲锋动作

| 检查 | 证据与范围 |
|---|---|
| 服务端 GameTest | Java 21 本地编译及全部 104/104 项通过。新增 `nativeDrownedAssaultVisualSnapshot` 检查切换职业后清除旧姿势、进入跟踪范围时恢复动作阶段及拒绝不匹配的角色与动作 |
| 战斗时序 | 在实际冲锋和实际受击的既有 GameTest 中追加断言，核对蓄力、推进、真实命中、收势、回到原姿态和受击中断 |
| 单人客户端静态渲染 | Minecraft 1.21.1 / NeoForge 21.1.265 测试世界并排渲染持戟突击与持盾护卫，确认接收不同角色后绘制不同肩线和腰部轮廓 |
| 完整视觉验收 | 待检查实际水下战斗、全甲、各视角以及多人同步和客户端性能 |

持续集成检查突击与护卫两张贴图，以及客户端类是否进入 JAR。[PR #1 检查](https://github.com/chen209838-prog/thl2026/pull/1/checks)
## 深海牵制服饰与动作

服务端链击与受击中断回归核对动作准备、实际释放和受击复位。牵制服饰的单人渲染、全甲及多人同步待实机验收。
## 深海攻坚服饰与动作

`nativeDrownedBreachOpening` 核对真实破障的副手斧、主手镐和成功收势状态。完整客户端与多人验收待执行。
## 溺尸皮肤与盔甲分层

护卫、突击、牵制、攻坚使用贴身职业纹理。现有四套真实武器动作继续沿用服务端状态。CI 检查四张职业纹理纳入 JAR，完整甲、半甲和无甲的客户端对照继续纳入验收。
## 普通僵尸队长皮肤与全套甲纹

现有普通僵尸队长集结和受击专项回归核对举剑状态。溺尸原有皮肤、甲纹和动作使用同一同步入口，随完整套件一起复验。
