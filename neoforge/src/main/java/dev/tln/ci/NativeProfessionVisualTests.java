package dev.tln.ci;

import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Drowned;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeProfessionVisualTests {
    private static void testSpiderColors(GameTestHelper h, Drowned drowned) {
        var roles = Map.of("chief", NativeProfessionVisuals.Outfit.SPIDER_CHIEF, "hunter", NativeProfessionVisuals.Outfit.SPIDER_HUNTER,
                "web", NativeProfessionVisuals.Outfit.SPIDER_WEB, "venom", NativeProfessionVisuals.Outfit.SPIDER_VENOM,
                "mount", NativeProfessionVisuals.Outfit.SPIDER_MOUNT);
        long time = h.getLevel().getGameTime();
        for (var type : java.util.List.of(EntityType.SPIDER, EntityType.CAVE_SPIDER)) {
            var spider = type.create(h.getLevel());
            String species = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            var data = spider.getPersistentData();
            data.putBoolean(NativeEquipment.DONE, true);
            for (var entry : roles.entrySet()) {
                new MobState(species, entry.getKey(), 1, 2, Optional.empty(), false).write(data);
                h.assertTrue(NativeProfessionVisuals.refresh(spider)
                        && NativeProfessionVisuals.state(spider).outfit() == entry.getValue(), "spider role selects its palette");
                var snapshot = NativeProfessionVisuals.snapshot(spider);
                h.assertTrue(snapshot.apply(spider, time), "spider accepts a palette snapshot");
                var wrongType = new NativeProfessionVisuals.Snapshot(drowned.getId(), drowned.getUUID(),
                        snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
                h.assertTrue(!wrongType.apply(drowned, time), "drowned rejects spider palette");
            }
            new MobState("minecraft:skeleton", "hunter", 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(spider)
                    && NativeProfessionVisuals.state(spider).outfit() == NativeProfessionVisuals.Outfit.NONE, "invalid species clears palette");
        }
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeSpiderColors");
    }

    private static void testEvokerUniforms(GameTestHelper h) {
        var mob = EntityType.EVOKER.create(h.getLevel());
        var other = EntityType.VINDICATOR.create(h.getLevel());
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "summoner", NativeProfessionVisuals.Outfit.EVOKER_SUMMONER,
                "earth", NativeProfessionVisuals.Outfit.EVOKER_EARTH,
                "illusion", NativeProfessionVisuals.Outfit.EVOKER_ILLUSION,
                "seal", NativeProfessionVisuals.Outfit.EVOKER_SEAL,
                "ward", NativeProfessionVisuals.Outfit.EVOKER_WARD);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:evoker", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "evoker selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(other, time), "snapshot is species-specific");
        }
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(mob)
                && NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.NONE, "cleared role clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeEvokerUniforms");
    }

    private static void testVindicatorUniforms(GameTestHelper h) {
        var mob = EntityType.VINDICATOR.create(h.getLevel());
        var other = EntityType.PILLAGER.create(h.getLevel());
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "berserker", NativeProfessionVisuals.Outfit.VINDICATOR_BERSERKER,
                "heavy", NativeProfessionVisuals.Outfit.VINDICATOR_HEAVY,
                "executioner", NativeProfessionVisuals.Outfit.VINDICATOR_EXECUTIONER,
                "engineer", NativeProfessionVisuals.Outfit.VINDICATOR_ENGINEER,
                "guard", NativeProfessionVisuals.Outfit.VINDICATOR_GUARD);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:vindicator", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "vindicator selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(other, time), "snapshot is species-specific");
        }
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(mob)
                && NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.NONE, "cleared role clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeVindicatorUniforms");
    }

    private static void testPillagerUniforms(GameTestHelper h) {
        var mob = EntityType.PILLAGER.create(h.getLevel());
        var other = EntityType.PIGLIN.create(h.getLevel());
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "captain", NativeProfessionVisuals.Outfit.PILLAGER_CAPTAIN,
                "marksman", NativeProfessionVisuals.Outfit.PILLAGER_MARKSMAN,
                "gunner", NativeProfessionVisuals.Outfit.PILLAGER_GUNNER,
                "demolition", NativeProfessionVisuals.Outfit.PILLAGER_DEMOLITION,
                "scout", NativeProfessionVisuals.Outfit.PILLAGER_SCOUT);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:pillager", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "pillager selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(other, time), "snapshot is species-specific");
        }
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(mob)
                && NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.NONE, "cleared role clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativePillagerUniforms");
    }

    private static void testPiglinBruteUniforms(GameTestHelper h) {
        var mob = EntityType.PIGLIN_BRUTE.create(h.getLevel());
        var piglin = EntityType.PIGLIN.create(h.getLevel());
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "captain", NativeProfessionVisuals.Outfit.PIGLIN_BRUTE_CAPTAIN,
                "berserker", NativeProfessionVisuals.Outfit.PIGLIN_BRUTE_BERSERKER,
                "guard", NativeProfessionVisuals.Outfit.PIGLIN_BRUTE_GUARD,
                "breaker", NativeProfessionVisuals.Outfit.PIGLIN_BRUTE_BREAKER,
                "executioner", NativeProfessionVisuals.Outfit.PIGLIN_BRUTE_EXECUTIONER);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:piglin_brute", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "brute selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(piglin.getId(), piglin.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(piglin, time), "snapshot is species-specific");
        }
        new MobState("minecraft:piglin", "captain", 1, 2, Optional.empty(), false).write(data);
        h.assertTrue(NativeProfessionVisuals.refresh(mob)
                && NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.NONE, "wrong species data clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativePiglinBruteUniforms");
    }

    private static void testPiglinUniforms(GameTestHelper h) {
        var mob = EntityType.PIGLIN.create(h.getLevel());
        var other = EntityType.ZOMBIFIED_PIGLIN.create(h.getLevel());
        mob.setBaby(false);
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "captain", NativeProfessionVisuals.Outfit.PIGLIN_CAPTAIN,
                "assault", NativeProfessionVisuals.Outfit.PIGLIN_ASSAULT,
                "crossbow", NativeProfessionVisuals.Outfit.PIGLIN_CROSSBOW,
                "heavy", NativeProfessionVisuals.Outfit.PIGLIN_HEAVY,
                "hunter", NativeProfessionVisuals.Outfit.PIGLIN_HUNTER);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:piglin", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "piglin selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(other, time), "snapshot is species-specific");
        }
        mob.setBaby(true);
        h.assertTrue(NativeProfessionVisuals.refresh(mob)
                && NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.NONE, "baby piglin clears adult outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativePiglinUniforms");
    }

    private static void testZombifiedPiglinUniforms(GameTestHelper h) {
        var mob = EntityType.ZOMBIFIED_PIGLIN.create(h.getLevel());
        var other = EntityType.PIGLIN.create(h.getLevel());
        mob.setBaby(false);
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "captain", NativeProfessionVisuals.Outfit.ZOMBIFIED_PIGLIN_CAPTAIN,
                "revenge", NativeProfessionVisuals.Outfit.ZOMBIFIED_PIGLIN_REVENGE,
                "blood", NativeProfessionVisuals.Outfit.ZOMBIFIED_PIGLIN_BLOOD,
                "guard", NativeProfessionVisuals.Outfit.ZOMBIFIED_PIGLIN_GUARD,
                "hunter", NativeProfessionVisuals.Outfit.ZOMBIFIED_PIGLIN_HUNTER);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:zombified_piglin", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "zombified piglin selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(other, time), "snapshot is species-specific");
            h.assertTrue(!mob.isAngry() && mob.getTarget() == null, "outfit does not start combat");
        }
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(mob)
                && NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.NONE, "cleared role clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeZombifiedPiglinUniforms");
    }

    private static void testZombieVillagerUniforms(GameTestHelper h) {
        var mob = EntityType.ZOMBIE_VILLAGER.create(h.getLevel());
        var other = EntityType.ZOMBIE.create(h.getLevel());
        mob.setBaby(false);
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "captain", NativeProfessionVisuals.Outfit.ZOMBIE_VILLAGER_CAPTAIN,
                "assault", NativeProfessionVisuals.Outfit.ZOMBIE_VILLAGER_ASSAULT,
                "control", NativeProfessionVisuals.Outfit.ZOMBIE_VILLAGER_CONTROL,
                "guard", NativeProfessionVisuals.Outfit.ZOMBIE_VILLAGER_GUARD,
                "breach", NativeProfessionVisuals.Outfit.ZOMBIE_VILLAGER_BREACH);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:zombie_villager", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "zombie villager selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(other, time), "snapshot is species-specific");
        }
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeZombieVillagerUniforms");
    }

    private static void testWitherSkeletonUniforms(GameTestHelper h) {
        var mob = EntityType.WITHER_SKELETON.create(h.getLevel());
        var other = EntityType.SKELETON.create(h.getLevel());
        var data = mob.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of(
                "captain", NativeProfessionVisuals.Outfit.WITHER_SKELETON_CAPTAIN,
                "knight", NativeProfessionVisuals.Outfit.WITHER_SKELETON_KNIGHT,
                "lancer", NativeProfessionVisuals.Outfit.WITHER_SKELETON_LANCER,
                "soul", NativeProfessionVisuals.Outfit.WITHER_SKELETON_SOUL,
                "curse", NativeProfessionVisuals.Outfit.WITHER_SKELETON_CURSE);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:wither_skeleton", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(mob)
                    && NativeProfessionVisuals.state(mob).outfit() == entry.getValue(), "wither skeleton selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(mob);
            var wrongType = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(mob, time) && !wrongType.apply(other, time), "snapshot is species-specific");
        }
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(mob)
                && NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.NONE, "cleared role clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeWitherSkeletonUniforms");
    }

    private static void testBoggedUniforms(GameTestHelper h) {
        var bogged = EntityType.BOGGED.create(h.getLevel());
        var stray = EntityType.STRAY.create(h.getLevel());
        var data = bogged.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of("captain", NativeProfessionVisuals.Outfit.BOGGED_CAPTAIN, "sniper", NativeProfessionVisuals.Outfit.BOGGED_SNIPER,
                "suppress", NativeProfessionVisuals.Outfit.BOGGED_SUPPRESS, "skirmish", NativeProfessionVisuals.Outfit.BOGGED_SKIRMISH,
                "tactical", NativeProfessionVisuals.Outfit.BOGGED_TACTICAL);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:bogged", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(bogged)
                    && NativeProfessionVisuals.state(bogged).outfit() == entry.getValue(), "bogged role selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(bogged);
            var wrongType = new NativeProfessionVisuals.Snapshot(stray.getId(), stray.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(snapshot.apply(bogged, time) && !wrongType.apply(stray, time), "snapshot is species-specific");
        }
        h.assertTrue(!bogged.isSheared(), "outfits leave mushrooms visible");
        bogged.shear(net.minecraft.sounds.SoundSource.HOSTILE);
        h.assertTrue(bogged.isSheared() && !NativeProfessionVisuals.refresh(bogged), "vanilla shearing preserves outfit");
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(bogged) && bogged.isSheared()
                && NativeProfessionVisuals.state(bogged).outfit() == NativeProfessionVisuals.Outfit.NONE, "cleared role preserves sheared state");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeBoggedUniforms");
    }

    private static void testStrayUniforms(GameTestHelper h) {
        var stray = EntityType.STRAY.create(h.getLevel());
        var skeleton = EntityType.SKELETON.create(h.getLevel());
        var data = stray.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var roles = Map.of("captain", NativeProfessionVisuals.Outfit.STRAY_CAPTAIN, "sniper", NativeProfessionVisuals.Outfit.STRAY_SNIPER,
                "suppress", NativeProfessionVisuals.Outfit.STRAY_SUPPRESS, "skirmish", NativeProfessionVisuals.Outfit.STRAY_SKIRMISH, "tactical", NativeProfessionVisuals.Outfit.STRAY_TACTICAL);
        long time = h.getLevel().getGameTime();
        for (var entry : roles.entrySet()) {
            new MobState("minecraft:stray", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(stray)
                    && NativeProfessionVisuals.state(stray).outfit() == entry.getValue(), "stray role selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(stray);
            h.assertTrue(snapshot.apply(stray, time), "stray accepts its outfit");
            var wrongType = new NativeProfessionVisuals.Snapshot(skeleton.getId(), skeleton.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(!wrongType.apply(skeleton, time), "skeleton rejects stray outfit");
        }
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(stray)
                && NativeProfessionVisuals.state(stray).outfit() == NativeProfessionVisuals.Outfit.NONE, "cleared role restores vanilla clothing");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeStrayUniforms");
    }

    private static void testSkeletonUniforms(GameTestHelper h, Drowned drowned) {
        var skeleton = EntityType.SKELETON.create(h.getLevel());
        var data = skeleton.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var outfits = Map.of("captain", NativeProfessionVisuals.Outfit.SKELETON_CAPTAIN,
                "sniper", NativeProfessionVisuals.Outfit.SKELETON_SNIPER, "suppress", NativeProfessionVisuals.Outfit.SKELETON_SUPPRESS,
                "skirmish", NativeProfessionVisuals.Outfit.SKELETON_SKIRMISH, "tactical", NativeProfessionVisuals.Outfit.SKELETON_TACTICAL);
        long time = h.getLevel().getGameTime();
        for (var entry : outfits.entrySet()) {
            new MobState("minecraft:skeleton", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(skeleton)
                    && NativeProfessionVisuals.state(skeleton).outfit() == entry.getValue(), "skeleton role selects its outfit");
            var snapshot = NativeProfessionVisuals.snapshot(skeleton);
            h.assertTrue(snapshot.apply(skeleton, time), "skeleton accepts its outfit");
            var wrongSpecies = new NativeProfessionVisuals.Snapshot(drowned.getId(), drowned.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(!wrongSpecies.apply(drowned, time), "drowned rejects a skeleton outfit");
        }
        data.putBoolean(NativeEquipment.DONE, false);
        h.assertTrue(NativeProfessionVisuals.refresh(skeleton)
                && NativeProfessionVisuals.state(skeleton).outfit() == NativeProfessionVisuals.Outfit.NONE, "role reset clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeSkeletonUniforms");
    }

    private static void testHuskUniforms(GameTestHelper h, Drowned drowned) {
        var husk = EntityType.HUSK.create(h.getLevel());
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        husk.setBaby(false);
        var data = husk.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var outfits = Map.of("captain", NativeProfessionVisuals.Outfit.HUSK_CAPTAIN,
                "assault", NativeProfessionVisuals.Outfit.HUSK_ASSAULT, "guard", NativeProfessionVisuals.Outfit.HUSK_GUARD,
                "control", NativeProfessionVisuals.Outfit.HUSK_CONTROL, "breach", NativeProfessionVisuals.Outfit.HUSK_BREACH);
        long time = h.getLevel().getGameTime();
        for (var entry : outfits.entrySet()) {
            new MobState("minecraft:husk", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(husk)
                    && NativeProfessionVisuals.state(husk).outfit() == entry.getValue(), "husk role outfit applied");
            var snapshot = NativeProfessionVisuals.snapshot(husk);
            h.assertTrue(snapshot.apply(husk, time), "husk accepts its visual snapshot");
            for (var other : new net.minecraft.world.entity.monster.Zombie[]{zombie, drowned}) {
                var wrongSpecies = new NativeProfessionVisuals.Snapshot(other.getId(), other.getUUID(),
                        snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
                h.assertTrue(!wrongSpecies.apply(other, time), "other species rejects husk outfit");
            }
        }
        new MobState("minecraft:zombie", "guard", 1, 2, Optional.empty(), false).write(data);
        h.assertTrue(NativeProfessionVisuals.refresh(husk)
                && NativeProfessionVisuals.state(husk).outfit() == NativeProfessionVisuals.Outfit.NONE, "stale role clears outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeHuskUniforms");
    }

    private static void testZombieUniforms(GameTestHelper h, Drowned drowned) {
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        zombie.setBaby(false);
        var data = zombie.getPersistentData();
        data.putBoolean(NativeEquipment.DONE, true);
        var outfits = Map.of("guard", NativeProfessionVisuals.Outfit.ZOMBIE_GUARD,
                "control", NativeProfessionVisuals.Outfit.ZOMBIE_CONTROL,
                "breach", NativeProfessionVisuals.Outfit.ZOMBIE_BREACH);
        for (var entry : outfits.entrySet()) {
            new MobState("minecraft:zombie", entry.getKey(), 1, 2, Optional.empty(), false).write(data);
            h.assertTrue(NativeProfessionVisuals.refresh(zombie)
                    && NativeProfessionVisuals.state(zombie).outfit() == entry.getValue(), "role outfit applied");
            var snapshot = NativeProfessionVisuals.snapshot(zombie);
            h.assertTrue(snapshot.apply(zombie, h.getLevel().getGameTime()), "zombie accepts role snapshot");
            var wrongSpecies = new NativeProfessionVisuals.Snapshot(drowned.getId(), drowned.getUUID(),
                    snapshot.outfit(), snapshot.phase(), snapshot.elapsed());
            h.assertTrue(!wrongSpecies.apply(drowned, h.getLevel().getGameTime()), "drowned rejects zombie outfit");
        }
        zombie.setBaby(true);
        h.assertTrue(NativeProfessionVisuals.refresh(zombie)
                && NativeProfessionVisuals.state(zombie).outfit() == NativeProfessionVisuals.Outfit.NONE, "baby render scale is excluded");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeZombieUniforms");
    }

    @GameTest(template = "smoke")
    public static void nativeDrownedGuardVisualSnapshot(GameTestHelper h) {
        var drowned = h.spawnWithNoFreeWill(EntityType.DROWNED, new BlockPos(2, 1, 2));
        drowned.setBaby(false);
        var nbt = drowned.getPersistentData();
        long time = h.getLevel().getGameTime();
        new MobState("minecraft:drowned", "guard", 1, 2, Optional.empty(), false).write(nbt);
        nbt.putBoolean(NativeEquipment.DONE, true);
        NativeProfessionVisuals.phase(drowned, NativeProfessionVisuals.Phase.BASH_WINDUP);
        var source = NativeProfessionVisuals.snapshot(drowned);
        var packet = new FriendlyByteBuf(Unpooled.buffer());
        try {
            NativeProfessionVisuals.Snapshot.CODEC.encode(packet, source);
            var decoded = NativeProfessionVisuals.Snapshot.CODEC.decode(packet);
            h.assertTrue(decoded.equals(source) && !packet.isReadable(),
                    "role, render phase, identity and elapsed time survive the exact network codec");
            var other = EntityType.DROWNED.create(h.getLevel());
            other.setId(drowned.getId());
            h.assertTrue(!decoded.apply(other, time), "a reused entity id with a different UUID rejects old visual data");
            h.assertTrue(decoded.apply(drowned, time + 20)
                            && NativeProfessionVisuals.state(drowned).since() == time + 20,
                    "snapshot reconstruction uses the receiver's current clock");
        } finally {
            packet.release();
        }
        new MobState("minecraft:drowned", "", 1, 2, Optional.empty(), false).write(nbt);
        h.assertTrue(NativeProfessionVisuals.refresh(drowned)
                        && NativeProfessionVisuals.state(drowned).outfit() == NativeProfessionVisuals.Outfit.NONE,
                "a role change removes both the outfit and any pending shield pose");
        h.assertTrue(NativeProfessionVisuals.snapshot(drowned).outfit() == NativeProfessionVisuals.Outfit.NONE.ordinal(),
                "new trackers get the current role");
        testZombieUniforms(h, drowned);
        testHuskUniforms(h, drowned);
        testSkeletonUniforms(h, drowned);
        testStrayUniforms(h);
        testBoggedUniforms(h);
        testWitherSkeletonUniforms(h);
        testZombieVillagerUniforms(h);
        testZombifiedPiglinUniforms(h);
        testPiglinUniforms(h);
        testPiglinBruteUniforms(h);
        testPillagerUniforms(h);
        testVindicatorUniforms(h);
        testEvokerUniforms(h);
        testSpiderColors(h, drowned);
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeDrownedGuardVisualSnapshot");
        h.succeed();
    }

    @GameTest(template = "smoke")
    public static void nativeDrownedAssaultVisualSnapshot(GameTestHelper h) {
        var drowned = h.spawnWithNoFreeWill(EntityType.DROWNED, new BlockPos(2, 1, 2));
        drowned.setBaby(false);
        var nbt = drowned.getPersistentData();
        nbt.putBoolean(NativeEquipment.DONE, true);
        new MobState("minecraft:drowned", "guard", 1, 2, Optional.empty(), false).write(nbt);
        NativeProfessionVisuals.phase(drowned, NativeProfessionVisuals.Phase.BLOCK);
        new MobState("minecraft:drowned", "assault", 1, 2, Optional.empty(), false).write(nbt);
        h.assertTrue(NativeProfessionVisuals.refresh(drowned)
                        && NativeProfessionVisuals.state(drowned).outfit() == NativeProfessionVisuals.Outfit.ASSAULT
                        && NativeProfessionVisuals.state(drowned).phase() == NativeProfessionVisuals.Phase.IDLE,
                "changing role replaces the costume and drops the previous role action");
        NativeProfessionVisuals.phase(drowned, NativeProfessionVisuals.Phase.BASH_WINDUP);
        h.assertTrue(NativeProfessionVisuals.state(drowned).phase() == NativeProfessionVisuals.Phase.IDLE,
                "an old shield event cannot set a pose on the assault role");
        var snapshot = new NativeProfessionVisuals.Snapshot(drowned.getId(), drowned.getUUID(),
                NativeProfessionVisuals.Outfit.ASSAULT.ordinal(), NativeProfessionVisuals.Phase.CHARGING.ordinal(), 7);
        long time = h.getLevel().getGameTime() + 25;
        h.assertTrue(snapshot.apply(drowned, time) && NativeProfessionVisuals.state(drowned).since() == time - 7
                        && NativeProfessionVisuals.state(drowned).phase() == NativeProfessionVisuals.Phase.CHARGING,
                "a client entering range resumes the in-progress charge");
        var invalid = new NativeProfessionVisuals.Snapshot(drowned.getId(), drowned.getUUID(),
                NativeProfessionVisuals.Outfit.ASSAULT.ordinal(), NativeProfessionVisuals.Phase.BLOCK.ordinal(), 1);
        h.assertTrue(!invalid.apply(drowned, time)
                        && NativeProfessionVisuals.state(drowned).phase() == NativeProfessionVisuals.Phase.CHARGING,
                "the receiver rejects a phase for a different outfit");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeDrownedAssaultVisualSnapshot");
        h.succeed();
    }
}
