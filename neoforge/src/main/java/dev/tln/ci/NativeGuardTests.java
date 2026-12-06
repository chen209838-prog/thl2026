package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

import org.slf4j.Logger;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeGuardTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeGuardIntercept(GameTestHelper h) {
        var species = zombieSpecies();
        var data = new CombatWorldData();
        var captain = captain(h, data, species);
        var guard = guard(h, data, species, captain, new BlockPos(1, 1, 2), "guard");
        var other = guard(h, data, species, captain, new BlockPos(3, 1, 2), "guard#2");
        var attacker = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 1, 4));
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(2, 1, 0));

        ally.setTarget(captain);
        tryIntercept(guard, data, species);
        h.assertTrue(guard.getTarget() == null, "a faction ally cannot be intercepted");

        attacker.setTarget(captain);
        double attackerY = attacker.getY();
        attacker.setPos(attacker.getX(), attackerY + 4, attacker.getZ());
        tryIntercept(guard, data, species);
        h.assertTrue(guard.getTarget() == null, "a threat four blocks above the captain cannot be intercepted");

        attacker.setPos(attacker.getX(), attackerY, attacker.getZ());
        guard.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        tryIntercept(guard, data, species);
        h.assertTrue(guard.getTarget() == null, "a temporary guard without a shield cannot intercept");
        guard.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        var intercept = tryIntercept(guard, data, species);
        h.assertTrue(captain.getTarget() == null && guard.getTarget() == attacker, "guard intercepts a visible mob targeting its idle captain");
        SquadGoals.install(other, data, species);
        SquadGoals.install(other, data, species);
        h.assertTrue(other.targetSelector.getAvailableGoals().stream()
                .filter(goal -> goal.getGoal() instanceof SquadGoals.GuardTarget).count() == 1, "guard goal is installed once");
        other.targetSelector.tick();
        var secondIntercept = other.targetSelector.getAvailableGoals().stream()
                .filter(goal -> goal.isRunning() && goal.getGoal() instanceof SquadGoals.GuardTarget)
                .findFirst().orElseThrow();
        h.assertTrue(other.getTarget() == attacker, "the installed goal intercepts from the second guard seat");

        double guardZ = guard.getZ();
        guard.setPos(guard.getX(), guard.getY(), captain.getZ() + 13);
        intercept.tick();
        h.assertTrue(guard.getTarget() == null, "pursuit ends beyond the captain leash");
        h.assertTrue(other.getTarget() == attacker, "one guard's leash does not clear the other guard's target");
        guard.setPos(guard.getX(), guard.getY(), captain.getZ() + 6);
        guard.tickCount += 10;
        intercept.tick();
        h.assertTrue(guard.getTarget() == null, "a returning guard waits until it reaches the captain");
        guard.setPos(guard.getX(), guard.getY(), guardZ);
        intercept.tick();
        h.assertTrue(guard.getTarget() == attacker, "guard can intercept again after returning to the captain");

        var nativeTarget = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        other.setTarget(nativeTarget);
        secondIntercept.stop();
        h.assertTrue(other.getTarget() == nativeTarget, "stopping the goal preserves a target assigned by another system");

        captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        h.assertTrue(!intercept.canContinueToUse(), "an unloaded captain suspends interception");
        intercept.stop();
        h.assertTrue(guard.getTarget() == null && data.hasSquad(captain.getUUID()), "unload clears the assigned target and preserves squad ownership");
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeGuardIntercept");
    }

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeGuardFormation(GameTestHelper h) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        }
        var species = zombieSpecies();
        var data = new CombatWorldData();
        var captain = captain(h, data, species);
        var first = guard(h, data, species, captain, new BlockPos(4, 1, 4), "guard");
        var second = guard(h, data, species, captain, new BlockPos(0, 1, 4), "guard#2");

        // Exercise actual paths while substituting only the production world-region predicate.
        var firstFollow = new SquadGoals.Follow(first, data, species, pos -> true);
        var secondFollow = new SquadGoals.Follow(second, data, species, pos -> true);
        var firstTarget = startFollowing(h, first, firstFollow, "open left post");
        var secondTarget = startFollowing(h, second, secondFollow, "open right post");
        int captainX = captain.blockPosition().getX();
        int captainZ = captain.blockPosition().getZ();
        h.assertTrue(firstTarget.getX() < captainX && secondTarget.getX() > captainX, "open ground has opposite left and right guard routes");
        firstFollow.stop();
        secondFollow.stop();

        for (int x = 0; x < 5; x++) {
            if (x == 2) continue;
            for (int z = 0; z < 5; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                h.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
            }
        }

        // Check each corridor path without an entity occupying its destination.
        place(h, second, new BlockPos(2, 4, 2));
        place(h, first, new BlockPos(2, 1, 0));
        var frontFollow = new SquadGoals.Follow(first, data, species, pos -> true);
        var front = startFollowing(h, first, frontFollow, "corridor front post");
        h.assertTrue(front.getX() == captainX && front.getZ() > captainZ, "the first seat falls back to a reachable front post");
        frontFollow.stop();

        place(h, first, new BlockPos(2, 4, 2));
        place(h, second, new BlockPos(2, 1, 4));
        var rearFollow = new SquadGoals.Follow(second, data, species, pos -> true);
        var rear = startFollowing(h, second, rearFollow, "corridor rear post");
        h.assertTrue(rear.getX() == captainX && rear.getZ() < captainZ, "the second seat falls back to a reachable rear post");
        rearFollow.stop();
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeGuardFormation");
    }

    private static RoleRegistry.Species zombieSpecies() {
        return CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
    }

    private static Mob captain(GameTestHelper h, CombatWorldData data, RoleRegistry.Species species) {
        var captain = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        captain.setBaby(false);
        place(h, captain, new BlockPos(2, 1, 2));
        var id = captain.getUUID();
        new MobState(species.id(), species.leader(), 0, 1, Optional.of(id), false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE, true);
        h.assertTrue(data.open(id), "registered captain");
        return captain;
    }

    private static Mob guard(GameTestHelper h, CombatWorldData data, RoleRegistry.Species species, Mob captain,
                             BlockPos pos, String seat) {
        var guard = h.spawnWithNoFreeWill(EntityType.ZOMBIE, pos);
        guard.setBaby(false);
        place(h, guard, pos);
        guard.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        new MobState(species.id(), "guard", 0, 1, Optional.of(captain.getUUID()), true).write(guard.getPersistentData());
        guard.getPersistentData().putString(NativeConversion.BUDGET_ROLE, seat);
        h.assertTrue(data.claim(captain.getUUID(), seat, guard.getUUID(), species.seats().keySet()), "registered " + seat);
        return guard;
    }

    private static SquadGoals.GuardTarget tryIntercept(Mob guard, CombatWorldData data, RoleRegistry.Species species) {
        var goal = new SquadGoals.GuardTarget(guard, data, species);
        if (goal.canUse()) goal.start();
        return goal;
    }

    private static BlockPos startFollowing(GameTestHelper h, Mob guard, SquadGoals.Follow follow, String post) {
        h.assertTrue(follow.canUse(), "guard found path to " + post);
        follow.start();
        var path = guard.getNavigation().getPath();
        h.assertTrue(path != null && path.canReach(), "guard started reachable navigation to " + post);
        return path.getTarget();
    }

    private static void place(GameTestHelper h, Mob mob, BlockPos pos) {
        var absolute = h.absolutePos(pos);
        mob.moveTo(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5, 0, 0);
        mob.setOnGround(true);
    }
}
