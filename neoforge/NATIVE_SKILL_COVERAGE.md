# Native alpha.10 profile coverage

## 原生指挥官战地征召

| 行为 | 当前覆盖 |
|---|---|
| 指挥官补员 | 支持原生小队的物种按持久化职业空缺补员，优先已有同职业成员 |
| 战地征召旗号 | 服务端旗帜前摇结束后核对候选和席位。真实实体 GameTest 覆盖前摇、冷却和取消，客户端动作待验收 |
| 双重装近卫 | 两个独立席位优先补满。标准 Goal AI 的非中立持盾近卫主动拦截，追击受队长距离约束，优先走到左右席位，窄道改用前后站位。僵尸 GameTest 已验证 |
| 猪灵系近卫 | 持盾猪灵与猪灵蛮兵通过 Brain 行走记忆靠位。可以接战原版已许可的目标，超距停止追击。保留仇恨记忆和躲避、拾物行为，专项 GameTest 已验证 |
| 溺尸双近卫 | 利用原版游泳导航靠位，位点和路径逐格校验实际水面高度。水中双席、目标离水停追和回位使用专用护卫目标 |
| 僵尸猪灵禁卫 | 双席使用可达地面路线。仅原版已有合法仇恨且位于护卫范围时允许追击。超距时移动目标优先，原有攻击对象与仇恨计时继续由原版处理 |
| 临时改职 | 保留原装备与出生阶段。格挡仍要求实体已有盾牌。指挥官退役或成员转化后恢复原职业 |

All 146 professions are routed, including the dedicated ordinary zombie assault, controller and breacher. Brain walks use cooperative requests, three creeper roles share two movement primitives, decoys handle presentation and retreat, and the shulker anchor uses vanilla shell closure. The skill matrix records server, client and multiplayer acceptance separately.

The ordinary zombie assault requires the axe from its existing profession kit and a hostile target 3 to 7 blocks away with at most 0.75 blocks of height difference. It raises its arms for 12 ticks, follows a checked ground path toward the committed line, and swings once on entering vanilla attack range after at least 1.5 blocks of forward movement. A hit, a miss, incoming damage or an invalid route sends the zombie into 10 ticks of recovery. The 200-tick cooldown persists with the entity. Three GameTests cover the charge, interruption and dodge.

The ordinary zombie controller requires its actual main-hand chain and a grounded enemy 2.5 to 5 blocks away within one block of height difference. It raises its arms for 14 ticks, then swings the chain once along its initial aim. The first block or living hitbox can stop the chain. A valid hit applies 30 ticks of Slowness I and a short horizontal pull when the floor and collision checks pass. The pull accounts for ground friction, momentum along the pull direction and knockback resistance. The action uses the shared target control protection, 10 ticks of recovery and a persisted 200-tick cooldown. The zombie villager retains the original utility pull.

## 溺尸牵制锁线链刺

`minecraft:drowned/control` 由独立 `NativeDrownedControl` Goal 执行，保留职业注册表中的主手链和副手拴绳。起手要求溺尸和合法敌人均全身在已加载水域、目标垂直差不超过 1.5 格、距离 2–7 格，敌对目标没有正在生效的控制保护，并存在经水导航验证的可达路线。Goal 锁定链击起点和目标碰撞箱中心，停下溺尸原生导航，举臂蓄力 16 tick；释放时重新检查水域、路径、阵营、区域、区块和视线，并以真实方块裁剪及实体碰撞确认命中。命中产生链武器近战伤害、50 tick 缓慢 II，并施加共享目标控制保护；不会牵引目标、造成友军伤害或穿墙。受击、离水、目标失效/侧闪、超界和路线失效都会取消；恢复 10 tick，240 tick 冷却持久化到实体 NBT。5 项 NeoForge GameTest 覆盖实际伤害/效果、链与拴绳装备、干燥目标、同种友军、侧闪、蓄力中墙体遮挡、受击、冷却重载及溺尸导航所有权释放。本地与 GitHub Actions #100 全套 89/89 通过，clean build、bootstrap JAR 校验成功；[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47953206260/artifacts/16119189966)、[构建工件](https://github.com/chen209838-prog/thl2026/actions/runs/47953206260/artifacts/16119583754)。静态/策略 CI #223 通过。客户端表现、多人同步及第三方寻路兼容仍待实机验收。

## 溺尸突击潮汐冲锋

