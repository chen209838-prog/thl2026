# 成品（构建产物）

本目录存放仓库可直接取用的成品 JAR，由源码构建产出，随版本更新替换。

| 文件 | 说明 | 大小 (B) | SHA-256 |
| --- | --- | --- | --- |
| `tln-combat-ci-0.1.0-native-alpha.27.jar` | 单一 NeoForge 模组（原 guardian-combat-ai 的傀儡模块已并入 `tln_combat_ci`，只装这一个 JAR。**GeckoLib 为可选依赖**（`software.bernie.geckolib:geckolib-neoforge-1.21.1`，≥4.9.2）：装了它，客户端才用骨骼动画接管原版僵尸/骷髅模型；**不装也能正常加载**，亡灵保留原版模型；冲突整合包可用 `-Dtln.ci.undeadRig=false` 单独关闭该接管。傀儡侧装上即生效（受其 `general.enabled`/`iron.enabled`/`snow.enabled` 配置约束）；**敌怪侧自 alpha.22 起默认开启**——装上即安装原生 hooks、全部能力生效，想让它们不接管战斗加 `-Dtln.ci.nativeLab=false`；同时安装 KubeJS 时原生接管自动让出（保持单一接管）；**自 alpha.24 起敌怪侧各开关收敛为服务端配置** `serverconfig/tln_combat_ci-native-server.toml`（`bossSkills`/`elderUtility`/`evasion`/`hordes`/`ghastVolley`/`roleNames`/`fireControl`/`difficulty`/`demolition`/`mobility`/`importLegacy`），JVM 属性仍为最高优先覆盖。含 alpha.15 长夜入侵、alpha.16 难度曲线/按难度附魔/破障破墙/爬梯游泳/恶魂三连火球/职业名、alpha.17 傀儡模组并入、alpha.18 人形围城跳跃/堆叠登高、非近战闪避与找掩体、同阵营互不仇恨、持盾持续举盾、攻击路径避免高抛射、alpha.19 施法/命中音效与命中反馈、alpha.20 原版僵尸/骷髅 GeckoLib 替换实体骨骼动画接管、alpha.21 GeckoLib 软化为可选依赖并加守卫注册与关闭开关、alpha.22 全部开关默认开、alpha.23 Boss 技能审计并把提供门与执行门两处距离对齐（`NativeBosses.reach`）、alpha.24 敌怪侧开关收敛为 NeoForge 服务端配置（`NativeConfig`）、alpha.25 软依赖守卫纳入 CI 回归、alpha.26 每阶段技能组数据化（`NativeBosses.stages`/`skillSet`：提供门与执行门读同一阶段表）、alpha.27 阶段化 Boss 血条阶段刻度（`NativeBosses.overlay`）与血条去重纯映射（`NativeBosses.barSource`），并升版） | 502293 | `935601d2ac0a6bd970d391ec007aa258501b238a2697b2774ce7b41ae4456982` |

重新构建：

```bash
gradle -p neoforge build
# 产物落在 neoforge/build/libs/，复制到本目录即可
```
