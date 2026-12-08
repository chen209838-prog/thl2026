package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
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
public final class NativeDrownedControlTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    private static final RoleRegistry.Species SPECIES=CombatBootstrap.ROLES.species("minecraft:drowned").orElseThrow();
    private static final BlockPos START=new BlockPos(1,1,3), TARGET=new BlockPos(5,1,3);

    @GameTest(template="smoke",timeoutTicks=80)
    public static void nativeDrownedControlChainJab(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());float health=pair.target().getHealth();long now=h.getLevel().getGameTime();
            var route=((DrownedGuardSwim)pair.drowned()).tln$guardWaterNavigation().createPath(pair.target(),0);
            h.assertTrue(NativeDrownedControl.handles(pair.drowned(),"pull")&&NativeDrownedGuard.submerged(pair.drowned())
                            &&NativeDrownedGuard.wetThreat(pair.target())&&NativeSkills.enemy(pair.drowned(),pair.target())
                            &&route!=null&&route.canReach()&&route.getNodeCount()<=96,
                    "combat, water, profession and route eligibility: sourceWater="+NativeDrownedGuard.submerged(pair.drowned())
                            +" targetWater="+NativeDrownedGuard.wetThreat(pair.target())+" enemy="+NativeSkills.enemy(pair.drowned(),pair.target())
                            +" route="+(route==null?"null":route.canReach()+"/"+route.getNodeCount()));
            h.assertTrue(pair.drowned().getMainHandItem().is(net.minecraft.world.item.Items.CHAIN)
                            &&pair.drowned().getOffhandItem().is(net.minecraft.world.item.Items.LEAD),
                    "the control profession uses its configured chain and lead kit");
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"pull",0),"a reachable submerged enemy starts the chain jab");
            var goal=installed(pair.drowned());
            h.assertTrue(pair.drowned().getPersistentData().getLong(NativeSkills.NEXT)==now+NativeDrownedControl.COOLDOWN,
                    "the control cooldown is persisted at windup start");
            h.startSequence().thenExecuteAfter(6,()->{
                h.assertTrue(NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.CHAIN_READY,
                        "the render state follows the real chain windup");
                h.assertTrue(goal.isRunning()&&pair.drowned().isAggressive()&&pair.target().getHealth()==health,
                        "the locked chain lane has a real windup and no early damage");
            }).thenWaitUntil(()->h.assertTrue(pair.target().getHealth()<health
                            &&pair.target().hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "the chain collision deals real damage and applies control")).thenExecute(()->{
                h.assertTrue(goal.isRunning()&&!pair.drowned().isAggressive()
                                &&!((DrownedGuardSwim)pair.drowned()).tln$isGuardSwimming()
                                &&pair.drowned().getNavigation().isDone(),
                        "impact releases owned swim intent and navigation before recovery");
                h.assertTrue(NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.CHAIN_RELEASE,
                        "the real chain strike starts the visible release and recovery");
                var loaded=EntityType.DROWNED.create(h.getLevel());loaded.load(pair.drowned().saveWithoutId(new CompoundTag()));
                h.assertTrue(loaded.getPersistentData().getLong(NativeSkills.NEXT)==now+NativeDrownedControl.COOLDOWN,
                        "the spent chain cooldown survives entity save/load");
                pass("nativeDrownedControlChainJab");
            }).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=55)
    public static void nativeDrownedControlWaterAndAllyRules(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());
            var lead=pair.drowned().getOffhandItem();pair.drowned().setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
            h.assertTrue(!skills.begin(pair.drowned(),pair.target(),"pull",0),"the configured lead is required");
            pair.drowned().setItemSlot(EquipmentSlot.OFFHAND,lead);
            pair.target().setPos(pair.target().getX(),pair.target().getY()+5,pair.target().getZ());
            h.assertTrue(!skills.begin(pair.drowned(),pair.target(),"pull",0),"a dry target is excluded");
            pair.target().setPos(pair.targetPos().x,pair.targetPos().y,pair.targetPos().z);
            var ally=h.spawnWithNoFreeWill(EntityType.DROWNED,new BlockPos(4,1,3));place(h,ally,new BlockPos(4,1,3));
            pair.drowned().setTarget(ally);
            h.assertTrue(!skills.begin(pair.drowned(),ally,"pull",0),"same-species drowned are never controlled as enemies");
            pair.drowned().setTarget(pair.target());
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"pull",0),"valid submerged enemy still starts after rejected candidates");
            h.assertTrue(!skills.begin(pair.drowned(),pair.target(),"pull",0),"an active chain windup cannot be duplicated");
            LOGGER.info("TLN_GAMETEST_PASS nativeDrownedControlWaterAndAllyRules");
            h.succeed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=50)
    public static void nativeDrownedControlOcclusionAndDodge(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());float health=pair.target().getHealth();
            var route=((DrownedGuardSwim)pair.drowned()).tln$guardWaterNavigation().createPath(pair.target(),0);
            h.assertTrue(NativeDrownedGuard.submerged(pair.drowned())&&NativeDrownedGuard.wetThreat(pair.target())
                            &&NativeSkills.enemy(pair.drowned(),pair.target())&&route!=null&&route.canReach(),
                    "initial water attack prerequisites hold");
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"pull",0),"the chain commits to the initial submerged lane");
            var goal=installed(pair.drowned());
            h.startSequence().thenExecuteAfter(5,()->{
                var at=h.absolutePos(new BlockPos(5,1,6));pair.target().moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
            }).thenExecuteAfter(NativeDrownedControl.WINDUP+2,()->{
                h.assertTrue(pair.target().getHealth()==health&&!pair.target().hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                                &&goal.isRunning()&&!pair.drowned().isAggressive(),
                        "a lateral sidestep leaves the locked chain lane and avoids the strike");
                pass("nativeDrownedControlOcclusionAndDodge");
            }).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=45)
    public static void nativeDrownedControlWall(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());float health=pair.target().getHealth();
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"pull",0),"the visible submerged enemy starts a chain windup");
            h.startSequence().thenExecuteAfter(5,()->h.setBlock(new BlockPos(3,2,3),Blocks.STONE))
                    .thenExecuteAfter(NativeDrownedControl.WINDUP+2,()->{
                h.assertTrue(pair.target().getHealth()==health&&!pair.target().hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                        "cover introduced during windup blocks damage and control at release");
                pass("nativeDrownedControlWall");
            }).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=60)
    public static void nativeDrownedControlInterrupt(GameTestHelper h){
        var pair=setup(h);var skills=new NativeSkills((level,pos)->true);
        h.runAfterDelay(2,()->{
            pair.drowned().setTarget(pair.target());float health=pair.target().getHealth();long now=h.getLevel().getGameTime();
            h.assertTrue(skills.begin(pair.drowned(),pair.target(),"pull",0),"the underwater chain windup begins");
            var hurt=new org.apache.commons.lang3.mutable.MutableBoolean();
            h.startSequence().thenExecuteAfter(4,()->{
                Consumer<LivingDamageEvent.Post> listener=event->{
                    if(event.getEntity()==pair.drowned()&&event.getNewDamage()>0){skills.interrupt(pair.drowned());hurt.setTrue();}
                };
                NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class,listener);
                try{h.assertTrue(pair.drowned().hurt(h.getLevel().damageSources().generic(),1),"incoming damage is real");}
                finally{NeoForge.EVENT_BUS.unregister(listener);}
                h.assertTrue(hurt.booleanValue()&&!pair.drowned().isAggressive()
                                &&!((DrownedGuardSwim)pair.drowned()).tln$isGuardSwimming(),
                        "real damage interrupts the windup and releases owned swim intent");
                h.assertTrue(NativeProfessionVisuals.state(pair.drowned()).phase()==NativeProfessionVisuals.Phase.IDLE,
                        "damage clears the visual windup immediately");
                h.assertTrue(!skills.begin(pair.drowned(),pair.target(),"pull",0),"persisted cooldown prevents an immediate retry");
                var loaded=EntityType.DROWNED.create(h.getLevel());loaded.load(pair.drowned().saveWithoutId(new CompoundTag()));
                h.assertTrue(loaded.getPersistentData().getLong(NativeSkills.NEXT)==now+NativeDrownedControl.COOLDOWN,
                        "an interrupted cast keeps its persisted cooldown");
            }).thenExecuteAfter(NativeDrownedControl.WINDUP+2,()->{
                h.assertTrue(pair.target().getHealth()==health&&!pair.target().hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                        "an interrupted chain cannot deal delayed damage or control");
                pass("nativeDrownedControlInterrupt");
            }).thenSucceed();
        });
    }

    private record Pair(Drowned drowned,Mob target,net.minecraft.world.phys.Vec3 targetPos){}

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
        var state=new MobState(SPECIES.id(),"control",1,2,Optional.empty(),false);state.write(drowned.getPersistentData());
        if(!NativeEquipment.applyOnce(drowned,state,SPECIES)||!drowned.getMainHandItem().is(net.minecraft.world.item.Items.CHAIN)
                ||!drowned.getOffhandItem().is(net.minecraft.world.item.Items.LEAD))
            throw new AssertionError("registry did not equip drowned control with its chain and lead");
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,TARGET);target.setNoGravity(true);place(h,target,TARGET);
        return new Pair(drowned,target,target.position());
    }

    private static void place(GameTestHelper h,Mob mob,BlockPos pos){
        var at=h.absolutePos(pos);mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
    }

    private static WrappedGoal installed(Mob mob){
        return mob.goalSelector.getAvailableGoals().stream().filter(g->g.getGoal() instanceof NativeDrownedControl)
                .findFirst().orElseThrow(()->new AssertionError("drowned control goal was not installed"));
    }

    private static void pass(String name){LOGGER.info("TLN_GAMETEST_PASS "+name);}
}