`minecraft:drowned/assault` 通过独立 `NativeDrownedAssault` Goal 使用注册表三叉戟执行水下直线突进。目标须为当前合法敌人、全身处于水中、与溺尸高度差不超过 1.5 格且距离 2.5–8 格；开始前使用原生水导航确认路径可达、全程水体及加载区域有效。技能写入 220 tick NBT 冷却并举臂蓄力 12 tick，锁定方向后以真实实体速度推进，只有越过前进距离、处于原版近战范围且视线/阵营/水体条件仍有效才造成一次真实近战伤害。横向闪避、目标失效、出水、路径变化、碰撞或受击会中断并进入 10 tick 恢复；推进最多 18 tick。三项 NeoForge GameTest 覆盖实际位移与伤害、装备/干湿/受击/冷却重载及前摇侧闪。本地与 GitHub Actions #88 的完整 84/84 headless GameTest 均通过，Gradle clean build 和 bootstrap JAR 校验成功；[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47922370512/artifacts/16106690373)、[构建工件](https://github.com/chen209838-prog/thl2026/actions/runs/47922370512/artifacts/16105992880)。客户端动作、多人同步和第三方导航共存仍待验收。

## 溺尸队长潮汐号令

`minecraft:drowned/captain` 通过独立 `NativeDrownedCaptain` 处理 `rally`。队长须持三叉戟、保持有效队长账本并全身处于已加载水域；目标须为当前合法敌人且仍在水中。队员仅从同一溺尸队伍的有效席位账本中选择，需在 8 格内保持水下并通过原生 `WaterBoundPathNavigation` 的可达路径校验。24 tick 三叉戟挥动前摇结束后，重新核验队长、目标及队员水域状态，只对仍可达的队员设置真实目标和 100 tick 指令标记；无路可达、离水、越出范围或受击中断均不发令。冷却为 300 tick，在开始前摇时写入实体 NBT。四项 NeoForge GameTest 覆盖账本、真实目标/命令标记、干燥队长与目标、队员离水、封闭水路不可达、受击中断和冷却重载。本地和 GitHub Actions #75 完整 headless GameTest 81/81 通过，Gradle clean build 与 JAR 校验成功；[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47802854925/artifacts/16050354888)。

## 尸壳队长沙令

`minecraft:husk/captain` 使用独立 `NativeHuskCaptain` 号令，不复用僵尸队长吸收效果。队长必须是持久账本中的有效尸壳队长并持有注册表铁剑；目标须为合法敌对单位，范围不超过 12 格、垂直差不超过 3 格且区域允许。挥剑前摇 20 tick 后，重新核对 8 格内最多四名仍占有有效职业席位的账本队员，为他们设置真实目标并写入 100 tick 指令标记。队员离开范围或账本失效会阻止开始/完成；受击中断动作，260 tick 技能冷却写入实体数据。此技能不产生吸收或额外战利品。三项 NeoForge GameTest 覆盖账本、非登记队员排除、重复施令、前摇、越界取消、受击中断与 NBT 冷却。本地和 GitHub Actions #66 全套 77/77 GameTest 通过，Gradle clean build、JAR 校验成功；[GameTest 日志工件](https://github.com/chen209838-prog/thl2026/actions/runs/47793744042/artifacts/16048143081)。客户端动作、多人与整合包 AI 共存仍待验收。

## 尸壳沙缚扇击

`minecraft:husk/control` retains its configured chain-and-lead kit and `sand_zone` profile but dispatches into an independent profession Goal. A valid target is hostile, visible, in-region, 2–4.5 blocks away and within 1.5 blocks vertically. The husk locks its facing, holds a 16-tick raised-arm windup and then swings a real chain strike through a 104-degree forward arc. Up to three hostile hitboxes can receive vanilla melee damage, 50 ticks of Slowness III and 30 ticks of Blindness; control protection lasts 80 ticks. Allied mobs, bosses, walls, targets outside the strike arc and invalid cast states are excluded. Damage, target loss or motion cancels into 12 ticks of recovery. The 240-tick cooldown is stored in entity NBT. Four server GameTests cover real hit/effects, equipment/faction/boss/height/region/LOS rules, dodge, interruption, target loss and cooldown persistence.

### 攻坚路障配置

