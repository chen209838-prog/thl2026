package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import java.util.function.Consumer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeSkeletonSniperTests {
    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeSkeletonSkirmish(GameTestHelper h) {
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 4; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
        }
        var skeleton = h.spawn(EntityType.SKELETON, new BlockPos(0, 1, 1));
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 1));
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        skeleton.goalSelector.removeAllGoals(goal -> true);
        skeleton.targetSelector.removeAllGoals(goal -> true);
        skeleton.setTarget(target);
        new MobState("minecraft:skeleton", "skirmish", 0, 1, Optional.empty(), false).write(skeleton.getPersistentData());
        h.runAfterDelay(3, () -> {
            int lane = skeleton.blockPosition().getZ();
            var blocked = new NativeSkills((level, pos) -> pos.getZ() == lane);
            h.assertTrue(!blocked.begin(skeleton, target, "flank", 0), "the goal refuses a forbidden flank");
            var start = skeleton.position();
            var skills = new NativeSkills((level, pos) -> true);
            h.assertTrue(skills.begin(skeleton, target, "flank", 0), "a supported lateral path starts the skill");
            h.startSequence().thenWaitUntil(() -> {
                var arrows = h.getLevel().getEntitiesOfClass(AbstractArrow.class, skeleton.getBoundingBox().inflate(8),
                        arrow -> arrow.getOwner() == skeleton && arrow.getPersistentData().getBoolean(NativeSkeletonBowSkill.SKIRMISH_ARROW));
                h.assertTrue(arrows.size() == 1, "the skirmisher releases a real arrow after moving");
            }).thenExecute(() -> {
                h.assertTrue(Math.abs(skeleton.getZ() - start.z) >= .75, "the shooter moved laterally before shooting");
                h.assertTrue(!skeleton.isUsingItem() && !skills.begin(skeleton, target, "flank", 0),
                        "recovery clears bow use and prevents duplicate fire");
                LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeSkeletonSkirmish");
            }).thenSucceed();
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 55)
    public static void nativeSkeletonSuppression(GameTestHelper h) {
        prepareLane(h);
        var skeleton = h.spawn(EntityType.SKELETON, new BlockPos(0, 1, 2));
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 2));
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        skeleton.goalSelector.removeAllGoals(goal -> true);
        skeleton.targetSelector.removeAllGoals(goal -> true);
        skeleton.setTarget(target);
        new MobState("minecraft:skeleton", "suppress", 0, 1, Optional.empty(), false).write(skeleton.getPersistentData());
        var skills = new NativeSkills((level, pos) -> true);
        float health = target.getHealth();
        Consumer<LivingDamageEvent.Post> onDamage = event -> {
            if (event.getEntity() == target && event.getNewDamage() > 0
                    && event.getSource().getDirectEntity() instanceof AbstractArrow arrow && arrow.getOwner() == skeleton)
                NativeArrowEffects.hit(arrow, target, CombatBootstrap.ROLES);
        };
        NeoForge.EVENT_BUS.addListener(onDamage);
        h.runAfterDelay(45, () -> NeoForge.EVENT_BUS.unregister(onDamage));
        h.assertTrue(skills.begin(skeleton, target, "cover", 0), "suppression uses its own bow goal");
        h.startSequence().thenExecuteAfter(7, () -> h.assertTrue(skeleton.isUsingItem()
                && !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "bow windup does not apply slowdown")).thenWaitUntil(() ->
                h.assertTrue(target.getHealth() < health && target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                        "an actual suppression arrow damages and slows the intended enemy")).thenExecute(() -> {
            h.assertTrue(!skills.begin(skeleton, target, "cover", 0), "suppression respects its cooldown");
            LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeSkeletonSuppression");
        }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeSkeletonSniper(GameTestHelper h) {
        prepareLane(h);
        var skeleton = h.spawn(EntityType.SKELETON, new BlockPos(0, 1, 2));
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 2));
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(2, 1, 2));
        skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        skeleton.goalSelector.removeAllGoals(goal -> true);
        skeleton.targetSelector.removeAllGoals(goal -> true);
        skeleton.setTarget(target);
        new MobState("minecraft:skeleton", "sniper", 0, 1, Optional.empty(), false).write(skeleton.getPersistentData());
        var skills = new NativeSkills((level, pos) -> true);
        h.assertTrue(!skills.begin(skeleton, target, "retreat", 0), "a friendly blocker prevents the sniper windup");
        ally.discard();
        h.assertTrue(skills.begin(skeleton, target, "retreat", 0), "registered sniper uses the native ranged goal");
        h.startSequence().thenExecuteAfter(7, () -> {
            h.assertTrue(skeleton.isUsingItem() && skeleton.getNavigation().isDone(),
                    "the sniper draws its actual bow while holding position");
        }).thenWaitUntil(() -> {
            var arrows = h.getLevel().getEntitiesOfClass(AbstractArrow.class, skeleton.getBoundingBox().inflate(6),
                    arrow -> arrow.getOwner() == skeleton);
            h.assertTrue(arrows.size() == 1 && !skeleton.isUsingItem(), "the sniper releases one real bow projectile");
        }).thenExecute(() -> {
            h.assertTrue(!skills.begin(skeleton, target, "retreat", 0), "recovery cannot queue a duplicate shot");
            LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeSkeletonSniper");
        }).thenSucceed();
    }

    private static void prepareLane(GameTestHelper h) {
        for (int x = 0; x <= 4; x++) {
            h.setBlock(new BlockPos(x, 0, 2), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, 2), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, 2), Blocks.AIR);
            h.setBlock(new BlockPos(x, 3, 2), Blocks.STONE);
        }
    }
}
