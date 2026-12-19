# 成品（构建产物）

本目录存放仓库可直接取用的成品 JAR，由源码构建产出，随版本更新替换。

| 文件 | 说明 | 大小 (B) | SHA-256 |
| --- | --- | --- | --- |
| `tln-combat-ci-0.1.0-native-alpha.20.jar` | 单一 NeoForge 模组（原 guardian-combat-ai 的傀儡模块已并入 `tln_combat_ci`，只装这一个 JAR。**自 alpha.19 起需同时安装 GeckoLib**（`software.bernie.geckolib:geckolib-neoforge-1.21.1`，≥4.9.2）。傀儡侧装上即生效（受其 `general.enabled`/`iron.enabled`/`snow.enabled` 配置约束）；敌怪侧默认惰性，需 JVM 属性 `-Dtln.ci.nativeLab=true` 启用，同时安装 KubeJS 时原生接管被屏蔽。含 alpha.15 长夜入侵、alpha.16 难度曲线/按难度附魔/破障破墙/爬梯游泳/恶魂三连火球/职业名、alpha.17 傀儡模组并入、alpha.18 人形围城跳跃/堆叠登高、非近战闪避与找掩体、同阵营互不仇恨、持盾持续举盾、攻击路径避免高抛射、alpha.19 施法/命中音效与命中反馈、alpha.20 原版僵尸/骷髅 GeckoLib 替换实体骨骼动画接管） | 491854 | `fde5a31b2fa57851566cb8b99604300c896665add35ccd7a6570f869ad37398b` |

重新构建：

```bash
gradle -p neoforge build
# 产物落在 neoforge/build/libs/，复制到本目录即可
```