普通僵尸「攻坚」需要主手实持可采掘该方块的镐、当前已选中的敌对目标和两者之间的许可路障。目标在 8 格内、脚底高度差至多一格，路障在 2.6 格的挥镐范围内。若原版寻路有可达路线，保留寻路。24 tick 前摇期间挥镐并同步原版方块裂纹，结束时再次检查路径和方块。每次至多清除一个许可方块，成功消耗一点原版耐久。清除动作不为路障生成掉落。成功、取消与受伤中断均进入 12 tick 恢复，实体存档保留 240 tick 的技能冷却。

方块标签 `#tln_combat_ci:breachable_barricades` 默认为空，保留原攻坚移动。需要可拆路障的地图在自己的数据包中添加 `data/tln_combat_ci/tags/block/breachable_barricades.json`，使用 `"replace": false` 并将地图专用路障的注册 ID 加入 `values`。标签作用于此类方块的所有放置位置。配置应使用地图专门设置的消耗性路障类型。`mobGriefing`、NeoForge 保护事件、区域、容器、含流体和采掘等级限制继续生效。

尸壳「沙漠攻坚」使用独立 `NativeHuskBreach` Goal，要求注册表中的主手镐和副手斧、当前敌对目标、有效区域及没有可达绕路。动作原地进行 30 tick 镐斧交替前摇并显示真实裂纹，然后只拆除标签许可的单块方块且不生成掉落；按方块实际采掘工具消耗一次对应耐久。`mobGriefing=false`、区域拒绝、保护事件、目标/方块/装备变化和受击都会阻止或中断破障。恢复 16 tick，实体 NBT 冷却 280 tick。六项 NeoForge GameTest 覆盖真实寻路开口、空标签与 gamerule、保护取消、事件替换、中断/持久冷却以及可达绕路。本地 Java 21 headless 与 GitHub Actions #59 的完整 74/74 GameTest 均通过；该 CI 同时通过 Gradle clean build 和 JAR 校验。

溺尸「深海攻坚」由独立 `NativeDrownedBreach` Goal 执行，使用注册表镐和副手斧，只在水下敌人前方存在地图显式许可的消耗型路障、且水导航没有可达绕路时蓄力。目标可被墙遮住，但必须仍是当前敌对阵营目标；水域、目标、攻击射线、方块、装备、区块、区域和路径在释放时复核。28 tick 前摇会停住溺尸并暂时接管其水中游泳意图；受击、失去水下目标、方块/装备变化和区域规则失败均中止。NeoForge `canEntityGrief` 与 `LivingDestroyBlockEvent` 拒绝时不会拆块或耗损工具；成功最多拆一个方块，不生成掉落，只扣正确工具一次耐久。恢复 14 tick，实体 NBT 冷却 280 tick。默认 `#tln_combat_ci:breachable_barricades` 为空；只在自有数据包中为地图专用路障添加标签。6 项 GameTest 覆盖真实破障及水导航释放、保护事件拒绝、可达绕路、`mobGriefing`/装备/区域/水域规则、目标离水和真实受击中断。Java 21 直接编译与 GitHub Actions NeoForge CI #106 的 Gradle clean build、JAR 校验、完整 95/95 GameTest 均通过；静态 CI #248 通过。详见 [测试记录](../TEST_MATRIX.md)。

