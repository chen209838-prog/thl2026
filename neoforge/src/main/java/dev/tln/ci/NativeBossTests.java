package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.List;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeBossTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeBossPhases(GameTestHelper h){
        var boss=h.spawnWithNoFreeWill(EntityType.WARDEN,new BlockPos(2,1,2));
        float max=boss.getMaxHealth();boss.setHealth(max);
        h.assertTrue(NativeBosses.updatePhase(boss)==1,"initial phase");
        boss.setHealth(max*.75f);h.assertTrue(NativeBosses.updatePhase(boss)==2,"75 percent");
        boss.setHealth(max*.5f);h.assertTrue(NativeBosses.updatePhase(boss)==3,"50 percent");
        boss.setHealth(max*.25f);h.assertTrue(NativeBosses.updatePhase(boss)==4,"25 percent");
        boss.setHealth(max);h.assertTrue(NativeBosses.updatePhase(boss)==4&&boss.getMaxHealth()==max,"monotonic phase; no base stat changes");
        // Every boss used to cross its phase boundaries at the same 75/50/25 percent health. Each now
        // sets its own; the watcher keeps the baseline. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.phase(NativeBosses.WARDEN,.75f)==2&&NativeBosses.phase(NativeBosses.WARDEN,.5f)==3&&NativeBosses.phase(NativeBosses.WARDEN,.25f)==4,"the watcher keeps the baseline boundaries");
        h.assertTrue(NativeBosses.phase(NativeBosses.ELDER,.8f)>NativeBosses.phase(NativeBosses.WARDEN,.8f),"the elder escalates earliest");
        h.assertTrue(NativeBosses.phase(NativeBosses.MUTANT_SKELETON,.72f)<NativeBosses.phase(NativeBosses.WARDEN,.72f),"the bonelord holds its phase longest");
        h.assertTrue(NativeBosses.threshold(NativeBosses.MUTANT_SKELETON).second()<NativeBosses.threshold(NativeBosses.ELDER).second(),"the boundaries are per boss");
        var list=NativeBosses.options(NativeBosses.MUTANT_SKELETON,4,25,false,false);
        h.assertTrue(list.contains("bone_shield")&&NativeBosses.rotate(list,"mark").equals("frost_zone"),"rotation");
        h.assertTrue(!NativeBosses.options(NativeBosses.MUTANT_SKELETON,4,25,false,true).contains("bone_shield"),"no stacking bone shield");
        h.assertTrue(NativeBosses.options(NativeBosses.ELDER,4,25,false,false).isEmpty(),"elder native AI default");
        h.assertTrue(NativeBosses.options(NativeBosses.WARDEN,4,400,false,false).isEmpty(),"range limit");
        h.assertTrue(NativeBosses.options(NativeBosses.WARDEN,2,25,false,false).contains("warden_sniff"),"warden sniff state");
        h.assertTrue(NativeBosses.options(NativeBosses.WARDEN,3,25,false,false).contains("warden_dig"),"warden dig state");
        h.assertTrue(NativeBosses.options(NativeBosses.MUTANT_ZOMBIE,3,25,false,false).contains("mutant_horde"),"mutant horde call");
        // The escalation ladder used to live as inline `phase>=2/3/4` conditionals scattered through
        // the offer gate, so the skill group a phase unlocked existed only as control flow. Each boss
        // now declares that group as an ordered (min phase, skill, gate) stage table; skillSet reads the
        // group unlocked at a phase and options is just that group trimmed by the engagement gate. Pure
        // mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,2).contains("mutant_grab")&&!NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,2).contains("mutant_horde"),"the tyrant's opening group carries only the grab");
        h.assertTrue(NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,3).contains("mutant_horde")&&!NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,3).contains("repel"),"the tyrant's mid group adds the horde and its late group the scatter");
        h.assertTrue(NativeBosses.skillSet(NativeBosses.MUTANT_SKELETON,2).contains("rally")&&!NativeBosses.skillSet(NativeBosses.MUTANT_SKELETON,2).contains("mark"),"the bonelord's opening group carries only the muster");
        h.assertTrue(NativeBosses.skillSet(NativeBosses.WARDEN,1).isEmpty()&&NativeBosses.skillSet(NativeBosses.WARDEN,2).contains("warden_sniff")&&!NativeBosses.skillSet(NativeBosses.WARDEN,2).contains("warden_dig"),"the watcher opens its states from the early phase");
        h.assertTrue(NativeBosses.skillSet(NativeBosses.ELDER,3).contains("elder_reverse")&&!NativeBosses.skillSet(NativeBosses.ELDER,3).contains("elder_cage"),"the elder unlocks its cage last");
        h.assertTrue(NativeBosses.skillSet("minecraft:zombie",4).isEmpty(),"a species without a stage table fields no group");
        // The ladder is monotonic: every group contains the one below it, so a later phase never drops a
        // skill an earlier phase could field. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,2).stream().allMatch(NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,3)::contains)&&NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,3).stream().allMatch(NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,4)::contains),"the tyrant's ladder never drops a skill");
        h.assertTrue(NativeBosses.skillSet(NativeBosses.WARDEN,2).stream().allMatch(NativeBosses.skillSet(NativeBosses.WARDEN,3)::contains)&&NativeBosses.skillSet(NativeBosses.WARDEN,3).stream().allMatch(NativeBosses.skillSet(NativeBosses.WARDEN,4)::contains),"the watcher's ladder never drops a skill");
        // The offer gate and the skill group must read the same source: at point blank with no shield up
        // the offered set for each boss is exactly its phase group, a skill leaves that set the moment its
        // distance gate fails, and a raised shield drops the bone shield from it. Pure mapping, no world.
        h.assertTrue(NativeBosses.options(NativeBosses.MUTANT_ZOMBIE,4,0,true,false).equals(NativeBosses.skillSet(NativeBosses.MUTANT_ZOMBIE,4)),"the tyrant offers exactly its group at point blank");
        h.assertTrue(NativeBosses.options(NativeBosses.WARDEN,4,0,true,false).equals(NativeBosses.skillSet(NativeBosses.WARDEN,4)),"the watcher offers exactly its group at point blank");
        h.assertTrue(NativeBosses.options(NativeBosses.ELDER,4,0,true,false).equals(NativeBosses.skillSet(NativeBosses.ELDER,4)),"the elder offers exactly its group at point blank");
        h.assertTrue(NativeBosses.options(NativeBosses.MUTANT_SKELETON,4,0,true,true).equals(NativeBosses.skillSet(NativeBosses.MUTANT_SKELETON,4).stream().filter(s->!s.equals("bone_shield")).toList()),"a raised shield drops the bone shield from the offered group");
        h.assertTrue(NativeBosses.options(NativeBosses.MUTANT_SKELETON,4,256,true,false).equals(NativeBosses.skillSet(NativeBosses.MUTANT_SKELETON,4).stream().filter(s->s.equals("rally")||s.equals("bone_shield")).toList()),"a skill leaves the offered group once its distance gate fails");
        // The watcher's four skills and the elder's four used to share one identical engagement reach
        // (100). Each skill now owns its own reach. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.range("warden_sniff")>NativeBossActions.range("warden_darkness")&&NativeBossActions.range("warden_darkness")>NativeBossActions.range("warden_dig")&&NativeBossActions.range("warden_dig")>NativeBossActions.range("warden_roar"),"the watcher's skills each carry their own reach");
        h.assertTrue(NativeBossActions.range("mutant_horde")>NativeBossActions.range("mutant_guard_call")&&NativeBossActions.range("mutant_guard_call")>NativeBossActions.range("mutant_consume")&&NativeBossActions.range("mutant_consume")>NativeBossActions.range("mutant_grab"),"the tyrant's skills each carry their own reach");
        h.assertTrue(NativeBossActions.range("elder_pressure")>NativeBossActions.range("elder_ray")&&NativeBossActions.range("elder_ray")>NativeBossActions.range("elder_reverse")&&NativeBossActions.range("elder_reverse")>NativeBossActions.range("elder_cage"),"the elder's skills each carry their own reach");
        // elder_reverse and mutant_grab used to share one knockback line (slowdown + a fixed shove
        // away from the caster). Each now carries its own grip: the elder washes prey back downstream,
        // the tyrant drags it in. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.grip("elder_reverse")>0&&NativeBossActions.grip("mutant_grab")<0,"the elder shoves downstream while the tyrant drags its prey in");
        h.assertTrue(NativeBossActions.grip("warden_roar")==0&&NativeBossActions.grip("mutant_horde")==0,"a non-gripping skill keeps the baseline");
        // The warden's roar also staggered its prey with a native knockback, but it wrote that burst as
        // a bare inline literal while the two grip skills already read their shove from grip(profile).
        // The roar now reads its own outward burst. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.roar("warden_roar").push()>0,"the roar bursts prey outward");
        h.assertTrue(NativeBossActions.roar("warden_roar").push()!=Math.abs(NativeBossActions.grip("elder_reverse"))&&NativeBossActions.roar("warden_roar").push()!=Math.abs(NativeBossActions.grip("mutant_grab")),"the roar burst is its own push");
        h.assertTrue(NativeBossActions.roar("elder_reverse").push()==0&&NativeBossActions.roar("mutant_horde").push()==0,"a skill that does not roar keeps the baseline");
        // Every boss skill used to write its native effect for one inline magic window (the warden's
        // darkness and burrow both ran 60t, its roar shared 40t with the two grips, the sniff and the
        // cage coincided at 100t). Each now owns its own effect window. Pure mapping, so the assertions
        // need no world.
        h.assertTrue(NativeBossActions.duration("elder_cage")>NativeBossActions.duration("elder_pressure"),"the cage pins prey longer than the pressure field");
        h.assertTrue(NativeBossActions.duration("elder_pressure")<NativeBossActions.duration("warden_darkness"),"the open pressure field releases sooner than the warden's darkness");
        h.assertTrue(NativeBossActions.duration("warden_sniff")>NativeBossActions.duration("warden_darkness")&&NativeBossActions.duration("warden_darkness")>NativeBossActions.duration("warden_dig")&&NativeBossActions.duration("warden_dig")>NativeBossActions.duration("warden_roar"),"the watcher's skills each carry their own window");
        h.assertTrue(NativeBossActions.duration("elder_ray")>NativeBossActions.duration("elder_reverse")&&NativeBossActions.duration("elder_reverse")>NativeBossActions.duration("mutant_grab"),"the elder's timed skills each carry their own window");
        h.assertTrue(NativeBossActions.duration("warden_sniff")!=NativeBossActions.duration("elder_cage")&&NativeBossActions.duration("warden_darkness")!=NativeBossActions.duration("elder_reverse"),"the warden and the elder no longer share a window");
        // mutant_horde and mutant_guard_call used to carry inline magic numbers for how far their undead
        // call reached, how many it mustered and how long it held. Each now reads its own call signature
        // from one pure mapping. Pure, so the assertions need no world.
        h.assertTrue(NativeBossActions.call("mutant_horde").radius()>NativeBossActions.call("mutant_guard_call").radius(),"the horde sweeps a wider net than the guard call");
        h.assertTrue(NativeBossActions.call("mutant_horde").count()>NativeBossActions.call("mutant_guard_call").count(),"the horde musters more than the guard call");
        h.assertTrue(NativeBossActions.call("mutant_horde").ticks()>NativeBossActions.call("mutant_guard_call").ticks(),"the horde holds its order longer than the guard call");
        // The tyrant's two muster skills used to mark every re-ordered minion with the identical inline
        // six-mote ENCHANT burst, so the tight guard call and the broad horde read the same at the
        // minion. Each now marks its own way. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.muster("mutant_horde").motes()>NativeBossActions.muster("mutant_guard_call").motes(),"the broad horde marks its minions brighter than the tight guard call");
        h.assertTrue(NativeBossActions.muster("mutant_horde").motes()!=NativeBossActions.muster("mutant_guard_call").motes(),"the muster mark is per skill");
        h.assertTrue(NativeBossActions.muster("mutant_grab").motes()==6,"a non-muster skill keeps the baseline mark");
        // The tyrant's two muster skills already marked with their own mote count, but both popped that
        // ENCHANT at the identical +1 body offset over the same .3-wide scatter at .02, so the tight
        // guard call and the broad horde read the same at the minion. Each now marks its own way. Pure
        // mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.musterMark("mutant_horde").spread()>NativeBossActions.musterMark("mutant_guard_call").spread(),"the broad horde scatters its mark wider than the tight guard call");
        h.assertTrue(NativeBossActions.musterMark("mutant_horde").speed()>NativeBossActions.musterMark("mutant_guard_call").speed(),"the broad horde flings its mark faster than the tight guard call");
        h.assertTrue(NativeBossActions.musterMark("mutant_horde").height()!=NativeBossActions.musterMark("mutant_guard_call").height(),"each muster marks at its own body offset");
        h.assertTrue(NativeBossActions.musterMark("mutant_grab").height()==1.0&&NativeBossActions.musterMark("mutant_grab").spread()==.3&&NativeBossActions.musterMark("mutant_grab").speed()==.02,"a non-muster skill keeps the baseline mark envelope");
        // The tyrant's two minion-dependent skills each gated eligibility on a bare inline scan radius
        // (the broad horde a twelve-block net, the corpse consume only five), while every other tyrant
        // shape already read its own record. Each now reads its own muster reach. Pure mapping, so the
        // assertions need no world.
        h.assertTrue(NativeBossActions.musterReach("mutant_horde")>NativeBossActions.musterReach("mutant_consume"),"the broad horde sweeps a wider net of its summons than the corpse consume");
        h.assertTrue(NativeBossActions.musterReach("mutant_horde")==NativeBossActions.call("mutant_horde").radius(),"the horde scans over exactly the net it commands");
        h.assertTrue(NativeBossActions.musterReach("mutant_consume")!=NativeBossActions.musterReach("mutant_horde"),"the muster reach is per skill");
        h.assertTrue(NativeBossActions.musterReach("mutant_grab")==0&&NativeBossActions.musterReach("warden_roar")==0,"a skill that commands no minions scans none");
        // The three rally-bearing bosses used to fall through to the base captain rally (16 blocks /
        // 80t), so they all mustered their minions identically. Each now gathers its own. Pure mapping,
        // so the assertions need no world.
        var tyrantRally=NativeTactics.order(NativeBosses.MUTANT_ZOMBIE,"rally");
        var bonelordRally=NativeTactics.order(NativeBosses.MUTANT_SKELETON,"rally");
        var elderRally=NativeTactics.order(NativeBosses.ELDER,"rally");
        h.assertTrue(tyrantRally!=null&&bonelordRally!=null&&elderRally!=null,"boss rally orders");
        h.assertTrue(!tyrantRally.equals(bonelordRally)&&!bonelordRally.equals(elderRally)&&!tyrantRally.equals(elderRally),"each boss rallies on its own order");
        h.assertTrue(elderRally.radius()>tyrantRally.radius(),"the elder musters widest");
        h.assertTrue(bonelordRally.ticks()>tyrantRally.ticks(),"the bonelord holds its muster longest");
        h.assertTrue(!tyrantRally.equals(NativeTactics.commandOrder("rally")),"the tyrant no longer falls back to the base rally");
        // The mutant skeleton's three arrow modes used to share one bare inline weave — a single
        // .85/.15/.12 blend with hard-coded window ages (.25 float / 6 commit / 8..16 seek) that no
        // test could tell apart. Each mode now carries its own authored arc. Pure mapping, so the
        // assertions need no world.
        h.assertTrue(NativeMutantArrows.arc(1).launch()>0&&NativeMutantArrows.arc(2).launch()==0&&NativeMutantArrows.arc(0).launch()==0,"only the homing bolt floats on its launch speed");
        h.assertTrue(NativeMutantArrows.arc(2).guide()>NativeMutantArrows.arc(0).guide()&&NativeMutantArrows.arc(0).guide()>NativeMutantArrows.arc(1).guide(),"the seeker guides hardest, the weave gently, the float not at all");
        h.assertTrue(NativeMutantArrows.arc(0).drift()>0&&NativeMutantArrows.arc(1).drift()==0&&NativeMutantArrows.arc(2).drift()==0,"only the default weave drifts sideways");
        h.assertTrue(NativeMutantArrows.arc(1).to()<NativeMutantArrows.arc(2).from(),"the homing bolt commits before the seeker's window opens");
        h.assertTrue(NativeMutantArrows.arc(2).from()!=NativeMutantArrows.arc(0).from()&&NativeMutantArrows.arc(2).to()!=NativeMutantArrows.arc(0).to(),"the seeker and the weave fly their own windows");
        // The homing bolt's launch commit still floored at one bare inline `.2`; the arc now carries
        // its own launch-commit floor. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMutantArrows.arc(1).launchFloor()>NativeMutantArrows.arc(0).launchFloor()&&NativeMutantArrows.arc(1).launchFloor()>NativeMutantArrows.arc(2).launchFloor(),"only the homing bolt floors its launch commit");
        h.assertTrue(NativeMutantArrows.arc(1).launchFloor()==.2&&NativeMutantArrows.arc(2).launchFloor()==0,"the homing bolt commits at a fifth of its launch speed and the flat modes need no floor");
        // The three arrow modes wove their own arcs but still expired on one shared inline 32-tick
        // lifetime and leashed to the boss over one identical 32-block squared reach, so all three died
        // and broke tether at the exact same moment and distance. Each mode now flies its own budget.
        // Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMutantArrows.leash(1).age()<NativeMutantArrows.leash(0).age()&&NativeMutantArrows.leash(1).reach()<NativeMutantArrows.leash(0).reach(),"the homing bolt leashes shortest and tightest");
        h.assertTrue(NativeMutantArrows.leash(2).age()!=NativeMutantArrows.leash(1).age()&&NativeMutantArrows.leash(2).reach()!=NativeMutantArrows.leash(1).reach(),"the seeker hunts on its own leash");
        h.assertTrue(NativeMutantArrows.leash(0).age()>NativeMutantArrows.leash(2).age(),"the widest weave flies longest");
        h.assertTrue(NativeMutantArrows.leash(9).age()==32&&NativeMutantArrows.leash(9).reach()==32,"an unknown mode keeps the baseline leash");
        // The three arrow modes wove their own arcs and leashes but still steered inside one shared
        // inline speed clamp — a bare `Math.min(2.8,Math.max(.2,...))` on both the live delta and the
        // homing bolt's launch commit. Each mode now steers within its own clamp. Pure mapping.
        h.assertTrue(NativeMutantArrows.speed(1).cap()>NativeMutantArrows.speed(2).cap()&&NativeMutantArrows.speed(2).cap()>NativeMutantArrows.speed(0).cap(),"the homing bolt steers fastest and the weave gentlest");
        h.assertTrue(NativeMutantArrows.speed(1).floor()>NativeMutantArrows.speed(0).floor(),"the homing bolt holds a higher floor than the weave");
        h.assertTrue(NativeMutantArrows.speed(9).cap()==2.8&&NativeMutantArrows.speed(9).floor()==.2,"an unknown mode keeps the baseline speed clamp");
        // The boss offer gate used raw inline literals for four skills — repel (64), mark (144),
        // frost_zone (100) and boss_illusion (144) — while every other skill already offered over its
        // authored reach, so the two illusionists both offered boss_illusion over one identical 144 and
        // the two shockers both offered repel over one identical 64. Each now offers over its own reach.
        // Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.offer(NativeBosses.ELDER,"boss_illusion").reach()>NativeBosses.offer(NativeBosses.MUTANT_SKELETON,"boss_illusion").reach(),"the elder floods a wider hall with doubles than the boneshard skeleton");
        h.assertTrue(NativeBosses.offer(NativeBosses.WARDEN,"repel").reach()>NativeBosses.offer(NativeBosses.MUTANT_ZOMBIE,"repel").reach(),"the watcher offers its scatter wider than the tyrant");
        h.assertTrue(NativeBosses.offer(NativeBosses.MUTANT_SKELETON,"mark").reach()!=NativeBosses.offer(NativeBosses.MUTANT_SKELETON,"frost_zone").reach(),"the bonelord's mark and frost offer over their own reaches");
        h.assertTrue(NativeBosses.offer(NativeBosses.MUTANT_ZOMBIE,"mutant_grab").reach()==NativeBossActions.range("mutant_grab"),"an unlisted skill keeps its authored reach");
        h.assertTrue(NativeBosses.offer("minecraft:zombie","repel").reach()==64,"a species without its own offer keeps the baseline repel reach");
        // The offer gate and the execute gate must agree. The two skills that live outside the
        // NativeBossActions table — repel and boss_illusion — used to offer over a wider authored reach
        // than the generic range they executed within, so the boss listed a band it could never fire
        // in. NativeBosses.reach now reads the authored offer at both gates. Pure mapping, no world.
        h.assertTrue(NativeBosses.reach(NativeBosses.WARDEN,"repel")==NativeBosses.offer(NativeBosses.WARDEN,"repel").reach()&&NativeBosses.reach(NativeBosses.WARDEN,"repel")>NativeSkills.range("repel"),"the watcher engages repel over its offered reach");
        h.assertTrue(NativeBosses.reach(NativeBosses.ELDER,"boss_illusion")==NativeBosses.offer(NativeBosses.ELDER,"boss_illusion").reach()&&NativeBosses.reach(NativeBosses.ELDER,"boss_illusion")>NativeSkills.range("boss_illusion"),"the elder engages boss_illusion over its offered reach");
        h.assertTrue(NativeBosses.reach(NativeBosses.MUTANT_ZOMBIE,"repel")==NativeSkills.range("repel")&&NativeBosses.reach(NativeBosses.MUTANT_SKELETON,"boss_illusion")==NativeSkills.range("boss_illusion"),"a boss whose offer sits inside the generic reach keeps it");
        // The two boss illusions used to share the default silhouette, lifetime and burst with every
        // caster; each now reads its own authored illusion shape. The boss_illusion skill had no direct
        // assertion, so the two boss phantoms are pinned here. Pure mapping, so no world is needed.
        h.assertTrue(NativeIllusions.illusionOffset(NativeBosses.MUTANT_SKELETON).z()>0&&NativeIllusions.illusionOffset(NativeBosses.ELDER).x()>NativeIllusions.illusionOffset(NativeBosses.MUTANT_SKELETON).x(),"the bone phantoms fan forward and the elder throws its doubles wide");
        h.assertTrue(NativeIllusions.illusionLifetime(NativeBosses.ELDER)>NativeIllusions.illusionLifetime(NativeBosses.MUTANT_SKELETON)&&NativeIllusions.illusionLifetime(NativeBosses.MUTANT_SKELETON)!=NativeIllusions.illusionLifetime("minecraft:enderman"),"each boss phantom keeps its own lifetime");
        h.assertTrue(NativeIllusions.poofBurst(NativeBosses.ELDER)>NativeIllusions.poofBurst(NativeBosses.MUTANT_SKELETON)&&NativeIllusions.poofBurst(NativeBosses.MUTANT_SKELETON)>NativeIllusions.poofBurst("minecraft:evoker"),"the boss doubles burst brighter than the evoker");
        h.assertTrue(NativeIllusions.poofSpread(NativeBosses.ELDER).x()>NativeIllusions.poofSpread(NativeBosses.MUTANT_SKELETON).x(),"the elder doubles scatter wider than the bone phantoms");
        h.assertTrue(NativeIllusions.volley(NativeBosses.ELDER).perSide()>NativeIllusions.volley(NativeBosses.MUTANT_SKELETON).perSide(),"the elder throws the widest double fan");
        // Every boss used to re-arm its next skill on one identical 300-tick cooldown, so the tyrant,
        // the bonelord, the watcher and the elder all cycled their kits in lockstep. Each now re-arms on
        // its own window; the elder keeps the baseline. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.bossCooldown(NativeBosses.WARDEN)>NativeBosses.bossCooldown(NativeBosses.ELDER),"the watcher winds up longer than the baseline");
        h.assertTrue(NativeBosses.bossCooldown(NativeBosses.MUTANT_SKELETON)<NativeBosses.bossCooldown(NativeBosses.ELDER),"the bonelord cycles its kit faster than the baseline");
        h.assertTrue(NativeBosses.bossCooldown(NativeBosses.MUTANT_ZOMBIE)!=NativeBosses.bossCooldown(NativeBosses.WARDEN),"the re-arm window is per boss");
        h.assertTrue(NativeBosses.bossCooldown("minecraft:zombie")==300&&NativeBosses.bossCooldown(NativeBosses.ELDER)==300,"a species without its own cooldown keeps the baseline");
        // Every boss also polled the battlefield on one identical ten-tick beat (the shared
        // `floorMod(tick+hash,10)` gate), so the tyrant, the bonelord, the watcher and the elder all
        // re-read their phase and scanned for a skill on the same tick. Each boss now considers on its
        // own cadence. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.considerEvery(NativeBosses.WARDEN)<NativeBosses.considerEvery(NativeBosses.MUTANT_SKELETON)&&NativeBosses.considerEvery(NativeBosses.MUTANT_SKELETON)<NativeBosses.considerEvery(NativeBosses.MUTANT_ZOMBIE),"the watcher reads the field fastest, the bonelord a beat later and the tyrant slower");
        h.assertTrue(NativeBosses.considerEvery(NativeBosses.MUTANT_ZOMBIE)<NativeBosses.considerEvery(NativeBosses.ELDER),"the elder lumbers slowest of all");
        h.assertTrue(NativeBosses.considerEvery(NativeBosses.WARDEN)!=NativeBosses.considerEvery(NativeBosses.ELDER)&&NativeBosses.considerEvery(NativeBosses.MUTANT_SKELETON)!=NativeBosses.considerEvery(NativeBosses.MUTANT_ZOMBIE),"the consideration beat is per boss");
        h.assertTrue(NativeBosses.considerEvery("minecraft:zombie")==10&&NativeBosses.considerEvery(NativeBosses.ELDER)!=10,"a species without its own cadence keeps the baseline");
        // The tyrant's revive synergy used to surge every surviving minion for one identical 100-tick
        // speed window, so the husk, the plain zombie and the zombie villager rejoined the fight
        // exactly the same way. Each minion species now surges on its own window. Pure mapping, so the
        // assertions need no world.
        h.assertTrue(NativeMutantCompat.reviveSurge("minecraft:husk")>NativeMutantCompat.reviveSurge("minecraft:zombie"),"the husk shrugs off the downing longest");
        h.assertTrue(NativeMutantCompat.reviveSurge("minecraft:zombie_villager")<NativeMutantCompat.reviveSurge("minecraft:zombie"),"the zombie villager rallies briefly");
        h.assertTrue(NativeMutantCompat.reviveSurge("minecraft:husk")!=NativeMutantCompat.reviveSurge("minecraft:zombie_villager"),"the revive window is per minion species");
        h.assertTrue(NativeMutantCompat.reviveSurge("minecraft:skeleton")==100&&NativeMutantCompat.reviveSurge("minecraft:zombie")==100,"a minion without its own window keeps the baseline");
        // The tyrant's downing vigil used to march every idle nearby guard back onto the boss over one
        // anonymous nine-block squared reach, so the husk, the plain zombie and the zombie villager
        // all closed in from the exact same standoff. Each minion species now keeps its own vigil
        // band. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMutantCompat.guardClose("minecraft:husk")>NativeMutantCompat.guardClose("minecraft:zombie"),"the husk keeps a wider vigil than the baseline");
        h.assertTrue(NativeMutantCompat.guardClose("minecraft:zombie_villager")<NativeMutantCompat.guardClose("minecraft:zombie"),"the zombie villager huddles in tightest");
        h.assertTrue(NativeMutantCompat.guardClose("minecraft:husk")!=NativeMutantCompat.guardClose("minecraft:zombie_villager"),"the vigil band is per minion species");
        h.assertTrue(NativeMutantCompat.guardClose("minecraft:skeleton")==9.0&&NativeMutantCompat.guardClose("minecraft:zombie")==9.0,"a minion without its own vigil band keeps the baseline");
        // The vigil march itself used one shared bare `1` speed for every minion species; each now pads
        // back at its own pace. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMutantCompat.guardSpeed("minecraft:zombie_villager")>NativeMutantCompat.guardSpeed("minecraft:zombie"),"the zombie villager scurries back quickest");
        h.assertTrue(NativeMutantCompat.guardSpeed("minecraft:husk")<NativeMutantCompat.guardSpeed("minecraft:zombie"),"the husk trudges its wider vigil slower");
        h.assertTrue(NativeMutantCompat.guardSpeed("minecraft:husk")!=NativeMutantCompat.guardSpeed("minecraft:zombie_villager"),"the vigil march is per minion species");
        h.assertTrue(NativeMutantCompat.guardSpeed("minecraft:skeleton")==1.0&&NativeMutantCompat.guardSpeed("minecraft:zombie")==1.0,"a minion without its own pace keeps the baseline");
        // The tyrant's revive talent used to scan its minions over a bare inline eight blocks (at both
        // the downing guard and the revive surge) and flare its comeback with a bare inline twenty-four
        // ENCHANT motes. It now reads its own authored signature. Pure mapping, no world.
        h.assertTrue(NativeMutantCompat.revive(NativeBosses.MUTANT_ZOMBIE).reach()>0&&NativeMutantCompat.revive(NativeBosses.MUTANT_ZOMBIE).motes()>0,"the tyrant carries its own revive muster and flare");
        h.assertTrue(NativeMutantCompat.revive(NativeBosses.MUTANT_ZOMBIE).reach()!=NativeBossActions.musterReach("mutant_horde")&&NativeMutantCompat.revive(NativeBosses.MUTANT_ZOMBIE).reach()!=NativeBossActions.musterReach("mutant_consume"),"the revive muster is its own reach, not a skill muster");
        h.assertTrue(NativeMutantCompat.revive(NativeBosses.MUTANT_ZOMBIE).motes()!=NativeBossActions.muster("mutant_horde").motes()&&NativeMutantCompat.revive(NativeBosses.MUTANT_ZOMBIE).motes()!=NativeBossActions.muster("mutant_guard_call").motes(),"the comeback flare is its own burst, not a muster mark");
        // The tyrant's comeback flare already read its reach and mote count from revive(species), but its
        // body offset, scatter and speed were still bare inline literals — the last anonymous comeback
        // burst beside every muster mark's authored envelope (musterMark). The flare now reads its own.
        // Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMutantCompat.reviveFlare(NativeBosses.MUTANT_ZOMBIE).height()>0&&NativeMutantCompat.reviveFlare(NativeBosses.MUTANT_ZOMBIE).spread()>0&&NativeMutantCompat.reviveFlare(NativeBosses.MUTANT_ZOMBIE).speed()>0,"the tyrant flares its comeback from its own envelope");
        h.assertTrue(NativeMutantCompat.reviveFlare(NativeBosses.MUTANT_ZOMBIE).spread()!=NativeBossActions.musterMark("mutant_horde").spread()&&NativeMutantCompat.reviveFlare(NativeBosses.MUTANT_ZOMBIE).speed()!=NativeBossActions.musterMark("mutant_guard_call").speed(),"the comeback flare is its own envelope, not a muster mark");
        h.assertTrue(NativeMutantCompat.reviveFlare("minecraft:wither").spread()==0&&NativeMutantCompat.reviveFlare("minecraft:skeleton").height()==0,"a species that fields no revive flares nothing");
        h.assertTrue(NativeMutantCompat.revive("minecraft:wither").reach()==0&&NativeMutantCompat.revive("minecraft:skeleton").motes()==0,"a species that fields no revive summons nothing");
        // The summoner-identify scan and the tyrant lifecycle vigil used to run for every mob on one
        // shared bare twenty-tick poll, so the husk, the plain zombie, the zombie villager host and the
        // downed tyrant were all re-read on the exact same beat. Each species now scans on its own
        // cadence. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMutantCompat.scanEvery(NativeBosses.MUTANT_ZOMBIE)<NativeMutantCompat.scanEvery("minecraft:zombie_villager")&&NativeMutantCompat.scanEvery("minecraft:zombie_villager")<NativeMutantCompat.scanEvery("minecraft:husk"),"the tyrant watches its lives quickest and the husk shrugs the slowest");
        h.assertTrue(NativeMutantCompat.scanEvery("minecraft:husk")>NativeMutantCompat.scanEvery("minecraft:zombie"),"the husk re-reads its summon slower than the baseline zombie");
        h.assertTrue(NativeMutantCompat.scanEvery(NativeBosses.MUTANT_ZOMBIE)!=NativeMutantCompat.scanEvery("minecraft:zombie_villager")&&NativeMutantCompat.scanEvery("minecraft:husk")!=NativeMutantCompat.scanEvery("minecraft:zombie"),"the scan cadence is per species");
        h.assertTrue(NativeMutantCompat.scanEvery("minecraft:zombie")==20&&NativeMutantCompat.scanEvery("minecraft:skeleton")==20,"a species outside the summoner family keeps the baseline cadence");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeBossPhases");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeBossBar(GameTestHelper h){
        var boss=h.spawnWithNoFreeWill(EntityType.WARDEN,new BlockPos(2,1,2));
        var bar=new net.minecraft.server.level.ServerBossEvent(boss.getDisplayName(),net.minecraft.world.BossEvent.BossBarColor.RED,net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10);
        float max=boss.getMaxHealth();
        for(int phase=1;phase<=4;phase++){
            boss.setHealth(max*(5-phase)/4f);
            int actual=NativeBosses.updatePhase(boss);
            NativeBosses.style(bar,boss,actual);
            h.assertTrue(actual==phase&&bar.getName().getString().equals("深渊守望者 · 阶段 "+phase+"/4"),"correct stage label");
            h.assertTrue(bar.getColor()==net.minecraft.world.BossEvent.BossBarColor.PINK&&bar.getOverlay()==NativeBosses.overlay(phase),"the bar keeps its fixed magenta colour while the notches follow the phase");
            h.assertTrue(Math.abs(bar.getProgress()-(5-phase)/4f)<.001,"actual health progress");
        }
        boss.setHealth(max);NativeBosses.style(bar,boss,NativeBosses.updatePhase(boss));
        h.assertTrue(bar.getName().getString().endsWith("4/4")&&bar.getProgress()==1f,"healing preserves phase and updates HP");
        h.assertTrue(NativeBosses.phaseTitle(NativeBosses.ELDER,boss.getDisplayName(),3).getString().equals("深海君主 · 阶段 3/4"),"elder label");
        h.assertTrue(NativeBosses.phaseTitle(NativeBosses.MUTANT_ZOMBIE,boss.getDisplayName(),1).getString().equals("尸骸暴君 · 阶段 1/4"),"mutant zombie label");
        h.assertTrue(NativeBosses.phaseTitle(NativeBosses.MUTANT_SKELETON,boss.getDisplayName(),4).getString().equals("白骨君王 · 阶段 4/4"),"mutant skeleton label");
        // Every boss used to flood its health bar to players within one identical 48 blocks, so the
        // tyrant, the bonelord, the watcher and the elder all reached the same audience. Each now
        // announces itself over its own radius; the elder widest, the boneshard skeleton closest, and
        // any unrecognised boss keeps the baseline. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.barRange(NativeBosses.ELDER)>NativeBosses.barRange(NativeBosses.WARDEN)&&NativeBosses.barRange(NativeBosses.WARDEN)>NativeBosses.barRange(NativeBosses.MUTANT_ZOMBIE)&&NativeBosses.barRange(NativeBosses.MUTANT_ZOMBIE)>NativeBosses.barRange(NativeBosses.MUTANT_SKELETON),"each boss broadcasts its bar over its own ring");
        h.assertTrue(NativeBosses.barRange("minecraft:zombie")==48,"a species without its own bar range keeps the baseline");
        // The bar's phase visual was a bare PROGRESS for every stage, so nothing about the bar said which
        // phase the boss was in beyond the label. The notch pattern now frays with the phase while the
        // magenta colour stays fixed. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBosses.overlay(1)==net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_6&&NativeBosses.overlay(2)==net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10&&NativeBosses.overlay(3)==net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_12&&NativeBosses.overlay(4)==net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_20,"each phase frays the bar into more notches");
        h.assertTrue(NativeBosses.overlay(0)==NativeBosses.overlay(1)&&NativeBosses.overlay(9)==NativeBosses.overlay(4),"the notch pattern clamps to the phase range");
        // A boss bar must never double up on the one Boss AI Tweaks injects into the elder guardian.
        // Whether we own, reuse or step aside used to be inline control flow; it is now one pure mapping.
        h.assertTrue(NativeBosses.barSource(NativeBosses.ELDER,true,true)==NativeBosses.BarSource.REUSE,"the elder reuses the injected bar instead of duplicating it");
        h.assertTrue(NativeBosses.barSource(NativeBosses.ELDER,true,false)==NativeBosses.BarSource.SKIP,"a missing elder bar is never replaced while Boss AI Tweaks owns it");
        h.assertTrue(NativeBosses.barSource(NativeBosses.ELDER,false,false)==NativeBosses.BarSource.OWN&&NativeBosses.barSource(NativeBosses.WARDEN,true,true)==NativeBosses.BarSource.OWN,"without Boss AI Tweaks every boss owns its bar");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeBossBar");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeProjectileDefense(GameTestHelper h){
        var n=new CompoundTag();n.putInt(NativeProjectileDefense.BONE_COUNT,3);n.putLong(NativeProjectileDefense.BONE_UNTIL,160);
        h.assertTrue(NativeProjectileDefense.consume(n,0)&&NativeProjectileDefense.consume(n,0)&&NativeProjectileDefense.consume(n,0)&&!NativeProjectileDefense.consume(n,0),"three charges only");
        n.putInt(NativeProjectileDefense.BONE_COUNT,3);h.assertTrue(NativeProjectileDefense.charges(n,160)==0,"shield expiry");
        // The shield's layers and window used to be inline literals; they are now a per-species
        // authored signature. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeProjectileDefense.boneShield(NativeBosses.MUTANT_SKELETON).layers()==3&&NativeProjectileDefense.boneShield(NativeBosses.MUTANT_SKELETON).ticks()==160,"the bonelord raises its authored shield");
        h.assertTrue(NativeProjectileDefense.boneShield(NativeBosses.WARDEN).layers()==0&&NativeProjectileDefense.boneShield("minecraft:skeleton").ticks()==0,"a species that fields no shield carries none");
        // The shield indicator's orbit used to be one inline shape — a chest-high band, a fixed ring
        // and a fixed spin — while the elder's cage/ray and the tyrant's corpse shield already read
        // authored records. The shield now reads its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeProjectileDefense.boneOrbit(NativeBosses.MUTANT_SKELETON).rise()==.6&&NativeProjectileDefense.boneOrbit(NativeBosses.MUTANT_SKELETON).radius()==.7&&NativeProjectileDefense.boneOrbit(NativeBosses.MUTANT_SKELETON).spin()==.2,"the bonelord orbits its authored shards");
        h.assertTrue(NativeProjectileDefense.boneOrbit(NativeBosses.WARDEN).radius()==0&&NativeProjectileDefense.boneOrbit("minecraft:skeleton").rise()==0,"a species that raises no shield orbits nothing");
        // The orbit's per-layer mote count was still a bare inline 1 while every neighbouring emission
        // already reads an authored record. The orbit now reads its own density. Pure mapping, no world.
        h.assertTrue(NativeProjectileDefense.boneOrbit(NativeBosses.MUTANT_SKELETON).motes()==1,"the bonelord orbits its authored per-layer density");
        h.assertTrue(NativeProjectileDefense.boneOrbit(NativeBosses.MUTANT_SKELETON).motes()>NativeProjectileDefense.boneOrbit(NativeBosses.WARDEN).motes()&&NativeProjectileDefense.boneOrbit("minecraft:skeleton").motes()==0,"a species that raises no shield orbit emits no mote");
        // The shard's ring stride was still one more bare inline `Math.PI*2/3` while the same orbit's
        // band, ring, spin and density already read the authored record. The orbit now reads its own
        // stride. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeProjectileDefense.boneOrbit(NativeBosses.MUTANT_SKELETON).stride()==Math.PI*2/3,"the bonelord rings its shards on its authored stride");
        h.assertTrue(NativeProjectileDefense.boneOrbit(NativeBosses.MUTANT_SKELETON).stride()>NativeProjectileDefense.boneOrbit(NativeBosses.WARDEN).stride()&&NativeProjectileDefense.boneOrbit("minecraft:skeleton").stride()==0,"a species that raises no shield rings no shard");
        h.assertTrue(!NativeProjectileDefense.arrow("minecraft:trident")&&!NativeProjectileDefense.arrow("mod:bullet"),"excluded projectiles");
        h.assertTrue(NativeProjectileDefense.protectable("mutantmonsters:mutant_arrow")&&NativeProjectileDefense.protectable("minecraft:arrow"),"bodyguards intercept vanilla and mutant arrows");
        h.assertTrue(!NativeProjectileDefense.protectable("minecraft:snowball")&&!NativeProjectileDefense.protectable("minecraft:trident"),"snowballs and tridents never intercepted");
        // The bodyguard's interception reach and cooldown used to be one inline 6-block / 80-tick shape
        // for every protector; they are now a per-species authored signature. Pure mapping, no world.
        h.assertTrue(NativeProjectileDefense.intercept(NativeProjectileDefense.SNOW).radius()==6.0&&NativeProjectileDefense.intercept(NativeProjectileDefense.SNOW).cooldown()==80,"the authored mutant bodyguard keeps its interception reach");
        h.assertTrue(NativeProjectileDefense.intercept("minecraft:snow_golem").radius()<NativeProjectileDefense.intercept(NativeProjectileDefense.SNOW).radius()&&NativeProjectileDefense.intercept("minecraft:snow_golem").cooldown()<NativeProjectileDefense.intercept(NativeProjectileDefense.SNOW).cooldown(),"a plain snow golem guards a tighter net");
        h.assertTrue(NativeProjectileDefense.intercept("minecraft:wither").radius()==NativeProjectileDefense.intercept("minecraft:snow_golem").radius()&&NativeProjectileDefense.intercept("minecraft:wither").cooldown()==NativeProjectileDefense.intercept("minecraft:snow_golem").cooldown(),"an unrecognised protector falls back to the baseline");
        // The projectile-defense feedback used to emit one identical 12-mote burst for every protector —
        // the bone shield's block, the corpse shield's sacrifice and the snow bodyguard's interception
        // all flashed the same count, so the two bosses' shields read alike. Each protector now scatters
        // its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeProjectileDefense.feedback(NativeProjectileDefense.SNOW).motes()>NativeProjectileDefense.feedback(NativeBosses.MUTANT_SKELETON).motes(),"the snow bodyguard puffs widest on its interception");
        h.assertTrue(NativeProjectileDefense.feedback(NativeBosses.MUTANT_SKELETON).motes()>NativeProjectileDefense.feedback(NativeBosses.MUTANT_ZOMBIE).motes(),"the bone shield shatters brighter than the corpse sacrifice");
        h.assertTrue(NativeProjectileDefense.feedback(NativeBosses.MUTANT_SKELETON).motes()!=NativeProjectileDefense.feedback(NativeBosses.MUTANT_ZOMBIE).motes(),"the boss shield feedback is per species");
        h.assertTrue(NativeProjectileDefense.feedback("minecraft:wither").motes()==12,"an unlisted protector keeps the baseline burst");
        // The feedback burst also threw every protector's motes over one identical spread and one
        // chest-high band, so the three protectors scattered alike even though their counts already
        // differed. Each now scatters its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeProjectileDefense.feedbackSpread(NativeProjectileDefense.SNOW).x()!=NativeProjectileDefense.feedbackSpread(NativeBosses.MUTANT_SKELETON).x()&&NativeProjectileDefense.feedbackSpread(NativeBosses.MUTANT_SKELETON).x()!=NativeProjectileDefense.feedbackSpread(NativeBosses.MUTANT_ZOMBIE).x(),"each protector scatters its own burst");
        h.assertTrue(NativeProjectileDefense.feedbackSpread(NativeProjectileDefense.SNOW).speed()>NativeProjectileDefense.feedbackSpread(NativeBosses.MUTANT_ZOMBIE).speed(),"the snow bodyguard flings its burst fastest");
        h.assertTrue(NativeProjectileDefense.feedbackSpread("minecraft:wither").height()==.65,"an unlisted protector keeps the baseline burst");
        // The tyrant's corpse shield once scanned with bare inline literals — a four-block search, a
        // half-angle front cone and a 120-tick re-arm — while the snow bodyguard's interception and the
        // bonelord's bone shield already read authored records. The third projectile protector now reads
        // its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMutantCompat.corpseShield(NativeBosses.MUTANT_ZOMBIE).radius()==4.0&&NativeMutantCompat.corpseShield(NativeBosses.MUTANT_ZOMBIE).front()==.5&&NativeMutantCompat.corpseShield(NativeBosses.MUTANT_ZOMBIE).cooldown()==120,"the tyrant steps its authored corpse shield in");
        h.assertTrue(NativeMutantCompat.corpseShield(NativeBosses.MUTANT_ZOMBIE).radius()!=NativeProjectileDefense.intercept(NativeProjectileDefense.SNOW).radius()&&NativeMutantCompat.corpseShield(NativeBosses.MUTANT_ZOMBIE).cooldown()!=NativeProjectileDefense.intercept(NativeProjectileDefense.SNOW).cooldown(),"the corpse shield and the snow bodyguard's net are their own shapes");
        h.assertTrue(NativeMutantCompat.corpseShield("minecraft:wither").radius()==0&&NativeMutantCompat.corpseShield("minecraft:skeleton").cooldown()==0,"a species that fields no corpse shield carries none");
        var hostile=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(1,1,1));
        var victim=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,1));
        var protector=h.spawnWithNoFreeWill(EntityType.SNOW_GOLEM,new BlockPos(3,1,3));
        hostile.setTarget(victim);protector.setTarget(hostile);
        var arrow=EntityType.ARROW.create(h.getLevel());h.assertTrue(arrow!=null,"arrow create");arrow.setOwner(hostile);
        var event=new ProjectileImpactEvent(arrow,new EntityHitResult(victim));
        NativeProjectileDefense.impactChecked(event,m->m==protector);
        h.assertTrue(event.isCanceled()&&arrow.isRemoved(),"hostile arrow interception");
        var second=EntityType.ARROW.create(h.getLevel());second.setOwner(hostile);
        var repeat=new ProjectileImpactEvent(second,new EntityHitResult(victim));
        NativeProjectileDefense.impactChecked(repeat,m->m==protector);
        h.assertTrue(!repeat.isCanceled()&&!second.isRemoved(),"interception cooldown");
        second.discard();
        // Bone shield shows one orbiting shard per remaining layer while it is up.
        var shielded=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(1,1,3));
        var shieldTag=shielded.getPersistentData();
        shieldTag.putInt(NativeProjectileDefense.BONE_COUNT,2);shieldTag.putLong(NativeProjectileDefense.BONE_UNTIL,h.getLevel().getGameTime()+160);
        h.assertTrue(NativeProjectileDefense.visual(shielded),"shield shards visible while charged");
        shieldTag.putInt(NativeProjectileDefense.BONE_COUNT,0);
        h.assertTrue(!NativeProjectileDefense.visual(shielded),"no shards without charges");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeProjectileDefense");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeElderRay(GameTestHelper h){
        // The ray is an elder-only skill, offered only when the elder utility switch is enabled.
        h.assertTrue(NativeBossActions.range("elder_ray")>0&&NativeBossActions.range("elder_ray")!=NativeBossActions.range("elder_cage"),"elder ray carries its own reach");
        h.assertTrue(NativeBosses.options(NativeBosses.ELDER,2,25,true,false).contains("elder_ray"),"elder ray offered with utility on");
        h.assertTrue(!NativeBosses.options(NativeBosses.ELDER,2,25,false,false).contains("elder_ray"),"elder ray hidden by default");
        // The elder's pressure cage once hard-coded its twelve-point bubble ring inline — the exact
        // analogue of the evoker's authored fang ring — so it alone kept anonymous literals. The cage now
        // reads its own authored ring. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.cage("elder_cage").points()==12&&NativeBossActions.cage("elder_cage").radius()==2.0&&NativeBossActions.cage("elder_cage").motes()==4,"the elder lays its authored cage ring");
        h.assertTrue(NativeBossActions.cage("elder_cage").points()!=NativeSpecialSkills.fangRing("fang_zone").count()&&NativeBossActions.cage("elder_cage").radius()!=NativeSpecialSkills.fangRing("fang_zone").radius(),"the pressure cage and the evoker's fang ring are their own rings");
        h.assertTrue(NativeBossActions.cage("elder_pressure").points()==0&&NativeBossActions.cage("elder_ray").motes()==0,"a skill that lays no cage carries none");
        // The elder's ray sized its particle beam with bare inline literals — a step count clamped
        // between four and twenty-four at two per block — while the cage beside it already read its own
        // authored ring. The ray now reads its own authored beam signature. Pure mapping, so the
        // assertions need no world.
        h.assertTrue(NativeBossActions.ray("elder_ray").floor()>0&&NativeBossActions.ray("elder_ray").cap()>NativeBossActions.ray("elder_ray").floor(),"the elder ray carries its own authored beam");
        h.assertTrue(NativeBossActions.ray("elder_ray").cap()!=NativeBossActions.cage("elder_cage").points(),"the ray beam and the pressure cage are their own shapes");
        h.assertTrue(NativeBossActions.ray("elder_cage").cap()==0&&NativeBossActions.ray("elder_pressure").floor()==0,"a skill that fires no ray draws no beam");
        // The ray's per-step mote count was still a bare inline 1 while every other boss emission
        // already reads an authored record. The ray now reads its own density from the same pure
        // mapping. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.ray("elder_ray").motes()==1,"the elder ray carries its own authored per-step density");
        h.assertTrue(NativeBossActions.ray("elder_ray").motes()>NativeBossActions.ray("elder_cage").motes()&&NativeBossActions.ray("elder_cage").motes()==NativeBossActions.ray("x").motes(),"a skill that fires no ray emits no mote");
        // The elder's ray and the watcher's sniff both anchored their native particle work at the
        // identical .6-of-body band, so two different boss skills read the same emit height even though
        // each already carries its own beam and soul-burst shape. Each now anchors from its own band.
        // Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.emitBand("elder_ray")!=NativeBossActions.emitBand("warden_sniff"),"the elder ray and the watcher sniff anchor from their own bands");
        h.assertTrue(NativeBossActions.emitBand("elder_ray")>NativeBossActions.emitBand("warden_sniff"),"the elder draws its beam higher on the frame than the watcher pulses its reveal");
        h.assertTrue(NativeBossActions.emitBand("elder_cage")==.6&&NativeBossActions.emitBand("warden_darkness")==.6,"a skill without its own band keeps the baseline emit band");
        // Clear the interior so the tall elder guardian's eye ray is not clipped by template geometry,
        // then wait a tick for the entity section index, exactly like the special-skill mount test.
        NativeTestSupport.dig(h,5,5,3);
        var elder=h.spawnWithNoFreeWill(EntityType.ELDER_GUARDIAN,new BlockPos(1,1,1));
        var victim=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,1));
        elder.setTarget(victim);
        String previous=System.getProperty("tln.ci.elderUtility");
        System.setProperty("tln.ci.elderUtility","true");
        h.runAfterDelay(2,()->{
            h.assertTrue(NativeSkills.enemy(elder,victim),"elder sees villager as enemy");
            h.assertTrue(NativeBossActions.eligible(elder,victim,"elder_ray"),"elder ray eligible");
            h.assertTrue(NativeBossActions.execute(elder,victim,"elder_ray"),"elder ray fires");
            h.assertTrue(victim.hasEffect(net.minecraft.world.effect.MobEffects.DIG_SLOWDOWN),"elder ray applies mining fatigue");
            if(previous==null)System.clearProperty("tln.ci.elderUtility");else System.setProperty("tln.ci.elderUtility",previous);
            h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeElderRay");
        });
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeWardenStates(GameTestHelper h){
        // Full warden skill states add the sniffing (reveal) and digging (burrow) states.
        h.assertTrue(NativeBossActions.range("warden_sniff")>0&&NativeBossActions.range("warden_dig")>0&&NativeBossActions.range("warden_sniff")!=NativeBossActions.range("warden_dig"),"warden state ranges differ");
        // The warden's two reveal skills both funnelled into one identical SCULK_SOUL call, differing
        // only by anonymous inline literals, so the sniff and the burrow read alike. Each now reads its
        // own burst. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.soulBurst("warden_sniff").motes()>NativeBossActions.soulBurst("warden_dig").motes(),"the sniff fans its reveal pulse wider than the burrow scatter");
        h.assertTrue(NativeBossActions.soulBurst("warden_sniff").motes()>NativeBossActions.soulBurst("warden_roar").motes()&&NativeBossActions.soulBurst("warden_dig").motes()<NativeBossActions.soulBurst("warden_roar").motes(),"the warden soul bursts sit on either side of the baseline");
        h.assertTrue(NativeBossActions.soulBurst("x").motes()==12,"an unlisted state keeps the baseline soul burst");
        // The warden's burrow also emitted exactly one soul mote at each of its emission points as a
        // bare inline literal, while the elder's ray and the bonelord's orbit already read their own
        // per-step and per-layer densities. The burrow now reads its own authored per-point density.
        // Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.soulMote("warden_dig").motes()==1,"the burrow scatters one authored soul at each emission point");
        h.assertTrue(NativeBossActions.soulMote("warden_sniff").motes()==0&&NativeBossActions.soulMote("x").motes()==0,"a skill that scatters no per-point souls emits none");
        // The warden's roar burst still wrote its SONIC_BOOM scatter as a bare inline literal — one
        // mote flung from .7 of the body height — the last anonymous particle emission among the boss
        // skills, while the soul bursts beside it already read authored records. The roar now reads its
        // own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.roarBurst("warden_roar").motes()==1&&NativeBossActions.roarBurst("warden_roar").height()==.7,"the roar scatters its own authored burst");
        h.assertTrue(NativeBossActions.roarBurst("warden_roar").motes()!=NativeBossActions.soulBurst("warden_dig").motes()&&NativeBossActions.roarBurst("warden_sniff").motes()==0,"the roar burst is its own scatter");
        h.assertTrue(NativeBossActions.roarBurst("warden_darkness").height()==0&&NativeBossActions.roarBurst("x").motes()==0,"a state that does not roar bursts nothing");
        // The elder's pressure cage and the watcher's burrow scatter were the last two boss emissions
        // that still anchored their particles with a bare inline rise — .7 and .2 — even though every
        // other boss emission already reads an authored record. Each now reads its own authored rise.
        // Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.anchorRise("elder_cage")>NativeBossActions.anchorRise("warden_dig"),"the cage hoists its bubble ring higher than the burrow scatters its souls");
        h.assertTrue(NativeBossActions.anchorRise("elder_cage")!=NativeBossActions.anchorRise("warden_dig"),"the two remaining boss anchors sit on their own bands");
        h.assertTrue(NativeBossActions.anchorRise("warden_darkness")==0&&NativeBossActions.anchorRise("x")==0,"a skill without its own anchor keeps the baseline rise");
        // The elder's pressure cage and the watcher's two soul emissions all sized their native particle
        // scatter with bare inline literals — the cage ring and the sniff reveal even shared the same .4
        // spread — so two different boss skills read alike at the particle. Each now reads its own
        // authored scatter. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeBossActions.scatter("elder_cage").x()==0&&NativeBossActions.scatter("warden_sniff").x()>0&&NativeBossActions.scatter("elder_cage").y()==NativeBossActions.scatter("warden_sniff").y(),"the cage bobs only vertically while the sniff fans uniformly off the same rise");
        h.assertTrue(NativeBossActions.scatter("warden_dig").y()!=NativeBossActions.scatter("warden_sniff").y()&&NativeBossActions.scatter("warden_dig").speed()!=NativeBossActions.scatter("warden_sniff").speed(),"the burrow scatter is its own tight flare, not a sniff");
        h.assertTrue(NativeBossActions.scatter("elder_cage").speed()!=NativeBossActions.scatter("warden_sniff").speed()&&NativeBossActions.scatter("warden_darkness").y()==0&&NativeBossActions.scatter("x").speed()==0,"every emission keeps its own scatter and an unlisted skill stays confined");
        // The watcher's burrow and the elder's cage both scatter through the authored Scatter record,
        // but only the burrow jittered its emission points laterally with a bare inline nextDouble()
        // spread of 1.5, while the cage, the sniff and every other emitter seeded each mote exactly on
        // its authored point. The burrow now reads its own authored jitter. Pure mapping, so the
        // assertions need no world.
        h.assertTrue(NativeBossActions.jitter("warden_dig").lateral()>NativeBossActions.jitter("elder_cage").lateral(),"the burrow flings its souls wider than the cage seeds its ring");
        h.assertTrue(NativeBossActions.jitter("warden_dig").lateral()==1.5&&NativeBossActions.jitter("elder_cage").lateral()==NativeBossActions.jitter("warden_sniff").lateral(),"the burrow keeps its authored mouth while the cage and sniff seed exactly on point");
        h.assertTrue(NativeBossActions.jitter("warden_darkness").lateral()==0&&NativeBossActions.jitter("x").lateral()==0,"a skill without its own jitter seeds exactly on its point");
        h.assertTrue(NativeBosses.options(NativeBosses.WARDEN,2,25,false,false).contains("warden_sniff"),"sniff offered from phase 2");
        h.assertTrue(!NativeBosses.options(NativeBosses.WARDEN,1,25,false,false).contains("warden_sniff"),"sniff hidden at phase 1");
        h.assertTrue(NativeBosses.options(NativeBosses.WARDEN,3,25,false,false).contains("warden_dig"),"dig offered from phase 3");
        // Clear the interior so the tall warden's line of sight is not clipped by template geometry,
        // then wait a tick, exactly like the elder ray and special-skill tests.
        NativeTestSupport.dig(h,5,5,4);
        var warden=h.spawnWithNoFreeWill(EntityType.WARDEN,new BlockPos(1,1,1));
        // The warden reads its target from brain ATTACK_TARGET memory rather than the mob target
        // field, so the prey is a mock player and the target is set through setAttackTarget.
        var victim=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var at=h.absolutePos(new BlockPos(3,1,1));
        victim.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5);
        h.runAfterDelay(2,()->{
            warden.setAttackTarget(victim);
            h.assertTrue(NativeBossActions.eligible(warden,victim,"warden_sniff"),"warden sniff eligible");
            h.assertTrue(NativeBossActions.execute(warden,victim,"warden_sniff"),"warden sniff fires");
            h.assertTrue(victim.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING),"warden sniff reveals target");
            h.assertTrue(NativeBossActions.execute(warden,victim,"warden_dig"),"warden dig fires");
            h.assertTrue(warden.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)&&warden.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED),"warden burrows and speeds up");
            h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeWardenStates");
        });
    }
}
