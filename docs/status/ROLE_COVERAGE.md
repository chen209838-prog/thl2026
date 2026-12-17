# 职业覆盖清单
每条职业均有行为配置，但状态仅表示源码原型/已关闭/未实现，均未实机验证。默认关闭的试验不计完成。

| 生物ID | 职业 | 行为配置 | 默认专属行为状态 |
|---|---|---|---|
| minecraft:zombie | 队长 | `rally` | 独立号令：舰长专属集结（16 格 / 80t）——原生订单键承载，不写伤害，未实机 |
| minecraft:zombie | 突击 | `advance` | 独立直冲：`advance` 直冲入近战距离——直冲距离按物种区分（僵尸 3.0 格）；原生近战/伤害权威，未实机 |
| minecraft:zombie | 牵制 | `pull` | 独立控制：僵尸专属牵制——原生缓慢 40t + 向施法者击退 0.34，仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:zombie | 护卫 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:zombie | 攻坚 | `breach` | 独立突进：`breach` 突进线——突进距离按物种区分（僵尸 5.0 格）；原生近战/伤害权威，未实机 |
| minecraft:husk | 沙漠队长 | `rally` | 独立号令：舰长专属集结（15 格 / 82t）——原生订单键承载，不写伤害，未实机 |
| minecraft:husk | 沙漠突击 | `dust_advance` | 独立扬尘：`dust_advance` 旋绕扬尘接近线（前 3 侧 2），修复此前与 `advance` 几何重复；原生近战/伤害权威，未实机 |
| minecraft:husk | 沙漠牵制 | `sand_zone` | 独立区域：`sand_zone` 映射原生失明，原生定时效果承载，未实机 |
| minecraft:husk | 沙漠护卫 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:husk | 沙漠攻坚 | `breach` | 独立突进：`breach` 突进线——突进距离按物种区分（尸壳 4.5 格）；原生近战/伤害权威，未实机 |
| minecraft:drowned | 深海队长 | `rally` | 独立号令：舰长专属集结（14 格 / 84t）——原生订单键承载，不写伤害，未实机 |
| minecraft:drowned | 深海突击 | `water_advance` | 独立水上突进：突进最远（前向×2），走原生游泳控制，未实机 |
| minecraft:drowned | 深海牵制 | `pull` | 独立控制：溺尸专属牵制——原生缓慢 46t + 向施法者击退 0.42（最久最强），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:drowned | 深海护卫 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:drowned | 深海攻坚 | `water_cover` | 独立水上掩体：紧凑侧移（基础侧移），走原生游泳控制，未实机 |
| minecraft:zombie_villager | 队长 | `rally` | 独立号令：舰长专属集结（15 格 / 78t）——原生订单键承载，不写伤害，未实机 |
| minecraft:zombie_villager | 突击 | `advance` | 独立直冲：`advance` 直冲入近战距离——直冲距离按物种区分（僵尸村民 2.5 格）；原生近战/伤害权威，未实机 |
| minecraft:zombie_villager | 牵制 | `pull` | 独立控制：僵尸村民专属牵制——原生缓慢 34t + 向施法者击退 0.30（最短最弱），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:zombie_villager | 护卫 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:zombie_villager | 攻坚 | `breach` | 独立突进：`breach` 突进线——突进距离按物种区分（僵尸村民 3.5 格）；原生近战/伤害权威，未实机 |
| minecraft:skeleton | 队长 | `rally` | 独立号令：舰长专属集结（18 格 / 76t）——原生订单键承载，不写伤害，未实机 |
| minecraft:skeleton | 狙击 | `retreat` | 独立撤离：沿射击线直退 4 格；原生弓矢/伤害权威，未实机 |
| minecraft:skeleton | 压制 | `cover` | 独立掩护：侧移 3 格入掩体；原生弓矢/伤害权威，未实机 |
| minecraft:skeleton | 游击 | `flank` | 独立游击：迂回侧翼（前 2 侧 3）；原生弓矢/伤害权威，未实机 |
| minecraft:skeleton | 战术 | `mark` | 独立号令：聚焦标记（12 格 / 100t，中线）——原生订单键承载，不写伤害，未实机 |
| minecraft:stray | 寒霜队长 | `rally` | 独立号令：舰长专属集结（20 格 / 74t）——原生订单键承载，不写伤害，未实机 |
| minecraft:stray | 寒霜狙击 | `retreat` | 独立撤离：沿射击线直退 6 格（远距风筝）；原生弓矢/伤害权威，未实机 |
| minecraft:stray | 寒霜压制 | `frost_zone` | 独立区域：`frost_zone` 映射原生缓慢（本角色脉冲 30t），原生定时效果承载，未实机 |
| minecraft:stray | 寒霜游击 | `flank` | 独立游击：宽幅迂回侧翼（前 2 侧 4）；原生弓矢/伤害权威，未实机 |
| minecraft:stray | 寒霜战术 | `frost_zone` | 独立区域：`frost_zone` 映射原生缓慢（本角色脉冲 44t），原生定时效果承载，未实机 |
| minecraft:bogged | 腐毒队长 | `rally` | 独立号令：舰长专属集结（13 格 / 86t）——原生订单键承载，不写伤害，未实机 |
| minecraft:bogged | 腐毒狙击 | `retreat` | 独立撤离：沿射击线直退 2 格（贴身压制）；原生弓矢/伤害权威，未实机 |
| minecraft:bogged | 腐毒压制 | `poison_zone` | 独立区域：`poison_zone` 映射原生中毒（本角色脉冲 36t），原生定时效果承载，未实机 |
| minecraft:bogged | 腐毒游击 | `flank` | 独立游击：紧密迂回侧翼（前 2 侧 2）；原生弓矢/伤害权威，未实机 |
| minecraft:bogged | 腐毒战术 | `poison_zone` | 独立区域：`poison_zone` 映射原生中毒（本角色脉冲 24t），原生定时效果承载，未实机 |
| minecraft:creeper | 冲锋 | `native_charge` | 独立冲锋：`advance` 几何贴身直冲，不改原生引信；原生爆炸权威，未实机 |
| minecraft:creeper | 攻城 | `native_siege` | 独立攻城：`breach` 5 格突进并在接近前抑制引信；原生爆炸权威，未实机 |
| minecraft:creeper | 伏击 | `native_ambush` | 独立伏击：`flank` 绕后侧翼并延迟引信；原生爆炸权威，未实机 |
| minecraft:creeper | 震荡 | `shock` | 独立控制：`shock` 短促重击——原生缓慢 20t + 远离击退 0.85（最强）；另有爆炸地形保护，仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:creeper | 连锁 | `chain_signal` | 独立号令：最紧最长协同（8 格 / 120t）——原生订单键承载、非自动连锁引爆，未实机 |
| minecraft:creeper | 充能 | `charge_power` | 独立充能：进入 5 格自充能并以原生 `setSwellDir(1)` 自武装引信（与攻城/伏击抑制相反）；`Charge(powered, armRange)` 纯映射 + `commit` 纯距离形态，仅驱动原生 powered 与 swell 方向、不写伤害，未实机 |
| minecraft:spider | 首领 | `rally` | 独立号令：舰长专属集结（12 格 / 88t）——原生订单键承载，不写伤害，未实机 |
| minecraft:spider | 猎杀 | `flank` | 独立侧翼：`flank` 宽幅结网包抄（前 2 侧 3）；原生近战/毒液权威，未实机 |
| minecraft:spider | 织网 | `web_zone` | 独立区域：`web_zone` 映射原生挖掘疲劳（本物种脉冲 30t），原生定时效果承载，未实机 |
| minecraft:spider | 剧毒 | `poison_zone` | 独立区域：`poison_zone` 映射原生中毒（本物种脉冲 36t），原生定时效果承载，未实机 |
| minecraft:spider | 寄生 | `mount` | 独立骑乘：大蜘蛛专属抓取半径（3.0 格），仅走原生 `startRiding`、不生成额外坐骑，未实机 |
| minecraft:cave_spider | 首领 | `rally` | 独立号令：舰长专属集结（11 格 / 90t）——原生订单键承载，不写伤害，未实机 |
| minecraft:cave_spider | 猎杀 | `flank` | 独立侧翼：`flank` 紧贴突进（前 3 侧 1）；原生近战/毒液权威，未实机 |
| minecraft:cave_spider | 织网 | `web_zone` | 独立区域：`web_zone` 映射原生挖掘疲劳（本物种脉冲 22t），原生定时效果承载，未实机 |
| minecraft:cave_spider | 剧毒 | `poison_zone` | 独立区域：`poison_zone` 映射原生中毒（本物种脉冲 24t），原生定时效果承载，未实机 |
| minecraft:cave_spider | 寄生 | `mount` | 独立骑乘：洞穴蜘蛛专属抓取半径（2.0 格，贴身），仅走原生 `startRiding`、不生成额外坐骑，未实机 |
| minecraft:witch | 医疗 | `medic` | 独立支援：`medic` 回血（无定时效果），仅写原生回血，未实机 |
| minecraft:witch | 炼金 | `support` | 独立支援：`support` 原生抗火（100t / 0 级），仅写原生定时状态效果，未实机 |
| minecraft:witch | 诅咒 | `weakness` | 独立诅咒：`weakness` 长虚弱——原生虚弱 60t，仅写原生定时状态效果、不写伤害，未实机 |
| minecraft:witch | 毒雾 | `mist_zone` | 独立区域：`mist_zone` 映射原生虚弱，原生定时效果承载，未实机 |
| minecraft:witch | 唤灵 | `rally` | 独立号令：舰长专属集结（17 格 / 72t）——原生订单键承载，不写伤害，未实机 |
| minecraft:enderman | 追猎 | `teleport_flank` | 独立闪现：追猎横切更宽并略前压（flank 5/back 1）的专属猎物相对侧翼线，与幻影不再共用同一落点；仅改目标落点、原生 `randomTeleport` 权威，未实机 |
| minecraft:enderman | 虚空 | `void_zone` | 独立区域：`void_zone` 映射原生漂浮（离地，本物种脉冲 34t），原生定时效果承载，未实机 |
| minecraft:enderman | 幻影 | `decoy` | 独立幻影：侧翼闪现分身（2 个上限、80t）；撤离闪现贴身后侧翼（flank 2/back −2），与追猎几何区分；末影人瞬移权威，未实机 |
| minecraft:enderman | 守卫 | `protect` | 独立钉身：末影人专属钉身（缓慢 64t + 远离击退 0.28），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:enderman | 放逐 | `repel` | 独立控制：末影人专属推离——原生缓慢 34t + 远离击退 0.52（最猛），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:pillager | 指挥官 | `rally` | 独立号令：舰长专属集结（19 格 / 70t）——原生订单键承载，不写伤害，未实机 |
| minecraft:pillager | 神射手 | `retreat` | 独立撤离：`retreat` 沿射击线直退并握持原生弩装填；原生箭矢/伤害权威，未实机 |
| minecraft:pillager | 火力手 | `cover` | 独立掩体：`cover` 侧移入掩体，装填节奏交原生；原生箭矢/伤害权威，未实机 |
| minecraft:pillager | 爆破手 | `mark` | 独立号令：聚焦标记（14 格 / 96t，最宽最短）——原生订单键承载，不写伤害，未实机 |
| minecraft:pillager | 侦察兵 | `flank` | 独立侧翼：`flank` 迂回侧翼并握持原生弩装填；原生箭矢/伤害权威，未实机 |
| minecraft:vindicator | 狂战士 | `advance` | 独立直冲：`advance` 直冲入近战距离——直冲距离按物种区分（卫道士 2.0 格）；原生近战权威，未实机 |
| minecraft:vindicator | 重装兵 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），本角色 30t，不写伤害，未实机 |
| minecraft:vindicator | 处决者 | `flank` | 独立侧翼：`flank` 迂回至侧方处决格；原生近战权威，未实机 |
| minecraft:vindicator | 工程兵 | `breach` | 独立破阵：`breach` 冲刺至目标的超长接近线——突进距离按物种区分（卫道士 4.0 格）；不新增破障，未实机 |
| minecraft:vindicator | 禁卫兵 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），本角色 22t，不写伤害，未实机 |
| minecraft:evoker | 召唤师 | `rally` | 独立号令：舰长专属集结（22 格 / 68t）——原生订单键承载，不写伤害，未实机 |
| minecraft:evoker | 地术师 | `fang_zone` | 独立地术：完整原生尖牙环（8 向、半径 1.5、朝向环心，逐点区域/地面校验、复用原生 `EvokerFangs`），替代此前受检 ≤3 尖牙线原型，未实机 |
| minecraft:evoker | 幻术师 | `decoy` | 独立幻象：前方扇形分身、寿命最长（140t）、向后撤离；唤魔者权威，未实机 |
| minecraft:evoker | 封印师 | `web_zone` | 独立区域：`web_zone` 映射原生挖掘疲劳（本物种脉冲 40t），原生定时效果承载，未实机 |
| minecraft:evoker | 守护法师 | `ward` | 独立支援：`ward` 原生吸收，更强更久（120t / 1 级），仅写原生定时状态效果，未实机 |
| minecraft:vex | 刺杀 | `air_flank` | 独立空中侧翼：中距侧翼（前向×2、侧移×1.5），走原生飞行控制，未实机 |
| minecraft:vex | 护卫 | `protect` | 独立钉身：恼鬼专属钉身（缓慢 58t + 远离击退 0.26，最短最轻），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:vex | 干扰 | `weakness` | 独立诅咒：`weakness` 短干扰——原生虚弱 30t，仅写原生定时状态效果、不写伤害，未实机 |
| minecraft:vex | 诱饵 | `decoy` | 独立诱饵：上空散布分身（60t）、空中撤离；恼鬼权威，未实机 |
| minecraft:vex | 集群 | `air_cover` | 独立空中掩体：中距侧移（侧移×1.5），走原生飞行控制，未实机 |
| minecraft:ravager | 冲撞 | `advance` | 独立冲撞：直冲目标的专属接近线（劫掠兽 4.0 格，按物种区分），经原生 MOVE Goal 受检寻路；属性不变，未实机 |
| minecraft:ravager | 攻城 | `breach` | 独立攻城：最长破障接近线（劫掠兽 5.5 格，按物种区分），经原生 MOVE Goal 受检寻路；不新增破障，未实机 |
| minecraft:ravager | 战争 | `cover` | 独立战争：短距压制接近线（`fx*1`），经原生 MOVE Goal 受检寻路；属性不变，未实机 |
| minecraft:ravager | 震荡 | `repel` | 独立震荡：原地触发原生 `handleEntityEvent((byte)39)` 咆哮蓄力，强击退与近身爆发出原生 `aiStep` 负责；未实机 |
| minecraft:ravager | 护卫 | `protect` | 独立护卫：绕至受护友军侧翼的专属接近线（`flank`），经原生 MOVE Goal 受检寻路；属性不变，未实机 |
| minecraft:piglin | 队长 | `rally` | 独立号令：舰长专属集结（16 格 / 79t）——原生订单键承载，不写伤害，未实机 |
| minecraft:piglin | 突击 | `advance` | 独立直冲：按猪灵触及距离直冲（reach 3.5）；走 `WALK_TARGET` 记忆，原生近战权威，未实机 |
| minecraft:piglin | 弩手 | `cover` | 独立掩体：按猪灵触及距离侧移掩护（侧 3.5）；原生弩权威，未实机 |
| minecraft:piglin | 重装 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:piglin | 猎手 | `flank` | 独立侧翼：按猪灵触及距离侧翼包抄（前 2 侧 3.5）；原生近战/弩权威，未实机 |
| minecraft:piglin_brute | 战争统领 | `rally` | 独立号令：舰长专属集结（18 格 / 77t）——原生订单键承载，不写伤害，未实机 |
| minecraft:piglin_brute | 狂战士 | `advance` | 独立直冲：按蛮兵触及距离直冲（reach 5，更重）；原生近战权威，未实机 |
| minecraft:piglin_brute | 禁卫 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:piglin_brute | 破阵者 | `breach` | 独立破阵：按蛮兵触及距离直冲（reach+2=7，长于其突击线）；原生近战权威，未实机 |
| minecraft:piglin_brute | 处决者 | `flank` | 独立侧翼：按蛮兵触及距离侧翼包抄（前 2 侧 5）；原生近战权威，未实机 |
| minecraft:wither_skeleton | 凋零队长 | `rally` | 独立号令：舰长专属集结（20 格 / 75t）——原生订单键承载，不写伤害，未实机 |
| minecraft:wither_skeleton | 死亡骑士 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:wither_skeleton | 死亡枪兵 | `pull` | 独立控制：凋灵骷髅专属牵制——原生缓慢 44t + 向施法者击退 0.38（中距拉拽），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:wither_skeleton | 灵魂剑士 | `flank` | 独立侧翼：更长更宽的斜切接近线（前 3 侧 4），与通用 `flank` 区分；原生近战权威，未实机 |
| minecraft:wither_skeleton | 诅咒剑士 | `weakness` | 独立诅咒：`weakness` 凋零诅咒——原生凋零效果 60t，仅写原生定时状态效果、不写伤害，未实机 |
| minecraft:blaze | 烈焰统领 | `rally` | 独立号令：舰长专属集结（14 格 / 83t）——原生订单键承载，不写伤害，未实机 |
| minecraft:blaze | 烈焰炮手 | `air_retreat` | 独立空中后撤：陡直后撤（前向×1.5），走原生飞行控制，未实机 |
| minecraft:blaze | 弹幕使者 | `air_cover` | 独立空中掩体：最紧侧移（侧移×0.5），走原生飞行控制，未实机 |
| minecraft:blaze | 焚烧使者 | `fire_zone` | 独立区域：`fire_zone` 施加火刻而非状态效果，不占用 holder（本物种脉冲 36t），未实机 |
| minecraft:blaze | 炎盾守卫 | `protect` | 独立钉身：烈焰人专属钉身（缓慢 62t + 远离击退 0.30），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:ghast | 轰炸 | `air_cover` | 独立空中掩体：最宽侧移（侧移×2.5），走原生飞行控制，未实机 |
| minecraft:ghast | 狙击 | `air_retreat` | 独立空中后撤：狙击本角色后撤最远（前向×2.5），走原生飞行控制，未实机 |
| minecraft:ghast | 游荡 | `air_flank` | 独立空中侧翼：最宽侧翼（前向×2、侧移×2.5），走原生飞行控制，未实机 |
| minecraft:ghast | 封锁 | `fire_zone` | 独立区域：`fire_zone` 施加火刻而非状态效果，不占用 holder（本物种脉冲 44t），未实机 |
| minecraft:ghast | 反击 | `air_retreat` | 独立空中后撤：反击本角色后撤更短（前向×1.25，转身前贴身），走原生飞行控制，未实机 |
| minecraft:hoglin | 首领 | `rally` | 独立号令：舰长专属集结（21 格 / 73t）——原生订单键承载，不写伤害，未实机 |
| minecraft:hoglin | 冲撞 | `advance` | 独立直冲：按疣猪兽触及距离直冲（reach 6.5）；走 `WALK_TARGET` 记忆，原生近战权威，未实机 |
| minecraft:hoglin | 狂暴 | `flank` | 独立侧翼：按疣猪兽触及距离侧翼包抄（前 2 侧 6.5）；原生近战权威，未实机 |
| minecraft:hoglin | 护幼 | `protect` | 独立钉身：疣猪兽专属钉身（缓慢 70t + 远离击退 0.34，最重），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:hoglin | 伏击 | `ambush_flank` | 独立伏击：按疣猪兽触及距离更紧贴近切（前 1 侧 8.5）；原生近战权威，未实机 |
| minecraft:magma_cube | 跃袭 | `advance` | 独立跃袭：直冲目标的专属弹跳几何，受检 hop 仍走原生移动/跳跃控制；速度与跳跃属性不变，未实机 |
| minecraft:magma_cube | 熔岩 | `flank` | 独立熔岩：侧翼落点的专属弹跳几何，受检 hop 仍走原生移动/跳跃控制；速度与跳跃属性不变，未实机 |
| minecraft:magma_cube | 围堵 | `repel` | 独立控制：岩浆怪专属推离——原生缓慢 30t + 远离击退 0.48（本角色围堵更久更轻），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:magma_cube | 灼烧 | `fire_zone` | 独立区域：`fire_zone` 施加火刻而非状态效果，不占用 holder（本物种脉冲 24t），未实机 |
| minecraft:magma_cube | 震荡 | `repel` | 独立控制：岩浆怪专属推离——原生缓慢 24t + 远离击退 0.66（本角色震荡更短更硬），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:zoglin | 亡兽首领 | `rally` | 独立号令：舰长专属集结（23 格 / 71t）——原生订单键承载，不写伤害，未实机 |
| minecraft:zoglin | 破阵 | `advance` | 独立直冲：按僵尸疣猪兽触及距离直冲（reach 8，最远）；走 `WALK_TARGET` 记忆，原生近战权威，未实机 |
| minecraft:zoglin | 狂乱 | `flank` | 独立侧翼：按僵尸疣猪兽触及距离侧翼包抄（前 2 侧 8）；原生近战权威，未实机 |
| minecraft:zoglin | 震荡 | `repel` | 独立控制：僵尸疣猪兽专属推离——原生缓慢 30t + 远离击退 0.72（最重），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:zoglin | 猎杀 | `hunter_flank` | 独立猎杀：按僵尸疣猪兽触及距离更长更宽横扫（前 3 侧 7）；原生近战权威，未实机 |
| minecraft:zombified_piglin | 亡灵队长 | `rally` | 独立号令：舰长专属集结（16 格 / 81t）——原生订单键承载，不写伤害，未实机 |
| minecraft:zombified_piglin | 复仇者 | `flank` | 独立侧翼：`flank` 宽幅侧翼包抄（前 1 侧 4）；原生近战/伤害权威，未实机 |
| minecraft:zombified_piglin | 血刃战士 | `advance` | 独立直冲：`advance` 直冲入近战距离——直冲距离按物种区分（僵尸猪灵 3.5 格）；原生近战/伤害权威，未实机 |
| minecraft:zombified_piglin | 不死禁卫 | `shield` | 独立格挡：举盾格挡——原生副手用盾、各物种自助衡时长（18–34t），不写伤害，未实机 |
| minecraft:zombified_piglin | 灵魂猎手 | `hunter_flank` | 独立猎杀：`hunter_flank` 更长更宽横扫（前 3 侧 2）；原生近战/伤害权威，未实机 |
| minecraft:guardian | 队长 | `rally` | 独立号令：舰长专属集结（17 格 / 85t）——原生订单键承载，不写伤害，未实机 |
| minecraft:guardian | 狙击 | `water_retreat` | 独立水中后撤：后撤最远（前向×2），走原生游泳控制，未实机 |
| minecraft:guardian | 压制 | `water_cover` | 独立水中掩体：最深侧移（侧移×2），走原生游泳控制，未实机 |
| minecraft:guardian | 棘刺 | `protect` | 独立钉身：守卫者专属钉身（缓慢 56t + 远离击退 0.32），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:guardian | 巡猎 | `water_flank` | 独立水中侧翼：最宽侧翼（前向×2、侧移×2），走原生游泳控制，未实机 |
| minecraft:shulker | 虚空队长 | `rally` | 独立号令：舰长专属集结（19 格 / 69t）——原生订单键承载，不写伤害，未实机 |
| minecraft:shulker | 追踪者 | `mark` | 独立号令：聚焦标记（10 格 / 104t，最紧最长）——原生订单键承载，不写伤害，未实机 |
| minecraft:shulker | 封锁者 | `void_zone` | 独立区域：`void_zone` 映射原生漂浮（离地，本物种脉冲 44t），原生定时效果承载，未实机 |
| minecraft:shulker | 守城者 | `protect` | 独立钉身：潜影贝专属钉身（缓慢 72t + 远离击退 0.24，最久最轻），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:shulker | 幻位者 | `native_anchor` | 独立锚点：主动选取猎物两翼候选面，复用原生附着探测与瞬移事件；潜影贝权威，未实机 |
| minecraft:breeze | 风暴队长 | `rally` | 独立号令：舰长专属集结（13 格 / 87t）——原生订单键承载，不写伤害，未实机 |
| minecraft:breeze | 疾风突袭者 | `advance` | 独立直冲：按旋风人触及距离短促疾风（reach 2）；走 `WALK_TARGET` 记忆，原生权威，未实机 |
| minecraft:breeze | 气流控制者 | `repel` | 独立控制：旋风人专属推离——原生缓慢 38t + 远离击退 0.40（最轻最久），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:breeze | 逆风守卫 | `protect` | 独立钉身：旋风人专属钉身（缓慢 60t + 远离击退 0.36，击退最重），仅用原生缓慢+击退、不写伤害，未实机 |
| minecraft:breeze | 震荡使者 | `void_zone` | 独立区域：`void_zone` 映射原生漂浮（离地，本物种脉冲 26t），原生定时效果承载，未实机 |