| Species | Role | Profile | Status |
|---|---|---|---|
| minecraft:zombie | captain | rally | Scoped command prototype |
| minecraft:zombie | assault | advance | Dedicated axe charge with server GameTest coverage |
| minecraft:zombie | control | pull | Dedicated chain throw with server GameTest coverage |
| minecraft:zombie | guard | shield | Utility prototype |
| minecraft:zombie | breach | breach | Opt-in pickaxe breach with server GameTest coverage |
| minecraft:husk | captain | rally | Scoped command prototype |
| minecraft:husk | assault | dust_advance | `NativeHuskAssault` independently validated 110° axe sweep; CI #43 |
| minecraft:husk | control | sand_zone | `NativeHuskControl` 104° chain sweep; local service GameTests |
| minecraft:husk | guard | shield | `NativeHuskGuard` frontal shield-block parry into registry-sword riposte; CI #48 and server GameTests |
| minecraft:husk | breach | breach | `NativeHuskBreach` two-tool opt-in barrier pry; 6 dedicated server GameTests, local full suite 74/74 |
| minecraft:drowned | captain | rally | Scoped command prototype |
| minecraft:drowned | assault | water_advance | `NativeDrownedAssault` water trident charge; 3 dedicated GameTests, local suite 84/84 |
| minecraft:drowned | control | pull | `NativeDrownedControl` locked chain jab; 5 dedicated GameTests, local suite 89/89 |
| minecraft:drowned | guard | shield | `NativeDrownedShield` underwater stance and shield bash after a melee block. 3 skill GameTests plus formation and interception regressions |
| minecraft:drowned | breach | water_cover | `NativeDrownedBreach` opt-in underwater barrier pry; 6 dedicated GameTests, local suite 95/95 |
| minecraft:zombie_villager | captain | rally | `NativeVillagerCaptain` orders one wounded ledger member to fall back via vanilla navigation. Four service GameTests include curing |
| minecraft:zombie_villager | assault | advance | Land MOVE Goal prototype |
| minecraft:zombie_villager | control | pull | Utility prototype |
| minecraft:zombie_villager | guard | shield | Utility prototype |
| minecraft:zombie_villager | breach | breach | Land MOVE Goal prototype |
| minecraft:skeleton | captain | rally | Scoped command prototype |
| minecraft:skeleton | sniper | retreat | Land MOVE Goal prototype |
| minecraft:skeleton | suppress | cover | Land MOVE Goal prototype |
| minecraft:skeleton | skirmish | flank | Land MOVE Goal prototype |
| minecraft:skeleton | tactical | mark | Scoped command prototype |
| minecraft:stray | captain | rally | Scoped command prototype |
| minecraft:stray | sniper | retreat | Land MOVE Goal prototype |
| minecraft:stray | suppress | frost_zone | Utility prototype |
| minecraft:stray | skirmish | flank | Land MOVE Goal prototype |
| minecraft:stray | tactical | frost_zone | Utility prototype |
| minecraft:bogged | captain | rally | Scoped command prototype |
| minecraft:bogged | sniper | retreat | Land MOVE Goal prototype |
| minecraft:bogged | suppress | poison_zone | Utility prototype |
| minecraft:bogged | skirmish | flank | Land MOVE Goal prototype |
| minecraft:bogged | tactical | poison_zone | Utility prototype |
| minecraft:creeper | charge | native_charge | Species action prototype |
| minecraft:creeper | siege | native_siege | Species action prototype |
| minecraft:creeper | ambush | native_ambush | Species action prototype |
| minecraft:creeper | shock | shock | Utility prototype |
| minecraft:creeper | chain | chain_signal | Scoped command prototype |
| minecraft:creeper | charged | charge_power | Native special action prototype |
| minecraft:spider | chief | rally | Scoped command prototype |
| minecraft:spider | hunter | flank | Land MOVE Goal prototype |
| minecraft:spider | web | web_zone | Utility prototype |
| minecraft:spider | venom | poison_zone | Utility prototype |
| minecraft:spider | mount | mount | Native special action prototype |
| minecraft:cave_spider | chief | rally | Scoped command prototype |
| minecraft:cave_spider | hunter | flank | Land MOVE Goal prototype |
| minecraft:cave_spider | web | web_zone | Utility prototype |
| minecraft:cave_spider | venom | poison_zone | Utility prototype |
| minecraft:cave_spider | mount | mount | Native special action prototype |
| minecraft:witch | medic | medic | Utility prototype |
| minecraft:witch | alchemist | support | Utility prototype |
| minecraft:witch | curse | weakness | Utility prototype |
| minecraft:witch | mist | mist_zone | Utility prototype |
| minecraft:witch | spirit | rally | Scoped command prototype |
| minecraft:enderman | hunter | teleport_flank | Native special action prototype |
| minecraft:enderman | void | void_zone | Utility prototype |
| minecraft:enderman | phantom | decoy | Species action prototype |
| minecraft:enderman | guard | protect | Utility prototype |
| minecraft:enderman | exile | repel | Utility prototype |
| minecraft:pillager | captain | rally | Scoped command prototype |
| minecraft:pillager | marksman | retreat | Land MOVE Goal prototype |
| minecraft:pillager | gunner | cover | Land MOVE Goal prototype |
| minecraft:pillager | demolition | mark | Scoped command prototype |
| minecraft:pillager | scout | flank | Land MOVE Goal prototype |
| minecraft:vindicator | berserker | advance | Land MOVE Goal prototype |
| minecraft:vindicator | heavy | shield | Utility prototype |
| minecraft:vindicator | executioner | flank | Land MOVE Goal prototype |
| minecraft:vindicator | engineer | breach | Land MOVE Goal prototype |
| minecraft:vindicator | guard | shield | Utility prototype |
| minecraft:evoker | summoner | rally | Scoped command prototype |
| minecraft:evoker | earth | fang_zone | Native special action prototype |
| minecraft:evoker | illusion | decoy | Species action prototype |
| minecraft:evoker | seal | web_zone | Utility prototype |
| minecraft:evoker | ward | ward | Utility prototype |
| minecraft:vex | assassin | air_flank | Air MOVE Goal prototype |
| minecraft:vex | guard | protect | Utility prototype |
| minecraft:vex | disrupt | weakness | Utility prototype |
| minecraft:vex | decoy | decoy | Species action prototype |
| minecraft:vex | swarm | air_cover | Air MOVE Goal prototype |
| minecraft:ravager | ram | advance | Land MOVE Goal prototype |
| minecraft:ravager | siege | breach | Land MOVE Goal prototype |
| minecraft:ravager | war | cover | Land MOVE Goal prototype |
| minecraft:ravager | shock | repel | Utility prototype |
| minecraft:ravager | guard | protect | Utility prototype |
| minecraft:piglin | captain | rally | Scoped command prototype |
| minecraft:piglin | assault | advance | Brain walk prototype |
| minecraft:piglin | crossbow | cover | Brain walk prototype |
| minecraft:piglin | heavy | shield | Utility prototype |
| minecraft:piglin | hunter | flank | Brain walk prototype |
| minecraft:piglin_brute | captain | rally | Scoped command prototype |
| minecraft:piglin_brute | berserker | advance | Brain walk prototype |
| minecraft:piglin_brute | guard | shield | Utility prototype |
| minecraft:piglin_brute | breaker | breach | Brain walk prototype |
| minecraft:piglin_brute | executioner | flank | Brain walk prototype |
| minecraft:wither_skeleton | captain | rally | Scoped command prototype |
| minecraft:wither_skeleton | knight | shield | Utility prototype |
| minecraft:wither_skeleton | lancer | pull | Utility prototype |
| minecraft:wither_skeleton | soul | flank | Land MOVE Goal prototype |
| minecraft:wither_skeleton | curse | weakness | Utility prototype |
| minecraft:blaze | captain | rally | Scoped command prototype |
| minecraft:blaze | cannon | air_retreat | Air MOVE Goal prototype |
| minecraft:blaze | barrage | air_cover | Air MOVE Goal prototype |
| minecraft:blaze | burn | fire_zone | Utility prototype |
| minecraft:blaze | shield | protect | Utility prototype |
| minecraft:ghast | bombard | air_cover | Air MOVE Goal prototype |
| minecraft:ghast | sniper | air_retreat | Air MOVE Goal prototype |
| minecraft:ghast | wander | air_flank | Air MOVE Goal prototype |
| minecraft:ghast | blockade | fire_zone | Utility prototype |
| minecraft:ghast | counter | air_retreat | Air MOVE Goal prototype |
| minecraft:hoglin | chief | rally | Scoped command prototype |
| minecraft:hoglin | ram | advance | Brain walk prototype |
| minecraft:hoglin | rage | flank | Brain walk prototype |
| minecraft:hoglin | brood | protect | Utility prototype |
| minecraft:hoglin | ambush | flank | Brain walk prototype |
| minecraft:magma_cube | jump | advance | Species action prototype |
| minecraft:magma_cube | lava | flank | Species action prototype |
| minecraft:magma_cube | surround | repel | Utility prototype |
| minecraft:magma_cube | burn | fire_zone | Utility prototype |
| minecraft:magma_cube | shock | repel | Utility prototype |
| minecraft:zoglin | chief | rally | Scoped command prototype |
| minecraft:zoglin | breaker | advance | Brain walk prototype |
| minecraft:zoglin | rage | flank | Brain walk prototype |
| minecraft:zoglin | shock | repel | Utility prototype |
| minecraft:zoglin | hunter | flank | Brain walk prototype |
| minecraft:zombified_piglin | captain | rally | Scoped command prototype |
| minecraft:zombified_piglin | revenge | flank | Land MOVE Goal prototype |
| minecraft:zombified_piglin | blood | advance | Land MOVE Goal prototype |
| minecraft:zombified_piglin | guard | shield | Utility prototype |
| minecraft:zombified_piglin | hunter | flank | Land MOVE Goal prototype |
| minecraft:guardian | captain | rally | Scoped command prototype |
| minecraft:guardian | sniper | water_retreat | Water MOVE Goal prototype |
| minecraft:guardian | suppress | water_cover | Water MOVE Goal prototype |
| minecraft:guardian | spike | protect | Utility prototype |
| minecraft:guardian | hunter | water_flank | Water MOVE Goal prototype |
| minecraft:shulker | captain | rally | Scoped command prototype |
| minecraft:shulker | tracker | mark | Scoped command prototype |
| minecraft:shulker | blockade | void_zone | Utility prototype |
| minecraft:shulker | defender | protect | Utility prototype |
| minecraft:shulker | shift | native_anchor | Species action prototype |
| minecraft:breeze | captain | rally | Scoped command prototype |
| minecraft:breeze | rush | advance | Brain walk prototype |
| minecraft:breeze | wind | repel | Utility prototype |
| minecraft:breeze | guard | protect | Utility prototype |
| minecraft:breeze | shock | void_zone | Utility prototype |

