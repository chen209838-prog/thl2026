# Native alpha.10 profile coverage

146 / 146 role records now have a routed prototype. This is routing coverage, not completion: Brain walks are cooperative requests, the three creeper roles now use distinct approach primitives (advance/breach/flank) and fuse policies, the three illusion roles (enderman/evoker/vex `decoy`) now carry distinct silhouettes, lifetimes and escape primitives, the shulker `native_anchor` selects a checked prey-relative flank surface instead of a blind hop, the magma-cube `jump`/`lava` roles now leap with distinct pounce geometries over a checked native hop, the ravager ram/siege/war/shock/guard roles now use four distinct approach lines plus a native `handleEntityEvent((byte)39)` roar windup, and the pillager marksman/gunner/scout roles now break contact along three distinct lines while holding the native `setChargingCrossbow` flag (no bolt spawned, no damage written), and the vindicator berserker/executioner/engineer roles now close along three distinct melee lines (straight charge, wide execution flank, longest breaching run) on the native melee, and the skeleton-family sniper/suppress/skirmish roles now break contact along their own lines with a per-species ranging bias (frost kites furthest, bogged closest) on the native bow, and the zombified-piglin blood/revenge·hunter roles now split its aggression along two distinct lines (straight blood charge, wide revenge flank) on the native melee, the undead-infantry assault/dust/breach roles now move along three distinct lines (straight charge, wide dust swirl, longest breach) on the native melee, and the spider-family hunter flank now splits two ways (wide web encircle, tight cave dash) on the native melee — but these are still action prototypes, and independent combat behavior and compatibility are not accepted. All original role IDs preserved.

