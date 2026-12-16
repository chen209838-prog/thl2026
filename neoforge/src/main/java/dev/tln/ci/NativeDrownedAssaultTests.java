package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeDrownedAssaultTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    private static final RoleRegistry.Species SPECIES=CombatBootstrap.ROLES.species("minecraft:drowned").orElseThrow();
    private static final BlockPos START=new BlockPos(1,1,3), TARGET=new BlockPos(5,1,3);

    @GameTest(template="smoke",timeoutTicks=90)
    public static void nativeDrownedAssaultTidalCharge(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());float health=pair.target().getHealth();long now=h.getLevel().getGameTime();
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"water_advance",0),
                    "a registered trident assault starts only with a reachable submerged enemy");
            var goal=installed(pair.drowned());
            h.assertTrue(pair.drowned().getPersistentData().getLong(NativeSkills.NEXT)==now+NativeDrownedAssault.COOLDOWN,
                    "the lunge cooldown is written before its windup");
            h.startSequence().thenExecuteAfter(5,()->{
                h.assertTrue(goal.isRunning()&&pair.drowned().isAggressive()&&pair.drowned().getNavigation().isDone(),
                        "the trident windup owns movement before thrusting");
                h.assertTrue(pair.target().getHealth()==health,"the windup applies no premature damage");
                h.assertTrue(NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.CHARGE_READY,
                        "the ready pose follows actual windup");
            }).thenWaitUntil(()->h.assertTrue(NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.CHARGING,
                    "the thrusting posture starts with the actual rush"))
                    .thenWaitUntil(()->h.assertTrue(pair.target().getHealth()<health,
                    "a completed water charge uses real melee damage")).thenExecute(()->{
                h.assertTrue(pair.drowned().distanceToSqr(pair.origin())>=.64&&goal.isRunning()
                                &&!pair.drowned().isAggressive(),
                        "the hit follows real swimming displacement and enters recovery");
                h.assertTrue(NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.CHARGE_HIT,
                        "the strike pose begins on accepted damage");
                var loaded=EntityType.DROWNED.create(h.getLevel());
                loaded.load(pair.drowned().saveWithoutId(new CompoundTag()));
                h.assertTrue(loaded.getPersistentData().getLong(NativeSkills.NEXT)==now+NativeDrownedAssault.COOLDOWN,
                        "the spent charge cooldown survives entity save/load");
            }).thenWaitUntil(()->h.assertTrue(
                    NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.CHARGE_RECOVER,
                    "the finish transitions to a bounded recovery pose"))
                    .thenWaitUntil(()->h.assertTrue(
                            NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.IDLE,
                            "the weapon returns to its ordinary swim position"))
                    .thenExecute(()->LOGGER.info("TLN_GAMETEST_PASS nativeDrownedAssaultTidalCharge")).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=80)
    public static void nativeDrownedAssaultWaterRulesAndInterrupt(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());
            var trident=pair.drowned().getMainHandItem();
            pair.drowned().setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            h.assertTrue(!skills.begin(pair.drowned(),pair.target(),"water_advance",0),"a disarmed drowned cannot lunge");
            pair.drowned().setItemSlot(EquipmentSlot.MAINHAND,trident);
            pair.target().setPos(pair.target().getX(),pair.target().getY()+5,pair.target().getZ());
            h.assertTrue(!skills.begin(pair.drowned(),pair.target(),"water_advance",0),"a dry enemy is excluded");
            pair.target().setPos(pair.targetPos().x,pair.targetPos().y,pair.targetPos().z);
            pair.drowned().setTarget(pair.target());
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"water_advance",0),"a valid underwater charge begins");
            var hurt= new org.apache.commons.lang3.mutable.MutableBoolean();
            h.startSequence().thenExecuteAfter(4,()->{
                Consumer<LivingDamageEvent.Post> listener=event->{
                    if(event.getEntity()==pair.drowned()&&event.getNewDamage()>0){skills.interrupt(pair.drowned());hurt.setTrue();}
                };
                NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class,listener);
                try{h.assertTrue(pair.drowned().hurt(h.getLevel().damageSources().generic(),1),"incoming damage is real");}
                finally{NeoForge.EVENT_BUS.unregister(listener);}
                h.assertTrue(hurt.booleanValue()&&!pair.drowned().isAggressive()&&pair.drowned().getNavigation().isDone(),
                        "damage interrupts the charge and stops its owned path");
                h.assertTrue(NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.IDLE,
                        "interruption cancels the windup without a false hit pose");
                h.assertTrue(!skills.begin(pair.drowned(),pair.target(),"water_advance",0),"cooldown prevents an immediate retry");
                var loaded=EntityType.DROWNED.create(h.getLevel());loaded.load(pair.drowned().saveWithoutId(new CompoundTag()));
                h.assertTrue(loaded.getPersistentData().getLong(NativeSkills.NEXT)==h.getLevel().getGameTime()+NativeDrownedAssault.COOLDOWN-4,
                        "interrupted charge keeps its persisted cooldown");
            }).thenExecuteAfter(12,()->{
                h.assertTrue(pair.target().getHealth()==20,"interruption never deals outgoing damage");
                LOGGER.info("TLN_GAMETEST_PASS nativeDrownedAssaultWaterRulesAndInterrupt");
            }).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=90)
    public static void nativeDrownedAssaultDodge(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());float health=pair.target().getHealth();
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"water_advance",0),"the valid water lunge begins");
            var goal=installed(pair.drowned());
            h.startSequence().thenExecuteAfter(5,()->{
                        var at=h.absolutePos(new BlockPos(5,1,6));pair.target().moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
                    }).thenExecuteAfter(NativeDrownedAssault.WINDUP+2,()->{
                        h.assertTrue(pair.target().getHealth()==health&&goal.isRunning()
                                        &&!pair.drowned().isAggressive(),
                                "a lateral dodge during windup avoids the real trident hit and leaves bounded recovery");
                        LOGGER.info("TLN_GAMETEST_PASS nativeDrownedAssaultDodge");
                    }).thenSucceed();
        });
    }

    private record Pair(Drowned drowned,Mob target,net.minecraft.world.phys.Vec3 origin,net.minecraft.world.phys.Vec3 targetPos){}

    private static Pair setup(GameTestHelper h){
        for(int x=0;x<7;x++)for(int z=0;z<7;z++){
            h.setBlock(new BlockPos(x,0,z),Blocks.STONE);
            for(int y=1;y<=4;y++)h.setBlock(new BlockPos(x,y,z),Blocks.WATER);
        }
        for(int y=1;y<=4;y++)for(int edge=-1;edge<=7;edge++){
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(-1,y,edge)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(7,y,edge)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge,y,-1)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge,y,7)),Blocks.GLASS.defaultBlockState());
        }
        var drowned=h.spawn(EntityType.DROWNED,START);drowned.setBaby(false);drowned.setNoGravity(true);
        drowned.goalSelector.removeAllGoals(goal->true);drowned.targetSelector.removeAllGoals(goal->true);place(h,drowned,START);
        var state=new MobState(SPECIES.id(),"assault",1,2,Optional.empty(),false);state.write(drowned.getPersistentData());
        if(!NativeEquipment.applyOnce(drowned,state,SPECIES)||!drowned.getMainHandItem().is(net.minecraft.world.item.Items.TRIDENT))
            throw new AssertionError("registry did not equip drowned assault with its trident");
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,TARGET);target.setNoGravity(true);place(h,target,TARGET);
        return new Pair(drowned,target,drowned.position(),target.position());
    }

    private static void place(GameTestHelper h,Mob mob,BlockPos pos){
        var at=h.absolutePos(pos);mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
    }

    private static WrappedGoal installed(Mob mob){
        return mob.goalSelector.getAvailableGoals().stream().filter(g->g.getGoal() instanceof NativeDrownedAssault)
                .findFirst().orElseThrow(()->new AssertionError("drowned assault goal was not installed"));
    }
}
