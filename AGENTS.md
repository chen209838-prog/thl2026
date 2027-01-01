# AGENTS.md — 本仓库的常驻协作指令

本文件把「红线 / 验收 / 产出闭环」固化为**每条提示词自动继承**的常驻约束，并把常用功能
切片写成可直接粘贴的**提示词模板**。用法：发任务时只需写「目标切片」一行，其余由本文件继承。

权威文档分工（勿互相复述）：

- 验收清单：[docs/status/RELEASE_GATE.md](docs/status/RELEASE_GATE.md)（权威，含 P0/P1）
- 方向总纲：[docs/status/ROADMAP.md](docs/status/ROADMAP.md)（A–E）
- 下一步：[docs/status/NEXT_TASK.md](docs/status/NEXT_TASK.md)
- 逐片历史：`docs/status/DEVELOPMENT_STATE.md`（英文）/ `docs/status/CHANGELOG.md`（中文）

当前版本：`0.1.0-native-alpha.25`（MC 1.21.1 / NeoForge 21.1.265 / Java 21）。

---

## 1. 常驻红线（不可违反）

- **原生权威优先**：不改原生爆炸 / 基础属性 / `mobGriefing` / AI。
- **parity 守恒**：`roles.json` 与角色 ID 不变（`species=29` / `role=146`）。
- **代码风格**：纯函数映射 + 自建 MOVE Goal；不新增命令 / GUI。
- **无头用例数守恒 68**：新断言并入既有用例，不改变用例总数。
- **许可红线**：GPL / ARR 来源**只借鉴设计，不抄任何代码或资产**；可依赖的库仅限 MIT
  （GeckoLib / AzureLib），且一律走 alpha.21 的「软依赖 + 守卫 + 可关」范式
  （`ModList` 检查 + 客户端门，如 `-Dtln.ci.undeadRig=false`）。
- **开关**：新增能力开关走 `NativeConfig`（SERVER config，默认 on、可关，JVM 属性仍为最高优先覆盖）。

## 2. 验收（必须自证，不许口述）

- 编译通过；GameTest **68/68**，日志出现 `TLN_GAMETEST_PASS <name>`。
- CI 两作业全绿：`NeoForge 1.21.1 CI` + Static checks（含 `policy-regressions`）。
- 回复中附运行的 **run 链接**；发布类附 JAR 的 **SHA-256**。

## 3. 产出闭环

- 版本升到 `alpha.<N+1>`（`neoforge/build.gradle` + `META-INF/neoforge.mods.toml`）。
- 更新 `docs/status/{CHANGELOG,DEVELOPMENT_STATE,NEXT_TASK}.md`。
- `dist/` 换新 JAR + SHA-256；GitHub Release 指向新 tag（`make_latest=true`）。

## 4. 分级诚实（沿用 RELEASE_GATE 的三档）

- **静态**（源码/正则校验）、**模拟**（GameTest 无头）可自证；
- **实机**（真客户端 / 专用服）agent 做不了：只能产出**人工验收清单**，状态标「未测」，
  **禁止**把「模拟通过」写成「已验收」。

## 5. 已完成 / 勿重复

- 阶段化 Boss、4 相位与自定义粉色血条：**已在 `NativeBosses` 完成**（alpha.23），勿从零重做。
- 三门不变式（`NativeBosses.offer` → `NativeSkills.eligible` → `NativeBossActions.execute`）已对齐，
  含 `NativeBosses.reach`；新技能必须复用同一来源。
- 音效/命中反馈层（`NativeCombatFx`）、GeckoLib 软依赖亡灵 rig（alpha.20/21）、
  敌怪侧开关收敛为 SERVER config（`NativeConfig`，alpha.24）均已完成。

---

## 6. 功能提示词模板

> 每条模板均已内含上述红线的要点，可直接粘贴；也可只写「目标切片」依赖本文件继承。

### 提示词 1 — 攻击动画 / 连招（实体表现层）

```text
【目标切片】把 alpha.20/21 的 GeckoLib 客户端骨骼 rig 从"亡灵样本对"扩展为可复用的
  攻击 / 连招动画层：为已识别 Boss 与精英职业定义 idle/walk/attack/连招 状态，
  连招用"攻击顶点帧对齐冷却"的做法（借鉴 Better Combat 的 60% 顶点思路，仅思路不抄代码）。
【红线补充】纯客户端表现，不动服务端战斗逻辑与伤害；GeckoLib 仍是软依赖，缺库时回退原版模型；
  动画资源放自家 assets，禁止引用任何第三方 ARR 资产。
【验收】客户端 rig 注册空载不崩；服务端无 GeckoLib 也能启动；GameTest 68 守恒（动画无头不可测，
  只断言注册开关与回退路径）；实机动画效果列入人工清单，标「未测」。
```