| Species | Role | Profile | Status |
|---|---|---|---|
| minecraft:zombie | captain | rally | Scoped command prototype |
| minecraft:zombie | assault | advance | Distinct charge prototype |
| minecraft:zombie | control | pull | Utility prototype |
| minecraft:zombie | guard | shield | Utility prototype |
| minecraft:zombie | breach | breach | Distinct breach prototype |
| minecraft:husk | captain | rally | Scoped command prototype |
| minecraft:husk | assault | dust_advance | Distinct dust flank prototype |
| minecraft:husk | control | sand_zone | Utility prototype |
| minecraft:husk | guard | shield | Utility prototype |
| minecraft:husk | breach | breach | Distinct breach prototype |
| minecraft:drowned | captain | rally | Scoped command prototype |
| minecraft:drowned | assault | water_advance | Water MOVE Goal prototype |
| minecraft:drowned | control | pull | Utility prototype |
| minecraft:drowned | guard | shield | Utility prototype |
| minecraft:drowned | breach | water_cover | Water MOVE Goal prototype |
| minecraft:zombie_villager | captain | rally | Scoped command prototype |
| minecraft:zombie_villager | assault | advance | Distinct charge prototype |
| minecraft:zombie_villager | control | pull | Utility prototype |
| minecraft:zombie_villager | guard | shield | Utility prototype |
| minecraft:zombie_villager | breach | breach | Distinct breach prototype |
| minecraft:skeleton | captain | rally | Scoped command prototype |
| minecraft:skeleton | sniper | retreat | Distinct withdraw prototype |
| minecraft:skeleton | suppress | cover | Distinct cover prototype |
| minecraft:skeleton | skirmish | flank | Distinct flank prototype |
| minecraft:skeleton | tactical | mark | Scoped command prototype |
| minecraft:stray | captain | rally | Scoped command prototype |
| minecraft:stray | sniper | retreat | Distinct withdraw prototype |
| minecraft:stray | suppress | frost_zone | Utility prototype |
| minecraft:stray | skirmish | flank | Distinct flank prototype |
| minecraft:stray | tactical | frost_zone | Utility prototype |
| minecraft:bogged | captain | rally | Scoped command prototype |
| minecraft:bogged | sniper | retreat | Distinct withdraw prototype |
| minecraft:bogged | suppress | poison_zone | Utility prototype |
| minecraft:bogged | skirmish | flank | Distinct flank prototype |
| minecraft:bogged | tactical | poison_zone | Utility prototype |
| minecraft:creeper | charge | native_charge | Distinct charge prototype |
| minecraft:creeper | siege | native_siege | Distinct siege prototype |
| minecraft:creeper | ambush | native_ambush | Distinct ambush prototype |
| minecraft:creeper | shock | shock | Utility prototype |
| minecraft:creeper | chain | chain_signal | Scoped command prototype |
| minecraft:creeper | charged | charge_power | Native special action prototype |
| minecraft:spider | chief | rally | Scoped command prototype |
| minecraft:spider | hunter | flank | Distinct wide-encircle flank prototype |
| minecraft:spider | web | web_zone | Utility prototype |
| minecraft:spider | venom | poison_zone | Utility prototype |
| minecraft:spider | mount | mount | Native special action prototype |
| minecraft:cave_spider | chief | rally | Scoped command prototype |
| minecraft:cave_spider | hunter | flank | Distinct tight-dash flank prototype |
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
| minecraft:enderman | phantom | decoy | Distinct phantom: flank blink, 80t |
| minecraft:enderman | guard | protect | Utility prototype |
| minecraft:enderman | exile | repel | Utility prototype |
| minecraft:pillager | captain | rally | Scoped command prototype |
| minecraft:pillager | marksman | retreat | Distinct withdraw prototype |
| minecraft:pillager | gunner | cover | Distinct cover prototype |
| minecraft:pillager | demolition | mark | Scoped command prototype |
| minecraft:pillager | scout | flank | Distinct flank prototype |
| minecraft:vindicator | berserker | advance | Distinct charge prototype |
| minecraft:vindicator | heavy | shield | Utility prototype |
| minecraft:vindicator | executioner | flank | Distinct flank prototype |
| minecraft:vindicator | engineer | breach | Distinct breach prototype |
| minecraft:vindicator | guard | shield | Utility prototype |
| minecraft:evoker | summoner | rally | Scoped command prototype |
| minecraft:evoker | earth | fang_zone | Native special action prototype |
| minecraft:evoker | illusion | decoy | Distinct illusion: forward fan, 140t |
| minecraft:evoker | seal | web_zone | Utility prototype |
| minecraft:evoker | ward | ward | Utility prototype |
| minecraft:vex | assassin | air_flank | Air MOVE Goal prototype |
| minecraft:vex | guard | protect | Utility prototype |
| minecraft:vex | disrupt | weakness | Utility prototype |
| minecraft:vex | decoy | decoy | Distinct decoy: overhead scatter, 60t, air escape |
| minecraft:vex | swarm | air_cover | Air MOVE Goal prototype |
| minecraft:ravager | ram | advance | Distinct charge: straight approach line |
| minecraft:ravager | siege | breach | Distinct breach: longest approach line |
| minecraft:ravager | war | cover | Distinct suppression: short approach line |
| minecraft:ravager | shock | repel | Distinct roar: native stunned-event windup |
| minecraft:ravager | guard | protect | Distinct guard: flanking approach line |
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
| minecraft:magma_cube | jump | advance | Distinct pounce: straight leap geometry |
| minecraft:magma_cube | lava | flank | Distinct pounce: lateral flank leap geometry |
| minecraft:magma_cube | surround | repel | Utility prototype |
| minecraft:magma_cube | burn | fire_zone | Utility prototype |
| minecraft:magma_cube | shock | repel | Utility prototype |
| minecraft:zoglin | chief | rally | Scoped command prototype |
| minecraft:zoglin | breaker | advance | Brain walk prototype |
| minecraft:zoglin | rage | flank | Brain walk prototype |
| minecraft:zoglin | shock | repel | Utility prototype |
| minecraft:zoglin | hunter | flank | Brain walk prototype |
| minecraft:zombified_piglin | captain | rally | Scoped command prototype |
| minecraft:zombified_piglin | revenge | flank | Distinct revenge flank prototype |
| minecraft:zombified_piglin | blood | advance | Distinct blood charge prototype |
| minecraft:zombified_piglin | guard | shield | Utility prototype |
| minecraft:zombified_piglin | hunter | flank | Distinct revenge flank prototype |
| minecraft:guardian | captain | rally | Scoped command prototype |
| minecraft:guardian | sniper | water_retreat | Water MOVE Goal prototype |
| minecraft:guardian | suppress | water_cover | Water MOVE Goal prototype |
| minecraft:guardian | spike | protect | Utility prototype |
| minecraft:guardian | hunter | water_flank | Water MOVE Goal prototype |
| minecraft:shulker | captain | rally | Scoped command prototype |
| minecraft:shulker | tracker | mark | Scoped command prototype |
| minecraft:shulker | blockade | void_zone | Utility prototype |
| minecraft:shulker | defender | protect | Utility prototype |
| minecraft:shulker | shift | native_anchor | Deliberate flank anchor: native surface probe reused |
| minecraft:breeze | captain | rally | Scoped command prototype |
| minecraft:breeze | rush | advance | Brain walk prototype |
| minecraft:breeze | wind | repel | Utility prototype |
| minecraft:breeze | guard | protect | Utility prototype |
| minecraft:breeze | shock | void_zone | Utility prototype |
