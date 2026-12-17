# THE LONG NIGHT — Combat Intelligence (TLN CI)

> 长夜 · 战斗智能 —— 面向 Minecraft 1.21.1 / NeoForge 的敌怪职业、战术小队与世界 Boss 战斗增强。

---

## 简介

TLN Combat Intelligence 在**保留母包既有 AI、任务、经济与生成规则**的前提下，为原版敌怪引入：

- **职业分工**：29 类生物 × 146 条职业配置，区分队长 / 突击 / 护卫 / 狙击 / 支援等定位；
- **战术小队**：队长生成完整小队、背部军旗、跟随补位与同目标共享；
- **装备约束**：世界阶段限制装备品质上限，五级区域决定数量与品质权重；
- **世界 Boss**：突变僵尸、突变骷髅、监守者、深海君主的阶段化行动与血条；
- **技能原型**：区域控制、支援、弹射物防御、充能与骑乘等。

> 本模块**不新增基础属性/伤害倍率**，不改动原有任务、生成与友方 AI。

## 项目状态

仓库包含两条并行实现路线，**同一世界中二者不能同时启用原生战斗接管**：

| 路线 | 位置 | 形态 | 版本 |
|---|---|---|---|
| KubeJS 脚本 | [`kubejs/`](kubejs/) | 启动/服务器脚本（实验版，既有实现） | alpha.1 – alpha.6 |
| 原生 NeoForge | [`neoforge/`](neoforge/) | 独立 Java 模组工程（迁移目标） | native alpha.1 – alpha.14 |

- **原生版本**：`0.1.0-native-alpha.14`（`modId = tln_combat_ci`，displayName：`TLN Combat CI - Native Foundation`）。
- **KubeJS 版本**：alpha.6（历史实现，可独立运行）。
- **CI**：GitHub Actions 已覆盖静态/模拟 Node 测试，以及无头 NeoForge 构建与 GameTests。

> 本项目大量能力仍处于**原型或默认关闭**状态。仓库文档严格区分「静态检查 / 模拟测试 / 实机验收」，
> **CI 通过不等于实机可用**。发布前须对照[正式成品发布门槛](docs/status/RELEASE_GATE.md)。

## 仓库结构

```text
.
├── kubejs/                    # KubeJS 实现（alpha.6 实验版）
│   ├── startup_scripts/       #   职业数据、策略、战术与安全配置
│   └── server_scripts/        #   战斗智能执行逻辑
├── neoforge/                  # 原生 NeoForge Java 模组工程
│   └── src/main/java/dev/tln/ci/
│       ├── (生产类)            #   入口引导、职业/装备/战术/Boss/Skills 等
│       └── *Tests.java        #   同包无头 GameTests（构建/行为回归）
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

原生运行时默认惰性，需 JVM 属性 `-Dtln.ci.nativeLab=true` 才启用实验实验室；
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
| [docs/native/](docs/native/) | 原生 NeoForge 迁移记录（alpha.1 – alpha.14）与技能覆盖清单 |
| [docs/status/](docs/status/) | 发布门槛、职业覆盖、远程/仓库与开发状态 |

## 边界与排除项

- 幻翼、史莱姆、蠹虫、末影螨**不修改**；
- 不恢复可破坏部位与冰封尸骸；
- 不含枪械声音感知、换弹事件及其专属监听（仅保留远程伤害结算兼容）；
- 不新增基础属性倍率，不改动母包任务、生成与经济；保留与 Enhanced AI、Improved Mobs 的兼容方向。

## 许可证

All Rights Reserved.
