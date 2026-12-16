package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeDrownedGuardTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final RoleRegistry.Species SPECIES = CombatBootstrap.ROLES.species("minecraft:drowned").orElseThrow();

    @GameTest(template = "smoke",timeoutTicks = 100)
    public static void nativeDrownedGuardFormation(GameTestHelper h) {
        pool(h);
        var data = new CombatWorldData();
        var captain = drowned(h,new BlockPos(2,1,2));
        var left = drowned(h,new BlockPos(4,1,4));
        var right = drowned(h,new BlockPos(0,1,4));
        register(h,data,captain,left,"guard");
        register(h,data,captain,right,"guard#2");
        h.runAfterDelay(3,()->{
            var leftTarget = beginDuty(h,data,left);
            var rightTarget = beginDuty(h,data,right);
            var time = h.getLevel().getDayTime();
            h.getLevel().setDayTime(18000);
            h.getLevel().updateSkyBrightness();
            try {
                h.assertTrue(surfaceGoal(captain).canUse()&&!surfaceGoal(left).canUse(),
                        "night surfacing remains available to an ordinary drowned while the guard holds position");
            } finally {
                h.getLevel().setDayTime(time);
                h.getLevel().updateSkyBrightness();
            }
            var leftPost = startPost(h,data,left);
            var rightPost = startPost(h,data,right);
            int x = captain.blockPosition().getX();
            int z = captain.blockPosition().getZ();
            h.assertTrue(waterDestination(h,left).getX()<x&&waterDestination(h,right).getX()>x,
                    "two native swim paths reach opposite sides");
            leftPost.stop();
            rightPost.stop();

            for(int aisleX=0;aisleX<5;aisleX++)if(aisleX!=2)for(int aisleZ=0;aisleZ<5;aisleZ++)
                for(int y=1;y<=3;y++)h.setBlock(new BlockPos(aisleX,y,aisleZ),Blocks.STONE);
            place(h,right,new BlockPos(2,4,2));
            place(h,left,new BlockPos(2,1,0));
            var front = startPost(h,data,left);
            var frontAt = waterDestination(h,left);
            h.assertTrue(frontAt.getX()==x&&frontAt.getZ()>z,"first seat takes the front of a narrow swim lane");
            front.stop();

            place(h,left,new BlockPos(2,4,2));
            place(h,right,new BlockPos(2,1,4));
            var rear = startPost(h,data,right);
            var rearAt = waterDestination(h,right);
            h.assertTrue(rearAt.getX()==x&&rearAt.getZ()<z,"second seat takes the rear of a narrow swim lane");
            for(int aisleZ=0;aisleZ<5;aisleZ++){
                h.setBlock(new BlockPos(2,3,aisleZ),Blocks.AIR);
                h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(2,2,aisleZ)),
                        Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL,7));
            }
            h.assertTrue(NativeMobility.volume(right,right.position(),true)&&!rightTarget.canContinueToUse(),
                    "a flowing cell below the top of the hitbox is too shallow even with the water tag");
            rightTarget.stop();
            rear.stop();
            leftTarget.stop();
            h.assertTrue(((DrownedGuardSwim)right).tln$guardWaterNavigation().isDone()
                    &&right.getNavigation()!=((DrownedGuardSwim)right).tln$guardWaterNavigation()
                    &&!((DrownedGuardSwim)right).tln$isGuardSwimming(),"shallow-water transition releases the swim path");
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeDrownedGuardFormation");
        });
    }

    @GameTest(template = "smoke",timeoutTicks = 100)
    public static void nativeDrownedGuardIntercept(GameTestHelper h) {
        pool(h);
        var data = new CombatWorldData();
        var captain = drowned(h,new BlockPos(2,1,2));
        var guard = drowned(h,new BlockPos(4,1,4));
        var ally = drowned(h,new BlockPos(1,1,1));
        register(h,data,captain,guard,"guard");
        h.runAfterDelay(3,()->{
            guard.setTarget(null);
            captain.setTarget(ally);
            var intercept = beginDuty(h,data,guard);
            h.assertTrue(NativeSkills.allied(guard,ally)&&guard.getTarget()==null,
                    "same faction is excluded underwater, selected "+guard.getTarget());
            intercept.stop();
            guard.setNoAi(true);
            var enemy = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM,new BlockPos(2,1,4));
            enemy.setNoGravity(true);
            h.runAfterDelay(3,()->verifyInterception(h,data,captain,guard,enemy));
        });
    }

    private static void verifyInterception(GameTestHelper h,CombatWorldData data,Drowned captain,Drowned guard,Mob enemy) {
        guard.setTarget(null);
        captain.setTarget(enemy);
        var inPool = enemy.position();
        var high = enemy.blockPosition().above(4);
        h.getLevel().setBlockAndUpdate(high,Blocks.WATER.defaultBlockState());
        enemy.setPos(inPool.x,inPool.y+4,inPool.z);
        h.assertTrue(NativeDrownedGuard.wetThreat(enemy),"height fixture remains in a water cell");
        var intercept = beginDuty(h,data,guard);
        h.assertTrue(guard.getTarget()==null,"height difference prevents an underwater interception");
        intercept.stop();
        h.getLevel().setBlockAndUpdate(high,Blocks.AIR.defaultBlockState());
        enemy.setPos(inPool.x,inPool.y,inPool.z);
        intercept = beginDuty(h,data,guard);
        h.assertTrue(guard.getTarget()==enemy,"visible hostile can be intercepted in water");
        enemy.setPos(inPool.x,inPool.y+4,inPool.z+2);
        h.assertTrue(!NativeDrownedGuard.wetThreat(enemy),"feet outside water invalidate cached contact");
        intercept.tick();
        h.assertTrue(guard.getTarget()==null,"target release happens when the enemy leaves water");

        // Tick the normal MOVE selector and WaterBoundPathNavigation on a submerged, idle guard.
        var posts = new NativeDrownedGuard(guard,SPECIES,data,p->true);
        guard.goalSelector.addGoal(4,posts);
        guard.targetSelector.addGoal(0,intercept);
        var initial = guard.position();
        var destination = h.absolutePos(new BlockPos(0,1,1)).getCenter();
        h.succeedWhen(()->{
            h.assertTrue(guard.distanceToSqr(destination)<initial.distanceToSqr(destination)-1,
                    "native navigation carries the guard back toward its post");
            h.assertTrue(guard.isInWater()&&guard.getTarget()==null,"return movement remains in water");
            LOGGER.info("TLN_GAMETEST_PASS nativeDrownedGuardIntercept");
        });
    }

    private static Drowned drowned(GameTestHelper h,BlockPos pos) {
        var mob = h.spawn(EntityType.DROWNED,pos);
        mob.setNoAi(true);
        mob.setBaby(false);
        mob.setNoGravity(true);
        place(h,mob,pos);
        return mob;
    }

    private static void place(GameTestHelper h,Mob mob,BlockPos pos) {
        var at = h.absolutePos(pos);
        mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
    }

    private static void pool(GameTestHelper h) {
        for(int x=0;x<5;x++)for(int z=0;z<5;z++){
            h.setBlock(new BlockPos(x,0,z),Blocks.STONE);
            for(int y=1;y<=3;y++)h.setBlock(new BlockPos(x,y,z),Blocks.WATER);
        }
        for(int y=1;y<=3;y++)for(int edge=-1;edge<=5;edge++){
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(-1,y,edge)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(5,y,edge)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge,y,-1)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge,y,5)),Blocks.GLASS.defaultBlockState());
        }
    }

    private static Goal surfaceGoal(Drowned mob) {
        return mob.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(goal->goal.getClass().getSimpleName().equals("DrownedSwimUpGoal")).findFirst().orElseThrow();
    }

    private static void register(GameTestHelper h,CombatWorldData data,Drowned captain,Drowned guard,String seat) {
        var id = captain.getUUID();
        new MobState(SPECIES.id(),SPECIES.leader(),1,2,Optional.of(id),false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        new MobState(SPECIES.id(),"guard",1,2,Optional.of(id),true).write(guard.getPersistentData());
        guard.getPersistentData().putString(NativeConversion.BUDGET_ROLE,seat);
        guard.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        h.assertTrue(data.open(id)&&data.claim(id,seat,guard.getUUID(),SPECIES.seats().keySet()),"guard seat "+seat);
    }

    private static SquadGoals.GuardTarget beginDuty(GameTestHelper h,CombatWorldData data,Drowned guard) {
        guard.setNoAi(false);
        var goal = new SquadGoals.GuardTarget(guard,data,SPECIES);
        h.assertTrue(goal.canUse(),"guard and commander have enough water to swim");
        goal.start();
        h.assertTrue(guard.getNavigation()==((DrownedGuardSwim)guard).tln$guardWaterNavigation(),
                "guard switches to the native swimming navigator");
        return goal;
    }

    private static NativeDrownedGuard startPost(GameTestHelper h,CombatWorldData data,Drowned guard) {
        var goal = new NativeDrownedGuard(guard,SPECIES,data,p->true);
        h.assertTrue(goal.canUse(),"idle submerged guard may return");
        goal.start();
        return goal;
    }

    private static BlockPos waterDestination(GameTestHelper h,Drowned guard) {
        var path = guard.getNavigation().getPath();
        h.assertTrue(path!=null&&path.canReach(),"swimming navigator has a reachable guard path");
        return path.getTarget();
    }
}
