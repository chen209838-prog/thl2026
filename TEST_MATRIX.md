# 测试矩阵

## 已复核基线

| 测试 | 结果 | 证据 |
|---|---|---|
| `main` 基线 | Java 构建、JAR 校验、21 项必需 NeoForge GameTest 通过 | [NeoForge CI #21](https://github.com/chen209838-prog/thl2026/actions/runs/47543036637) |
| PR #1 上一轮源码与记录 `2530aa9a6a49390406698af8314f33aaafd2d416` | Linux Java 21 和 Gradle 9.2.1 的 `clean build`、JAR 校验、22 项必需 NeoForge GameTest 通过 | [NeoForge CI #23](https://github.com/chen209838-prog/thl2026/actions/runs/47580042901)、[构建及 GameTest 日志](https://github.com/chen209838-prog/thl2026/actions/runs/47580042901/job/145862177395) |
| PR #1 静态及模拟回归 | JavaScript 语法及现有模拟回归通过，包括职业注册表一致性 | [静态和模拟 CI #22](https://github.com/chen209838-prog/thl2026/actions/runs/47580042819) |

## 基线 GameTest 覆盖

| 项目 | 已通过的专项测试 | 验证边界 |
|---|---|---|
| 通用实体数据、目标和注册表 | `entityPersistence`、`combatTarget`、`nativeRegistry`、`nativePersistence` | NBT、真实实体目标与职业表结构 |
| 队伍、职业与装备 | `nativeRecruitment`、`nativeSquad`、`nativeSquadGoals`、`nativeEquipment`、`nativeConversion`、`nativeLegacyImport` | 服务器测试场景的补员、双席、实体与账本 NBT 往返、回退及装备。完整专用服重启及跨区块待验证 |
| 战术与技能 | `nativeSkillCasting`、`nativeSkillZoneAndSupport`、`nativeOrders`、`nativeManeuver`、`nativeWaterVolume`、`nativeAirVolume` | 部分动作、共享逻辑与介质判定 |
| BOSS 和特殊生物 | `nativeBossPhases`、`nativeBossBar`、`nativeProjectileDefense`、`nativeChargeAndMount`、`nativeFangsAndArrow`、`nativeIllusionLifecycle` | 部分原生行为及血条。第三方模组去重、完整阶段实战与客户端视觉待验证 |

## 本轮专项

| 测试 | 结果与范围 |
|---|---|
| Java 21、NeoForge 21.1.265、Gradle 9.2.1 | 本地 Windows 使用 NeoForm 二进制补丁模式执行 `clean build runGameTestServer`，构建成功，23 项必需 GameTest 全部通过 |
| `nativeRecruitment` | 双近卫上限、世界或实体任一侧的存档快照领先、旧 NBT 归属迁移、回退和装备耐久 |
| `nativeRecruitmentLifecycle` | 真实伤害死亡流程与 NeoForge 实体离开事件。覆盖取消死亡、卸载原因、同 UUID 的实体重载、`KILLED` 确认、世界账本序列化和一次性回退。核对生命、位置及装备耐久 |
| JavaScript 回归 | KubeJS 脚本语法与 7 个 `tests/check*.js` 全通过，职业注册表保留 29 种生物和 146 个职业 |

本轮最终本地日志包含 `All 23 required tests passed :)` 和 `BUILD SUCCESSFUL`。Linux 默认 Gradle 流程见 [PR #1 CI](https://github.com/chen209838-prog/thl2026/pull/1/checks)。GameTest 模拟卸载原因并实际重载实体，完整专用服两个区块分别卸载、停服与重启见下表。

## 待实机验收

| 测试 | 条件及证据要求 |
|---|---|
| 客户端 | 职业轮廓、装备、旗帜与动作、BOSS 血条。保留战斗录屏和客户端日志 |
| 多人专用服 | 双区块卸载、跨重启、击杀及回退、并发补员、死亡掉落。保留服务端日志及存档副本 |
| 第三方集成 | Enhanced AI、Improved Mobs、Mutant Monsters、Boss AI Tweaks、KubeJS 的实际版本、安装组合和冲突复现记录 |
| 性能与旧档 | 记录 100+ 实体负载下的 MSPT、TPS、实体与内存数据。备份并升级实际旧存档，核对任务、装备、位置、战利品与队伍状态 |
