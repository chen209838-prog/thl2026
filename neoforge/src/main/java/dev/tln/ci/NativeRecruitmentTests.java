package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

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
        var beforeRecruitment = recruit.saveWithoutId(new CompoundTag());
        new MobState(species.id(), species.leader(), 2, 5, Optional.of(leader), false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE, true);

        var ledger = new CombatWorldData();
        h.assertTrue(ledger.open(leader), "open squad");
        var seats = species.seats().keySet();
        for (var seat : seats) {
            if (!seat.equals("guard#2") && !seat.equals("assault"))
                h.assertTrue(ledger.claim(leader, seat, UUID.randomUUID(), seats), "reserve " + seat);
        }
        var registries = h.getLevel().registryAccess();
        var beforeClaim = ledger.save(new CompoundTag(), registries);
        h.assertTrue(fill(captain, species, ledger).orElse(null)==recruit, "fill second guard vacancy first");
        var promoted = MobState.read(recruit.getPersistentData()).orElseThrow();
        h.assertTrue(promoted.role().equals("guard") && promoted.stage() == 0 && promoted.tier() == 2
                && ledger.owns(leader, "guard#2", recruit.getUUID()), "role and seat are distinct");
        h.assertTrue(ledger.vacant(leader,"assault") && ledger.claim(leader,"assault",UUID.randomUUID(),seats),
                "recruitment fills a guard seat before another vacant profession");
        h.assertTrue(fill(captain, species, ledger).isEmpty()
                && !ledger.claim(leader, "guard#3", UUID.randomUUID(), seats), "full roster and third guard denied");
        h.assertTrue(recruit.getMainHandItem() == equipment, "recruitment leaves equipment intact");

        var saved = recruit.saveWithoutId(new CompoundTag());
        var enlisted = ledger.save(new CompoundTag(), registries);
        var restored = CombatWorldData.load(enlisted, registries);
        captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);

        recruit.load(beforeRecruitment.copy());
        h.assertTrue(NativeRecruitment.reconcile(recruit, restored)
                && MobState.read(recruit.getPersistentData()).orElseThrow().equals(promoted),
                "world save ahead of entity NBT restores assignment");
        recruit.load(saved.copy());
        var olderLedger = CombatWorldData.load(beforeClaim, registries);
        h.assertTrue(NativeRecruitment.reconcile(recruit, olderLedger)
                && MobState.read(recruit.getPersistentData()).orElseThrow().equals(original),
                "entity NBT ahead of world save rolls back the uncommitted assignment");

        var legacy = enlisted.copy();
        legacy.remove("recruits");
        var migrated = CombatWorldData.load(legacy, registries);
        recruit.load(saved.copy());
        NativeRecruitment.reconcile(recruit, migrated);
        h.assertTrue(migrated.recruitment(recruit.getUUID())!=null, "legacy active assignment backfills world ledger");

        recruit.load(saved.copy());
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

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeRecruitmentLifecycle(GameTestHelper h) {
        var registry = CombatBootstrap.ROLES;
        var species = registry.species("minecraft:zombie").orElseThrow();
        var level = h.getLevel();
        var captain = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var recruit = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        captain.setBaby(false);
        recruit.setBaby(false);
        var leader = captain.getUUID();
        var member = recruit.getUUID();
        var original = new MobState(species.id(), "", 1, 3, Optional.empty(), false);
        original.write(recruit.getPersistentData());
        recruit.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(31);
        recruit.setItemSlot(EquipmentSlot.MAINHAND, sword);
        recruit.setHealth(7);
        new MobState(species.id(),species.leader(),1,3,Optional.of(leader),false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        var data = new CombatWorldData();
        h.assertTrue(data.open(leader) && fill(captain,species,data).orElse(null)==recruit,
                "initial conscription");
        var captainNbt = captain.saveWithoutId(new CompoundTag());
        var recruitNbt = recruit.saveWithoutId(new CompoundTag());
        var reloadedCaptain = EntityType.ZOMBIE.create(level);
        var reloadedRecruit = EntityType.ZOMBIE.create(level);
        if (reloadedCaptain==null || reloadedRecruit==null) throw new IllegalStateException("zombie factory");
        reloadedCaptain.load(captainNbt);
        reloadedRecruit.load(recruitNbt);

        Consumer<EntityLeaveLevelEvent> leave = event -> {
            if (event.getEntity() instanceof Mob mob && (mob == captain || mob == reloadedCaptain || mob == recruit))
                NativeRecruitment.settleRemoval(mob,data);
        };
        Consumer<LivingDeathEvent> cancel = event -> {
            if (event.getEntity()==captain) {
                event.setCanceled(true);
                captain.setHealth(captain.getMaxHealth());
            }
        };
        NeoForge.EVENT_BUS.addListener(EntityLeaveLevelEvent.class,leave);
        try {
            NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class,cancel);
            try { captain.kill(); } finally { NeoForge.EVENT_BUS.unregister(cancel); }
            h.assertTrue(captain.isAlive() && data.hasSquad(leader) && !data.confirmedDeath(leader),
                    "cancelled lethal event keeps command active");
            captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            recruit.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            h.assertTrue(data.hasSquad(leader) && data.recruitment(member)!=null && !data.confirmedDeath(leader),
                    "real leave events for unloaded entities preserve seats");
            h.assertTrue(level.addFreshEntity(reloadedCaptain) && reloadedCaptain.getUUID().equals(leader),
                    "reload commander with the same UUID");
            reloadedCaptain.kill();
            h.assertTrue(!data.confirmedDeath(leader), "death animation alone did not retire command");
            h.runAfterDelay(25, () -> {
                try {
                    h.assertTrue(reloadedCaptain.getRemovalReason()==Entity.RemovalReason.KILLED
                            && data.confirmedDeath(leader) && !data.hasSquad(leader), "terminal removal records death");
                    var lookup = level.registryAccess();
                    var restarted = CombatWorldData.load(data.save(new CompoundTag(),lookup),lookup);
                    h.assertTrue(restarted.confirmedDeath(leader) && restarted.recruitment(member)!=null,
                            "death and ownership survive save");
                    h.assertTrue(level.addFreshEntity(reloadedRecruit) && reloadedRecruit.getUUID().equals(member),
                            "reload recruit with the same UUID");
                    var position = reloadedRecruit.position();
                    h.assertTrue(NativeRecruitment.reconcile(reloadedRecruit,restarted)
                                    && !NativeRecruitment.reconcile(reloadedRecruit,restarted)
                                    && MobState.read(reloadedRecruit.getPersistentData()).orElseThrow().equals(original)
                                    && restarted.memberCount()==0 && restarted.recruitment(member)==null,
                            "reloaded member rolls back exactly once");
                    h.assertTrue(reloadedRecruit.getHealth()==7 && reloadedRecruit.position().equals(position)
                                    && reloadedRecruit.getMainHandItem().is(Items.IRON_SWORD)
                                    && reloadedRecruit.getMainHandItem().getDamageValue()==31,
                            "rollback preserves health, position and equipment");
                    h.succeed();
                    com.mojang.logging.LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeRecruitmentLifecycle");
                } finally { NeoForge.EVENT_BUS.unregister(leave); }
            });
        } catch (RuntimeException | Error failure) {
            NeoForge.EVENT_BUS.unregister(leave);
            throw failure;
        }
    }

    private static Optional<Mob> fill(Mob captain, RoleRegistry.Species species, CombatWorldData data) {
        var settings = NativeCommandConfig.DEFAULTS;
        return NativeRecruitment.plan(captain,species,data,settings).stream()
                .filter(offer -> NativeRecruitment.enlist(captain,species,data,offer,settings.recruitRange()))
                .map(NativeRecruitment.Offer::mob).findFirst();
    }
}
