package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeDrownedBreachTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    private static final BlockPos START=new BlockPos(1,1,3), TARGET=new BlockPos(5,1,3), BARRIER=new BlockPos(3,2,3);
    private record Scene(Drowned source,Mob target,NativeSkills skills) {}

    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeDrownedBreachOpening(GameTestHelper h){
        var s=scene(h,true);var pick=s.source().getMainHandItem();int wear=pick.getDamageValue();
        h.runAfterDelay(2,()->{
            long start=h.getLevel().getGameTime();
            h.assertTrue(NativeDrownedGuard.submerged(s.source())&&NativeDrownedGuard.wetThreat(s.target()),
                    "the breacher and enemy occupy loaded water");
            var probe=new NativeDrownedBreach(s.source(),h.getLevel(),(level,pos)->true,NativeDrownedBreachTests::mapBarrier);
            boolean offered=probe.offer(s.target());
            h.assertTrue(offered,"component eligibility: target="+(s.source().getTarget()==s.target())+" enemy="+NativeSkills.enemy(s.source(),s.target())
                    +" tools="+s.source().getMainHandItem().is(ItemTags.PICKAXES)+"/"+s.source().getOffhandItem().is(ItemTags.AXES)
                    +" targetWater="+NativeDrownedGuard.wetThreat(s.target())+" distance="+s.source().distanceTo(s.target())
                    +" obstruction="+h.getLevel().clip(new net.minecraft.world.level.ClipContext(s.source().getEyePosition(),s.target().getBoundingBox().getCenter(),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,s.source())).getBlockPos());
            probe.stop();
            h.assertTrue(s.skills().begin(s.source(),s.target(),"water_cover",0),"a sealed water route starts the pry");
            var goal=installed(s.source());
            h.assertTrue(s.source().getPersistentData().getLong(NativeSkills.NEXT)==start+NativeDrownedBreach.COOLDOWN,
                    "cooldown is persisted before the windup");
            h.startSequence().thenExecuteAfter(8,()->h.assertTrue(goal.isRunning()&&s.source().isAggressive()
                            &&((DrownedGuardSwim)s.source()).tln$isGuardSwimming(),
                    "the windup owns the water navigation and swim pose")).thenWaitUntil(()->h.assertTrue(
                            NativeProfessionVisuals.state(s.source()).phase()==NativeProfessionVisuals.Phase.BREACH_AXE,
                            "the first prying swings use the offhand axe pose")).thenWaitUntil(()->h.assertTrue(
                            NativeProfessionVisuals.state(s.source()).phase()==NativeProfessionVisuals.Phase.BREACH_PICK,
                            "the later swings use the main-hand pickaxe pose")).thenWaitUntil(()->h.assertBlockPresent(Blocks.WATER,BARRIER))
                    .thenExecute(()->{
                        h.assertTrue(NativeProfessionVisuals.state(s.source()).phase()==NativeProfessionVisuals.Phase.BREACH_RECOVER,
                                "a successful block break starts the recovery pose");
                        h.assertTrue(h.getLevel().getGameTime()>=start+NativeDrownedBreach.WINDUP
                                        &&pick.getDamageValue()==wear+1&&s.source().getMainHandItem()==pick,
                                "the real registered pickaxe breaks one barrier once after the windup");
                        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(BARRIER)).inflate(1)).isEmpty(),
                                "a breached map block never generates a duplicated drop");
                        h.assertTrue(!s.source().isAggressive()&&!((DrownedGuardSwim)s.source()).tln$isGuardSwimming()
                                        &&s.source().getNavigation().isDone(),
                                "recovery releases the owned pose and navigation");
                        var loaded=EntityType.DROWNED.create(h.getLevel());loaded.load(s.source().saveWithoutId(new CompoundTag()));
                        h.assertTrue(loaded.getPersistentData().getLong(NativeSkills.NEXT)==start+NativeDrownedBreach.COOLDOWN,
                                "the used cooldown survives entity save and load");
                        pass("nativeDrownedBreachOpening");
                    }).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=85)
    public static void nativeDrownedBreachProtection(GameTestHelper h){
        var s=scene(h,true);var at=h.absolutePos(BARRIER);var count=new AtomicInteger();
        Consumer<LivingDestroyBlockEvent> veto=e->{if(e.getEntity()==s.source()&&at.equals(e.getPos())){count.incrementAndGet();e.setCanceled(true);}};
        h.runAfterDelay(2,()->{
            NeoForge.EVENT_BUS.addListener(LivingDestroyBlockEvent.class,veto);
            h.assertTrue(s.skills().begin(s.source(),s.target(),"water_cover",0),"protected obstacle starts a bounded windup");
            h.startSequence().thenExecuteAfter(NativeDrownedBreach.WINDUP+3,()->{
                NeoForge.EVENT_BUS.unregister(veto);
                h.assertBlockPresent(Blocks.COBBLESTONE, BARRIER);
                h.assertTrue(count.get()==1,"NeoForge block protection receives and cancels the actual destruction request");
                h.assertTrue(s.source().getMainHandItem().getDamageValue()==0,"a veto consumes no tool durability");
                pass("nativeDrownedBreachProtection");
            }).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=45)
    public static void nativeDrownedBreachDetour(GameTestHelper h){
        var s=scene(h,false);
        for(int y=1;y<=4;y++)for(int z=0;z<=6;z++)if(z!=1)h.setBlock(new BlockPos(3,y,z),Blocks.STONE);
        h.setBlock(BARRIER,Blocks.COBBLESTONE);
        h.runAfterDelay(2,()->{
            var path=((DrownedGuardSwim)s.source()).tln$guardWaterNavigation().createPath(s.target(),0);
            h.assertTrue(path!=null&&path.canReach(),"the native water navigator sees the open side passage");
            h.assertTrue(!s.skills().begin(s.source(),s.target(),"water_cover",0),"a reachable water detour is preserved");
            h.assertBlockPresent(Blocks.COBBLESTONE,BARRIER);
            h.assertTrue(s.source().goalSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof NativeDrownedBreach),
                    "a bypass does not install the breach action");
            pass("nativeDrownedBreachDetour");h.succeed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=40)
    public static void nativeDrownedBreachRules(GameTestHelper h){
        var s=scene(h,true);var level=h.getLevel();var rule=level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);boolean was=rule.get();
        h.runAfterDelay(2,()->{
            rule.set(false,level.getServer());
            try{h.assertTrue(!s.skills().begin(s.source(),s.target(),"water_cover",0),"mobGriefing=false blocks prying");}
            finally{rule.set(was,level.getServer());}
            var axe=s.source().getOffhandItem();s.source().setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
            h.assertTrue(!s.skills().begin(s.source(),s.target(),"water_cover",0),"the registry offhand axe is required");
            s.source().setItemSlot(EquipmentSlot.OFFHAND,axe);
            var pick=s.source().getMainHandItem();s.source().setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            h.assertTrue(!s.skills().begin(s.source(),s.target(),"water_cover",0),"the registry main hand pickaxe is required");
            s.source().setItemSlot(EquipmentSlot.MAINHAND,pick);
            var denied=new NativeDrownedBreach(s.source(),level,(world,pos)->!pos.equals(h.absolutePos(BARRIER)),NativeDrownedBreachTests::mapBarrier);
            h.assertTrue(!denied.offer(s.target()),"the region policy protects a sealed water barrier");
            var dry=s.target().position();s.target().setPos(dry.x,dry.y+5,dry.z);
            h.assertTrue(!s.skills().begin(s.source(),s.target(),"water_cover",0),"dry targets cannot trigger underwater destruction");
            h.assertBlockPresent(Blocks.COBBLESTONE,BARRIER);
            pass("nativeDrownedBreachRules");h.succeed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=75)
    public static void nativeDrownedBreachInterrupt(GameTestHelper h){
        var s=scene(h,true);
        h.runAfterDelay(2,()->{
            long start=h.getLevel().getGameTime();
            h.assertTrue(s.skills().begin(s.source(),s.target(),"water_cover",0),"the submerged breach windup begins");
            var moved=s.target().position();
            h.startSequence().thenExecuteAfter(6,()->{
                s.target().setPos(moved.x,moved.y+5,moved.z);
                s.source().goalSelector.tick();
                h.assertTrue(!s.source().isAggressive()&&!((DrownedGuardSwim)s.source()).tln$isGuardSwimming(),
                        "losing the wet target interrupts and releases the water-nav lock");
                h.assertTrue(s.source().getPersistentData().getLong(NativeSkills.NEXT)==start+NativeDrownedBreach.COOLDOWN,
                        "interruption keeps the cooldown consumed at windup start");
            }).thenExecuteAfter(NativeDrownedBreach.WINDUP+2,()->{
                h.assertBlockPresent(Blocks.COBBLESTONE,BARRIER);
                pass("nativeDrownedBreachInterrupt");
            }).thenSucceed();
        });
    }

    @GameTest(template="smoke",timeoutTicks=65)
    public static void nativeDrownedBreachDamageInterrupt(GameTestHelper h){
        var s=scene(h,true);
        h.runAfterDelay(2,()->{
            long start=h.getLevel().getGameTime();
            h.assertTrue(s.skills().begin(s.source(),s.target(),"water_cover",0),"the underwater pry starts before damage");
            h.startSequence().thenExecuteAfter(6,()->{
                Consumer<LivingDamageEvent.Post> interrupt=e->{
                    if(e.getEntity()==s.source()&&e.getNewDamage()>0)s.skills().interrupt(s.source());
                };
                NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class,interrupt);
                try{h.assertTrue(s.source().hurt(h.getLevel().damageSources().generic(),1),"incoming damage is real");}
                finally{NeoForge.EVENT_BUS.unregister(interrupt);}
                h.assertTrue(!s.source().isAggressive()&&!((DrownedGuardSwim)s.source()).tln$isGuardSwimming(),
                        "damage immediately cancels the windup and releases owned swim intent");
                h.assertTrue(s.source().getPersistentData().getLong(NativeSkills.NEXT)==start+NativeDrownedBreach.COOLDOWN,
                        "a damaged cast retains its consumed persistent cooldown");
            }).thenExecuteAfter(NativeDrownedBreach.WINDUP+2,()->{
                h.assertBlockPresent(Blocks.COBBLESTONE,BARRIER);
                pass("nativeDrownedBreachDamageInterrupt");
            }).thenSucceed();
        });
    }

    private static Scene scene(GameTestHelper h,boolean sealed){
        for(int x=0;x<=6;x++)for(int z=0;z<=6;z++){
            h.setBlock(new BlockPos(x,0,z),Blocks.STONE);
            for(int y=1;y<=4;y++)h.setBlock(new BlockPos(x,y,z),Blocks.WATER);
        }
        for(int y=1;y<=4;y++)for(int edge=-1;edge<=7;edge++){
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(-1,y,edge)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(7,y,edge)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge,y,-1)),Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge,y,7)),Blocks.GLASS.defaultBlockState());
        }
        if(sealed)for(int y=1;y<=4;y++)for(int z=0;z<=6;z++)h.setBlock(new BlockPos(3,y,z),Blocks.STONE);
        h.setBlock(BARRIER,Blocks.COBBLESTONE);
        var source=h.spawn(EntityType.DROWNED,START);source.setBaby(false);source.setNoGravity(true);
        source.goalSelector.removeAllGoals(g->true);source.targetSelector.removeAllGoals(g->true);place(h,source,START);
        var species=CombatBootstrap.ROLES.species("minecraft:drowned").orElseThrow();
        var state=new MobState(species.id(),"breach",0,2,Optional.empty(),false);state.write(source.getPersistentData());
        if(!NativeEquipment.applyOnce(source,state,species)||!source.getMainHandItem().is(ItemTags.PICKAXES)
                ||!source.getOffhandItem().is(ItemTags.AXES))throw new AssertionError("registry did not equip the drowned breacher tools");
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,TARGET);target.setNoGravity(true);place(h,target,TARGET);source.setTarget(target);
        return new Scene(source,target,new NativeSkills((level,pos)->true,NativeDrownedBreachTests::mapBarrier));
    }
    private static boolean mapBarrier(net.minecraft.world.level.block.state.BlockState state){return state.is(Blocks.COBBLESTONE);}
    private static void place(GameTestHelper h,Mob mob,BlockPos pos){var at=h.absolutePos(pos);mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);}
    private static net.minecraft.world.entity.ai.goal.WrappedGoal installed(Drowned mob){return mob.goalSelector.getAvailableGoals().stream()
            .filter(g->g.getGoal() instanceof NativeDrownedBreach).findFirst().orElseThrow(()->new AssertionError("drowned breach goal missing"));}
    private static void pass(String name){LOGGER.info("TLN_GAMETEST_PASS {}",name);}
}
