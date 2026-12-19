package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeAlpha16Tests {
    private static final Logger LOGGER=LogUtils.getLogger();

    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeDifficulty(GameTestHelper h){
        // The whole curve is pure arithmetic, so it is asserted with no world at all.
        h.assertTrue(NativeDifficulty.level(0,1,0)==0,"a fresh shallow spawn sits at the floor");
        h.assertTrue(NativeDifficulty.level(2,5,999)==12,"a deep late world reaches the ceiling");
        h.assertTrue(NativeDifficulty.level(2,5,0)>=NativeDifficulty.level(1,5,0)&&NativeDifficulty.level(1,5,0)>=NativeDifficulty.level(0,5,0),"the world stage lifts the curve");
        h.assertTrue(NativeDifficulty.level(0,5,0)>=NativeDifficulty.level(0,1,0),"the region tier lifts the curve");
        h.assertTrue(NativeDifficulty.level(0,1,5)>NativeDifficulty.level(0,1,0)&&NativeDifficulty.level(0,1,100)==NativeDifficulty.level(0,1,200),"the game day climbs then caps");
        h.assertTrue(NativeDifficulty.health(12)>NativeDifficulty.health(0)&&NativeDifficulty.damage(12)>NativeDifficulty.damage(0),"health and damage climb together");
        h.assertTrue(NativeDifficulty.speed(12)>NativeDifficulty.speed(0)&&NativeDifficulty.resistance(12)>NativeDifficulty.resistance(0),"speed and resistance climb together");
        h.assertTrue(NativeDifficulty.health(99)==NativeDifficulty.health(12)&&NativeDifficulty.resistance(99)==NativeDifficulty.resistance(12),"the curve is clamped past its ceiling");
        // The driver only ever adds transient modifiers, never a base value.
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        float before=mob.getMaxHealth();
        var state=new MobState("minecraft:zombie","guard",2,5,Optional.empty(),false);
        NativeDifficulty.apply(mob,state);
        h.assertTrue(mob.getMaxHealth()>before,"the curve raises the spawn's ceiling");
        h.assertTrue(mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue()>0,"the curve hardens the spawn");
        float raised=mob.getMaxHealth();
        NativeDifficulty.apply(mob,state);
        h.assertTrue(mob.getMaxHealth()==raised,"a repeat apply is idempotent");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeDifficulty");
    }

    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeEnchant(GameTestHelper h){
        h.assertTrue(NativeEquipment.enchantPower(0,1)==0,"a fresh shallow spawn goes unenchanted");
        h.assertTrue(NativeEquipment.enchantPower(1,5)>NativeEquipment.enchantPower(0,1),"a deeper spawn enchants more");
        h.assertTrue(NativeEquipment.enchantPower(2,5)>=NativeEquipment.enchantPower(1,5)&&NativeEquipment.enchantPower(2,5)<=4,"the enchant climb is monotone and bounded");
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        var species=CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        h.assertTrue(NativeEquipment.applyOnce(mob,new MobState("minecraft:zombie","guard",2,5,Optional.empty(),false),species),"equip");
        h.assertTrue(mob.getMainHandItem().isEnchanted(),"a deep spawn's blade carries an enchantment");
        var plain=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(4,1,4));
        h.assertTrue(NativeEquipment.applyOnce(plain,new MobState("minecraft:zombie","guard",0,1,Optional.empty(),false),species),"equip");
        h.assertTrue(!plain.getItemBySlot(EquipmentSlot.MAINHAND).isEnchanted(),"a fresh shallow spawn's blade stays plain");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeEnchant");
    }

    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeTerrain(GameTestHelper h){
        // Which blockers fall, and which only a breaching role may tunnel, is a pure mapping.
        h.assertTrue(NativeTerrain.breakable(Blocks.GLASS.defaultBlockState()),"glass shatters");
        h.assertTrue(NativeTerrain.breakable(Blocks.OAK_DOOR.defaultBlockState()),"a door breaks");
        h.assertTrue(NativeTerrain.breakable(Blocks.OAK_FENCE_GATE.defaultBlockState()),"a fence gate breaks");
        h.assertTrue(!NativeTerrain.breakable(Blocks.STONE.defaultBlockState()),"a stone wall is not brittle");
        h.assertTrue(NativeTerrain.mineable(Blocks.STONE.defaultBlockState())&&!NativeTerrain.mineable(Blocks.OAK_LOG.defaultBlockState()),"only pickaxe and shovel ground tunnels");
        h.assertTrue(NativeTerrain.breacher("breach")&&!NativeTerrain.breacher("guard"),"only the breaching role tunnels a wall");
        // Climb and swim are pure mappings too.
        h.assertTrue(NativeTerrain.climbs("minecraft:spider")&&!NativeTerrain.climbs("minecraft:ghast"),"the crawlers climb, the fliers do not");
        h.assertTrue(NativeTerrain.climbSpeed("minecraft:spider")>NativeTerrain.climbSpeed("minecraft:zombie"),"the crawlers mount the quickest");
        h.assertTrue(NativeTerrain.aquatic("minecraft:drowned")&&!NativeTerrain.aquatic("minecraft:skeleton"),"the deep dwellers are the fast swimmers");
        h.assertTrue(NativeTerrain.swimFactor("minecraft:drowned")>NativeTerrain.swimFactor("minecraft:zombie"),"the dwellers surge past the baseline");
        var slow=new Vec3(0.01,0,0);
        h.assertTrue(Math.hypot(NativeTerrain.faster(slow,2.2).x,NativeTerrain.faster(slow,2.2).z)>Math.hypot(slow.x,slow.z),"a slow swimmer is nudged up to the floor");
        h.assertTrue(NativeTerrain.faster(Vec3.ZERO,2.2).equals(Vec3.ZERO),"a still body is never flung");
        // The demolition driver smashes the blocker straight ahead, and the breaching role alone tunnels.
        var terrain=new NativeTerrain();
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        mob.setYRot(0);mob.setXRot(0);
        var ahead=mob.blockPosition().relative(mob.getDirection());
        h.getLevel().setBlockAndUpdate(ahead,Blocks.GLASS.defaultBlockState());
        terrain.demolish(h.getLevel(),mob,new MobState("minecraft:zombie","assault",0,1,Optional.empty(),false));
        h.assertTrue(h.getLevel().getBlockState(ahead).isAir(),"the glass in the mob's path is smashed");
        h.getLevel().setBlockAndUpdate(ahead,Blocks.STONE.defaultBlockState());
        terrain.demolish(h.getLevel(),mob,new MobState("minecraft:zombie","assault",0,1,Optional.empty(),false));
        h.assertTrue(h.getLevel().getBlockState(ahead).is(Blocks.STONE),"a plain role does not tunnel a stone wall");
        terrain.demolish(h.getLevel(),mob,new MobState("minecraft:zombie","breach",0,1,Optional.empty(),false));
        h.assertTrue(h.getLevel().getBlockState(ahead).isAir(),"the breaching role tunnels the stone wall");
        // The climb driver lifts a mob inside a climbable block toward the quarry it is chasing above.
        var climber=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(1,1,1)),Blocks.SCAFFOLDING.defaultBlockState());
        h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(1,2,1)),Blocks.SCAFFOLDING.defaultBlockState());
        var quarry=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,2,3));
        climber.setTarget(quarry);
        climber.setDeltaMovement(0,-0.2,0);
        h.assertTrue(climber.onClimbable(),"the climber stands inside a climbable block");
        terrain.climb(climber,"minecraft:zombie");
        h.assertTrue(climber.getDeltaMovement().y>0,"a zombie on a ladder is pushed up toward its quarry");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeTerrain");
    }

    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeGhastVolley(GameTestHelper h){
        // The spread is a pure rotation of the heading.
        var dir=new Vec3(0,0,1);
        var left=NativeGhastVolley.spread(dir,-NativeGhastVolley.SPREAD);
        var right=NativeGhastVolley.spread(dir,NativeGhastVolley.SPREAD);
        h.assertTrue(Math.abs(left.x)>1e-6&&Math.abs(right.x)>1e-6,"the outer shots fan off the aim");
        h.assertTrue(left.x*right.x<0,"the two outer shots diverge");
        h.assertTrue(Math.abs(left.z-dir.z)<0.1&&Math.abs(left.length()-dir.length())<1e-6,"the spread keeps the heading's length");
        h.assertTrue(NativeGhastVolley.spread(Vec3.ZERO,NativeGhastVolley.SPREAD).equals(Vec3.ZERO),"a zero heading stays put");
        // The driver widens a ghast's own fireball into a three-shot volley, and never widens it twice.
        var ghast=h.spawnWithNoFreeWill(EntityType.GHAST,new BlockPos(4,3,4));
        var origin=h.absolutePos(new BlockPos(4,3,4));
        var ball=new LargeFireball(h.getLevel(),ghast,new Vec3(0,0,1),1);
        ball.setPos(origin.getX()+0.5,origin.getY()+1.5,origin.getZ()+0.5);
        h.getLevel().addFreshEntity(ball);
        new NativeGhastVolley().join(ball);
        var found=h.getLevel().getEntitiesOfClass(LargeFireball.class,ghast.getBoundingBox().inflate(24));
        h.assertTrue(found.size()==3,"the volley widens one shot into three");
        new NativeGhastVolley().join(ball);
        h.assertTrue(h.getLevel().getEntitiesOfClass(LargeFireball.class,ghast.getBoundingBox().inflate(24)).size()==3,"a repeat join never widens again");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeGhastVolley");
    }

    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeRoleName(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        var species=CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        NativeNames.apply(mob,species,"guard");
        h.assertTrue(mob.getCustomName()!=null&&mob.getCustomName().getString().equals("护卫"),"the role's own name is written on the mob");
        h.assertTrue(mob.isCustomNameVisible(),"the role name is shown");
        var blank=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(4,1,4));
        NativeNames.apply(blank,species,"");
        h.assertTrue(blank.getCustomName()==null,"a mob with no role keeps its vanilla name");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeRoleName");
    }
}
