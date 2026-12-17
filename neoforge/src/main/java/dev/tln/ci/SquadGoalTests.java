package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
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
        data.retire(id);member.setTarget(null);
        h.assertTrue(SquadGoals.leader(member,data,species)==null&&!new SquadGoals.ShareTarget(member,data,species).canUse(),"retired captain cannot command");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSquadGoals");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeEscortSeats(GameTestHelper h){
        // Vindicator has two guard-tactic roles (heavy, guard); they must not share one escort point.
        var vindicator=CombatBootstrap.ROLES.species("minecraft:vindicator").orElseThrow();
        var capA=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(0,1,0));
        var heavy=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(2,1,0));
        var guard=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(4,1,0));
        var a=new CombatWorldData();var idA=capA.getUUID();
        h.assertTrue(a.open(idA)&&a.claim(idA,"heavy",heavy.getUUID(),Set.copyOf(vindicator.slots()))&&a.claim(idA,"guard",guard.getUUID(),Set.copyOf(vindicator.slots())),"two guard seats reserved");
        int sHeavy=SquadGoals.seat(a,idA,"heavy",vindicator),sGuard=SquadGoals.seat(a,idA,"guard",vindicator);
        h.assertTrue(sHeavy!=sGuard,"guard seats are independent");
        h.assertTrue(SquadGoals.offset("guard",0,sHeavy).distanceToSqr(SquadGoals.offset("guard",0,sGuard))>1,"guard seats do not overlap");
        h.assertTrue(sGuard==0&&SquadGoals.offset("guard",0,sGuard).equals(SquadGoals.offset("guard",0)),"first seat keeps the tactic base offset");
        // Seats come from the persisted ledger, so a reload keeps the same assignment.
        var reloaded=CombatWorldData.load(a.save(new CompoundTag(),null),null);
        h.assertTrue(SquadGoals.seat(reloaded,idA,"heavy",vindicator)==sHeavy&&SquadGoals.seat(reloaded,idA,"guard",vindicator)==sGuard,"seats persist across reload");
        // A leader species with two flank-tactic roles (revenge, hunter) follows the same rule.
        var piglin=CombatBootstrap.ROLES.species("minecraft:zombified_piglin").orElseThrow();
        var leader=h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN,new BlockPos(0,1,4));
        var revenge=h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN,new BlockPos(2,1,4));
        var hunter=h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN,new BlockPos(4,1,4));
        new MobState(piglin.id(),"captain",0,1,Optional.of(leader.getUUID()),false).write(leader.getPersistentData());
        leader.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        var b=new CombatWorldData();var idB=leader.getUUID();
        h.assertTrue(b.open(idB)&&b.claim(idB,"revenge",revenge.getUUID(),Set.copyOf(piglin.slots()))&&b.claim(idB,"hunter",hunter.getUUID(),Set.copyOf(piglin.slots())),"two flank seats reserved");
        int sRevenge=SquadGoals.seat(b,idB,"revenge",piglin),sHunter=SquadGoals.seat(b,idB,"hunter",piglin);
        h.assertTrue(sRevenge!=sHunter,"flank seats are independent");
        h.assertTrue(SquadGoals.offset("flank",0,sRevenge).distanceToSqr(SquadGoals.offset("flank",0,sHunter))>1,"flank seats do not overlap");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeEscortSeats");
    }
}
