package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.effect.MobEffects;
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
        NativeTestSupport.dig(h,5,5,2);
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
        NativeTestSupport.floor(h,5,5);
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
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCreeperRoles(GameTestHelper h){
        // Routing: the three creeper roles must be independent, not one shared movement primitive.
        h.assertTrue(NativeDistinctActions.handles("minecraft:creeper","native_charge"),"charge routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:creeper","native_siege"),"siege routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:creeper","native_ambush"),"ambush routed");
        h.assertTrue(NativeDistinctActions.range("native_charge")==100&&NativeDistinctActions.range("native_siege")==100&&NativeDistinctActions.range("native_ambush")==100,"creeper skill range");
        String charge=NativeDistinctActions.creeperMove("native_charge"),siege=NativeDistinctActions.creeperMove("native_siege"),ambush=NativeDistinctActions.creeperMove("native_ambush");
        h.assertTrue(!charge.equals(siege)&&!siege.equals(ambush)&&!charge.equals(ambush),"distinct primitives: "+charge+"/"+siege+"/"+ambush);
        h.assertTrue(!NativeDistinctActions.creeperHoldsFuse("native_charge")&&NativeDistinctActions.creeperHoldsFuse("native_siege")&&NativeDistinctActions.creeperHoldsFuse("native_ambush"),"fuse policy");
        NativeTestSupport.floor(h,10,7);
        // Geometry: the same creeper/target must yield three different approach destinations.
        var scout=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(6,1,1));
        var mark=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,5));
        var chargeAt=NativeDistinctActions.creeperDestination(scout,mark,"native_charge");
        var siegeAt=NativeDistinctActions.creeperDestination(scout,mark,"native_siege");
        var ambushAt=NativeDistinctActions.creeperDestination(scout,mark,"native_ambush");
        h.assertTrue(chargeAt!=null&&siegeAt!=null&&ambushAt!=null,"role destinations");
        h.assertTrue(chargeAt.distanceToSqr(siegeAt)>1&&siegeAt.distanceToSqr(ambushAt)>1&&chargeAt.distanceToSqr(ambushAt)>1,"approach geometries differ");
        scout.discard();mark.discard();
        // Behaviour: charge leaves the native fuse untouched; siege and ambush actively hold it. Each
        // fuse starts from an explicit 0 so the policy is verified, not inherited from spawn state.
        var chargeMob=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(1,1,1));
        var chargeTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(1,1,5));
        chargeMob.setTarget(chargeTarget);chargeMob.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(chargeMob,chargeTarget,"native_charge"),"charge executes");
        h.assertTrue(chargeMob.getSwellDir()==0,"charge leaves the native fuse untouched");
        var siegeMob=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(3,1,1));
        var siegeTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,5));
        siegeMob.setTarget(siegeTarget);siegeMob.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(siegeMob,siegeTarget,"native_siege"),"siege executes");
        h.assertTrue(siegeMob.getSwellDir()<0,"siege holds the fuse on approach");
        var ambushMob=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(6,1,1));
        var ambushTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,5));
        ambushMob.setTarget(ambushTarget);ambushMob.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(ambushMob,ambushTarget,"native_ambush"),"ambush executes");
        h.assertTrue(ambushMob.getSwellDir()<0,"ambush holds the fuse on approach");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCreeperRoles");
    }
}
