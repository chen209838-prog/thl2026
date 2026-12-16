package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeBrainGuardTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    @GameTest(template = "smoke")
    public static void nativePiglinGuardBrain(GameTestHelper h) {
        floor(h);
        var species = CombatBootstrap.ROLES.species("minecraft:piglin").orElseThrow();
        var captain = h.spawnWithNoFreeWill(EntityType.PIGLIN,new BlockPos(2,1,2));
        var guard = h.spawnWithNoFreeWill(EntityType.PIGLIN,new BlockPos(4,1,4));
        var threat = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM,new BlockPos(2,1,4));
        var data = new CombatWorldData();
        register(h,captain,guard,data,species,"heavy");
        var adapter = new NativeBrainGuards();
        var brain = guard.getBrain();
        captain.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET,threat);
        adapter.tick(guard,species,data,true,p->true);
        var post = brain.getMemory(MemoryModuleType.WALK_TARGET).orElse(null);
        h.assertTrue(post!=null&&post.getTarget().currentBlockPosition().getX()<captain.blockPosition().getX(),
                "neutral piglin takes a protective post");
        h.assertTrue(NativeBrainTactics.target(guard)==null&&brain.getMemory(MemoryModuleType.ANGRY_AT).isEmpty(),
                "captain's enemy does not create piglin anger or an attack target");
        brain.setMemory(MemoryModuleType.ADMIRING_ITEM,true);
        adapter.tick(guard,species,data,true,p->true);
        h.assertTrue(brain.getMemory(MemoryModuleType.ADMIRING_ITEM).orElse(false)
                &&brain.getMemory(MemoryModuleType.WALK_TARGET).isEmpty(),"admiration cancels the guard's walk");
        brain.eraseMemory(MemoryModuleType.ADMIRING_ITEM);

        brain.setMemory(MemoryModuleType.ANGRY_AT,threat.getUUID());
        var behavior = StartAttacking.<Piglin>create(piglin->Optional.of(threat));
        Consumer<LivingChangeTargetEvent> check = event -> {
            if(event.getEntity()==guard&&event.getTargetType()==LivingChangeTargetEvent.LivingTargetType.BEHAVIOR_TARGET
                    &&!NativeBrainGuards.permitsNewTarget(guard,species,data,event.getNewAboutToBeSetTarget()))
                event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(LivingChangeTargetEvent.class,check);
        try {
            long now = h.getLevel().getGameTime();
            h.assertTrue(behavior.tryStart(h.getLevel(),guard,now)&&NativeBrainTactics.target(guard)==threat,
                    "native Brain can start pursuing its own eligible threat");
            brain.setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(threat,1.0f,0));
            var near = threat.position();
            threat.setPos(captain.getX()+13,threat.getY(),threat.getZ());
            adapter.tick(guard,species,data,false,p->true);
            h.assertTrue(NativeBrainTactics.target(guard)==null&&brain.getMemory(MemoryModuleType.WALK_TARGET).isEmpty(),
                    "pursuit beyond the captain leash clears combat and its matching walk");
            h.assertTrue(brain.getMemory(MemoryModuleType.ANGRY_AT).filter(threat.getUUID()::equals).isPresent(),
                    "the original vanilla anger remains");
            h.assertTrue(!behavior.tryStart(h.getLevel(),guard,now+1),"vanilla Brain target event enforces entry bounds");
            threat.setPos(near.x,near.y+4,near.z);
            h.assertTrue(!behavior.tryStart(h.getLevel(),guard,now+2),"vertical bound rejects reacquisition");
            threat.setPos(near.x,near.y,near.z);
            var guardPost = guard.position();
            guard.setPos(captain.getX()+5,guardPost.y,guardPost.z);
            h.assertTrue(!behavior.tryStart(h.getLevel(),guard,now+3),"guard must return before reacquiring");
            guard.setPos(guardPost.x,guardPost.y,guardPost.z);
            h.assertTrue(behavior.tryStart(h.getLevel(),guard,now+4),"nearby eligible native target is reacquired");
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativePiglinGuardBrain");
        } finally { NeoForge.EVENT_BUS.unregister(check); }
    }

    @GameTest(template = "smoke")
    public static void nativePiglinBruteGuardBrain(GameTestHelper h) {
        floor(h);
        var species = CombatBootstrap.ROLES.species("minecraft:piglin_brute").orElseThrow();
        var captain = h.spawnWithNoFreeWill(EntityType.PIGLIN_BRUTE,new BlockPos(2,1,2));
        var left = h.spawnWithNoFreeWill(EntityType.PIGLIN_BRUTE,new BlockPos(4,1,4));
        var right = h.spawnWithNoFreeWill(EntityType.PIGLIN_BRUTE,new BlockPos(0,1,4));
        var data = new CombatWorldData();
        register(h,captain,left,data,species,"guard");
        register(h,captain,right,data,species,"guard#2");
        var adapter = new NativeBrainGuards();
        adapter.tick(left,species,data,true,p->true);
        adapter.tick(right,species,data,true,p->true);
        int center = captain.blockPosition().getX();
        h.assertTrue(walk(h,left).getTarget().currentBlockPosition().getX()<center
                &&walk(h,right).getTarget().currentBlockPosition().getX()>center,"both Brain guard slots take opposite sides");
        adapter.clearPost(left);
        adapter.clearPost(right);
        for(int x=0;x<5;x++)if(x!=2)for(int z=0;z<5;z++){
            h.setBlock(new BlockPos(x,1,z),Blocks.STONE);
            h.setBlock(new BlockPos(x,2,z),Blocks.STONE);
        }
        place(h,right,new BlockPos(2,4,2));
        place(h,left,new BlockPos(2,1,0));
        adapter.tick(left,species,data,true,p->true);
        var front = walk(h,left).getTarget().currentBlockPosition();
        h.assertTrue(front.getX()==center&&front.getZ()>captain.blockPosition().getZ(),"first slot can hold the corridor front");
        adapter.clearPost(left);
        place(h,left,new BlockPos(2,4,2));
        place(h,right,new BlockPos(2,1,4));
        adapter.tick(right,species,data,true,p->true);
        var rear = walk(h,right).getTarget().currentBlockPosition();
        h.assertTrue(rear.getX()==center&&rear.getZ()<captain.blockPosition().getZ(),"second slot can hold the corridor rear");

        var external = new WalkTarget(h.absolutePos(new BlockPos(2,1,1)),.7f,1);
        left.getBrain().setMemory(MemoryModuleType.WALK_TARGET,external);
        captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        adapter.tick(left,species,data,true,p->true);
        adapter.tick(right,species,data,true,p->true);
        h.assertTrue(right.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isEmpty()
                &&walk(h,left)==external&&data.hasSquad(captain.getUUID()),
                "unload removes only the adapter's walk and preserves squad ownership");
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativePiglinBruteGuardBrain");
    }

    private static WalkTarget walk(GameTestHelper h,Mob mob) {
        var walk = mob.getBrain().getMemory(MemoryModuleType.WALK_TARGET).orElse(null);
        h.assertTrue(walk!=null,"expected walk for "+mob.getStringUUID());
        return walk;
    }

    private static void register(GameTestHelper h,Mob captain,Mob guard,CombatWorldData data,
                                 RoleRegistry.Species species,String seat) {
        var id = captain.getUUID();
        captain.setBaby(false);
        guard.setBaby(false);
        captain.setYRot(0);
        guard.setOnGround(true);
        new MobState(species.id(),species.leader(),1,2,Optional.of(id),false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        new MobState(species.id(),species.seats().get(seat),1,2,Optional.of(id),true).write(guard.getPersistentData());
        guard.getPersistentData().putString(NativeConversion.BUDGET_ROLE,seat);
        guard.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        h.assertTrue(data.open(id)&&data.claim(id,seat,guard.getUUID(),species.seats().keySet()),"guard seat "+seat);
    }

    private static void floor(GameTestHelper h) {
        for(int x=0;x<5;x++)for(int z=0;z<5;z++){
            h.setBlock(new BlockPos(x,0,z),Blocks.STONE);
            h.setBlock(new BlockPos(x,1,z),Blocks.AIR);
            h.setBlock(new BlockPos(x,2,z),Blocks.AIR);
        }
    }

    private static void place(GameTestHelper h,Mob mob,BlockPos pos) {
        var at=h.absolutePos(pos);
        mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
        mob.setOnGround(true);
    }
}
