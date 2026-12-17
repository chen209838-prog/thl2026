// TLN Combat Intelligence alpha.3: shared registry and experimental profiles; no new attribute multipliers.
global.tlnCombatConfig = {
  "enabled": true,
  "equipment": true,
  "squads": true,
  "tactics": true,
  "skills": true,
  "equipmentAudit": true,
  "bossSkills": true,
  "elderRally": false,
  "bossMonitor": true,
  "globalMemberLimit": 64,
  "localSquadLimit": 2,
  "localMemberRadius": 48,
  "squadSpawnPerTick": 1,
  "maxManagedPerTick": 24,
  "stageMode": "dimension_visit_provisional",
  "crossbowSkeletons": false,
  "biomeTiers": {
    "minecraft:birch_forest": 2,
    "minecraft:cold_ocean": 2,
    "minecraft:deep_ocean": 2,
    "minecraft:desert": 2,
    "minecraft:frozen_ocean": 2,
    "minecraft:frozen_river": 2,
    "minecraft:lukewarm_ocean": 2,
    "minecraft:nether_wastes": 2,
    "minecraft:savanna": 2,
    "minecraft:snowy_plains": 2,
    "minecraft:snowy_taiga": 2,
    "minecraft:swamp": 2,
    "minecraft:taiga": 2,
    "minecraft:warm_ocean": 2,
    "minecraft:windswept_forest": 2,
    "minecraft:windswept_hills": 2,
    "minecraft:crimson_forest": 3,
    "minecraft:dark_forest": 3,
    "minecraft:deep_cold_ocean": 3,
    "minecraft:deep_lukewarm_ocean": 3,
    "minecraft:dripstone_caves": 3,
    "minecraft:end_midlands": 3,
    "minecraft:grove": 3,
    "minecraft:jungle": 3,
    "minecraft:lush_caves": 3,
    "minecraft:meadow": 3,
    "minecraft:old_growth_birch_forest": 3,
    "minecraft:old_growth_pine_taiga": 3,
    "minecraft:old_growth_spruce_taiga": 3,
    "minecraft:savanna_plateau": 3,
    "minecraft:snowy_beach": 3,
    "minecraft:snowy_slopes": 3,
    "minecraft:sparse_jungle": 3,
    "minecraft:stony_shore": 3,
    "minecraft:the_end": 3,
    "minecraft:warped_forest": 3,
    "minecraft:windswept_gravelly_hills": 3,
    "minecraft:windswept_savanna": 3,
    "minecraft:badlands": 4,
    "minecraft:bamboo_jungle": 4,
    "minecraft:cherry_grove": 4,
    "minecraft:deep_frozen_ocean": 4,
    "minecraft:end_barrens": 4,
    "minecraft:end_highlands": 4,
    "minecraft:flower_forest": 4,
    "minecraft:frozen_peaks": 4,
    "minecraft:jagged_peaks": 4,
    "minecraft:mangrove_swamp": 4,
    "minecraft:soul_sand_valley": 4,
    "minecraft:stony_peaks": 4,
    "minecraft:sunflower_plains": 4,
    "minecraft:wooded_badlands": 4,
    "minecraft:basalt_deltas": 5,
    "minecraft:deep_dark": 5,
    "minecraft:eroded_badlands": 5,
    "minecraft:ice_spikes": 5,
    "minecraft:mushroom_fields": 5,
    "minecraft:small_end_islands": 5
  },
  "excluded": [
    "minecraft:phantom",
    "minecraft:slime",
    "minecraft:silverfish",
    "minecraft:endermite"
  ],
  "bosses": [
    "mutantmonsters:mutant_zombie",
    "mutantmonsters:mutant_skeleton",
    "minecraft:warden",
    "minecraft:elder_guardian"
  ],
  "roles": {
    "minecraft:zombie": {
      "roles": [
        {
          "id": "captain",
          "name": "队长",
          "tactic": "command",
          "main": "sword",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "assault",
          "name": "突击",
          "tactic": "assault",
          "main": "axe",
          "off": "",
          "armor": "medium",
          "profile": "advance"
        },
        {
          "id": "control",
          "name": "牵制",
          "tactic": "control",
          "main": "chain",
          "off": "lead",
          "armor": "light",
          "profile": "pull"
        },
        {
          "id": "guard",
          "name": "护卫",
          "tactic": "guard",
          "main": "sword",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "breach",
          "name": "攻坚",
          "tactic": "breach",
          "main": "pickaxe",
          "off": "axe",
          "armor": "light",
          "profile": "breach"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:husk": {
      "roles": [
        {
          "id": "captain",
          "name": "沙漠队长",
          "tactic": "command",
          "main": "sword",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "assault",
          "name": "沙漠突击",
          "tactic": "assault",
          "main": "axe",
          "off": "",
          "armor": "medium",
          "profile": "dust_advance"
        },
        {
          "id": "control",
          "name": "沙漠牵制",
          "tactic": "control",
          "main": "chain",
          "off": "lead",
          "armor": "light",
          "profile": "sand_zone"
        },
        {
          "id": "guard",
          "name": "沙漠护卫",
          "tactic": "guard",
          "main": "sword",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "breach",
          "name": "沙漠攻坚",
          "tactic": "breach",
          "main": "pickaxe",
          "off": "axe",
          "armor": "light",
          "profile": "breach"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:drowned": {
      "roles": [
        {
          "id": "captain",
          "name": "深海队长",
          "tactic": "command",
          "main": "trident",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "assault",
          "name": "深海突击",
          "tactic": "assault",
          "main": "trident",
          "off": "",
          "armor": "medium",
          "profile": "water_advance"
        },
        {
          "id": "control",
          "name": "深海牵制",
          "tactic": "control",
          "main": "chain",
          "off": "lead",
          "armor": "light",
          "profile": "pull"
        },
        {
          "id": "guard",
          "name": "深海护卫",
          "tactic": "guard",
          "main": "sword",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "breach",
          "name": "深海攻坚",
          "tactic": "breach",
          "main": "pickaxe",
          "off": "axe",
          "armor": "light",
          "profile": "water_cover"
        }
      ],
      "leader": "captain",
      "water": true,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:zombie_villager": {
      "roles": [
        {
          "id": "captain",
          "name": "队长",
          "tactic": "command",
          "main": "sword",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "assault",
          "name": "突击",
          "tactic": "assault",
          "main": "axe",
          "off": "",
          "armor": "medium",
          "profile": "advance"
        },
        {
          "id": "control",
          "name": "牵制",
          "tactic": "control",
          "main": "chain",
          "off": "lead",
          "armor": "light",
          "profile": "pull"
        },
        {
          "id": "guard",
          "name": "护卫",
          "tactic": "guard",
          "main": "sword",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "breach",
          "name": "攻坚",
          "tactic": "breach",
          "main": "pickaxe",
          "off": "axe",
          "armor": "light",
          "profile": "breach"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:skeleton": {
      "roles": [
        {
          "id": "captain",
          "name": "队长",
          "tactic": "command",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "sniper",
          "name": "狙击",
          "tactic": "sniper",
          "main": "bow",
          "off": "",
          "armor": "light",
          "profile": "retreat"
        },
        {
          "id": "suppress",
          "name": "压制",
          "tactic": "suppress",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "cover"
        },
        {
          "id": "skirmish",
          "name": "游击",
          "tactic": "flank",
          "main": "bow",
          "off": "sword",
          "armor": "light",
          "profile": "flank"
        },
        {
          "id": "tactical",
          "name": "战术",
          "tactic": "ranged_control",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "mark"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        15,
        20,
        10,
        10
      ]
    },
    "minecraft:stray": {
      "roles": [
        {
          "id": "captain",
          "name": "寒霜队长",
          "tactic": "command",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "sniper",
          "name": "寒霜狙击",
          "tactic": "sniper",
          "main": "bow",
          "off": "",
          "armor": "light",
          "profile": "retreat"
        },
        {
          "id": "suppress",
          "name": "寒霜压制",
          "tactic": "suppress",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "frost_zone"
        },
        {
          "id": "skirmish",
          "name": "寒霜游击",
          "tactic": "flank",
          "main": "bow",
          "off": "sword",
          "armor": "light",
          "profile": "flank"
        },
        {
          "id": "tactical",
          "name": "寒霜战术",
          "tactic": "ranged_control",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "frost_zone"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        15,
        20,
        10,
        10
      ]
    },
    "minecraft:bogged": {
      "roles": [
        {
          "id": "captain",
          "name": "腐毒队长",
          "tactic": "command",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "sniper",
          "name": "腐毒狙击",
          "tactic": "sniper",
          "main": "bow",
          "off": "",
          "armor": "light",
          "profile": "retreat"
        },
        {
          "id": "suppress",
          "name": "腐毒压制",
          "tactic": "suppress",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "poison_zone"
        },
        {
          "id": "skirmish",
          "name": "腐毒游击",
          "tactic": "flank",
          "main": "bow",
          "off": "sword",
          "armor": "light",
          "profile": "flank"
        },
        {
          "id": "tactical",
          "name": "腐毒战术",
          "tactic": "ranged_control",
          "main": "bow",
          "off": "",
          "armor": "medium",
          "profile": "poison_zone"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        15,
        20,
        10,
        10
      ]
    },
    "minecraft:creeper": {
      "roles": [
        {
          "id": "charge",
          "name": "冲锋",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "native_charge"
        },
        {
          "id": "siege",
          "name": "攻城",
          "tactic": "breach",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "native_siege"
        },
        {
          "id": "ambush",
          "name": "伏击",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "native_ambush"
        },
        {
          "id": "shock",
          "name": "震荡",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "shock"
        },
        {
          "id": "chain",
          "name": "连锁",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "chain_signal"
        },
        {
          "id": "charged",
          "name": "充能",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "charge_power"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        20,
        15,
        10,
        10,
        7,
        3
      ]
    },
    "minecraft:spider": {
      "roles": [
        {
          "id": "chief",
          "name": "首领",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "hunter",
          "name": "猎杀",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "flank"
        },
        {
          "id": "web",
          "name": "织网",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "web_zone"
        },
        {
          "id": "venom",
          "name": "剧毒",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "poison_zone"
        },
        {
          "id": "mount",
          "name": "寄生",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "mount"
        }
      ],
      "leader": "chief",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:cave_spider": {
      "roles": [
        {
          "id": "chief",
          "name": "首领",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "hunter",
          "name": "猎杀",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "flank"
        },
        {
          "id": "web",
          "name": "织网",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "web_zone"
        },
        {
          "id": "venom",
          "name": "剧毒",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "poison_zone"
        },
        {
          "id": "mount",
          "name": "寄生",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "mount"
        }
      ],
      "leader": "chief",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:witch": {
      "roles": [
        {
          "id": "medic",
          "name": "医疗",
          "tactic": "medic",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "medic"
        },
        {
          "id": "alchemist",
          "name": "炼金",
          "tactic": "support",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "support"
        },
        {
          "id": "curse",
          "name": "诅咒",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "weakness"
        },
        {
          "id": "mist",
          "name": "毒雾",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "mist_zone"
        },
        {
          "id": "spirit",
          "name": "唤灵",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        20,
        15,
        10,
        10,
        5
      ]
    },
    "minecraft:enderman": {
      "roles": [
        {
          "id": "hunter",
          "name": "追猎",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "teleport_flank"
        },
        {
          "id": "void",
          "name": "虚空",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "void_zone"
        },
        {
          "id": "phantom",
          "name": "幻影",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "decoy"
        },
        {
          "id": "guard",
          "name": "守卫",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        },
        {
          "id": "exile",
          "name": "放逐",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "repel"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": true,
      "weights": [
        20,
        15,
        10,
        10,
        5
      ]
    },
    "minecraft:pillager": {
      "roles": [
        {
          "id": "captain",
          "name": "指挥官",
          "tactic": "command",
          "main": "crossbow",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "marksman",
          "name": "神射手",
          "tactic": "sniper",
          "main": "crossbow",
          "off": "",
          "armor": "light",
          "profile": "retreat"
        },
        {
          "id": "gunner",
          "name": "火力手",
          "tactic": "suppress",
          "main": "crossbow",
          "off": "",
          "armor": "medium",
          "profile": "cover"
        },
        {
          "id": "demolition",
          "name": "爆破手",
          "tactic": "ranged_control",
          "main": "crossbow",
          "off": "",
          "armor": "medium",
          "profile": "mark"
        },
        {
          "id": "scout",
          "name": "侦察兵",
          "tactic": "flank",
          "main": "crossbow",
          "off": "",
          "armor": "light",
          "profile": "flank"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:vindicator": {
      "roles": [
        {
          "id": "berserker",
          "name": "狂战士",
          "tactic": "assault",
          "main": "axe",
          "off": "",
          "armor": "medium",
          "profile": "advance"
        },
        {
          "id": "heavy",
          "name": "重装兵",
          "tactic": "guard",
          "main": "axe",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "executioner",
          "name": "处决者",
          "tactic": "flank",
          "main": "axe",
          "off": "",
          "armor": "medium",
          "profile": "flank"
        },
        {
          "id": "engineer",
          "name": "工程兵",
          "tactic": "breach",
          "main": "axe",
          "off": "pickaxe",
          "armor": "light",
          "profile": "breach"
        },
        {
          "id": "guard",
          "name": "禁卫兵",
          "tactic": "guard",
          "main": "sword",
          "off": "shield",
          "armor": "medium",
          "profile": "shield"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:evoker": {
      "roles": [
        {
          "id": "summoner",
          "name": "召唤师",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "earth",
          "name": "地术师",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "fang_zone"
        },
        {
          "id": "illusion",
          "name": "幻术师",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "decoy"
        },
        {
          "id": "seal",
          "name": "封印师",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "web_zone"
        },
        {
          "id": "ward",
          "name": "守护法师",
          "tactic": "support",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "ward"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:vex": {
      "roles": [
        {
          "id": "assassin",
          "name": "刺杀",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_flank"
        },
        {
          "id": "guard",
          "name": "护卫",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        },
        {
          "id": "disrupt",
          "name": "干扰",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "weakness"
        },
        {
          "id": "decoy",
          "name": "诱饵",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "decoy"
        },
        {
          "id": "swarm",
          "name": "集群",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_cover"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:ravager": {
      "roles": [
        {
          "id": "ram",
          "name": "冲撞",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "advance"
        },
        {
          "id": "siege",
          "name": "攻城",
          "tactic": "breach",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "breach"
        },
        {
          "id": "war",
          "name": "战争",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "cover"
        },
        {
          "id": "shock",
          "name": "震荡",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "repel"
        },
        {
          "id": "guard",
          "name": "护卫",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:piglin": {
      "roles": [
        {
          "id": "captain",
          "name": "队长",
          "tactic": "command",
          "main": "golden_sword",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "assault",
          "name": "突击",
          "tactic": "assault",
          "main": "golden_axe",
          "off": "",
          "armor": "medium",
          "profile": "advance"
        },
        {
          "id": "crossbow",
          "name": "弩手",
          "tactic": "suppress",
          "main": "crossbow",
          "off": "",
          "armor": "light",
          "profile": "cover"
        },
        {
          "id": "heavy",
          "name": "重装",
          "tactic": "guard",
          "main": "golden_sword",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "hunter",
          "name": "猎手",
          "tactic": "flank",
          "main": "crossbow",
          "off": "golden_sword",
          "armor": "light",
          "profile": "flank"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": true,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:piglin_brute": {
      "roles": [
        {
          "id": "captain",
          "name": "战争统领",
          "tactic": "command",
          "main": "golden_axe",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "berserker",
          "name": "狂战士",
          "tactic": "assault",
          "main": "golden_axe",
          "off": "golden_axe",
          "armor": "medium",
          "profile": "advance"
        },
        {
          "id": "guard",
          "name": "禁卫",
          "tactic": "guard",
          "main": "golden_axe",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "breaker",
          "name": "破阵者",
          "tactic": "breach",
          "main": "golden_axe",
          "off": "",
          "armor": "medium",
          "profile": "breach"
        },
        {
          "id": "executioner",
          "name": "处决者",
          "tactic": "flank",
          "main": "golden_sword",
          "off": "",
          "armor": "medium",
          "profile": "flank"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:wither_skeleton": {
      "roles": [
        {
          "id": "captain",
          "name": "凋零队长",
          "tactic": "command",
          "main": "sword",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "knight",
          "name": "死亡骑士",
          "tactic": "guard",
          "main": "sword",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "lancer",
          "name": "死亡枪兵",
          "tactic": "control",
          "main": "sword",
          "off": "",
          "armor": "medium",
          "profile": "pull"
        },
        {
          "id": "soul",
          "name": "灵魂剑士",
          "tactic": "flank",
          "main": "sword",
          "off": "sword",
          "armor": "light",
          "profile": "flank"
        },
        {
          "id": "curse",
          "name": "诅咒剑士",
          "tactic": "ranged_control",
          "main": "sword",
          "off": "wither_rose",
          "armor": "medium",
          "profile": "weakness"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:blaze": {
      "roles": [
        {
          "id": "captain",
          "name": "烈焰统领",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "cannon",
          "name": "烈焰炮手",
          "tactic": "sniper",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_retreat"
        },
        {
          "id": "barrage",
          "name": "弹幕使者",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_cover"
        },
        {
          "id": "burn",
          "name": "焚烧使者",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "fire_zone"
        },
        {
          "id": "shield",
          "name": "炎盾守卫",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:ghast": {
      "roles": [
        {
          "id": "bombard",
          "name": "轰炸",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_cover"
        },
        {
          "id": "sniper",
          "name": "狙击",
          "tactic": "sniper",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_retreat"
        },
        {
          "id": "wander",
          "name": "游荡",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_flank"
        },
        {
          "id": "blockade",
          "name": "封锁",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "fire_zone"
        },
        {
          "id": "counter",
          "name": "反击",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "air_retreat"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:hoglin": {
      "roles": [
        {
          "id": "chief",
          "name": "首领",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "ram",
          "name": "冲撞",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "advance"
        },
        {
          "id": "rage",
          "name": "狂暴",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "flank"
        },
        {
          "id": "brood",
          "name": "护幼",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        },
        {
          "id": "ambush",
          "name": "伏击",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "ambush_flank"
        }
      ],
      "leader": "chief",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:magma_cube": {
      "roles": [
        {
          "id": "jump",
          "name": "跃袭",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "advance"
        },
        {
          "id": "lava",
          "name": "熔岩",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "flank"
        },
        {
          "id": "surround",
          "name": "围堵",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "repel"
        },
        {
          "id": "burn",
          "name": "灼烧",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "fire_zone"
        },
        {
          "id": "shock",
          "name": "震荡",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "repel"
        }
      ],
      "leader": null,
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:zoglin": {
      "roles": [
        {
          "id": "chief",
          "name": "亡兽首领",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "breaker",
          "name": "破阵",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "advance"
        },
        {
          "id": "rage",
          "name": "狂乱",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "flank"
        },
        {
          "id": "shock",
          "name": "震荡",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "repel"
        },
        {
          "id": "hunter",
          "name": "猎杀",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "hunter_flank"
        }
      ],
      "leader": "chief",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:zombified_piglin": {
      "roles": [
        {
          "id": "captain",
          "name": "亡灵队长",
          "tactic": "command",
          "main": "golden_sword",
          "off": "",
          "armor": "medium",
          "profile": "rally"
        },
        {
          "id": "revenge",
          "name": "复仇者",
          "tactic": "flank",
          "main": "golden_sword",
          "off": "golden_sword",
          "armor": "light",
          "profile": "flank"
        },
        {
          "id": "blood",
          "name": "血刃战士",
          "tactic": "assault",
          "main": "golden_axe",
          "off": "",
          "armor": "medium",
          "profile": "advance"
        },
        {
          "id": "guard",
          "name": "不死禁卫",
          "tactic": "guard",
          "main": "golden_sword",
          "off": "shield",
          "armor": "heavy",
          "profile": "shield"
        },
        {
          "id": "hunter",
          "name": "灵魂猎手",
          "tactic": "flank",
          "main": "golden_sword",
          "off": "soul_lantern",
          "armor": "light",
          "profile": "hunter_flank"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": true,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:guardian": {
      "roles": [
        {
          "id": "captain",
          "name": "队长",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "sniper",
          "name": "狙击",
          "tactic": "sniper",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "water_retreat"
        },
        {
          "id": "suppress",
          "name": "压制",
          "tactic": "suppress",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "water_cover"
        },
        {
          "id": "spike",
          "name": "棘刺",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        },
        {
          "id": "hunter",
          "name": "巡猎",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "water_flank"
        }
      ],
      "leader": "captain",
      "water": true,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:shulker": {
      "roles": [
        {
          "id": "captain",
          "name": "虚空队长",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "tracker",
          "name": "追踪者",
          "tactic": "sniper",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "mark"
        },
        {
          "id": "blockade",
          "name": "封锁者",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "void_zone"
        },
        {
          "id": "defender",
          "name": "守城者",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        },
        {
          "id": "shift",
          "name": "幻位者",
          "tactic": "flank",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "native_anchor"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    },
    "minecraft:breeze": {
      "roles": [
        {
          "id": "captain",
          "name": "风暴队长",
          "tactic": "command",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "rally"
        },
        {
          "id": "rush",
          "name": "疾风突袭者",
          "tactic": "assault",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "advance"
        },
        {
          "id": "wind",
          "name": "气流控制者",
          "tactic": "control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "repel"
        },
        {
          "id": "guard",
          "name": "逆风守卫",
          "tactic": "guard",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "protect"
        },
        {
          "id": "shock",
          "name": "震荡使者",
          "tactic": "ranged_control",
          "main": "",
          "off": "",
          "armor": "none",
          "profile": "void_zone"
        }
      ],
      "leader": "captain",
      "water": false,
      "neutral": false,
      "weights": [
        5,
        20,
        15,
        10,
        10
      ]
    }
  },
  "bannerDisplay": true,
  "maxBanners": 64,
  "chargeCreeper": true,
  "zones": true,
  "support": true,
  "formation": true,
  "conversion": true,
  "squadMemory": true,
  "mutantSnowSupport": true,
  "experimentalMobility": false,
  "maxZones": 32,
  "maxZoneTargets": 4,
  "maxDeadLeaderRecords": 8192,
  "shockTerrainProtection": true,
  "shareTargets": true,
  "waterNavigation": true,
  "snowArrowProtection": true,
  "boneShield": true
}
