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
        data.retire(id);member.setTarget(null);
        h.assertTrue(SquadGoals.leader(member,data,species)==null&&!new SquadGoals.ShareTarget(member,data,species).canUse(),"retired captain cannot command");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSquadGoals");
    }
}
