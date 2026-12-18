# 漫漫长夜 0.5.3-rc38 v17 本地验收

## 范围和复现条件

分卷合并，内外 ZIP 均可读取，mrpack 的 CRC 检查通过。清单 168 项全部通过声明的哈希校验，原实例 mods 下有 187 个 JAR 文件。包内 Guardian Combat AI alpha.12 与 guardian-combat-ai 68722b9 在 NeoForge 21.1.265 下构建的 JAR 文件级哈希不同，解压后条目和内容逐一相同。因此保留包内版本，避免重复加载。

使用 Java 21、官方 NeoForge 21.1.265 安装器和 Minecraft 1.21.1 正式版客户端。云端 Linux，2 核，内存上限 8 GiB，Java 堆上限 5200 MiB，llvmpipe 软件渲染，关闭全屏，帧率上限 20，渲染距离 3，模拟距离 5，关闭音频输出。仅做本地单人测试。启动耗时受资源缓存、语言更新和软件渲染影响，不能作为硬件性能或模组开销对比。

- original.txt 是未加战斗模块的 v17 首屏记录，258.994 秒。开发启动方式曾因 Connector 和 Formations 开发专用类报错，正式版成功启动。原包未单独建档，世界内问题不可全部归因于新脚本。
- joint.txt 是加入 thl2026 2c7ade8 原生 alpha.14、仓库的 KubeJS alpha.6 和仅供观测的场景模组后的记录，318.333 秒到首屏。JVM 设置 -Dtln.ci.nativeLab=true，仍因 KubeJS 存在关闭原生接管。29 类 146 职业为原生注册表读入数。实际测试的是 KubeJS 路线。16 个启动、4 个客户端、54 个服务端脚本加载成功。
- 测试程序在新世界搭建平台，使用 NATURAL 生成原因放入 3 只僵尸和 4 只骷髅，不能用于推断自然刷新概率。FieldCheck.java 和 FieldCheck-reopen.java 为两轮采样源码，均会修改世界，不要用于正常存档。

## 首轮结果

1. t=40 至 140 铁傀儡从 70.5 到 94.5，避开了初始血量上限调整。第 164 刻雪傀儡对骷髅造成 4 点伤害，第 172 刻铁傀儡对骷髅造成 11.316 点。到 580 刻两者存活。附近记录 81 次伤害事件。技能冷却键出现并不等于全部技能效果通过。
2. saved-first.json 从存档 entities 区域文件的 KubeJSPersistentData 读取。23 个敌怪有初始化标记，14 个有职业，9 个普通。包含周边实体，不限于测试生成的 7 个。Java 采样的 getPersistentData 读取的是 NeoForge 数据，不能直接用于判定 JS 职业和阶段。
3. 运行期出现 29 条 getGameTime 和 1 条 getDirectEntity 报错。46_tln_combat_intelligence.js 的 warn 限制前 30 条，日志条数是下限。第 120、124、133、250 行涉及控制、治疗、计时和箭伤。KubeJS-mappings.txt 是对包内 KubeJS 2101.7.2-build.381 的注解检查。候选 compat.patch 在 thl2026 根目录用 git apply --check 验证通过。模拟测试覆盖两种命名的分派，未在实机应用补丁。没有修改仓库。
4. 资源问题包括 Iris 指向不存在的 Eclipse-Shader-Unstable.zip，Slate 的 logo.png 实际为 LOGO.png，背景路径使用 Windows 反斜杠。Punchy 两个含大写字符的兼容资源名触发 372 条重复路径错误。另有 CTM、GeckoLib、MineColonies 资源错误。公钥请求失败，未测试联网认证。
5. 联合建档时 Improved Mobs 默认配置跳过 38 种 MineColonies 和 3 种 Superb Warfare 实体。日志提示配置尚未加载。另有 citizen_grid 掉落表未注册物品、4 个进度加载失败及击杀图标联动报错。详见日志摘录。

## 同档重进和 Boss

通过实验性世界提示创建备份，重进同一个 Trial 存档。首轮在测试结束后向进程发送 TERM，确认存档已写入。第二轮由测试程序请求客户端退出，日志确认所有维度保存完毕。未覆盖从旧版整合包升级存档。

- 读档再次记录 30 条 getGameTime 运行错误。Improved Mobs 的 41 条跳过记录也再次出现。首轮周围的 56 次傀儡伤害只命中骷髅或僵尸；不足以证明所有友伤场景都安全。
- 第二轮在上方另建场地，记录 103 次附近伤害。测试程序在第 410 和 460 刻主动把监守者血量降至 55% 和 15%。field-reopen-390、450、510 三张原图一直显示深渊守望者 1/4 和满血，服务端同期采样为 1000、550、141.636。最终 saved-reopen.json 中该监守者剩余 67.344 血，tln_ci1_phase 为 4。说明实际阶段推进，但显示未同步。没有证据证明高阶段技能正常释放。
- 原脚本第 289 至 300 行先写阶段，随后执行 bossSkill，最后更新标题与进度。第 202 行进入第二阶段后会调用 ready，第 134 行调用 clock，第 133 行用到缺失的 getGameTime。这是最可能的中断点，日志限流后没有直接的 Boss 堆栈，尚需补丁实机复验。
- 第二轮第 60 到 520 刻用时 48.16 秒，按墙钟折合约 9.55 刻每秒，含初次区块加载、软件渲染与截图开销。不能代表稳态 TPS。没有进行长时间压力测试、多人联机、全部职业和其他 Boss 全阶段验证。
- 建议先解决 KubeJS 方法映射问题，再原样重跑场景，核对 Boss 标题、进度、技能和伤害事件。不要在 v17 重复放入傀儡 JAR。纯原生路线与当前整合包的 KubeJS 接管逻辑不兼容，不建议直接移除整合包依赖的 KubeJS。

## 归档

本目录是上述验收包的原样归档，含日志摘录、两轮采样源码、存档读数、截图和最初未应用的 `compat.patch`。归档这次提交只增加文档：`compat.patch` 当时没有应用到 `kubejs` 或 `neoforge` 源码，发布门槛表的状态也不因此改变。

后续：`compat.patch` 已在 `main` 上应用到 `kubejs/server_scripts/46_tln_combat_intelligence.js`（仅修方法映射，未改行为），详见 [../status/DEVELOPMENT_STATE.md](../status/DEVELOPMENT_STATE.md)。为使这一类「Java 名 vs JS 重映射名」隐患不再漏网，新增 `tests/check_kubejs_remaps.js` 并对 `kubejs/**/*.js` 做静态门禁（已接入两处 CI），用于固化本目录 `remapped.js` 所发现的映射问题。该修复尚未在包内原样复验，本目录的验收结论与 RELEASE_GATE.md 的状态均不变。
