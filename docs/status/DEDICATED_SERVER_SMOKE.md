# 专用服务器冒烟步骤

本文件提供一条**可重复**的专用服务器（dedicated server）冒烟流程，用于解锁
[RELEASE_GATE.md](RELEASE_GATE.md) 里长期停留在「未测」的几项 P0：**完整启动**、**性能**、
**旧存档**、以及多人/卸载/重载类检查。

> 说明：这里只是**流程与通过条件**，不代表已经通过。任何一次实机结果都须回到
> RELEASE_GATE.md 如实登记，并注明运行形态（单个开发客户端 / 专用服 / 发行版）。

## 前置

- JDK 21（`build.gradle` 的 toolchain 已锁定 21）、Gradle 8.14.3+。
- 本仓库不含 gradle wrapper，直接使用系统 `gradle`。
- 该服务器实例**不要**安装 KubeJS：原生 hooks 装有 KubeJS 会被整体屏蔽
  （见 `NativeRoleHooks`）。原生实验室由运行配置注入 `-Dtln.ci.nativeLab=true` 开启。

## 启动

```bash
gradle -p neoforge runServer
# 首次会因 EULA 退出；接受后重跑
sed -i 's/^eula=false/eula=true/' neoforge/run-server/eula.txt
gradle -p neoforge runServer
```

`run-server/` 为运行目录（已加入 `.gitignore`）。启动成功应看到 `TLN native foundation:
29 species, 146 roles; lab mode active=true`，且 `Done (…s)! For help, type "help"`。

## 冒烟检查单

1. **完整启动**：新实例首次启动、进入世界、`stop` 正常退出，无脚本加载/事件注册异常；再次启动能正常加载同一世界。
2. **重启持久化**：`stop` 后重启，小队账本、世界阶段、队长关系、军旗状态不丢失、不重复生成。
3. **旧存档**：备份后，把正式存档 `world/` 放入 `run-server/`，确认持久化数据、任务进度、装备、掉落未被破坏；停用 `-Dtln.ci.nativeLab` 可回退。
4. **多人/卸载**：至少两个连接，跨区块/维度移动，观察 `NativeSquads` 回滚、卸载与重载是否产生重复生成。
5. **性能**：在 `run-server/` 持续维持 100+ 敌对单位，记录基线与被测的 MSPT/TPS、内存、日志增长；确认无无限增长。

## 通过条件与登记

- 逐条对照 [RELEASE_GATE.md](RELEASE_GATE.md) 对应 P0 行的「实机操作及通过条件」，**全部满足**方可把该行改为通过；任一条不满足则保持原状态并写明缺口。
- 性能项要求给出**具体数字**（基线 vs 增量 MSPT/TPS、内存、日志），仅「未观察到卡顿」不算通过。
- 结论（通过/未通过、运行形态、版本 `git rev-parse --short HEAD`）追加到
  [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md)，验收表状态以 RELEASE_GATE.md 为准。

## 备注

- 该运行配置与 `gameTestServer` 并列存在于 [neoforge/build.gradle](../../neoforge/build.gradle)；
  二者互不影响，CI 仍只跑无头 GameTest。
- 发行版（非开发运行）的启动、专用服部署仍属 [RELEASE_GATE.md](RELEASE_GATE.md) P1「Java发行」范围，本步骤不替代它。