### 提示词 2 — 完整施法 / 法术特效（原生实现）

```text
【目标切片】为"施法型"职业 / Boss 补一层数据驱动的施法特效：以纯映射描述
  施法阶段（前摇 / 释放 / 命中）的粒子 + 音效 + 施法姿态提示，落到服务端事件。
  借鉴 Spell Engine 的 visuals 编排思想（阶段化 transform + 缓动 + 命中特效），
  但用原版粒子 / 音效自建，不引入其 GPL 代码，也不新增实体 / 物品。
【红线补充】复用 NativeCombatFx 的纯函数风格；开关走 NativeConfig（默认 on、可关）；
  不改任何原生伤害 / 状态效果施加逻辑。
【验收】补 GameTest：断言"施法阶段→特效键"的纯映射（并入既有用例，总数 68）。
```

### 提示词 3 — 血量阈值阶段 + 每阶段技能组

```text
【目标切片】把 NativeBosses 已有的 4 阶段扩成"每阶段技能组"：按血量阈值切换阶段时，
  装配该阶段允许的技能集合（沿用 offer / eligible / execute 三门不变式），
  技能组用纯数据映射表达，不改原生攻击 / 复活 / 射线。
【红线补充】阶段-技能的提供门与执行门必须读同一来源（复用 NativeBosses.reach 做法），
  否则出现"列了却打不出"的 bug；不新增实体。
【验收】补 GameTest：断言"阈值→阶段→技能组"的纯映射与三门一致；总数仍 68。
```

### 提示词 4 — 阶段化 Boss 自定义血条（增强现有）

```text
【目标切片】增强 NativeBosses 的现有 Boss 血条：保留粉色 Dragon 式恒色条，
  补"阶段视觉 / 阶段提示"（阶段切换标题过渡、分段刻度或多段条），
  并保持与已复用 Boss AI Tweaks 的 elders 血条（existingElderBar）不重复。
【红线补充】血条事件仍在服务端 ServerBossEvent；不硬锁、不重复血条；
  多 Boss 同屏与玩家进出维度时正确增删。
【验收】补 GameTest：断言阶段标题 / 进度（progress / phaseTitle）与去重逻辑的纯映射；总数仍 68。
```

### 提示词 5 — multipart OBB 命中盒（多部件受击）

```text
【目标切片】为世界级 Boss 增加"多部件定向包围盒（OBB）命中盒"：把 Boss 的头 / 躯干 / 肢体
  映射为多个可独立受击部件，命中判定用自建 OBB（借鉴 Cerbon's API / BoMD 的 multipart OBB
  设计，LGPL 仅作思路参考，不复用其代码），伤害仍走原生来源。
【红线补充】伤害数值 / 来源完全沿用原生（不写自定义伤害 / 属性）；部件只改变"命中落点解析"，
  不改变总伤害规则；如需依赖，仅可软依赖 MIT 库并加可关开关。
【验收】补 GameTest：断言"世界坐标点→命中部件"的纯映射（几何可无头测）；总数仍 68。
  实机命中手感列入人工清单，标「未测」。
```

## 7. 建议顺序

逻辑层先落地、表现层后收口：

1. 提示词 3（阶段技能组，纯逻辑，最可自证）
2. 提示词 4（血条增强）
3. 提示词 2（施法特效）
4. 提示词 5（OBB 命中盒）
5. 提示词 1（动画，最依赖实机）

## 8. 借鉴来源与许可红线

| 能力 | 借鉴来源 | 许可 | 允许的用法 |
|---|---|---|---|
| 动作 / 动画 | GeckoLib / AzureLib | MIT | 可直接依赖、看源码、抄思路 |
| 攻击连招 | Better Combat | 需核对 | 仅借鉴「顶点帧对齐冷却」思路 |
| 战斗 / 技能动画 | Epic Fight | 源码 GPLv3、资产 ARR | 仅借鉴；抄代码 = 全库 GPL，资产不可用 |
| 施法 / 法术特效 | Spell Engine | GPL-3.0 | 仅借鉴 JSON schema 与编排思路，代码不抄 |
| 施法 / 法术特效 | Iron's Spells 'n Spellbooks | 禁止公开分发修改版 | 仅设计借鉴 |
| Boss 阶段 / 技能 | Bosses of Mass Destruction + Cerbon's API | LGPL-3.0 | 依赖可行；抄代码受 LGPL 约束 |
| Boss JSON 阶段编排 | Fiw Bosses | 需核对 | 借鉴配置 schema |

> 未取到权威许可的三项（Better Combat / Player Animator / Fiw Bosses）采用前以各自仓库
> `LICENSE` 为准。`neoforge/` 模块当前无独立 LICENSE；引入任何 copyleft 代码前先定本模块许可。
