package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/** Runtime API probes, not acceptance tests for the full combat mod. */
@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CombatSmokeTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private CombatSmokeTests() {}

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void entityPersistence(GameTestHelper helper) {
        var mob = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        var uuid = mob.getUUID();
        mob.getPersistentData().putString("tln_ci_probe_role", "guard");
        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        CompoundTag saved = new CompoundTag();
        mob.saveWithoutId(saved);
        mob.getPersistentData().remove("tln_ci_probe_role");
        mob.load(saved);
        helper.assertTrue(uuid.equals(mob.getUUID()), "Entity UUID changed");
        helper.assertTrue("guard".equals(mob.getPersistentData().getString("tln_ci_probe_role")), "Persistent data not restored");
        helper.assertTrue(mob.getMainHandItem().is(Items.IRON_SWORD), "Equipment not restored");
        helper.succeed();
        LOGGER.info("TLN_GAMETEST_PASS entityPersistence");
    }

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void combatTarget(GameTestHelper helper) {
        var mob = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 1, 3));
        helper.assertTrue(mob.isAlive() && target.isAlive(), "Entity spawn failed");
        mob.setTarget(target);
        helper.assertTrue(mob.getTarget() == target, "Target assignment failed");
        mob.setTarget(null);
        helper.assertTrue(mob.getTarget() == null, "Target clear failed");
        helper.succeed();
        LOGGER.info("TLN_GAMETEST_PASS combatTarget");
    }
}