## 尸壳盾卫格挡反击

`minecraft:husk/guard` keeps the registry sword-and-shield kit and `shield` role profile but uses an independent profession Goal. A visible hostile target must be within 6 blocks and the allowed vertical band. The husk locks onto that threat, raises its real off-hand shield for the vanilla five-tick raise time, and accepts a NeoForge shield-block event only when the block is frontal and belongs to that threat. Three ticks later it swings the registry sword for one real vanilla melee counterattack if the target remains hostile, visible, in-region and within 3.25 blocks. Rear damage interrupts the stance and cannot trigger a riposte; allied undead, bosses, missing equipment and invalid targets are rejected. Cooldown is persisted at cast start and recovery lasts 12 ticks. Four server GameTests cover actual shield blocking and sword damage, faction/equipment/boss/region/height rules, rear-hit interruption, target loss, recovery and cooldown. CI #48 passed Gradle clean build, JAR validation and all 68 GameTests.

## 普通僵尸护卫盾牌

`minecraft:zombie/guard` 使用单独的服务端 Goal。只有装备真实副手盾、当前目标为合法敌对实体且双方位于允许区域时才启动；仇恨目标保持在 8 格内、高度差不超过 2 格。技能先按原版 5 tick 举盾时间朝向威胁，再保持 18 tick 的格挡窗口。实际正面、背面和可格挡伤害由原版 `LivingEntity.isDamageSourceBlocked` 判定。真正造成伤害的命中会经 NeoForge `LivingDamageEvent.Post` 中断技能并放下盾牌。每次施放写入 140 tick 冷却，之后有 10 tick 恢复。双近卫同用实际盾牌及相同职业路由。

