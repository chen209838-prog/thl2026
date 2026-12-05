package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeSpecialTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeChargeAndMount(GameTestHelper h){
        var creeper=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(1,1,1));
        h.assertTrue(!creeper.isPowered()&&NativeSpecialSkills.power(creeper)&&creeper.isPowered(),"native charge");
        h.assertTrue(!NativeSpecialSkills.power(creeper),"no duplicate charge");
        // Use interior, explicitly cleared ground and wait one tick for the entity section index.
        for(int x=0;x<5;x++)for(int z=0;z<5;z++)for(int y=1;y<=2;y++)h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x,y,z)),Blocks.AIR.defaultBlockState());
        var spider=h.spawnWithNoFreeWill(EntityType.SPIDER,new BlockPos(1,1,3));
        var rider=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(2,1,3));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,3));
        h.runAfterDelay(2,()->{
            spider.setTarget(target);rider.setTarget(null);
            h.assertTrue(!NativeSpecialSkills.mount(spider,target),"no unrelated rider");
            rider.setTarget(target);
            h.assertTrue(NativeSkills.enemy(spider,target),"spider hostile target/LOS");
            h.assertTrue(NativeSkills.enemy(rider,target),"rider hostile target/LOS");
            h.assertTrue(NativeSkills.allied(spider,rider),"same faction");
            h.assertTrue(spider.getSensing().hasLineOfSight(rider),"rider LOS");
            h.assertTrue(NativeSpecialSkills.riderEligible(spider,rider,target),"rider eligibility: distance="+rider.distanceToSqr(spider)+" target="+(rider.getTarget()==target)+" alive="+rider.isAlive()+" baby="+rider.isBaby()+" water="+rider.isInWater()+" passenger="+rider.isPassenger());
            h.assertTrue(NativeSpecialSkills.rider(spider,target)==rider,"candidate in entity index");
            h.assertTrue(NativeSpecialSkills.mount(spider,target)&&rider.getVehicle()==spider,"native riding rejected");
            h.assertTrue(!NativeSpecialSkills.mount(spider,target),"no second mount");
            h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeChargeAndMount");
        });
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeFangsAndArrow(GameTestHelper h){
        var evoker=h.spawnWithNoFreeWill(EntityType.EVOKER,new BlockPos(1,1,2));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,2));
        for(int x=0;x<5;x++)for(int z=0;z<5;z++){
            var pos=h.absolutePos(new BlockPos(x,1,z));
            h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
        }
        evoker.setTarget(target);
        h.assertTrue(!NativeSpecialSkills.fangs(evoker,target,p->false),"region denied");
        h.assertTrue(NativeSpecialSkills.fangs(evoker,target,p->true),"native fangs spawned");
        var fangs=h.getLevel().getEntitiesOfClass(EvokerFangs.class,evoker.getBoundingBox().inflate(6));
        h.assertTrue(!fangs.isEmpty()&&fangs.size()<=3,"bounded fang count");
        fangs.forEach(EvokerFangs::discard);
        var skeleton=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(1,1,1));
        skeleton.setTarget(target);
        new MobState("minecraft:skeleton","tactical",0,1,Optional.empty(),false).write(skeleton.getPersistentData());
        skeleton.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        var arrow=EntityType.ARROW.create(h.getLevel());arrow.setOwner(skeleton);
        h.assertTrue(NativeArrowEffects.hit(arrow,target,CombatBootstrap.ROLES)&&target.hasEffect(MobEffects.WEAKNESS),"tactical arrow");
        h.assertTrue(!NativeArrowEffects.hit(arrow,target,CombatBootstrap.ROLES),"arrow cooldown");
        arrow.discard();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeFangsAndArrow");
    }
}
