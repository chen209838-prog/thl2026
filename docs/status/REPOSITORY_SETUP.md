# THE LONG NIGHT — Combat Intelligence

本仓库用于 TLN 敌怪职业、战术小队及世界 Boss 开发。原独立维护的傀儡强化项目 `guardian-combat-ai` **已并入本仓库**，位于 `guardian/`（`git subtree` 保留其完整历史，见 [REMOTE_STATUS.md](REMOTE_STATUS.md)）。

## 导入状态
初始化的仓库与开发范围说明。alpha.1–alpha.6 完整源码、测试与变更记录**已导入远程 main 分支**（详见 [REMOTE_STATUS.md](REMOTE_STATUS.md)）；本地 Git Bundle 的历史提交与 tag 未重建。本仓库不得视为发布或游戏验收通过。

基线：Minecraft 1.21.1 / NeoForge 21.1.265；rc38 Combat Intelligence alpha.3 测试版。实际母包 Enhanced AI 4.2.6.0、Improved Mobs 1.16.0.b。独立 Java 模组及运行时兼容仍待验证。

## 已确定范围
- 29 类生物、146 个职业配置；注册条目不等同完整技能。
- 队长生成完整小队，首次高亮 30 秒，背部军旗；自主跟随与协同。
- 世界阶段限制装备品质上限，五级区域决定装备数量和品质权重，职业决定装备种类。
- 突变僵尸、突变骷髅、监守者、远古守卫者采用世界 Boss 方向，突变雪傀儡为友方支援。
- 幻翼、史莱姆、蠹虫、末影螨不改变机制。
- 不新增基础属性倍率；不恢复可破坏部位或冰封尸骸。
- 不开发枪械声音感知、换弹事件及其专属监听；保留伤害结算兼容。
- 兼容 Enhanced AI、Improved Mobs，保留原任务、生成、经济及友方 AI。

## 发布门槛
先导入 Git 历史与测试，再逐项完成技能、兼容、存档及多人性能验证。区分静态检查、模拟测试与 NeoForge 实机验收。

## 导入现有历史（已执行，保留记录）
在有 GitHub 网络及账户授权的电脑上克隆 `TLN-Combat-Intelligence.bundle`，设置 origin 为本仓库，fetch origin 后执行 `git merge origin/main --allow-unrelated-histories --no-edit`，再 push main 与 tags。保留双方历史，不强制覆盖远程。
