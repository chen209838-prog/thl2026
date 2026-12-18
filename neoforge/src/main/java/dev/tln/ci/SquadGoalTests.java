package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;
import org.slf4j.Logger;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SquadGoalTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeSquadGoals(GameTestHelper h){
        var captain=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        var member=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(3,1,1));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,3));
        var species=CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var data=new CombatWorldData();var id=captain.getUUID();
        new MobState(species.id(),"captain",0,1,Optional.of(id),false).write(captain.getPersistentData());
        new MobState(species.id(),"guard",0,1,Optional.of(id),true).write(member.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        h.assertTrue(data.open(id)&&data.claim(id,"guard",member.getUUID(),Set.copyOf(species.slots())),"seat");
        h.assertTrue(SquadGoals.leader(member,data,species)==captain,"resolved loaded captain");
        SquadGoals.install(member,data,species);SquadGoals.install(member,data,species);
        h.assertTrue(member.goalSelector.getAvailableGoals().stream().filter(g->g.getGoal() instanceof SquadGoals.Follow).count()==1,"follow not duplicated");
        h.assertTrue(member.targetSelector.getAvailableGoals().stream().filter(g->g.getGoal() instanceof SquadGoals.ShareTarget).count()==1,"target goal not duplicated");
        h.assertTrue(SquadGoals.offset("assault",0).z>0&&SquadGoals.offset("sniper",0).z<0,"front and rear");
        captain.setTarget(target);member.setTarget(null);
        var share=new SquadGoals.ShareTarget(member,data,species);
        h.assertTrue(share.canUse(),"visible target");share.start();h.assertTrue(member.getTarget()==target,"target inherited");
        h.assertTrue(!new SquadGoals.Follow(member,data,species).canUse(),"native combat has movement priority");
        member.setTarget(null);
        target.setPos(captain.getX()+7,captain.getY(),captain.getZ());
        h.assertTrue(!SquadGoals.withinGuardRadius(captain,target),"guard rejects distant target");
        h.assertTrue(!new SquadGoals.ShareTarget(member,data,species).canUse(),"guard does not inherit distant target");
        target.setPos(captain.getX(),captain.getY()+4,captain.getZ());
        h.assertTrue(!SquadGoals.withinGuardRadius(captain,target),"guard rejects vertical separation");
        target.setPos(captain.getX()+6,captain.getY(),captain.getZ());
        h.assertTrue(SquadGoals.withinGuardRadius(captain,target),"guard radius inclusive");
        // The guard protection radius used to be one fixed 6-block box for every captain; each species
        // now guards its own volume. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(SquadGoals.guard("minecraft:ravager").radius()>SquadGoals.guard("minecraft:zombie").radius(),"the ravager guards wider than the baseline");
        h.assertTrue(SquadGoals.guard("minecraft:spider").radius()<SquadGoals.guard("minecraft:zombie").radius(),"the spider guards closer than the baseline");
        h.assertTrue(SquadGoals.guard("minecraft:spider").rise()<SquadGoals.guard("minecraft:ravager").rise(),"the vertical rise is per species");
        h.assertTrue(SquadGoals.guard("minecraft:zombie").radius()==6.0&&SquadGoals.guard("minecraft:zombie").rise()==3.0,"a species without its own guard keeps the baseline");
        // The squad's shared-target leash used to be one fixed 16 blocks for every species; each
        // species now holds its own engagement reach. Pure mapping, so the assertions need no world.
        h.assertTrue(SquadGoals.focus("minecraft:ravager")>SquadGoals.focus("minecraft:zombie"),"the heavy ram engages the shared target furthest");
        h.assertTrue(SquadGoals.focus("minecraft:skeleton")>SquadGoals.focus("minecraft:husk"),"the ranged family watches wider than the light undead");
        h.assertTrue(SquadGoals.focus("minecraft:spider")<SquadGoals.focus("minecraft:zombie"),"the crawlers engage closest of the base ranks");
        h.assertTrue(SquadGoals.focus("minecraft:zombie")==16.0&&SquadGoals.focus("minecraft:zombified_piglin")==16.0,"a species without its own leash keeps the baseline");
        // The squad's captain link used to be held over one fixed 48-block leash for every species;
        // each species now musters over its own reach. Pure mapping, so the assertions need no world.
        h.assertTrue(SquadGoals.leaderLeash("minecraft:ravager")>SquadGoals.leaderLeash("minecraft:zombie"),"the heavy ram holds its captain link furthest");
        h.assertTrue(SquadGoals.leaderLeash("minecraft:skeleton")>SquadGoals.leaderLeash("minecraft:husk"),"the ranged family musters wider than the light undead");
        h.assertTrue(SquadGoals.leaderLeash("minecraft:spider")<SquadGoals.leaderLeash("minecraft:zombie"),"the crawlers muster closest of the base ranks");
        h.assertTrue(SquadGoals.leaderLeash("minecraft:zombie")==48&&SquadGoals.leaderLeash("minecraft:unknown")==48,"a species without its own leash keeps the baseline");
        // Every squad member re-checked its captain on one identical 20-tick window (and re-pathed on
        // one identical 40). Each species now reacts on its own beat. Pure mapping, so the assertions
        // need no world.
        h.assertTrue(SquadGoals.react("minecraft:ravager")>SquadGoals.react("minecraft:zombie")&&SquadGoals.react("minecraft:zombie")>SquadGoals.react("minecraft:spider"),"the heavy beasts lumber after the captain while the skitterers snap");
        h.assertTrue(SquadGoals.react("minecraft:skeleton")<SquadGoals.react("minecraft:zombie"),"the ranged family tracks the captain ahead of the basic undead");
        h.assertTrue(SquadGoals.react("minecraft:zombie")==20&&SquadGoals.react("minecraft:unknown")==20,"the basic undead and an unlisted species keep the baseline beat");
        // The follow move used to break into motion at one shared 3-block gap and settle at one shared
        // 1.5-block gap for every species. Each now keeps its own docking band. Pure mapping, so the
        // assertions need no world and no entities.
        h.assertTrue(SquadGoals.dock("minecraft:ravager").engage()>SquadGoals.dock("minecraft:zombie").engage(),"the heavy ram breaks into its escort move from furthest");
        h.assertTrue(SquadGoals.dock("minecraft:ravager").settle()>SquadGoals.dock("minecraft:zombie").settle(),"the heavy ram settles while still broad of its seat");
        h.assertTrue(SquadGoals.dock("minecraft:spider").engage()<SquadGoals.dock("minecraft:zombie").engage()&&SquadGoals.dock("minecraft:spider").settle()<SquadGoals.dock("minecraft:zombie").settle(),"the skitterer tucks in tightest of the base ranks");
        h.assertTrue(SquadGoals.dock("minecraft:zombie").engage()==9.0&&SquadGoals.dock("minecraft:unknown").engage()==9.0,"a species without its own band keeps the baseline engage");
        h.assertTrue(SquadGoals.dock("minecraft:zombie").settle()==2.25&&SquadGoals.dock("minecraft:unknown").settle()==2.25,"a species without its own band keeps the baseline settle");
        // The blaze and the water escorts used to stack their vertical seats on one identical inline
        // band (`(slot%3-1)*1.5`). Each vertical escort now reads its own authored band. Pure mapping,
        // so the assertions need no world and no entities.
        h.assertTrue(SquadGoals.seatBand("minecraft:blaze").span()!=SquadGoals.seatBand("minecraft:drowned").span(),"the draught kiter sprawls a wider seat band than the drowned");
        h.assertTrue(SquadGoals.seatBand("minecraft:drowned").step()>SquadGoals.seatBand("minecraft:guardian").step(),"the drowned stacks its seats taller than the guardian");
        h.assertTrue(SquadGoals.seatBand("minecraft:blaze").step()!=SquadGoals.seatBand("minecraft:guardian").step(),"the seat band stride is per species");
        h.assertTrue(SquadGoals.seatBand("minecraft:unknown").equals(SquadGoals.seatBand("minecraft:zombie")),"an unlisted species keeps the baseline seat band");
        // Both follow moves used one shared bare speed for every species; each now marches at its own
        // authored pace. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(SquadGoals.followSpeed("minecraft:spider")>SquadGoals.followSpeed("minecraft:hoglin")&&SquadGoals.followSpeed("minecraft:hoglin")>SquadGoals.followSpeed("minecraft:skeleton"),"the skitterers flit fastest and the heavy beasts pound harder than the ranged family");
        h.assertTrue(SquadGoals.followSpeed("minecraft:blaze")>SquadGoals.followSpeed("minecraft:skeleton")&&SquadGoals.followSpeed("minecraft:skeleton")>SquadGoals.followSpeed("minecraft:zombie"),"the draught kiter and the ranged family track ahead of the undead baseline");
        h.assertTrue(SquadGoals.followSpeed("minecraft:zombie")==1.0&&SquadGoals.followSpeed("minecraft:unknown")==1.0,"the undead baseline and an unlisted species keep the baseline pace");
        data.retire(id);member.setTarget(null);
        h.assertTrue(SquadGoals.leader(member,data,species)==null&&!new SquadGoals.ShareTarget(member,data,species).canUse(),"retired captain cannot command");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSquadGoals");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeEscortSeats(GameTestHelper h){
        // Vindicator has two guard-tactic roles (heavy, guard); they must not share one escort point.
        var vindicator=CombatBootstrap.ROLES.species("minecraft:vindicator").orElseThrow();
        int sHeavy=SquadGoals.seat("heavy",vindicator),sGuard=SquadGoals.seat("guard",vindicator);
        h.assertTrue(sHeavy!=sGuard,"guard seats are independent");
        h.assertTrue(SquadGoals.offset("guard",0,sHeavy).distanceToSqr(SquadGoals.offset("guard",0,sGuard))>1,"guard seats do not overlap");
        h.assertTrue(sHeavy==0&&SquadGoals.offset("guard",0,sHeavy).equals(SquadGoals.offset("guard",0)),"first registry seat keeps the tactic base offset");
        // The seat is a fixed function of (species, role): releasing or re-claiming a same-tactic
        // sibling must not move a member's escort position.
        var captain=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(0,1,0));
        var heavy=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(2,1,0));
        var guard=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(4,1,0));
        var data=new CombatWorldData();var id=captain.getUUID();
        h.assertTrue(data.open(id)&&data.claim(id,"guard",guard.getUUID(),Set.copyOf(vindicator.slots())),"guard seat reserved");
        h.assertTrue(SquadGoals.seat("guard",vindicator)==sGuard,"seat ignores which siblings are currently claimed");
        h.assertTrue(data.claim(id,"heavy",heavy.getUUID(),Set.copyOf(vindicator.slots()))&&data.release(id,"heavy",heavy.getUUID()),"claim then release heavy");
        h.assertTrue(SquadGoals.seat("guard",vindicator)==sGuard&&SquadGoals.seat("heavy",vindicator)==sHeavy,"seats stable across re-claims");
        // A leader species with two flank-tactic roles (revenge, hunter) follows the same rule.
        var piglin=CombatBootstrap.ROLES.species("minecraft:zombified_piglin").orElseThrow();
        int sRevenge=SquadGoals.seat("revenge",piglin),sHunter=SquadGoals.seat("hunter",piglin);
        h.assertTrue(sRevenge!=sHunter,"flank seats are independent");
        h.assertTrue(SquadGoals.offset("flank",0,sRevenge).distanceToSqr(SquadGoals.offset("flank",0,sHunter))>1,"flank seats do not overlap");
        // The escort ring used to be one shape per tactic for every species — a skeleton, a zombie, a
        // piglin and a ravager all took the identical `assault` seat (and the identical `guard`/`sniper`
        // seats too). Each now forms its own ring. Pure mapping, so the assertions need no world.
        h.assertTrue(SquadGoals.offset("minecraft:ravager","assault",0,0).distanceToSqr(SquadGoals.offset("minecraft:husk","assault",0,0))>1,"the ravager escorts wider than the husk");
        h.assertTrue(SquadGoals.offset("minecraft:skeleton","sniper",0,0).distanceToSqr(SquadGoals.offset("minecraft:husk","sniper",0,0))>1,"the skeleton holds its rear further out than the husk");
        h.assertTrue(SquadGoals.offset("minecraft:zombie","guard",0,0).distanceToSqr(SquadGoals.offset("minecraft:zombie","assault",0,0))>1,"the guard brace is distinct from the assault seat");
        h.assertTrue(SquadGoals.formation("minecraft:ravager","assault").forward()!=SquadGoals.formation("minecraft:zombie","assault").forward(),"the ring depth is per species");
        h.assertTrue(SquadGoals.offset("assault",0).equals(SquadGoals.offset("minecraft:zombie","assault",0,0)),"a species without its own ring keeps the base seat");
        // The escort ring's same-tactic siblings all fanned apart by one identical 2-block stride, so a
        // ravager's second seat spread exactly as far as a spider's. Each species now fends its extra
        // seats apart by its own stride. Pure mapping, so the assertions need no world.
        h.assertTrue(SquadGoals.seatFan("minecraft:ravager")>SquadGoals.seatFan("minecraft:spider"),"the beast fans its escort seats widest, the crawler tightest");
        h.assertTrue(SquadGoals.seatFan("minecraft:skeleton")>SquadGoals.seatFan("minecraft:husk"),"the ranged family spreads wider than the light undead");
        h.assertTrue(SquadGoals.seatFan("minecraft:zombie")==2.0&&SquadGoals.seatFan("minecraft:unknown")==2.0,"an unlisted species keeps the baseline stride");
        h.assertTrue(SquadGoals.offset("minecraft:ravager","guard",0,1).distanceToSqr(SquadGoals.offset("minecraft:ravager","guard",0,0))>SquadGoals.offset("minecraft:spider","guard",0,1).distanceToSqr(SquadGoals.offset("minecraft:spider","guard",0,0)),"a fan-out seat spreads wider for the beast than the crawler");
        // The base seat was also shared across whole tactic families: `control`/`flank` and
        // `suppress`/`ranged_control` each landed on one point, and every unlisted tactic
        // (`command`/`support`/`medic`) fell to one default. Because seat() counts per tactic, two
        // different tactics both took seat 0 and collapsed onto the same escort point. Each tactic now
        // keeps its own base seat. Pure mapping, so the assertions need no world.
        h.assertTrue(!SquadGoals.formation("","control").equals(SquadGoals.formation("","flank")),"control holds its own seat, apart from the flank");
        h.assertTrue(!SquadGoals.formation("","ranged_control").equals(SquadGoals.formation("","suppress")),"ranged_control holds its own rail, apart from the suppress line");
        h.assertTrue(SquadGoals.offset("control",0,0).distanceToSqr(SquadGoals.offset("flank",0,0))>1,"the control and flank base seats do not overlap");
        h.assertTrue(SquadGoals.offset("ranged_control",0,0).distanceToSqr(SquadGoals.offset("suppress",0,0))>1,"the suppress and ranged_control base seats do not overlap");
        // A skeleton's suppress and tactical (ranged_control) roles used to take the identical rear
        // seat; now each tactic has its own, so the two escorts split without any per-role tweaking.
        var skeleton=CombatBootstrap.ROLES.species("minecraft:skeleton").orElseThrow();
        h.assertTrue(SquadGoals.offset("minecraft:skeleton","suppress",0,SquadGoals.seat("suppress",skeleton))
            .distanceToSqr(SquadGoals.offset("minecraft:skeleton","ranged_control",0,SquadGoals.seat("tactical",skeleton)))>1,"the skeleton's suppress and ranged_control escorts no longer share a seat");
        // A spider's hunter (flank) and web (control) roles likewise split.
        var spider=CombatBootstrap.ROLES.species("minecraft:spider").orElseThrow();
        h.assertTrue(SquadGoals.offset("minecraft:spider","flank",0,SquadGoals.seat("hunter",spider))
            .distanceToSqr(SquadGoals.offset("minecraft:spider","control",0,SquadGoals.seat("web",spider)))>1,"the spider's flank and control escorts no longer share a seat");
        // The witch's medic/support/command trio all used to fall to one default seat; each is now its own.
        var witch=CombatBootstrap.ROLES.species("minecraft:witch").orElseThrow();
        var wMedic=SquadGoals.offset("minecraft:witch","medic",0,SquadGoals.seat("medic",witch));
        var wSupport=SquadGoals.offset("minecraft:witch","support",0,SquadGoals.seat("alchemist",witch));
        var wCommand=SquadGoals.offset("minecraft:witch","command",0,SquadGoals.seat("spirit",witch));
        h.assertTrue(wMedic.distanceToSqr(wSupport)>1&&wSupport.distanceToSqr(wCommand)>1&&wMedic.distanceToSqr(wCommand)>1,"the witch's medic, support and command escorts all stand apart");
        // An unknown tactic still falls back to the command default seat.
        h.assertTrue(SquadGoals.offset("minecraft:zombie","unlisted_tactic",0,0).equals(SquadGoals.offset("minecraft:zombie","command",0,0)),"an unknown tactic keeps the default seat");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeEscortSeats");
    }
}
