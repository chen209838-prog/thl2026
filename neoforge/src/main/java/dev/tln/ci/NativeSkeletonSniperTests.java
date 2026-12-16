package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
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
    public static void nativeSkeletonSniper(GameTestHelper h) {
        for (int x = 0; x <= 4; x++) {
            h.setBlock(new BlockPos(x, 0, 2), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, 2), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, 2), Blocks.AIR);
            h.setBlock(new BlockPos(x, 3, 2), Blocks.STONE);
        }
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
}