## 普通僵尸队长号令

`minecraft:zombie/captain` 使用原生施法队列维护其 16 tick 挥剑前摇，实际技能冷却为 240 tick。队长必须仍处于活动状态、持有剑、当前有合法敌对目标并拥有非退休的持久小队账本。施放范围内至少有一名仍被账本占有席位、状态中记录了该队长 UUID 且同阵营的实际队员。前摇完成时再次核对条件，为队长及至多 4 名登记队员施加 80 tick 原版吸收效果，并保留既有 `rally` 仇恨目标标记。队友技能不再使用目标身份来推断队伍归属，也不改变实体 UUID、职业和装备。

## 尸壳沙漠突击

`minecraft:husk/assault` 的 `dust_advance` 路由优先进入独立原生职业 Goal，不再退回共享地面 MOVE 路线。尸壳须持有注册表斧头、站在可行动地面并拥有 2–5 格内合法敌对目标；锁定目标方向后原地举臂 14 tick，再挥斧扫过 110 度前向扇面。服务端按真实实体碰撞、目标阵营、视线、Y 轴带和区域许可决定命中，单次最多伤害两名敌人。受击、失去目标、移动或职业失效会中断，命中或中断都保留 220 tick 持久冷却和 10 tick 恢复。GameTest 覆盖实伤、前摇、侧闪、墙体、同阵营、错误装备、失高、区域限制、受击中断、目标丢失和 NBT 冷却。
