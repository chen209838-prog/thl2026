# 职业覆盖清单
本表按职业列出实际服务端行为和验收状态。服务端 GameTest 通过不代表客户端、多人或整合包实机验收通过；默认关闭的试验不计完成。

| 生物ID | 职业 | 行为配置 | 默认专属行为状态 |
|---|---|---|---|
| minecraft:zombie | 队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:zombie | 突击 | `advance` | 通用技能原型；非完整职业技能 |
| minecraft:zombie | 牵制 | `pull` | 通用技能原型；非完整职业技能 |
| minecraft:zombie | 护卫 | `shield` | 已有盾牌格挡原型 |
| minecraft:zombie | 攻坚 | `breach` | 原生/既有行为；不新增破障 |
| minecraft:husk | 沙漠队长 | `rally` | `NativeHuskCaptain` 账本约束持剑号令；3 项服务端专项、CI #66 全套 77/77 通过 |
| minecraft:husk | 沙漠突击 | `dust_advance` | `NativeHuskAssault` 独立 110° 斧扫；服务端 GameTest/CI #43 通过 |
| minecraft:husk | 沙漠牵制 | `sand_zone` | `NativeHuskControl` 链缚扇击；本地与 CI #46 全套 64 项服务端 GameTest 通过 |
| minecraft:husk | 沙漠护卫 | `shield` | `NativeHuskGuard` 盾牌格挡后铁剑反击；本地与 CI #48 全套 68 项服务端 GameTest 通过 |
| minecraft:husk | 沙漠攻坚 | `breach` | `NativeHuskBreach` 镐斧交替破障；CI #59 全套 74 项服务端 GameTest 通过 |
| minecraft:drowned | 深海队长 | `rally` | `NativeDrownedCaptain` 水下三叉戟号令；4 项服务端专项、CI #75 全套 81/81 通过 |
| minecraft:drowned | 深海突击 | `water_advance` | `NativeDrownedAssault` 水下三叉戟真实冲锋；3 项专项 GameTest，本地及 CI #88 全套 84/84 通过 |
| minecraft:drowned | 深海牵制 | `pull` | `NativeDrownedControl` 链＋拴绳水下锁线刺击；5 项专项 GameTest，本地及 CI #100 全套 89/89 通过 |
| minecraft:drowned | 深海护卫 | `shield` | `NativeDrownedShield` 水下举盾和真实格挡后盾击推离。3 项技能专项及原有阵型、拦截回归 |
| minecraft:drowned | 深海攻坚 | `water_cover` | `NativeDrownedBreach` 水下地图路障破障；6 项专项 GameTest，NeoForge CI #106 全套 95/95 通过 |
| minecraft:zombie_villager | 队长 | `rally` | 持剑号令伤势最重的登记非护卫队员撤回队长身后。4 项专项覆盖寻路、区域与席位、受击和治愈 |
| minecraft:zombie_villager | 突击 | `advance` | 通用技能原型；非完整职业技能 |
| minecraft:zombie_villager | 牵制 | `pull` | 通用技能原型；非完整职业技能 |
| minecraft:zombie_villager | 护卫 | `shield` | 已有盾牌格挡原型 |
| minecraft:zombie_villager | 攻坚 | `breach` | 原生/既有行为；不新增破障 |
| minecraft:skeleton | 队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:skeleton | 狙击 | `retreat` | 通用技能原型；非完整职业技能 |
| minecraft:skeleton | 压制 | `cover` | 通用技能原型；非完整职业技能 |
| minecraft:skeleton | 游击 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:skeleton | 战术 | `mark` | 通用技能原型；非完整职业技能 |
| minecraft:stray | 寒霜队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:stray | 寒霜狙击 | `retreat` | 通用技能原型；非完整职业技能 |
| minecraft:stray | 寒霜压制 | `frost_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:stray | 寒霜游击 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:stray | 寒霜战术 | `frost_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:bogged | 腐毒队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:bogged | 腐毒狙击 | `retreat` | 通用技能原型；非完整职业技能 |
| minecraft:bogged | 腐毒压制 | `poison_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:bogged | 腐毒游击 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:bogged | 腐毒战术 | `poison_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:creeper | 冲锋 | `native_charge` | 既有冲锋 |
| minecraft:creeper | 攻城 | `native_siege` | 原生爆炸；未实现攻城选择 |
| minecraft:creeper | 伏击 | `native_ambush` | 未实现伏击专属 |
| minecraft:creeper | 震荡 | `shock` | 爆炸地形保护与控制原型 |
| minecraft:creeper | 连锁 | `chain_signal` | 协同信号原型，非自动连锁引爆 |
| minecraft:creeper | 充能 | `charge_power` | 原生充能状态原型 |
| minecraft:spider | 首领 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:spider | 猎杀 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:spider | 织网 | `web_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:spider | 剧毒 | `poison_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:spider | 寄生 | `mount` | 可选移动/骑乘原型，默认关闭 |
| minecraft:cave_spider | 首领 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:cave_spider | 猎杀 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:cave_spider | 织网 | `web_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:cave_spider | 剧毒 | `poison_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:cave_spider | 寄生 | `mount` | 可选移动/骑乘原型，默认关闭 |
| minecraft:witch | 医疗 | `medic` | 支援效果原型，非完整药水/法术 |
| minecraft:witch | 炼金 | `support` | 支援效果原型，非完整药水/法术 |
| minecraft:witch | 诅咒 | `weakness` | 通用技能原型；非完整职业技能 |
| minecraft:witch | 毒雾 | `mist_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:witch | 唤灵 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:enderman | 追猎 | `teleport_flank` | 可选移动/骑乘原型，默认关闭 |
| minecraft:enderman | 虚空 | `void_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:enderman | 幻影 | `decoy` | 幻象未实现 |
| minecraft:enderman | 守卫 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:enderman | 放逐 | `repel` | 通用技能原型；非完整职业技能 |
| minecraft:pillager | 指挥官 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:pillager | 神射手 | `retreat` | 通用技能原型；非完整职业技能 |
| minecraft:pillager | 火力手 | `cover` | 通用技能原型；非完整职业技能 |
| minecraft:pillager | 爆破手 | `mark` | 通用技能原型；非完整职业技能 |
| minecraft:pillager | 侦察兵 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:vindicator | 狂战士 | `advance` | 通用技能原型；非完整职业技能 |
| minecraft:vindicator | 重装兵 | `shield` | 已有盾牌格挡原型 |
| minecraft:vindicator | 处决者 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:vindicator | 工程兵 | `breach` | 原生/既有行为；不新增破障 |
| minecraft:vindicator | 禁卫兵 | `shield` | 已有盾牌格挡原型 |
| minecraft:evoker | 召唤师 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:evoker | 地术师 | `fang_zone` | 尖牙阵列未实现 |
| minecraft:evoker | 幻术师 | `decoy` | 幻象未实现 |
| minecraft:evoker | 封印师 | `web_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:evoker | 守护法师 | `ward` | 支援效果原型，非完整药水/法术 |
| minecraft:vex | 刺杀 | `air_flank` | 可选移动/骑乘原型，默认关闭 |
| minecraft:vex | 护卫 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:vex | 干扰 | `weakness` | 通用技能原型；非完整职业技能 |
| minecraft:vex | 诱饵 | `decoy` | 幻象未实现 |
| minecraft:vex | 集群 | `air_cover` | 可选移动/骑乘原型，默认关闭 |
| minecraft:ravager | 冲撞 | `advance` | 专属移动默认未接管原生控制器 |
| minecraft:ravager | 攻城 | `breach` | 原生/既有行为；不新增破障 |
| minecraft:ravager | 战争 | `cover` | 专属移动默认未接管原生控制器 |
| minecraft:ravager | 震荡 | `repel` | 通用技能原型；非完整职业技能 |
| minecraft:ravager | 护卫 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:piglin | 队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:piglin | 突击 | `advance` | 专属移动默认未接管原生控制器 |
| minecraft:piglin | 弩手 | `cover` | 专属移动默认未接管原生控制器 |
| minecraft:piglin | 重装 | `shield` | 已有盾牌格挡原型 |
| minecraft:piglin | 猎手 | `flank` | 专属移动默认未接管原生控制器 |
| minecraft:piglin_brute | 战争统领 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:piglin_brute | 狂战士 | `advance` | 专属移动默认未接管原生控制器 |
| minecraft:piglin_brute | 禁卫 | `shield` | 已有盾牌格挡原型 |
| minecraft:piglin_brute | 破阵者 | `breach` | 原生/既有行为；不新增破障 |
| minecraft:piglin_brute | 处决者 | `flank` | 专属移动默认未接管原生控制器 |
| minecraft:wither_skeleton | 凋零队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:wither_skeleton | 死亡骑士 | `shield` | 已有盾牌格挡原型 |
| minecraft:wither_skeleton | 死亡枪兵 | `pull` | 通用技能原型；非完整职业技能 |
| minecraft:wither_skeleton | 灵魂剑士 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:wither_skeleton | 诅咒剑士 | `weakness` | 通用技能原型；非完整职业技能 |
| minecraft:blaze | 烈焰统领 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:blaze | 烈焰炮手 | `air_retreat` | 可选移动/骑乘原型，默认关闭 |
| minecraft:blaze | 弹幕使者 | `air_cover` | 可选移动/骑乘原型，默认关闭 |
| minecraft:blaze | 焚烧使者 | `fire_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:blaze | 炎盾守卫 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:ghast | 轰炸 | `air_cover` | 可选移动/骑乘原型，默认关闭 |
| minecraft:ghast | 狙击 | `air_retreat` | 可选移动/骑乘原型，默认关闭 |
| minecraft:ghast | 游荡 | `air_flank` | 可选移动/骑乘原型，默认关闭 |
| minecraft:ghast | 封锁 | `fire_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:ghast | 反击 | `air_retreat` | 可选移动/骑乘原型，默认关闭 |
| minecraft:hoglin | 首领 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:hoglin | 冲撞 | `advance` | 专属移动默认未接管原生控制器 |
| minecraft:hoglin | 狂暴 | `flank` | 专属移动默认未接管原生控制器 |
| minecraft:hoglin | 护幼 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:hoglin | 伏击 | `flank` | 专属移动默认未接管原生控制器 |
| minecraft:magma_cube | 跃袭 | `advance` | 专属移动默认未接管原生控制器 |
| minecraft:magma_cube | 熔岩 | `flank` | 专属移动默认未接管原生控制器 |
| minecraft:magma_cube | 围堵 | `repel` | 通用技能原型；非完整职业技能 |
| minecraft:magma_cube | 灼烧 | `fire_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:magma_cube | 震荡 | `repel` | 通用技能原型；非完整职业技能 |
| minecraft:zoglin | 亡兽首领 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:zoglin | 破阵 | `advance` | 专属移动默认未接管原生控制器 |
| minecraft:zoglin | 狂乱 | `flank` | 专属移动默认未接管原生控制器 |
| minecraft:zoglin | 震荡 | `repel` | 通用技能原型；非完整职业技能 |
| minecraft:zoglin | 猎杀 | `flank` | 专属移动默认未接管原生控制器 |
| minecraft:zombified_piglin | 亡灵队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:zombified_piglin | 复仇者 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:zombified_piglin | 血刃战士 | `advance` | 通用技能原型；非完整职业技能 |
| minecraft:zombified_piglin | 不死禁卫 | `shield` | 已有盾牌格挡原型 |
| minecraft:zombified_piglin | 灵魂猎手 | `flank` | 通用技能原型；非完整职业技能 |
| minecraft:guardian | 队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:guardian | 狙击 | `water_retreat` | 可选移动/骑乘原型，默认关闭 |
| minecraft:guardian | 压制 | `water_cover` | 可选移动/骑乘原型，默认关闭 |
| minecraft:guardian | 棘刺 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:guardian | 巡猎 | `water_flank` | 可选移动/骑乘原型，默认关闭 |
| minecraft:shulker | 虚空队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:shulker | 追踪者 | `mark` | 通用技能原型；非完整职业技能 |
| minecraft:shulker | 封锁者 | `void_zone` | 临时粒子区域控制原型，非完整专属效果 |
| minecraft:shulker | 守城者 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:shulker | 幻位者 | `native_anchor` | 原生附着；专属未实现 |
| minecraft:breeze | 风暴队长 | `rally` | 通用技能原型；非完整职业技能 |
| minecraft:breeze | 疾风突袭者 | `advance` | 专属移动默认未接管原生控制器 |
| minecraft:breeze | 气流控制者 | `repel` | 通用技能原型；非完整职业技能 |
| minecraft:breeze | 逆风守卫 | `protect` | 通用技能原型；非完整职业技能 |
| minecraft:breeze | 震荡使者 | `void_zone` | 临时粒子区域控制原型，非完整专属效果 |
