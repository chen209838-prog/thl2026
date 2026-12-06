# 原生战地征召开发与测试记录

实现以 `2f135fb` 为基线，沿用 Minecraft 1.21.1、NeoForge 21.1.265、JDK 21 和 Gradle 9.2.1。Java 功能继续由原生实验模式控制。整合包的 KubeJS 接管条件保持原设定。

- 已登记小队的指挥官在 20 tick 错峰检查中寻找同种成年候选。确认有空席后挥动真实旗帜。默认前摇 15 tick、范围 24 格、每次最多一席、动作结束后冷却 40 tick。优先补两个近卫席，并为近卫席优先选择自带盾牌的候选。缺少安全生成位置时，合格指挥官可登记空小队，再征召当地成员。
- 举旗只确定候选和席位。动作结束时重新检查距离、阵营、存活、空位及总预算，再写入世界账本。受伤和卸载中止动作，重启保留实体冷却并取消未完成的信号。
- 重甲持盾近卫提供左右两个席位。第二席使用 `#2` 后缀，继续使用现有职业 ID。其他职业每队各一席。旧存档的第一席继续有效，第二席可由战地补员填入。
- 小队席位跟随世界数据保存。战地成员的实体 NBT 保存原职业和席位，队长卸载时保留记录，确认退役后在实体载入或周期检查时回退。
- 队长死亡以原版接受致死后写入的状态为证据。掉落事件、死亡实体离开和正常停服前复核均可记录已确认死亡。取消致死事件，即使当时生命值为零，也保留小队席位。
- 战地成员使用自身装备和出生阶段，征召、读取和回退均不发放装备。保留现有转化装备规则及全局 64 席预算。

## 服务端配置

NeoForge 21.1.265 默认在实例目录生成 `config/tln_combat_ci-server.toml`。单个存档可通过其 `serverconfig/tln_combat_ci-server.toml` 覆盖。配置层和执行层均约束数值。近卫拦截距离最多等于追击距离，再次拦截距离最多等于拦截距离。

| 区段与键 | 默认值 | 可配置范围 |
|---|---:|---:|
| `recruitment.range` | 24 格 | 4–48 格 |
| `recruitment.cooldownTicks` | 40 tick | 20–1200 tick |
| `recruitment.windupTicks` | 15 tick | 5–100 tick |
| `recruitment.batchSize` | 1 席 | 1–4 席 |
| `guard.interceptRange` | 8 格 | 3–24 格 |
| `guard.pursuitRange` | 12 格 | 4–32 格 |
| `guard.returnRadius` | 4 格 | 1–8 格 |
| `guard.verticalRange` | 3 格 | 1–8 格 |

## 测试

- 基线 NeoForge CI #21 编译、JAR 检查和 21 项必需 GameTest 通过。静态和模拟 AI CI #18 通过。
- 本地 `tests/check*.js` 共 7 个脚本通过，包括 146 职业注册表一致性检查。
- 新增 `nativeRecruitment` 验证空缺选择、双近卫上限、队长卸载后的 NBT 恢复、退役后的回退和装备耐久。现有 `nativeSquad` 验证双近卫原子组队。
- 功能提交 `8098a973d589fefbba6a5077e7635ace61723253` 在 [NeoForge CI #22](https://github.com/chen209838-prog/thl2026/actions/runs/47579785202) 的 PR 合并检查中通过 `clean build`、JAR 校验及全部 22 项必需 GameTest。JAR SHA-256 为 `b6fb24104f1b408d73d590e5752840ad8eedaa9999cec60ab833ec55861ca8fb`。
- [静态和模拟 AI CI #20](https://github.com/chen209838-prog/thl2026/actions/runs/47579785218) 通过。
- 可配置旗帜前摇在本地真实 NeoForge 的 27 项必需 GameTest 中通过。专项覆盖开旗、延迟占座、到期前后、配置加载、目标离开范围、受伤打断、席位争用与区块卸载。客户端旗帜渲染待验证。
- 死亡动画卸载与磁盘重读的两个专项 GameTest 已在本地通过。29 项必需 GameTest 全部通过。完整整合包的区块票据回收与独立进程重启待实机验收。
- 专用服实际双区块卸载、跨重启及第三方掉落交互仍需按发布门槛验收。
