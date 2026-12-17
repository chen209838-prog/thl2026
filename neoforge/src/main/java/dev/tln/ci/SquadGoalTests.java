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
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeEscortSeats");
    }
}
