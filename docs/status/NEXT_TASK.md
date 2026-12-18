# Next task

Implementation history lives in [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md); the authoritative
acceptance checklist is [RELEASE_GATE.md](RELEASE_GATE.md). This file records only the next step.

Engineering quality (direction C) is done: GameTest structure shaping is shared through
`NativeTestSupport`, the CI GameTest check is derived from the sources, and the status docs no
longer restate each other's narratives.

Performance (direction D) is done for the code side: the every-mob tick hook no longer allocates,
and `nativeHostileLoad` records a repeatable 120-entity baseline. A real MSPT/TPS number still
needs a live dedicated-server run.

Next: (B2) class-independent behaviour — advance the 146 professions from routing prototypes to
independent skills. One hundred and sixty-five slices are done: the creeper's charged (充能) commit signature now reads its own authored `charge(profile)` mapping instead of a bare `charge()` factory that returned one fixed pair (`powered` true and a 5-block arming reach) no matter the skill that primed it, so the charged commit powers up and arms its own native fuse close in while a skill that primes no charge reads an idle, un-powered signature rather than every skill sharing one anonymous pair (`nativeChargeAndMount`); the skill engine's plain skill reach table now reads its own authored `profileReach(profile)` mapping instead of an anonymous bare switch of inline literals folded straight into `range`, so the pull reaches shortest, the shield and the driving skills open next, the control family holds the mind at mid reach, the shock pins the prey close in, the flanking family reaches furthest out and the support signals blanket the field widest rather than every plain skill resting on one anonymous reach table (`nativeSkillCasting`); the brain walk order's close-enough arrival band now reads its own authored `closeEnough` on the walk order's record instead of bare inline `2`/`1` literals at the two native `WALK_TARGET` writes, so the steady formation counts the wider two-block arrival band while the taught maneuver releases the instant it is reached and any other walk order keeps the brief baseline rather than both orders resting on one anonymous band (`nativeBrainFamilies`); the homing bolt's launch-commit floor now reads its own authored `launchFloor` on the arrow mode's arc instead of a bare inline `.2`, so the homing bolt commits at least a fifth of its own launch speed while the modes that never float on a launch speed carry no floor, rather than the launched mode resting on one anonymous magic number (`nativeBossPhases`); the water and flight families' per-profile base geometry now reads its own authored `base(profile)` line instead of the bare inline ternary chain (`retreat?-2:flank?1:cover?0:2` / `flank||cover?2*side:0`), so the retreat backs straight off along its line, the flank steps in a touch and flares wide, the cover holds ground and flares, the advance drives straight in and any other water/fly profile keeps the forward baseline rather than all four swim/fly profiles sharing one anonymous base pair (`nativeMobilityFamilies`); the land maneuver's per-profile base geometry now reads its own authored `base(profile)` line instead of the bare inline per-profile `forward`/`lateral` switch, so the retreat backs straight off, the decoy withdraws while flaring, the cover holds ground and flares, the flank steps in wide, the ambush barely advances at its widest circle, the hunter drives in the furthest and any unlisted profile keeps the forward baseline rather than six moving profiles all shaping their line from one anonymous base pair (`nativeManeuver`); the medic's wounded gate now reads its own authored `wounded(profile)` instead of the bare inline `.75` health cut, so the medic keeps its authored three-quarters line while the flask and the ward (which gate on a missing effect, not on health) report none, rather than the support roles resting on one anonymous threshold (`nativeSupportRoles`); the brain adapter's four peeling approach lines each read their own authored `margin(profile)` instead of the two shared anonymous folds (the bare `reach-1` pull-in for both the decoy and the hunter, and the bare `reach+2` widen for both the ambush and the breach), so the decoy withdraws the farthest inside its reach, the hunter tightens one step, the ambush circles widest beyond the reach and the breach drives two past rather than four peeling profiles widening or shrinking by the same unnamed amount (`nativeBrainFamilies`); the magma cube's jump/lava hop now reads its own authored `magmaSpeed(profile)` instead of a bare inline `1` at the cube's native move request, so the straight jump pounces briskly at 1.15, the wide lateral lava hop swings calmer at .9 and any unlisted cube role keeps the 1.0 baseline rather than both roles hopping at the same anonymous pace (`nativeMagmaRoles`); the tyrant's downing-vigil march now reads its own authored `guardSpeed(species)` instead of a bare inline `1` at the guard's `moveTo`, so the zombie villager scurries back quickest, the husk trudges its wider vigil slower and the plain zombie and any unrecognised minion keep the baseline rather than every minion padding back onto the boss at the same anonymous pace (`nativeBossPhases`); the squad escort follow's speed factor now reads its own authored `followSpeed(species)` instead of a bare inline `1`/`1.0` at both the blaze's flight control and every walker's navigation, so the skitterers flit fastest, the heavy beasts pound their escort forward hardest, the draught kiter glides briskly, the ranged family tracks steady and the undead baseline and any unlisted species keep the baseline rather than every squad member closing on its captain's seat at the same anonymous pace (`nativeSquadGoals`); the brain adapter's WALK_TARGET speed factor now reads its own authored `brainSpeed(species)` instead of a bare inline `1.0f` at both the formation fallback and the taught maneuver, so the quick gust dashes fastest, the baseline piglin keeps the band, the heavy brute strides slower, the hoglin beast charges and the undead zoglin charges hardest rather than every brain-driven species walking at the same anonymous pace (`nativeBrainFamilies`); the swim/fly families' navigation-speed factor now reads its own authored `speed(species)` instead of a bare inline `1` at the SwimFly goal's `moveTo`/`setWantedPosition`, so the small harasser flits fastest, the heavy sweeper next, the blaze briskly, the drifting artillery a measured glide and the melee swimmer the baseline rather than every water and flight species travelling at the same anonymous pace (`nativeMobilityFamilies`); the land maneuver's navigation-speed factor now reads its own authored `moveSpeed(species)` instead of a bare inline `1` at the MOVE Goal's `moveTo`, so the heavy ram drives its charge hardest, the skittering flankers flicker fastest, the ranged family holds a measured pace and the plain zombie and any unlisted species keep the baseline rather than every species driving at the same anonymous factor (`nativeManeuver`); the evoker's earth fang ring now reads its own authored `FangRing(count,radius,warmup)` signature instead of a bare `fangRing()` factory that returned one fixed eight-point ring of radius 1.5 on one inline eight-tick warmup, so the ring is its own shape (distinct from the elder's authored cage) and a skill which wards nothing lays no ring rather than every skill sharing one anonymous ring (`nativeFangsAndArrow`); the illusion doubles' per-flank count now reads its own authored `Volley(perSide)` fan instead of a bare inline `for(int side:new int[]{-1,1})`, so the elder throws the widest volley, the evoker and the vex the next out, and the enderman, the bone phantom and every unlisted caster keep the lone baseline double per flank rather than every caster blinking the same anonymous pair (`nativeIllusionRoles`); the swim/fly families' vertical clamp now reads its own authored `Column(down,up)` band instead of a bare inline `Math.max(-1,Math.min(1,...))`, so the ghast drifts the tallest column, the guardian a wide one, the blaze peels back steepest, the drowned a tighter one and the vex the tightest rather than them all climbing the same anonymous band (`nativeMobilityFamilies`); the creeper's charge/siege/ambush roles now read their own authored near gate through `engageSqr(profile)` instead of a bare inline squared three-block standoff (`distance>=9`), so each role opens from its own near distance rather than a shared magic number (`nativeCreeperRoles`); the spawn loadout's heavy/light armour adjustment now reads its own authored `ArmorClass` bias, scale and quality ceiling instead of bare inline `chance+.18`, `chance*=.75` and `Math.min(q,1)`, so the armour roll is a class property rather than a magic number (`nativeEquipment`); the warden burrow's per-point soul mote density now reads its own authored `SoulMote` count instead of a bare inline `1`, so the burrow scatter's per-point density is a skill property rather than a magic number (`nativeWardenStates`); the mutant arrow's speed clamp now reads its own authored `Speed` bounds instead of a bare inline `Math.min(2.8,Math.max(.2,...))`, so the homing bolt, the seeker and the weave steer within their own clamp rather than a shared magic number (`nativeMutantArrows`); the bone shield's orbit ring stride now reads its own authored `Orbit` step instead of a bare inline `Math.PI*2/3`, so the shard's phase is a skill property rather than a magic number (`nativeProjectileDefense`); the vertical escort seat band now reads its own authored `Band` span and stride instead of a bare inline `(slot%3-1)*1.5`, so a draught kiter's and a water escort's seat fan is a skill property rather than a magic number (`nativeSquadGoals`); the banner's footed anchor now reads its own authored `Anchor` base instead of bare inline `.34`/`.48`, so a captain's standard standoff is a skill property rather than a magic number (`nativeCaptainRoles`); the bone shield's orbit per-layer mote count now reads its own authored `Orbit` density instead of a bare inline `1`, so the shard's density is a skill property rather than a magic number (`nativeProjectileDefense`); the elder ray's per-step mote count now reads its own authored `Ray` density instead of a bare inline `1`, so the beam's density is a skill property rather than a magic number (`nativeElderRay`); the warden burrow's lateral jitter now reads its own authored `Jitter` cell instead of a bare inline `nextDouble()*1.5`, so the burrow scatter is a skill property rather than a magic number (`nativeWardenStates`); the brain-driven flank profiles' forward lead now reads its own authored `Lead` cell instead of bare inline `fx*2`/`fx*1`/`fx*3`, so the rage/ambush/hunter flanks are each authored rather than one anonymous line (`nativeBrainFamilies`); the skeleton family's skirmisher flank lead now reads its own authored `ranging()` cell instead of a bare inline `fx*2`, so the ranged signature is fully per-species (`nativeRangedRoles`); the ravager's war/guard roles now read their own authored `RavagerLine` line instead of bare inline cells, so all five of its roles are authored (`nativeRavagerRoles`); the magma cube's jump/lava leap reads its own authored `MagmaLeap` line instead of bare inline cells, so every DistinctAction carries an authored geometry (`nativeMagmaRoles`); the wither skeleton's soul-swordsman flank reads its own `flankLine` cell instead of a bare inline cut, so every melee flanker now shares the one authored table (`nativeWitherSkeletonRoles`); creeper charge/siege/ambush use distinct approach
geometries and fuse policies, with the charge/siege reading their own `creeperLunge` line instead of
the melee baseline (`nativeCreeperRoles`); the illusion set plus the shulker anchor are
now distinct — enderman/evoker/vex `decoy` carry their own silhouette, lifetime and escape
primitive, and `native_anchor` selects a checked prey-relative flank surface instead of a blind hop
(`nativeIllusionRoles`, `nativeAnchorRoles`); the magma cube `jump`/`lava` roles leap with distinct
geometries on a checked native hop (`nativeMagmaRoles`); the ravager's ram/siege/war/shock/guard
roles are independent — four distinct approach lines plus a native `handleEntityEvent((byte)39)`
roar windup that leaves the strong knockback to vanilla `aiStep` (`nativeRavagerRoles`); and the
pillager's marksman/gunner/scout roles are independent — three distinct contact-breaking lines plus
a native crossbow-charge hold (`setChargingCrossbow`, the field vanilla `RangedCrossbowAttackGoal`
drives) that spawns no bolt and writes no damage, with the withdrawal and cover reading their own
authored `pillagerLine` cells instead of the bow baseline (`nativePillagerRoles`); and the vindicator's
berserker/executioner/engineer roles are independent — three distinct closing lines (straight charge,
wide execution flank, longest breaching run) on the native melee, writing no damage
(`nativeVindicatorRoles`); and the skeleton family's sniper/suppress/skirmish roles are independent —
each breaks contact along its own line with a per-species ranging bias (frost kites furthest, bogged
closest) on the native bow (`nativeRangedRoles`); and the zombified piglin's blood/revenge·hunter
roles are independent — the blood role charges straight into melee while revenge/hunter circle wide
onto a flank (two distinct lines, two MOVE primitives) on the native melee, writing no
damage/attribute/anger (`nativeZombifiedPiglinRoles`); and the undead infantry's assault/dust/breach
roles are independent — the assault charges straight, the husk's dust assault swirls wide and the
breach makes the longest run (three distinct lines, three MOVE primitives) on the native melee,
writing no damage/attribute (`nativeInfantryRoles`); and the spider family's hunter flank is
independent — the web-spinner encircles wide while the cave dweller dashes in tight (two distinct
lines on the shared flank primitive) on the native melee, writing no damage/venom (`nativeSpiderRoles`);
and the water and flight families' mobile roles are independent — the drowned lunges its advance
furthest and holds a tight cover, the guardian sweeps the widest flank and a deep cover, the blaze
peels back steeply and tucks its cover in closest, the ghast drifts the widest cover and flank and
the vex hovers a mid flank (a per-species reach on the native swim/fly controls, every volume check
kept) on the native mobility (`nativeMobilityFamilies`); and the brain-driven nether species
(piglin/piglin_brute/hoglin/zoglin/breeze) are independent — each charges, flanks and covers by its
own per-species reach (the breeze dashes short, the piglin sets the baseline, the brute is heavier,
the hoglin rams further, the zoglin charges furthest, and the brute's breach outruns its advance) on
a bounded `WALK_TARGET` memory with the native melee/anger kept (`nativeBrainFamilies`); and the
lingering zone prototypes are independent — each holder-based zone applies its own native effect
(`poison_zone`→Poison, `sand_zone`→Blindness, `mist_zone`→Weakness, `frost_zone`→Movement Slowdown,
`web_zone`→Dig Slowdown, `void_zone`→Levitation) instead of collapsing three onto one slow, while
`fire_zone` keeps its fire ticks and stays holder-free (`nativeZonePrototypes`); and the wither
skeleton's soul-swordsman flank now cuts in on its own longer, wider diagonal instead of the generic
flank step (through the shared flank MOVE primitive) on the native melee (`nativeWitherSkeletonRoles`);
and the four shove roles are independent — `pull`/`repel`/`protect`/`shock` used to share one
identical push, now a pure `shove` signature each (inward drag / baseline push / long pin / heavy
stagger), native slow and knockback only (`nativeControlRoles`); and the curse roles are
independent — the witch's hex, the withered swordsman's brand and the vex's interference used to
share one identical `Weakness`, now a pure `curse` signature per species (long Weakness / native
Wither / short Weakness), native timed effect only (`nativeCurseRoles`); and the command roles are
independent — `rally`/`mark`/`chain_signal` used to share one order shape (`mark` and `chain_signal`
byte-identical), now a pure `commandOrder` signature each (widest gather / focused mark / tightest
longest sync) writing only the native order keys (`nativeCommandRoles`); and the nine guard roles are
independent — every `shield` role used to hold one identical window, now a pure `guard` per-species
mapping (18–34t) driving only the native off-hand use (`nativeGuardRoles`); and the captains are
independent — every captain species used to issue the identical base `rally`, now a pure per-species
`order` mapping (each gathers over its own radius 11–23 blocks and window 68–90t) writing only the
native order keys (`nativeCaptainRoles`); and the support roles are independent — the medic's heal,
the witch's support flask and the guardian mage's ward used to share one flat recipe (heal 2, both
timed ones 100t/amp 0), now a pure `support` signature each (heal / Fire Resistance / stronger,
longer Absorption) applying only the native heal and timed effect (`nativeSupportRoles`); and the two
spider 寄生 roles are independent — the spider and cave_spider used to share one identical mount grab
(2.5-block reach), now a pure `mountReach` per species (the big spider reaches wider, the cave spider
only at close quarters) driving only the native `startRiding` (`nativeMountRoles`); and the seven
species that carry the `protect` (钉身) role are independent — the enderman/vex/blaze/hoglin/guardian/
shulker/breeze used to pin the enemy with one identical shove (60t / 0.30), now a pure `pin` per
species (58–72t, 0.24–0.36) while `pull`/`repel`/`shock` keep their own signatures, native slow and
knockback only (`nativeProtectRoles`); and the four species that carry the `repel` (推离) role are
independent — the enderman/magma_cube/zoglin/breeze used to drive the enemy back with one identical
shove (30t / 0.45), now a pure `repel` per species (26–38t, 0.40–0.72) while `pull`/`protect`/`shock`
keep their own signatures and the ravager's repel keeps its native roar, native slow and knockback
only (`nativeRepelRoles`); and the four species that carry the `pull` (牵制) role are independent —
the zombie/drowned/zombie_villager/wither_skeleton used to drag the enemy in with one identical
shove (40t / 0.35), now a pure `pull` per species (34–46t, 0.30–0.42) while `repel`/`protect`/`shock`
keep their own signatures, dispatched through one `shoveFor` read, native slow and knockback only
(`nativePullRoles`); and the three `mark` (聚焦标记) bearers are independent — the skeleton's
tactical, the pillager's demolition and the shulker's tracker used to pin one identical focus order
(12 blocks / 100t), now a per-species `mark` order (mid lane / widest brief / tightest longest) while
`rally` keeps its per-species captain mapping and an unknown species keeps the base mark, writing
only the native order keys (`nativeMarkRoles`); and the four species-shared lingering zones
(poison/web/void/fire) are independent — they used to pulse for one identical 30 ticks regardless of
caster, now a per-species `zonePulse` window with the effect holder unchanged (spider vs cave_spider
venom; spider/cave_spider/evoker web; enderman/shulker/breeze void; blaze/ghast/magma_cube fire),
writing only the timed effect or fire ticks (`nativeZoneRoles`); and the three species that field two
`flank` roles (hoglin rage/ambush, zoglin rage/hunter, zombified_piglin revenge/soul-hunter) are
independent — each species' second flank role used to resolve to the identical bare `flank` line, now
`ambush_flank` (tighter cut-in) and `hunter_flank` (longer, wider sweep) carry their own geometry while
the rage/revenge roles keep the base `flank` (`nativeDuplicateFlankRoles`); and the stray/bogged zone
twins are independent — each of those species fielded two roles on one zone profile (a suppress and a
ranged_control twin) that pulsed for the identical species window, now the pulse is also keyed on the
role (frost 30t vs 44t, venom 36t vs 24t) with the effect holder unchanged (`nativeZoneTwinRoles`);
and the vindicator's two `shield` roles are independent — the 重装兵 (heavy) and the 禁卫兵 (guard)
used to resolve to the identical species guard window, now the window is also keyed on the role
(30t vs 22t) with the species default kept, driving only the native off-hand use (`nativeGuardRoles`);
and the magma cube's two `repel` roles are independent — the 围堵 (surround) and the 震荡 (shock)
used to resolve to the identical magma-cube push, now the push is also keyed on the role (30t / 0.48
vs 24t / 0.66) with the species default kept, threaded through the single `shoveFor` read
(`nativeRepelRoles`); and the ghast's two `air_retreat` roles are independent — the 狙击 (sniper)
and the 反击 (counter) used to resolve to the identical backpedal, now the geometry is also keyed
on the role (forward ×2.5 vs ×1.25) with the species default kept, only the native flight geometry
(`nativeMobilityFamilies`); and the enderman's two blink roles are independent — the 追猎 (hunter)
`teleport_flank` and the 幻影 (phantom) `decoy` used to resolve to the identical prey-relative flank
(3 blocks straight out), now a pure `blink` mapping keyed on the role (hunter cuts in wide/forward,
phantom slips short/back) with the species default kept, only the native `randomTeleport` and every
region/ground/volume check (`nativeIllusionRoles`); and the boss grip skills are independent — the
深海君主's `elder_reverse` and the 尸骸暴君's `mutant_grab` used to share one identical knockback line
(a 40-tick slow plus a fixed 0.35 shove away from the caster), now a pure `grip` mapping on the profile
(the elder shoves the prey out +0.35, the tyrant drags it in −0.45), native slow and knockback only
(`nativeBossPhases`); and the evoker's earth role is independent — its `fang_zone` used to fire only
a checked three-fang line, now a pure `fangRing` (8 sectors, radius 1.5, each fang facing the centre
and region/ground-checked) spawning only the native `EvokerFangs` (`nativeFangsAndArrow`); and the
creeper's charged role is independent — its `charge_power` used to be a bare powered-flag flip, now a
pure `Charge(powered, armRange)` mapping with `commit`: once the empowered blast can land (armRange
5.0, wider than the native 3-block swell gate) the role powers itself and arms its own native fuse
with `setSwellDir(1)` — the opposite of the siege/ambush hold — driving the native powered state and
swell direction only, no damage (`nativeChargeAndMount`); and the melee straight charge is
independent — the `advance`/`breach` lines used to be one constant reach each (`fx*3` and `fx*5`,
with the zombie and zombie villager sharing both), now a pure `straightReach(species,profile)` mapping
dispatched by the four melee approach functions (zombied piglin 3.5, zombie 3.0/5.0, husk 4.5,
zombie villager 2.5/3.5, vindicator 2.0/4.0, ravager 4.0/5.5), native MOVE Goal only
(`nativeInfantryRoles`); and the elder's water slows are independent — `elder_pressure` and
`elder_cage` used to hold the prey for one identical 60-tick `MOVEMENT_SLOWDOWN`, now a pure
`holdTicks(profile)` mapping (the open pressure field releases sooner at 40t, the cage pins far
longer at 100t, the 60-tick baseline kept), native timed slow only, no block placed, no player
teleport (`nativeBossPhases`); and the mutant zombie's two undead calls are independent — the
`mutant_horde` and `mutant_guard_call` summon signatures (radius/count/hold) used to be hard-coded
inline in two places (horde `horde(…,12,8)` with a 120t hold, guard call `8/4/100`), now a pure
`call(profile)` mapping (horde radius 12/muster 8/hold 120t idle-inclusive, guard call radius
8/muster 4/hold 100t in-place), `NativeMutantCompat.horde` taking the hold as an argument, native
order keys only, no minion created and no damage (`nativeBossPhases`); and the two boss illusions are
independent — the mutant skeleton's bone phantom and the elder guardian's doubles used to share the
enderman/evoker/vex `default` silhouette and lifetime, now `illusionOffset`/`illusionLifetime` give
the bone phantom a forward fan (120t) and the elder's water doubles a wide lateral station (160t, the
longest of all) on the same verified vanilla-typed illusion entity, no damage, no AI, no loot
(`nativeIllusionRoles`); and the skeleton family's ranged cover line is species-flavoured too — the
suppress twins' cover sidestep used to be one identical line for the skeleton, stray and bogged,
now one pure `Ranging(back,wide,cover)` mapping gives the frost suppressor the widest cover, the
bogged the closest and the skeleton the baseline (`nativeRangedRoles`); and the ranged_control
tactical arrow is species-flavoured too — the hex, the frost and the venom used to share one 40-tick
window and one 240-tick cooldown, now one pure `ArrowHit(effect,ticks,cooldown)` mapping gives the
skeleton the shortest, quickest-refreshing hex, the frost kiter the longest slow and the bogged a
venom between (`nativeFangsAndArrow`); and the escort formation ring is species-flavoured too — the
escort seat used to be one shape per tactic for every species (a skeleton, a zombie, a piglin and a
ravager all took the identical `assault` seat and the same `guard`/`sniper` seats), now one pure
`formation(species,tactic)` mapping scales the base seat per species (heavy beasts widest, ranged
and crawling species wider, the light undead closest) while the seat fan-out and yaw rotation are
unchanged and the escort stays a MOVE Goal request (`nativeEscortSeats`); and the land maneuver line
is species-flavoured too — the shared `advance`/`flank`/`cover` step used to be one constant pair for
every moving species, now a pure `line(species,profile)` mapping scales the profile's base geometry
per species (the ravager charges furthest and narrowest, the creeper rushes and tucks in, the spiders
skitter widest, the skeleton family holds back and flares out, the evoker keeps its distance and the
vindicator edges wide) on the same MOVE Goal primitive (`nativeManeuver`); and the guard protection
volume is species-flavoured too — the fixed 6-block / 3-rise box every captain shared is now a pure
`guard(species)` mapping (heavy beasts guard widest and highest, the mid captains a touch wider than
baseline, the crawlers closest and lowest, unknown species on the baseline) read by `withinGuardRadius`
(`nativeSquadGoals`); and the boss phase boundaries are species-flavoured too — the fixed 75/50/25
percent health every boss crossed at is now a pure `threshold(species)` mapping (the elder escalates
earliest, the tyrant a touch early, the bonelord latest, the warden on the baseline) read by
`phase(species,ratio)` (`nativeBossPhases`); and the spawn loadout's armour chances are species-flavoured
too — the fixed tier+armour-class plating every species rolled is now a pure `plating(species)` bias
(the nether rank-and-file and the undead strap on more, the ranged skeleton family wears less, unknown
species on the baseline) read by `plan` (`nativeEquipment`); and the three bosses that field a rally
are independent — the 尸骸暴君, 白骨君王 and 深海君主 used to fall through to the base captain rally
(16 blocks / 80t) and so mustered their minions on one identical order, now a per-species `order` rally
mapping (the tyrant sweeps widest 24/72t, the bonelord holds its summons longest 18/120t, the elder
musters widest of all 28/96t) with the base rally kept for an unknown species, writing only the native
order keys (`nativeBossPhases`); and the captains' standards are independent — every captain used to
fly its banner at the identical stance (one shared `max(0.34,width×0.48)` back offset and one shared
`height×0.78` display height), now a pure `stance(species)` mapping gives each species its own
`Stance(back,height)` (the heavy beasts highest and furthest back, the crawlers lowest and closest,
the skeleton family a lower, wider set) with a neutral 1.00/0.78 baseline for any other species,
driving only the native `Display.ItemDisplay` placement (`nativeCaptainRoles`); and the boss skills'
engagement reaches are independent — the watcher's four skills and the elder's four used to be
offered and executed over one shared 100 (a 10-block envelope), now one pure per-skill `range`
mapping gives each its own reach (the watcher scents furthest at 225 and bursts its roar closest at
64, the elder spreads its pressure widest at 196 and pins its cage closest at 49, the tyrant's horde
call reaches 144 ahead of its guard call/consume/grab), read by both the `options` offer gate and the
execute gate (`nativeBossPhases`, `nativeElderRay`, `nativeWardenStates`); and the boss skills'
effect windows are independent — every boss skill used to write its native effect for one inline
magic window (the watcher's darkness and burrow both 60t, its roar 40t with the two grips, the sniff
100t with the cage), now one pure per-skill `duration(profile)` mapping gives each its own window
(the watcher's reveal-mark lingers longest at 110, its roar is the shortest stagger at 34; the elder's
ray 84, reverse 44, the open field releases soonest at 40 while the cage pins far longer at 100; the
tyrant's grab 36), read by every timed effect the skill writes and by the warden's own self-buff
(`nativeBossPhases`); and the mutant skeleton's arrow trajectories are independent — the three arrow
modes (`mode` 0/1/2) used to fly one bare inline weave (a single .85 current-velocity / .15
toward-mark / .12 sideways blend with hard-coded window ages of a .25 float, a 6-tick commit and an
8..16 seek), now a pure `arc(mode)` mapping gives each mode its own authored arc (the homing bolt
floats low on a quarter of its launch speed then commits dead straight, the seeker blends a firm
guide across its own window, the default weave drifts widest the whole flight), read by `tick` and
writing only the arrow's own delta movement, no damage or arrow count (`nativeBossPhases`); and the
squad's shared-target leash is independent — a member used to adopt its captain's target over one
fixed 16-block radius for every species, now a pure `focus(species)` mapping gives each species its
own engagement reach (the heavy ram furthest, the ranged family and the piglin rank a wider watch,
the crawlers and light undead closest) with a 16-block baseline for any other species, while the
poached-target, guard and line-of-sight checks are unchanged (`nativeSquadGoals`); and the water and
flight families' engagement leash is independent — every species' swim/fly order used to gate on one
fixed 16-block range (`distanceToSqr(target)<=256`), now a pure `leash(species)` mapping gives each
species its own reach (the ghast holds its firing line longest at 28, the guardian 22, the blaze 20,
the drowned the baseline 16 and the vex breaks off closest at 14) with a 16-block baseline for any
species outside the families, while the expiry, speed, volume and eligibility checks are unchanged
(`nativeMobilityFamilies`); and the squad muster ring is independent — every species used to search
for its seats over one fixed 2.5–7.5 band, now a pure `ring(species)` mapping gives each species its
own `Ring(min,max)` (the heavy beasts muster widest at 4.0–8.5, the guardian/blaze next, the ranged
family a wider band, the mid ranks a moderate one, the husk shorter and the crawlers tightest at
2.0–5.0) with a 2.5–7.5 baseline for any other species, while the 96-try count, 2-block spacing and
every region/ground/volume check are unchanged (`nativeSquad`); and the boss offer gate is
independent — four skills (`repel`/`mark`/`frost_zone`/`boss_illusion`) used raw inline literals while
every other skill already offered over its authored reach, so the two illusionists both offered
`boss_illusion` at 144 and the two shockers both offered `repel` at 64, now one pure
`offer(species,profile)` mapping gives each its own offer reach (the elder floods a wider hall with
doubles at 196, its skeleton at 100; the watcher scatters wider at 100, the tyrant at 49) with an
unlisted skill delegating to `NativeBossActions.range` and a 64 baseline for an unknown species,
reading only the offer gate while the execute gate is unchanged (`nativeBossPhases`); and the
skill re-arm window is independent — every profession used to re-arm its utility skill on one
identical 200-tick cooldown, now a pure `cooldown(species)` mapping gives each species its own
window (the ravager re-arms slowest at 260, the ghast 245 and the evoker 240 down through the
vindicator 210, the skeleton 190, the piglin rank 180, to the breeze 175, the spider family 170
and the vex fastest at 165, with the zombie/husk and any unknown species keeping the 200
baseline), read by `begin` (`nativeSkillCasting`); and the lingering zone's battlefield footprint
is independent — every zone used to pulse over one identical 3-block field for one 80-tick
lifetime, now a pure `zoneField(profile)` mapping gives each its own radius and lifetime (the
blaze scorches the widest field at 4.0 but burns out soonest at 60t, the void folds wider and
holds at 3.5/100t, the web snare reaches tighter yet lingers longest at 2.5/120t, the venom pools
tightest at 2.5/90t, with a 3.0/80t baseline for frost/sand/mist and any unknown zone), read by
both the zone creation and the pulse (`nativeZoneRoles`); and the captain's muster reveal is
independent — every captain used to light up for one identical 600-tick GLOWING no matter the
species, now a pure `musterGlow(species)` mapping gives each species its own reveal window (the
ravager holds longest at 900t, the hoglin/zoglin/guardian 800t, the nether ranks 700t, the ranged
skeleton family 650t, the crawlers fade soonest at 500t, with the zombie/baseline 600t for any
unknown species), read by `attempt` while the same native timed effect is applied
(`nativeSquad`); and the boss re-arm window is independent — every recognised boss used to re-arm
its next skill on one identical 300-tick cooldown, so the tyrant, the bonelord, the watcher and the
elder all cycled their kits in lockstep, now a pure `bossCooldown(species)` mapping gives each its
own window (the boneshard skeleton fastest at 260t, the tyrant 280t, the watcher longest at 320t,
the elder and any unrecognised boss keeping the 300 baseline), read by `beginBoss` (`nativeBossPhases`);
and the tyrant's revive synergy is independent — every surviving minion used to surge on one
identical 100-tick `MOVEMENT_SPEED` window with a 100-tick order hold, so the husk, the plain zombie
and the zombie villager rejoined the fight alike, now a pure `reviveSurge(species)` mapping gives
each minion species its own window (the husk longest at 140t, the zombie villager briefest at 70t,
the plain zombie and any unrecognised minion keeping the 100 baseline), read by `lifecycle` for both
the native timed effect and the existing order hold (`nativeBossPhases`); and the bonelord's bone
shield is independent — its layers and window used to be inline literals (exactly 3 for 160t) for the
one species that raises it, now a pure `boneShield(species)` mapping gives the shielded boss its
authored `BoneShield(layers,ticks)` (3/160) while a species that fields no shield reports none (0/0),
read by `raise` (`nativeProjectileDefense`); and the bodyguard interception is independent — its
reach and cooldown used to be inline literals (a fixed 6-block net on an 80-tick clock) for every
protector, now a pure `intercept(species)` mapping gives each protector its own
`Intercept(radius,cooldown)` (the authored mutant bodyguard 6.0/80, a plain snow golem a tighter
4.0/60, an unrecognised protector keeping the 4.0/60 baseline), read by `withinIntercept` and the
cooldown stamp (`nativeProjectileDefense`); and the illusion's dissipate burst is independent — every
species used to pop with one fixed 16-mote `POOF`, now a pure `poofBurst(species)` mapping gives each
caster its own mote count (the elder brightest at 24, the bone phantom 20, the evoker 18, the
enderman the 16 baseline, the vex faintest at 12, an unrecognised caster keeping the 16 baseline),
stamped on the illusion's own NBT and read by `remove` (`nativeIllusionRoles`); and the swim/fly
order's offer window is independent — every water and flight species used to hold its order for one
fixed 20 ticks, now a pure `hold(species)` mapping gives each its own window (the ghast longest at 28,
the guardian 24, the blaze 22, the drowned the 20 baseline, the vex soonest at 16, a species outside
the families keeping the 20 baseline), read by `SwimFly.offer` (`nativeMobilityFamilies`); and the
cast flourish is independent — every profession used to strike its skill with one identical 12-mote
ENCHANT/POOF burst, now a pure `flourish(species)` mapping gives each species its own count (the
watcher brightest at 20, the elder guardian 18, the ravager/wither 16, the ghast 15, the evoker 14,
the shulker/guardian 13, the spiders and the vex faintest at 9/8, the basic undead and any unknown
species keeping the 12 baseline), read by `particles`, writing only the same native particle type
(`nativeSkillCasting`); and the decoy exit burst is independent — the three decoy species used to
leave one identical 32-mote POOF, now a pure `decoyBurst(species)` mapping gives each its own count
(the enderman widest at 36, the evoker 28, the vex faintest at 20, an unlisted species keeping the
32 baseline), read by `NativeDistinctActions.execute`, writing only the same native POOF type
(`nativeIllusionRoles`); and the tyrant's two muster skills are independent — the `mutant_guard_call`
and the `mutant_horde` used to mark every re-ordered minion with one identical inline six-mote
`ENCHANT` burst, now a pure `muster(profile)` mapping gives each its own mark (the broad horde
flares brighter at 8, the close guard call fainter at 4, a non-muster skill keeping the 6 baseline),
read by both `NativeBossActions` and `NativeMutantCompat.horde`, writing only the same native
particle type (`nativeBossPhases`); and the three support professions search their own area — the
medic, the witch's support flask and the guardian mage's ward used to look for their ally over one
identical 8-block net, now a pure `aid(profile)` reach mapping reads its own radius (the ward
blankets widest at 10, the medic dashes only beside it at 6, the flask and any other role keeping
the 8 baseline), read by `NativeSkills.select`, writing no heal, effect, damage or attribute
(`nativeSupportRoles`); and the lingering zones gather their spillover prey on their own net — the
spider's venom, the evoker's web and the blaze's fire all dragged nearby allies' enemies into the
field over one identical 14-block net and four-target cap, now a pure `zoneGather(profile)` reach
mapping (the fire spills widest and takes the most 16/5, the void 15/4, the web and venom tightest
13/3 and 12/3, the 14/4 baseline for any other zone), read by the zone pulse, writing no damage
(`nativeZoneRoles`); and every moving species now offers its land maneuver over its own window —
a zombie's advance, a husk's push, a ravager's ram and a spider's flank all stayed valid for one
identical 30-tick spell, now a pure `hold(species)` window mapping (the heavy ram commits longest at
44, the creeper 38, the husk/zombie villager and skeleton family 34, the vindicator 32, the
zombified piglin 28, the skittering spiders 22, the 30 baseline for any other species), read by
`Maneuver.offer`, writing no damage or attribute (`nativeManeuver`); and the escort ring's
same-tactic siblings now fan apart by their own stride — a ravager's second seat and a spider's
second seat used to open out by one identical 2-block step, now a pure `seatFan(species)` stride
(the beast widest 2.8, hoglin/zoglin 2.5, skeleton family 2.4, piglin brute 2.2, husk 1.7, crawlers
tightest 1.4, the 2.0 baseline for any other species), read by `SquadGoals.offset`, writing no
attribute (`nativeEscortSeats`); and the `cover` role now searches for its assault partner on its
own reach — a ravager and a spider both scanned one identical 12-block net, now a pure
`partnerReach(species)` radius (the beast furthest 16, hoglin/zoglin 15, pillager/vindicator 13,
husk 10, the crawlers closest 9, the 12 baseline for any other species), read by
`hasAssaultPartner` so the assault-tactic partner filter and the order shortcut stay unchanged,
writing no damage (`nativeOrders`); and the projectile-defense feedback is independent — every
protector used to flash one identical 12-mote burst whatever stopped the arrow, now a pure
`feedback(species)` count gives each protector its own scatter (the snow bodyguard puffs widest on
its interception at 14, the bone shield shatters brighter at 10 than the corpse sacrifice at 8,
the 12-mote baseline for any other species), read by `tell` so the particle type, spread and every
arrow-cancellation path stay unchanged, writing no damage (`nativeProjectileDefense`); and the
warden's two reveal skills are independent — the sniff and the burrow both funnelled into one
identical SCULK_SOUL call told apart only by inline literals, now a pure `soulBurst(profile)` count
gives each its own burst (the sniff fans widest at 14, the burrow scatters tighter at 10, the
12-mote baseline for any other state), read by both skills so the particle type, emission point and
every effect stay unchanged, writing no damage (`nativeWardenStates`); and the two bosses that field
`repel` are independent — the warden and the mutant zombie both fell through to the fodder's base
push (one identical 30-tick slow and 0.45 knockback), now carried in the same pure `repel` mapping so
the watcher's roar-scatter hurls furthest and heavier (46t / 0.62) and the tyrant's shove is a
quicker, heavier buffet (26t / 0.68), keeping the 30t/0.45 baseline for any other species, read
through `shoveFor` so the native slow, knockback and `pull`/`protect`/`shock` signatures stay
unchanged, writing no damage (`nativeRepelRoles`); and the last two signature-less lingering zones are
independent — the husk's `sand_zone` and the witch's `mist_zone` used to fall through to the identical
baseline field (3.0/80t), gather (14/4) and pulse (30t), so the two read exactly alike, now
`sand_zone` claims a wide, short wall (3.7/75t, gather 15/5, husk pulse 34t) and `mist_zone` the
tightest, longest fog (2.8/110t, gather 11/3, witch pulse 44t) while both keep their own native
holders (Blindness / Weakness) and the baseline stays for `frost_zone` and any unknown profile,
writing only the same timed effect (`nativeZoneRoles`); and the escort ring's tactic base is now
independent per tactic — the base seat still folded whole tactic families onto one point (`control`
and `flank` both at side 3/forward 1, `suppress` and `ranged_control` both at 2/-3, and every
unlisted tactic `command`/`support`/`medic` on the one 2/-2 default), so because `seat()` counts per
tactic a skeleton's `suppress`&`ranged_control`, a spider's `hunter`&`web` and a witch's
`medic`/`support`/`command` each took seat 0 and collapsed onto one escort point, now each tactic
keeps its own base (`flank` 3/1, `control` 3/-1, `suppress` 2/-3, `ranged_control` 3/-4, `support`
0/-2, `medic` -2/-2, the 2/-2 baseline for `command` and any unknown tactic) while the species
scale, seat index, fan-out stride and yaw stay unchanged, writing no attribute (`nativeEscortSeats`);
and the muster ring's vertical rise is independent — every species used to stack its seats over one
identical -1..1 band (`rng.nextInt(3)-1`), so a hoglin's squad and a spider's squad rose exactly as
tall, now a pure `rise(species)` mapping gives each its own `Rise(min,max)` (the bulky beasts stack
the tallest muster -1..2, the piglin brute a shallow 0..2 and the crawlers spread dead flat 0..0), the
-1..1 baseline kept for any species outside these families, while the 96 attempts, the 2-block
spacing and every region/ground/volume check are unchanged (`nativeSquad`); and the command profiles'
muster cap is independent — `rally`/`mark`/`chain_signal` already gathered over their own radius and
window but `issue` still capped every command with one identical inline eight-ally muster, so a wide
rally, a focused mark and a tight chain signal all called the exact same head count, now a pure
`commandMax(profile)` mapping (the rally sweeps in the most at 10, the focused mark the 8 baseline,
the tight chain signal fewest at 6), the 8 baseline kept for any other command, writing only the
native order keys (`nativeCommandRoles`); and the elder's pressure cage ring is independent — the
`elder_cage` used to hard-code its twelve-point two-block BUBBLE ring inline (`for(i<12)`, radius 2,
four motes per point), the exact analogue of the evoker's already-authored `fangRing` yet the only
one left unparameterised, now a pure `cage(profile)` mapping gives the cage its own authored
`Cage(points,radius,motes)` (the elder 12/2.0/4, any other skill laying none at 0/0/0), read by the
`elder_cage` case so the BUBBLE particle, emission point, height and offset stay unchanged, writing
no block, no teleport and no damage (`nativeElderRay`); and the tyrant's corpse shield is
independent — the `corpseShield` used to scan with bare inline literals (a four-block search, a
half-angle front cone and a 120-tick re-arm) while the snow bodyguard's interception and the
bonelord's bone shield already read authored records, so the third projectile protector alone kept
anonymous numbers, now a pure `corpseShield(species)` mapping gives it its own authored
`CorpseShield(radius,front,cooldown)` (the tyrant 4.0/.5/120, any species with no corpse shield at
0/1/0), read by the executor so the identity/target/enemy gates, the nearest-front-minion selection,
the discard and the same cooldown stamp stay unchanged, writing no damage, attribute or lives
(`nativeProjectileDefense`); and the captain's muster territory is independent — every captain
species used to gate its muster on one identical crowding rule (a bare `inflate(48)` nearby scan
and a `nearby>=2` cap) while its siblings `ring`/`musterGlow`/`rise` already read authored records,
now a pure `territory(species)` mapping gives each species its own `Territory(reach,maxCaptains)`
(the heavy beasts the widest, sparsest ground 64/1, the guardian 60/1, the ranged family 56/2, the
nether ranks and blaze/drowned 52/2, the husk 50/2, the crawlers the densest 36/3, the 48/2 baseline
for any unknown species), read by `attempt` so the region/ground/volume checks, day-time gate and
all-or-nothing assembly stay unchanged, writing no attribute (`nativeSquad`); and the boss health
bar's broadcast ring is independent — every boss used to flood its bar to players within one
identical 48 blocks, so the tyrant, the bonelord, the watcher and the elder all reached the same
audience, now a pure `barRange(species)` radius gives each its own ring (the elder widest at 64, the
watcher 56, the tyrant 52, the boneshard skeleton closest at 44, the 48 baseline for any
unrecognised boss), read by `updateBar` so the bar lifecycle, the 32-bar cap and the
alive/non-spectator filters stay unchanged, writing no damage or attribute (`nativeBossBar`); and the
squad captain link is independent — a member used to hold its captain over one fixed 48-block leash
for every species (`member.distanceToSqr(captain)>48*48`), so a skeleton member and a ravager member
stayed tied at exactly the same range, now a pure `leaderLeash(species)` mapping gives each species
its own muster leash (the heavy beasts widest at 64, the ranged family 56, the nether/mid ranks 52,
the crawlers closest at 40, the 48 baseline for the plain zombie/husk and any unknown species), read
by `leader` so the same-species, live-captain and paid-seat gates stay unchanged, writing no attribute
(`nativeSquadGoals`); and the tyrant's two minion-dependent skills now scan for their undead on their
own reach — `mutant_horde` and `mutant_consume` used to gate eligibility on bare inline radii (a
twelve-block net and a five-block net), with the horde's 12 silently duplicating its own `call` radius
and the consume's 5 duplicating `sacrifice`, now a pure `musterReach(profile)` mapping (the broad horde
sweeps 12, the corpse consume reaches 5, a skill that commands no minions scans none at 0), the horde's
`call` sourcing its radius from the same mapping and `NativeMutantCompat.sacrifice` reading it too so
the reach is authored once across gate and action, writing no attribute, damage or lives
(`nativeBossPhases`); and the brain adapter's walk orders are independent — the formation fallback
that parks a squad member on the captain's slot and the taught maneuver that repositions it toward
the prey both wrote their native `WALK_TARGET` expiry window as a bare literal (a 40-tick hold and a
20-tick reposition), so the two orders' lifetimes were anonymous numbers, now a pure `order(mode)`
mapping (a steady formation holds 40t, a quick maneuver 20t, an unknown order on the 20t baseline),
read by both `formation` and `request` so the `WALK_TARGET` memory, native melee and anger stay
authoritative, writing no attribute or damage (`nativeBrainFamilies`); and the warden's roar is
independent — its `warden_roar` burst wrote its native knockback as a bare inline literal (.45) while
the two grip skills already read their shove from `grip(profile)`, so the roar's push was the last
anonymous knockback among the boss skills, now a pure `roar(profile)` mapping gives the watcher's roar
its own outward burst (the roar bursts straight out hardest of the boss shoves at .6, any other skill
not staggering at 0), read by the roar's execution so the identity gate, the `MOVEMENT_SLOWDOWN` at its
own `duration`, the `isPassenger` guard, the outward direction and the `SONIC_BOOM` particle stay
unchanged, writing no damage or attribute (`nativeBossPhases`); and the elder's ray beam is independent
— its `elder_ray` step count was a bare `(int)Math.min(24,Math.max(4,dir.length()*2))` while the cage
beside it already read its own authored ring, so the ray's beam resolution alone stayed anonymous, now a
pure `ray(profile)` mapping gives the ray its own authored beam (four to twenty-four steps at two per
block, 4/24/2) with any other skill drawing no beam (0/0/0), read by the ray's execution so the
elder-only gate, the `DIG_SLOWDOWN` at its own `duration`, the chest-to-prey direction, the
`ELECTRIC_SPARK` particle type and the per-step emission point stay unchanged, writing no projectile,
terrain change or damage (`nativeElderRay`); and the tyrant's revive talent is independent — its
downing guard and its revive surge scanned minions over a bare inline eight blocks and flared the
comeback with a bare inline twenty-four ENCHANT motes while the summoner's own skill musters already
read authored reaches and muzzle, so the revive's guard reach and comeback flare alone stayed
anonymous, now a pure `revive(species)` mapping gives the tyrant its own revive muster and flare
(eight blocks at both the guard and the surge, twenty-four motes, any species that fields no revive
summoning nothing at 0/0), read by the talent so the `Lives`-read guard, the native summoner goal's
authority, the native timed `MOVEMENT_SPEED` surge, the existing `ORDER_TARGET`/`ORDER_UNTIL` keys,
the same ENCHANT type and the same 0.3-vs-0.8 spread stay unchanged, writing no attribute, damage or
lives (`nativeBossPhases`); and the shulker's deliberate anchor is independent — its candidate cells
were built from an anonymous distance ring {3,4,2,5} and vertical spread {0,1,-1,2} crossed with the
two prey-relative flanks while every sibling executor already read its own authored shape, so the
shulker's anchor shape alone stayed anonymous, now a pure `anchor(species)` mapping gives the shulker
its own ring and spread (four distances by four rises across both flanks) with any species that
fields no anchor laying nothing (0/0), read by the candidate builder so the two-flank order, the
prey-relative direction with the facing fallback, the attachable-surface/collision/world-border
checks, the same teleport event and the native relocation fallback stay unchanged, placing no block
and writing no damage or attribute (`nativeAnchorRoles`); and every caster's windup is independent —
`begin` queued every profession's cast on a bare inline `tick+20` and `beginBoss` queued every boss's
on a bare inline `tick+30`, so the windup before the queued effect resolved was an anonymous constant
shared by every caster in the game, now a pure `windup(species)` mapping gives each its own beat — the
elder's flood builds furthest (36), the watcher braces longest (34), the mutant zombie (32) and mutant
skeleton (30) wind up slowest of the living, the heavy beasts (ravager/hoglin/zoglin) plant before
they hit (26), the ranged family (skeleton/stray/bogged) draws quick (18) and the skitterers
(spider/cave_spider/vex) snap soonest (14), the basic undead and an unknown species keeping the 20
baseline, read by both queue points so the shared control cooldown, the per-species and per-boss
re-arm windows, the `eligible`/faction/range recheck on release, the interrupt path and the same cast
particle flourish stay unchanged, writing no damage or attribute (`nativeSkillCasting`); and every
control effect's immunity window is independent — `protectControl` stamped a bare `getGameTime()+100`
on every victim a control landed on, so a skittering flanker's brief snare shielded its prey as long
as a deep power's crushing grip, now a pure `protect(species)` mapping gives each caster its own grace
— the elder's grip shields the mind longest (150), the watcher (135), the mutant zombie (130) and
mutant skeleton (125), the heavy beasts (ravager/hoglin/zoglin) lock the mind (118), the ranged
family (skeleton/stray/bogged) snags briefly (88) and the skitterers (spider/cave_spider/vex) free the
prey soonest (72), the basic undead and an unknown species keeping the 100 baseline, read by that
stamp point so the `controlled` boss-or-timestamp gate, the `enemy`/illusion/line-of-sight checks, the
same timed `MobEffectInstance`, the fire-zone residual-ticks path and the shared control cooldown stay
unchanged, writing no damage or attribute (`nativeSkillCasting`); and every squad member's reaction
beat is independent — `Follow.canUse` and `ShareTarget.canUse` re-checked over a bare `tickCount+20`
and `Follow.repath` recomputed over a bare `tickCount+40`, so a skittering flanker reacted to its
captain's move as slowly as a lumbering beast, now a pure `react(species)` mapping gives each species
its own beat — the heavy beasts (ravager/hoglin/zoglin) lumber after the captain (30), the ranged
family (skeleton/stray/bogged) tracks the captain steady (18) and the skitterers
(spider/cave_spider/vex) snap soonest (12), the basic undead and any unlisted species keeping the 20
baseline, the repath staying twice the recheck, read by all three sites so the same-species/paid-seat/
live-captain gates, the `offset`/`formation` escort geometry, the poached-target and guard and
line-of-sight checks, the blaze and water move-control paths and the path-following
`canContinueToUse`/`stop` behavior stay unchanged, writing no damage or attribute
(`nativeSquadGoals`); and every fuse-holding creeper's detonate standoff is independent — siege and
ambush both read the shared `DETONATE_SQR=9.0` gate, so a breaching siege and a flanking ambush
released the native swell at the identical range, now a pure `detonateStandoffSqr(profile)` mapping
gives each holding role its own standoff — the siege breaches from a wider reach (12.25, ~3.5 blocks)
and the ambush keeps the fuse down until it is right on the prey (6.25, ~2.5 blocks), charge (which
never holds) and any unlisted profile keeping the 9.0 (~3-block) baseline, read by that gate so the
`creeperMove`/`creeperHoldsFuse` policy, the distinct approach destinations, the `eligible`/collision
gate and the same native `setSwellDir` direction stay unchanged, writing no damage or attribute
(`nativeCreeperRoles`); and every squad musters on its own search budget — `NativeSquads.spots` probed
every species over the bare `96`-tries / `2`-block inline loop, so a hoglin's ranks packed as tight as
a spider's, now a pure `muster(species)` mapping gives each species its own `Muster(attempts,spacing)`
— the bulky beasts (hoglin/zoglin) need the widest berth and most tries (120 at 3.0), the ravager 112
at 3.0, the guardian 104 at 2.8, the ranged family a wider berth (104 at 2.4), the nether rank 96 at
2.2, the husk 88 at 2.0 and the crawlers pack tightest on the smallest budget (spider/cave_spider 72
at 1.5), the baseline and any unlisted species keeping 96 at 2.0, read by `spots` so the `ring`/`rise`
band, the region/ground/volume checks and the all-or-nothing assembly stay unchanged, writing no
attribute (`nativeSquad`); and every captain opens its standard with its own view signature —
`NativeBanners.consider` flew every species' banner from the identical item-display NBT (one bare
`teleport_duration=5` and one bare `view_range=.75f`), so a hoglin's banner glided into place and
stayed legible exactly like a spider's, now a pure `display(species)` mapping gives each species its
own `DisplaySpec(glide,view)` — the heavy beasts glide their standard in slowest and keep it in view
furthest (hoglin 10/1.05, zoglin 10/1.02), the guardian 9/1.00, the nether and ranged captains
stepping down, and the crawlers snap theirs in and cull soonest (spider 2/.64, cave_spider 2/.62),
the baseline and any unlisted species keeping 5/.75, read by `consider` so the `COLORS` banner id,
the fixed `item_display`/`billboard`, the owner UUID, the `pose`/`stance` placement, the
every-20-tick cadence and the stale/`leave` lifecycle stay unchanged, writing no attribute
(`nativeCaptainRoles`); and the bonelord's bone-shield indicator orbited on its own authored shape —
`NativeProjectileDefense.visual` laid every shard from the same inline literals (a bare chest-height
`*.6` band, a bare `*.7` ring and a bare `*.2` spin), the exact analogue of the elder's authored
`cage`/`ray` and the tyrant's `corpseShield` which already read their own records, so the shield
indicator alone kept anonymous numbers, now a pure `boneOrbit(species)` mapping gives each
shield-bearing boss its own `Orbit(rise,radius,spin)` — the bonelord orbits its shards at .6/.7/.2 —
while any species that raises no shield lays none (0/0/0), read by `visual` so the same CRIT particle,
the `charges` layer count, the per-layer `2π/3` phase and the `NativeBosses` tick hook stay
unchanged, writing no damage or attribute (`nativeProjectileDefense`); and the warden's roar scatter
still flung its native SONIC_BOOM from the same bare inline literals (one mote from a bare `*.7` of
the body height) while the cage, the ray, the soul bursts and the muster marks around it already read
authored records, and the roar's own knockback already read `roar(profile)` — the roar alone kept an
anonymous particle emission, now a pure `roarBurst(profile)` mapping gives it its own
`RoarBurst(motes,height)` — one mote flung from chest height (.7) — while any skill that does not roar
bursts nothing (0/0), read by the `warden_roar` execute branch so the same SONIC_BOOM particle, the
`roar(profile)` push, the slowdown `duration(profile)`, the `eligible` gate and the `range(profile)`
engagement stay unchanged, writing no damage, minion or attribute (`nativeWardenStates`); and the
squad follow move still broke into motion at the same bare 3-block gap and settled at the same bare
1.5-block gap for every species (a bare `>9` engage and a bare `>2.25` settle on `distanceToSqr`)
while the member's own muster leash, react beat, escort ring and focus reach around it already read
authored records, the docking band alone kept anonymous numbers, now a pure `dock(species)` mapping
gives each species its own `Dock(engage,settle)` — the heavy ram breaks from furthest (4 blocks) and
settles broad (2.5), the hoglin/zoglin and the deep guardian between (3.5/2), the skitterers tuck in
tightest (2.5/1) — while any species without its own band keeps the baseline (3/1.5), read by the
`Follow` goal's `canUse`/`canContinueToUse` so the same leader/seat/region checks, the same MOVE Goal
request and the same `NativeSquads` tick stay unchanged, writing no damage or attribute
(`nativeSquadGoals`); and the land maneuver still considered itself arrived only within the same bare
one squared block of its destination for every species (a bare `>1` on `distanceToSqr(destination)`)
while the maneuver's own species line, hold window and cover-partner search around it already read
authored records, the arrival alone kept an anonymous number, now a pure `arrive(species)` mapping
gives each species its own squared arrival — the broad ram settles from two blocks out (4.0), the
hoglin/zoglin and the creeper's charge from a block and a half (2.25), the skitterers press right onto
the point (0.25) — while any species without its own arrival keeps the baseline one block (1.0), read
by the `Maneuver` goal's `valid` gate so the same eligibility, `range(profile)` engagement, same
native collision/no-bypass and same MOVE Goal request stay unchanged, writing no damage or attribute
(`nativeManeuver`); and the water and flight families' swim/fly order still considered itself arrived
only within the same bare half squared block of its destination for every species (a bare `>.5` on
`distanceToSqr(pos)`) while the order's own engagement leash, offer window, speed and every volume
check around it already read authored records, the arrival alone kept an anonymous number, now a pure
`arrive(species)` mapping gives each species its own squared arrival — the drifting artillery settles
from wider out (2.25), the heavy sweeper next (1.0) and the harasser presses right onto the point
(0.25) — while the melee swimmer and the blaze keep the baseline half block (0.5), read by the
`SwimFly` goal's `valid` gate so the same leash, offer window, native swim/fly control and every
volume check stay unchanged, writing no damage or attribute (`nativeMobilityFamilies`); and the brain
formation fallback still considered a squad member parked on its captain's slot within one shared bare
nine squared blocks for every species (a bare `distanceToSqr(at)<9`) while the same adapter's own
per-species reach, per-mode order window and the escort offset around it already read authored
records, the park band alone kept an anonymous number, now a pure `park(species)` mapping gives each
species its own squared park band — the bulky zoglin the widest berth (20.25), the hoglin next (16.0),
the brute a touch more than the baseline (12.25) and the breeze tucks in tightest (4.0) — while the
piglin and any species outside the families keep the baseline nine squared blocks (9.0), read by the
`formation` fallback so the `WALK_TARGET`-absent/`AVOID_TARGET`-absent gates, the region/ground
collision checks, the `WALK_TARGET` memory, the native melee and anger stay authoritative, writing no
attribute or damage (`nativeBrainFamilies`); and the tyrant's downing vigil is independent — the
`lifecycle` guard used to march every idle nearby minion back onto the downed boss over one shared
bare nine squared blocks (a bare `guard.distanceToSqr(boss)>9`) while the revive synergy's own
`reviveSurge` window and `revive` muster and flare around it already read authored records, the vigil
band alone kept an anonymous number, now a pure `guardClose(species)` mapping gives each minion species
its own squared vigil band — the husk keeps the widest watch (12.25), the zombie villager huddles in
tightest (4.0) — while the plain zombie and any unrecognised minion keep the baseline nine squared
blocks (9.0), read by `lifecycle` so the `Lives`-read guard, the native summoner goal's authority and
the same native MOVE goal request stay unchanged, writing no attribute, damage or lives
(`nativeBossPhases`); and the mutant skeleton's arrow leash is independent — the three arrow modes
already wove their own arcs but still expired on one shared inline thirty-two-tick lifetime and
leashed to the boss over one identical thirty-two-block squared reach, so the homing bolt, the seeker
and the weave all died and broke tether at the exact same moment and distance, now a pure `leash(mode)`
mapping gives each mode its own flight budget `Leash(age,reach)` — the homing bolt commits fast so it
leashes tightest and shortest (24/24), the seeker hunts on a moderate one (28/28) and the default weave
drifts widest so it flies longest (40/40) — while an unknown mode keeps the baseline (32/32), read by
`tick` so the target/boss/enemy recheck, the speed clamp, the `arc(mode)` steer, the dead-straight
commit, the chunk/world-border gate and the same delta-movement rewrite stay unchanged, writing no
damage or arrow count (`nativeBossPhases`); and every profession's cast consideration is independent —
`NativeSkills.consider` woke every profession to scan for its next skill on one identical bare
twenty-tick poll (the shared `floorMod(tick+hash,20)` gate), so a lumbering beast, a ranged skirmisher
and a skittering flanker all woke on the exact same beat, now a pure `considerEvery(species)` mapping
gives each species its own cadence — the heavy beasts (ravager/hoglin/zoglin) poll slowest (26), the
guardian 24, the nether ranks (piglin/piglin_brute/wither_skeleton/zombified_piglin) 22, the ranged
family (skeleton/stray/bogged) draws quicker (16) and the skitterers (spider/cave_spider/vex) scan
soonest (12) — while the basic undead and any unknown species keep the 20-tick baseline, read by
`consider` so the alive/level gate, the `starts`/`casts` budgets, the `DONE`/`PENDING`/`blocked` and
`NEXT` re-arm gate, the species/role resolution, the `supports`/movement checks and the same `begin`
cast stay unchanged, writing no damage or attribute (`nativeSkillCasting`); and every recognised
boss's battlefield consideration is independent — `NativeBosses.consider` woke every boss to re-read
its phase and scan for its next skill on one identical bare ten-tick poll (the shared
`floorMod(tick+hash,10)` gate), so the tyrant, the bonelord, the watcher and the elder all woke on
the exact same beat, now a pure `considerEvery(species)` mapping gives each boss its own cadence —
the watcher reads the field soonest (8), the boneshard skeleton a beat later (9), the tyrant slower
(11) and the elder lumbers slowest (12) — while any unrecognised boss keeps the 10-tick baseline,
read by `consider` so the alive/removed and recognition gates, the elder's always-run bypass, the
phase/bar update, the `starts` budget, the `NEXT` re-arm gate, the target/enemy check, the `options`
offer and the same `beginBoss` cast stay unchanged, writing no damage or attribute
(`nativeBossPhases`); and the brain formation fallback's re-check beat is independent — the hook
re-ran every brain-driven species' `formation` on one shared bare forty-tick poll (the
`floorMod(tick+hash,40)` gate), so the quick breeze, the baseline piglin, the brute, the hoglin beast
and the undead zoglin all re-formed their escort on the exact same tick, now a pure
`formationEvery(species)` mapping gives each species its own cadence — the breeze snaps its escort
back soonest (28), the baseline piglin keeps the forty-tick beat (40), the brute a touch slower (44),
the hoglin next (48) and the zoglin slowest (52) — while any other species keeps the 40 baseline,
read by the hook so the `supports` gate, the `MobState.KEY` presence check, the `extra`/species
resolution, the `WALK_TARGET`-absent/`AVOID_TARGET`-absent gates and the `formation` walk order stay
unchanged, writing no damage or attribute (`nativeBrainFamilies`); and the mutant-summon scan is
independent — the hook re-ran every mob's `identify` summoner scan and the tyrant's `lifecycle` vigil
on one shared bare twenty-tick poll (the shared `floorMod(tick+hash,20)` gate), so the husk, the pure
zombie, the zombie villager host and the downed tyrant were all re-read on the exact same beat, now a
pure `scanEvery(species)` mapping gives each its own cadence — the tyrant watches its lives quickest
(16), the villager host re-reads its summon soonest (18), the husk shrugs the slowest (24) — while the
plain zombie and any species outside the summoner family keep the 20-tick baseline, read by the hook
so the read-only native lifecycle inspection and the existing summoner-goal hook stay authoritative,
writing no lives, attribute or damage (`nativeBossPhases`); and the captain's standard is independent
— `NativeBanners.consider` tried to raise every captain's banner on one identical bare twenty-tick
poll (the shared `floorMod(tick,20)` gate), so a hoglin's banner and a spider's were first raised on
the exact same beat, now a pure `raiseEvery(species)` mapping gives each species its own cadence —
the heavy beasts (hoglin/zoglin) raise their standard slowest (28), the guardian 26 and the crawlers
(spider/cave_spider) snap theirs up soonest (14) — while any other captain keeps the 20-tick
baseline, read by `consider` so the `captain` ownership check, the alive/`NativeEquipment.DONE`
gate, the 64-banner cap, the colour/stance/display signature, the every-5-tick stale check and the
same display-entity creation stay unchanged, writing no equipment slot, drop or attribute
(`nativeCaptainRoles`); and the over-cap equipment re-audit is independent — the hook re-ran every
mob's `enforceCap` cap-recheck on one identical bare two-hundred-tick poll (the shared
`floorMod(tick+hash,200)` gate), so a zombie's over-cap plate and a piglin's were re-capped on the
exact same beat, now a pure `auditEvery(species)` mapping gives each species its own cadence — the
ranged skeleton family watches its cap soonest (160), the plunderers (piglin/piglin_brute) strip down
soon after (170) and the heavily plated husk re-checks slowest (240) — while the plain zombie and any
other species keep the 200-tick baseline, read by the audit hook so the `MobState`-presence and
legacy-block gates, the per-tick `audits` budget, the `PENDING` enqueue, the `DONE` gate and the same
native `enforceCap` re-cap stay unchanged, writing no equipment slot, drop or attribute
(`nativeEquipment`); and the lingering zone's pulse cadence is independent — every zone re-pulsed its
effect and ran its housekeeping on one identical bare `tick%10` gate, so a spider's venom, a husk's
sand wall and the watcher's flood all woke on the exact same beat, now a pure `zoneEvery(species)`
mapping gives each species its own cadence — the skittering spiders re-pulse soonest (8), the breeze
and the ranged twins next (9), the heavy spells step back through magma_cube 11, blaze/enderman 12,
ghast/shulker 13, evoker/husk 14 and witch 15, the elder 16, the watcher's flood slowest (18), while
the plain zombie and any unknown species keep the 10-tick baseline, read by the zone loop so the
expiry/validity/chunk/ally/effect-holder/footprint/gather/pulse-window logic stays unchanged,
writing no damage or attribute (`nativeZoneRoles`); and the queued-cast abandonment grace is
independent — every queued cast used to linger for one identical ten-tick grace past its due tick
before the engine dropped it (the shared bare `tick>due+10` gate), so a skitterer's snapped cast and
a heavy beast's planted one abandoned the battlefield on the exact same beat, now a pure
`castGrace(species)` mapping gives each species its own window — the elder's flood lingers longest
(18), the watcher 16, the tyrant 15, the boneshard skeleton and the heavy beasts (ravager/hoglin/
zoglin) 14, the guardian and brute 12, the nether ranks/evoker/shulker 11, the ranged family gives up
quick (8) and the skitterers drop a lost cast soonest (6), while the plain zombie and any unknown
species keep the 10-tick baseline, read by the cast sweep so the eligibility/retarget recheck, the
due-tick resolution and the same `execute` stay unchanged, writing no damage or attribute
(`nativeSkillCasting`); and the raised standard's follow cadence is independent —
`NativeBanners.tick` re-posed every captain's raised banner on one identical bare `tick%5` gate, so a
hoglin's banner and a spider's were dragged back onto their bearer's back on the exact same beat, now
a pure `followEvery(species)` mapping gives each species its own cadence — the crawlers
(spider/cave_spider) follow their standard soonest (3), the ranged family next (4), the nether ranks
and blaze 6, the guardian 7 and the heavy beasts (hoglin/zoglin) drag their standard along slowest
(8) — while the plain zombie and any other captain keep the 5-tick baseline, read by the flag loop
so the `captain` ownership check, the alive/cross-dimension/chunk gate, the 64-banner cap, the
colour/stance/display signature, the `raiseEvery` raise beat and the same display-entity creation
stay unchanged, writing no equipment slot, drop or attribute (`nativeCaptainRoles`); and the four
distinct actions no longer share one engagement envelope — `NativeDistinctActions.range` offered the
creeper's charge/siege/ambush and the shulker's anchor over one identical squared ten-block envelope
(100) and `eligible` re-inlined the same 100 for the shulker, now a per-profile pure mapping gives
each its own reach — the siege commits from the furthest (144, twelve blocks), the shulker relocates
over its own near-out ring (121, eleven blocks), the ambush circles from the middle (100, ten blocks)
and the charge rushes straight in from the closest (64, eight blocks) — read by the offer gate and the
shulker eligibility so the `handles` routing, the move/fuse/standoff policies, the anchor candidate
grid and the native explode/teleport authority stay unchanged, writing no damage or attribute
(`nativeCreeperRoles`, `nativeAnchorRoles`); and the special actions no longer share one provision
envelope — `NativeSpecialSkills.range` opened the charged creeper's 充能 commit and the enderman's
传送 flank at the identical 144 (a twelve-block reach), so a creeper would prime its fused blast from
as far as an enderman blinks, now a per-profile pure mapping gives each its own reach — the charged
commit opens a little wider than a plain charge yet close in (81, nine blocks), the blink repositions
from the furthest (144, twelve blocks), the snare opens at close quarters (64, eight blocks) and the
fang ring wards the whole cell (100, ten blocks) — an unknown profile reporting -1, read by the
`supports`/`eligible`/execute gates so the native powered/fuse state, the native `randomTeleport` with
every region/ground/volume check, the native `startRiding` and the native `EvokerFangs` stay
unchanged, writing no damage or attribute (`nativeChargeAndMount`); and the world-stage climb is
independent — every dimension used to step the global stage on one identical bare twenty-tick gate
(`getTickCount()%20==0`), so the End (which climbs by two) and the Nether (by one) advanced the world
on the exact same beat and the overworld's players shared that beat while advancing nothing, now a
pure `advanceEvery(dimension)` mapping gives each dimension its own cadence — the End climbs quickest
(16) and the Nether slowest (24) — with the twenty-tick baseline kept for the overworld and any
unknown dimension, read by the stage tick so the monotonic `advance` and its 0–2 cap stay
authoritative, placing no block and writing no item, attribute or damage (`nativePersistence`); and
every caster's flourish spread is independent — `NativeSkills.particles` threw every species' cast
motes over one identical .5 x .35 x .5 envelope at speed .02, so a hulking ravager and a skittering
spider cast their burst across the exact same spread even though the method already gave each its own
mote count (`flourish`), now a pure `castSpread(species)` record mapping gives each its own
`Spread(x,y,z,speed)` — the watcher throws widest (1.2/.032), the elder's flood next (1.05), the heavy
beasts (ravager/wither) .95, the ghast .85, the evoker .78, the shulker/guardian .7 and the skittering
spiders (.42) and vex (.32) scatter tightest — while the plain undead and any unknown species keep the
.5 x .35 x .5 at .02, read by the particle emitter so the particle type (ENCHANT on cast, POOF
otherwise), the mote count from `flourish` and every cast/boss/zone execution path stay unchanged,
writing no block, item, attribute or damage (`nativeSkillCasting`); and every decoy exit's particle
spread is independent — `NativeDistinctActions.execute` threw the three decoy species' exit POOF over
one identical .6 x .5 x .6 envelope at speed .02, so the enderman's blink, the evoker's withdrawal and
the vex's slip scattered the exact same burst even though the same call already gave each its own mote
count (`decoyBurst`), now a pure `decoySpread(species)` record mapping gives each its own
`Spread(x,y,z,speed)` — the enderman scatters widest (.85/.028), the evoker a full fan (.7/.023) and
the vex tightest (.45/.016) — while an unlisted species keeps the .6 x .5 x .6 at .02, read by the exit
burst so the particle type (always POOF), the mote count from `decoyBurst`, the escape move each
species takes and every decoy path stay unchanged, writing no entity, loot or damage
(`nativeIllusionRoles`); and the creeper's ambush flank, the pillager's scout circle and the spider's
web-spinner each cut their own wide line — `creeperDestination`, `pillagerApproach` and
`spiderApproach` all drove to the identical 2-forward by 3-lateral cell, so three species flanked to
the same place even though each already ran its own MOVE primitive, now a pure `flankLine(species)`
record mapping gives each its own `Flank(forward,lateral)` — the creeper loops in closest (2,3), the
pillager circles widest (3,5) and the spider cuts in flatter (2.5,2) — while an unlisted species
keeps the 2,3 baseline, read by all three approach lines so the MOVE primitives, the native melee,
the native fuse and every approach gate stay unchanged, writing no damage or attribute
(`nativeCreeperRoles`); and the projectile-defense feedback burst scatters by protector — the snow
bodyguard, the bone shield and the corpse sacrifice all threw their motes over the identical
`.5 x .35 x .5` spread from the same chest-high `.65` band, now a pure `feedbackSpread(species)`
record gives each its own `FeedbackSpread(x,y,z,speed,height)` — the snow bodyguard scatters widest
and fastest (.6/.024), the bone shield a tighter shatter (.48/.021) and the corpse sacrifice
smallest (.38/.018), while an unlisted protector keeps the `.5 x .35 x .5` at `.02` from the `.65`
band, read by the tell burst so the particle type (SNOWFLAKE for the bodyguard, POOF otherwise), the
mote count from `feedback` and every cancellation/cooldown path stay unchanged, writing no damage or
attribute (`nativeProjectileDefense`); and the illusion dissipate burst scatters by caster — the
elder, the bone phantom, the evoker, the enderman and the vex all threw their dissipate motes over
the identical `.4 x .5 x .4` spread at `.02` from the same chest-high band, now a pure
`poofSpread(species)` record gives each its own `PoofSpread(x,y,z,speed,height)` — the elder's water
doubles burst widest (.55) and fastest (.026) from .56, the bone phantoms next (.46/.023 from .6),
the evoker a full fan (.42/.021 from .52), the enderman the baseline and the vex faintest (.26/.015
from .42) — while an unlisted caster keeps the `.4/.5/.4` at `.02` from the `.5` band, read by the
removal burst so the single POOF type, the mote count from `poofBurst` and the discard stay
unchanged, writing no damage, loot or attribute (`nativeIllusionRoles`); and the cast/begin flourish
emits from a per-species band — every species threw its motes from its own height times the identical
`.65` fraction, now a pure `castHeight(species)` mapping reads the drifting artillery highest (.8),
the watcher .78, the small harasser .74, the heavy beasts .7, the deep guardian .62, the shulker .58
and the low skitterers .55, while the basic undead and any unknown species keep the `.65` band, read
by the cast, boss-cast and execute emit points so the particle type, the count from `flourish` and the
spread from `castSpread` stay unchanged, writing no damage or attribute (`nativeSkillCasting`); and
the decoy puff emits from a per-species band — the enderman, the evoker and the vex each left their
own mote count and envelope but all still popped that POOF from the identical `.5`-of-body band, now
a pure `decoyEmit(species)` mapping reads the tall blink high on its frame (.62), the withdrawal from
mid-chest (.46) and the small slip near its crown (.68), while an unlisted species keeps the `.5`
band, read by the decoy emit point so the single POOF type, the count from `decoyBurst`, the envelope
from `decoySpread` and the per-species escape stay unchanged, writing no entity, loot or damage
(`nativeIllusionRoles`); and the boss emit band anchors by skill — the elder's ray and the watcher's
sniff both threw their native particle work from the identical `.6`-of-body band (the ray from the
caster's chest to the prey's, the sniff pulsing its reveal from the prey's frame), so two different
boss skills read the same emit height, now a pure `emitBand(profile)` mapping reads the elder's beam a
touch higher (.64) and the watcher's reveal a touch lower (.56), while any other skill keeps the
baseline `.6` band, read by the ray's from/aim anchors and the sniff's soul pulse so the same native
ELECTRIC_SPARK beam and SCULK_SOUL reveal are emitted, the beam resolution from `ray`, the mote count
from `soulBurst` and every timed effect stay unchanged, writing no damage or attribute
(`nativeElderRay`); and the tyrant muster mark scatters by skill — the broad horde and the tight
guard call already marked with their own mote count (`muster`) but both popped that ENCHANT at the
identical `+1` body offset over the same `.3`-wide scatter at `.02`, so the two skills read the same
at the minion, now a pure `musterMark(profile)` record reads the horde's wider, faster flare
(.34/.024 at 1.0) and the guard call's fainter tap (.24/.016 at .85), while any other skill keeps the
baseline `.3` scatter at `.02` from `+1`, read by both the guard-call loop and `NativeMutantCompat.horde`
so the same ENCHANT mote type, the count from `muster`, the order keys and every reach/hold stay
unchanged, writing no damage, minion or attribute (`nativeBossPhases`); and the boss kit's last two
anonymous particle anchors are independent — the elder's pressure cage ring and the watcher's burrow
scatter both still wrote a bare inline rise (`.7` above the prey's feet and `.2` off the ground) while
every other boss emission already read an authored record, now a pure `anchorRise(profile)` mapping
reads the cage hoisting its bubble ring to chest height (.7) and the burrow scattering its souls low
(.2) with any other skill anchored at the feet, while the BUBBLE and SCULK_SOUL particles, the cage
ring shape and every self-buff stay unchanged, writing no damage, minion or attribute
(`nativeWardenStates`); and the tyrant's comeback flare is independent — its revive already read the
guard reach and the flare's mote count from `revive(species)`, but the burst itself still popped from
a bare inline `+1` body offset over a bare `.8`-wide scatter at `.03` beside every muster mark's
authored envelope (`musterMark`), now a pure `reviveFlare(species)` record reads the wide, fast
comeback flare (1.0/.8/.03) with any other species flaring nothing, while the same native ENCHANT
mote type, the mote count from `revive`, the timed `MOVEMENT_SPEED` surge and every order key stay
unchanged, writing no lives, attribute or damage (`nativeBossPhases`); and the boss kit's particle
scatter is independent — the elder's pressure cage ring and the watcher's two soul emissions all
still sized their native scatter with bare inline literals (the cage ring bobbing only vertically at
`.4`, the sniff reveal fanning uniformly at `.4/.4/.4` and `.02`, the burrow a near-flat `.05` at
`.01`), so the cage and the sniff shared the exact same `.4` spread even though they are different
skills, now a pure `scatter(profile)` record reads the cage's vertical-only bob, the sniff's uniform
fan and the burrow's tight slow flare with any other skill emitting a single confined mote, while the
same BUBBLE and SCULK_SOUL particles, the cage ring shape, `anchorRise`, `emitBand` and `soulBurst`
stay unchanged, writing no damage, minion or attribute (`nativeWardenStates`); and the two melee
flankers are independent — the vindicator's executioner and the zombified piglin's revenge hunter
used to collapse onto one identical 1-forward by 4-lateral flank cell, so two different melee species
cut to the same place even though each already ran its own MOVE primitive, now both read their own
authored flank line from the shared `flankLine(species)` table (the executioner 1/4, the revenge
hunter 2/5) while the native melee/equipment/anger and every MOVE primitive stay unchanged, writing
no damage or attribute (`nativeVindicatorRoles`); and the two wide cuts are independent — the husk's
dust assault and the zombified piglin's soul-hunter used to cut in on one identical 3-forward by
2-lateral diagonal, so two different species' wide cuts drove to byte-identical destinations even
though each already ran its own MOVE primitive, now each reads its own authored diagonal from one
pure `diagonalCut(species)` mapping (the husk 3/2, the soul-hunter 4/2.5) while the native melee/anger
and every MOVE primitive stay unchanged, writing no damage or attribute (`nativeInfantryRoles`); and
the cave spider's flank is now authored too — the spider family's tight dweller still carried a bare
inline 3-forward by 1-lateral cell while its sibling the web-spinner read the shared `flankLine`
table, now both species read their own authored cell from that one pure table (the web-spinner 2.5/2,
the cave dweller 3/1) while the native melee/venom/climbing stay unchanged, writing no damage
(`nativeSpiderRoles`).
Remaining
slices: the rest of the 146
role-by-role. Re-run CI and verify on a real client/server before any version bump.
