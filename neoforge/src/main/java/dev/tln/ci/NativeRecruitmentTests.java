package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;
import java.util.UUID;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeRecruitmentTests {
    @GameTest(template = "smoke")
    public static void nativeRecruitment(GameTestHelper h) {
        var species = CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var captain = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var recruit = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        captain.setBaby(false);
        recruit.setBaby(false);
        var leader = captain.getUUID();
        var original = new MobState(species.id(), "", 0, 2, Optional.empty(), false);
        original.write(recruit.getPersistentData());
        recruit.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var equipment = new ItemStack(Items.IRON_SWORD);
        equipment.setDamageValue(17);
        recruit.setItemSlot(EquipmentSlot.MAINHAND, equipment);
        new MobState(species.id(), species.leader(), 2, 5, Optional.of(leader), false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE, true);

        var ledger = new CombatWorldData();
        h.assertTrue(ledger.open(leader), "open squad");
        var seats = species.seats().keySet();
        for (var seat : seats) {
            if (!seat.equals("guard#2")) h.assertTrue(ledger.claim(leader, seat, UUID.randomUUID(), seats), "reserve " + seat);
        }
        h.assertTrue(NativeRecruitment.fill(captain, species, ledger), "fill second guard vacancy");
        var promoted = MobState.read(recruit.getPersistentData()).orElseThrow();
        h.assertTrue(promoted.role().equals("guard") && promoted.stage() == 0 && promoted.tier() == 2
                && ledger.owns(leader, "guard#2", recruit.getUUID()), "role and seat are distinct");
        h.assertTrue(!NativeRecruitment.fill(captain, species, ledger)
                && !ledger.claim(leader, "guard#3", UUID.randomUUID(), seats), "full roster and third guard denied");
        h.assertTrue(recruit.getMainHandItem() == equipment, "recruitment leaves equipment intact");

        var registries = h.getLevel().registryAccess();
        var saved = recruit.saveWithoutId(new CompoundTag());
        var restored = CombatWorldData.load(ledger.save(new CompoundTag(), registries), registries);
        captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        recruit.load(saved);
        NativeRecruitment.reconcile(recruit, restored);
        h.assertTrue(MobState.read(recruit.getPersistentData()).orElseThrow().equals(promoted),
                "live seat survives save and load with captain unloaded");
        restored.retire(leader);
        restored = CombatWorldData.load(restored.save(new CompoundTag(), registries), registries);
        NativeRecruitment.reconcile(recruit, restored);
        NativeRecruitment.reconcile(recruit, restored);
        h.assertTrue(MobState.read(recruit.getPersistentData()).orElseThrow().equals(original)
                && restored.memberCount() == seats.size() - 1 && !restored.hasSquad(leader), "retired squad restores profession once");
        h.assertTrue(recruit.getMainHandItem().is(Items.IRON_SWORD) && recruit.getMainHandItem().getDamageValue() == 17
                && !NativeEquipment.applyOnce(recruit, original, species), "reload and rollback do not reissue gear");
        h.succeed();
        com.mojang.logging.LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeRecruitment");
    }
}
