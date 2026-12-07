package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeNeutralGuardTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    private static final RoleRegistry.Species SPECIES=CombatBootstrap.ROLES.species("minecraft:zombified_piglin").orElseThrow();

    @GameTest(template="smoke")
    public static void nativeZombifiedPiglinGuardNeutral(GameTestHelper h) {
        floor(h);
        var data=new CombatWorldData();
        var captain=piglin(h,new BlockPos(2,1,2));
        var left=piglin(h,new BlockPos(4,1,4));
        var right=piglin(h,new BlockPos(0,1,4));
        register(h,data,captain,left,"guard");
        register(h,data,captain,right,"guard#2");
        SquadGoals.install(left,data,SPECIES);
        SquadGoals.install(left,data,SPECIES);
        h.assertTrue(left.goalSelector.getAvailableGoals().stream().filter(w->w.getGoal() instanceof NativeNeutralGuard).count()==1
                &&left.targetSelector.getAvailableGoals().stream().noneMatch(w->w.getGoal() instanceof SquadGoals.GuardTarget
                ||w.getGoal() instanceof SquadGoals.ShareTarget),"one posture goal and no commander target sharing");

        h.runAfterDelay(2,()->{
            var player=h.makeMockPlayer(GameType.SURVIVAL);
            place(h,player,new BlockPos(3,1,4));
            captain.setTarget(player);
            var leftPost=new NativeNeutralGuard(left,SPECIES,data,p->true);
            var rightPost=new NativeNeutralGuard(right,SPECIES,data,p->true);
            h.assertTrue(leftPost.canUse()&&rightPost.canUse(),"calm guards can take both seats");
            leftPost.start();
            rightPost.start();
            int center=captain.blockPosition().getX();
            h.assertTrue(destination(h,left).getX()<center&&destination(h,right).getX()>center,
                    "neutral escorts take opposite reachable posts");
            left.targetSelector.tick();
            h.assertTrue(left.getTarget()!=captain.getTarget()
                            &&left.getPersistentAngerTarget()==null&&!left.isAngry(),
                    "a nearby calm player is not inherited from the captain or treated as an anger target");
            leftPost.stop();
            rightPost.stop();

            h.assertTrue(left.hurt(h.getLevel().damageSources().playerAttack(player),1),"actual player hit");
            left.targetSelector.tick();
            left.updatePersistentAnger(h.getLevel(),true);
            h.assertTrue(left.getTarget()==player&&left.isAngryAt(player)&&left.isAngry(),
                    "vanilla retaliation established the guard's own player target");
            h.assertTrue(!leftPost.canUse(),"an eligible native player target can be engaged");
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeZombifiedPiglinGuardNeutral");
        });
    }

    @GameTest(template="smoke")
    public static void nativeZombifiedPiglinGuardReturn(GameTestHelper h) {
        floor(h);
        var data=new CombatWorldData();
        var captain=piglin(h,new BlockPos(2,1,2));
        var guard=piglin(h,new BlockPos(4,1,4));
        var attacker=h.spawnWithNoFreeWill(EntityType.IRON_GOLEM,new BlockPos(2,1,4));
        register(h,data,captain,guard,"guard");
        var post=new NativeNeutralGuard(guard,SPECIES,data,p->true);
        guard.goalSelector.addGoal(1,post);
        h.runAfterDelay(2,()->{
            h.assertTrue(guard.hurt(h.getLevel().damageSources().mobAttack(attacker),1),"actual mob hit");
            guard.targetSelector.tick();
            guard.updatePersistentAnger(h.getLevel(),true);
            h.assertTrue(guard.getTarget()==attacker&&guard.isAngryAt(attacker)&&!post.canUse(),
                    "vanilla mob retaliation inside the protection boundary");
            var near=attacker.position();
            var original=guard.position();
            var angerTime=guard.getRemainingPersistentAngerTime();

            attacker.setPos(captain.getX()+13,near.y,near.z);
            guard.goalSelector.tick();
            h.assertTrue(NativeNeutralGuard.holdsPosition(guard)&&destination(h,guard).getX()<captain.blockPosition().getX(),
                    "return goal preempts melee and follows a reachable guard path");
            guard.updatePersistentAnger(h.getLevel(),true);
            h.assertTrue(guard.getTarget()==attacker&&guard.isAngryAt(attacker)
                    &&guard.getRemainingPersistentAngerTime()==angerTime-1,"pursuit suspension preserves vanilla mob anger and its timer");

            attacker.setPos(near.x,near.y,near.z);
            guard.setPos(captain.getX()+6,original.y,original.z);
            guard.goalSelector.tick();
            h.assertTrue(NativeNeutralGuard.holdsPosition(guard),"outside the return radius remains on duty");
            guard.setPos(original.x,original.y,original.z);
            guard.setOnGround(true);
            guard.goalSelector.tick();
            h.assertTrue(!NativeNeutralGuard.holdsPosition(guard)&&guard.getTarget()==attacker,
                    "the near, still-authorized target can be reengaged after return");

            attacker.setPos(captain.getX()+13,near.y,near.z);
            guard.goalSelector.tick();
            h.assertTrue(NativeNeutralGuard.holdsPosition(guard),"guard starts a second return");
            captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            guard.goalSelector.tick();
            h.assertTrue(!NativeNeutralGuard.holdsPosition(guard)&&guard.getTarget()==attacker&&guard.isAngryAt(attacker)
                    &&data.hasSquad(captain.getUUID()),"commander unload releases the guard movement order without clearing anger");
            guard.setRemainingPersistentAngerTime(1);
            guard.updatePersistentAnger(h.getLevel(),true);
            h.assertTrue(guard.getTarget()==null&&guard.getPersistentAngerTarget()==null&&!guard.isAngry(),
                    "vanilla mob anger expiration still clears the target");
            attacker.discard();
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeZombifiedPiglinGuardReturn");
        });
    }

    private static ZombifiedPiglin piglin(GameTestHelper h,BlockPos pos) {
        var piglin=h.spawn(EntityType.ZOMBIFIED_PIGLIN,pos);
        piglin.setBaby(false);
        piglin.setNoAi(true);
        place(h,piglin,pos);
        piglin.setOnGround(true);
        return piglin;
    }

    private static void place(GameTestHelper h,Entity mob,BlockPos pos) {
        var at=h.absolutePos(pos);
        mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
    }

    private static void floor(GameTestHelper h) {
        for(int x=0;x<5;x++)for(int z=0;z<5;z++){
            h.setBlock(new BlockPos(x,0,z),Blocks.STONE);
            h.setBlock(new BlockPos(x,1,z),Blocks.AIR);
            h.setBlock(new BlockPos(x,2,z),Blocks.AIR);
        }
    }

    private static void register(GameTestHelper h,CombatWorldData data,ZombifiedPiglin captain,ZombifiedPiglin guard,String seat) {
        var id=captain.getUUID();
        new MobState(SPECIES.id(),SPECIES.leader(),1,2,Optional.of(id),false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        new MobState(SPECIES.id(),"guard",1,2,Optional.of(id),true).write(guard.getPersistentData());
        guard.getPersistentData().putString(NativeConversion.BUDGET_ROLE,seat);
        guard.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        h.assertTrue(data.open(id)&&data.claim(id,seat,guard.getUUID(),SPECIES.seats().keySet()),"registered "+seat);
    }

    private static BlockPos destination(GameTestHelper h,ZombifiedPiglin piglin) {
        var path=piglin.getNavigation().getPath();
        h.assertTrue(path!=null&&path.canReach(),"neutral guard has a real ground path");
        return path.getTarget();
    }
}
