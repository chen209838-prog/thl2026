package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeTacticalTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeOrders(GameTestHelper h){
        var leader=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        var ally=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(1,1,3));
        var outsider=h.spawnWithNoFreeWill(EntityType.PILLAGER,new BlockPos(3,1,3));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,1));
        new MobState("minecraft:skeleton","suppress",0,2,Optional.empty(),false).write(ally.getPersistentData());
        new MobState("minecraft:pillager","gunner",0,2,Optional.empty(),false).write(outsider.getPersistentData());
        ally.getPersistentData().putBoolean(NativeEquipment.DONE,true);outsider.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        leader.setTarget(target);ally.setTarget(target);outsider.setTarget(target);
        var engine=new NativeSkills();
        h.assertTrue(engine.begin(leader,target,"rally",0),"rally cast");engine.tick(20);
        h.assertTrue(NativeTactics.ordered(ally,target)&&!NativeTactics.ordered(outsider,target),"same faction only");
        h.assertTrue(NativeTactics.hasAssaultPartner(ally,target),"order permits cover");
        ally.setTarget(null);ally.getPersistentData().remove(NativeTactics.ORDER_UNTIL);
        leader.getPersistentData().remove(NativeSkills.NEXT);
        h.assertTrue(engine.begin(leader,target,"mark",30),"mark cast");engine.tick(50);
        h.assertTrue(ally.getTarget()==null&&!NativeTactics.ordered(ally,target),"orders do not create aggro");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeOrders");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeManeuver(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(0,1,2));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(4,1,2));
        for(int x=0;x<5;x++)for(int z=0;z<5;z++){
            var pos=h.absolutePos(new BlockPos(x,1,z));
            h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
        }
        h.assertTrue(NativeTactics.vector("advance",new Vec3(4,0,0),1).x>0&&NativeTactics.vector("retreat",new Vec3(4,0,0),1).x<0,"opposite movement");
        h.assertTrue(NativeTactics.vector("flank",new Vec3(4,0,0),1).z>0,"flank vector");
        mob.setTarget(target);
        h.assertTrue(!NativeTactics.requestChecked(mob,target,"advance",p->false),"region denial");
        h.assertTrue(NativeTactics.requestChecked(mob,target,"advance",p->true),"safe move request");
        h.assertTrue(!NativeTactics.requestChecked(mob,target,"advance",p->true),"no duplicate active request");
        var goal=mob.goalSelector.getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof NativeTactics.Maneuver).map(g->(NativeTactics.Maneuver)g).findFirst().orElseThrow();
        h.assertTrue(goal.canUse(),"MOVE goal can execute");
        mob.setTarget(null);h.assertTrue(!goal.canUse(),"target loss cancels");
        goal.stop();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeManeuver");
    }
}
