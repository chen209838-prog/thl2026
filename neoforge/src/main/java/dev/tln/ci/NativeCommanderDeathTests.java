package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.IOUtilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeCommanderDeathTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private record Squad(Zombie captain, Zombie recruit, MobState original) {}

    @GameTest(template = "smoke")
    public static void nativeCommanderDeathObserve(GameTestHelper h) {
        var ledger = new CombatWorldData();
        var squad = enlisted(h,ledger);
        var captain = squad.captain();
        var leader = captain.getUUID();
        captain.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_AXE));
        captain.setDropChance(EquipmentSlot.MAINHAND,2);
        Consumer<LivingDeathEvent> before = event -> {
            if(event.getEntity()==captain)
                h.assertTrue(!NativeRecruitment.confirmedCommanderDeath(captain)&&ledger.hasSquad(leader),
                        "pre-death event is still cancelable");
        };
        Consumer<LivingDropsEvent> cancelDrops = event -> {
            if(event.getEntity()==captain)event.setCanceled(true);
        };
        Consumer<LivingDropsEvent> observe = event -> {
            if(event.getEntity()!=captain)return;
            h.assertTrue(event.isCanceled(),"drop event was cancelled by another listener");
            var originalDrops = java.util.List.copyOf(event.getDrops());
            h.assertTrue(originalDrops.stream().anyMatch(drop->drop.getItem().is(Items.IRON_AXE)),"vanilla prepared the original axe drop");
            NativeRecruitment.recordCommanderDeath(captain,ledger);
            h.assertTrue(originalDrops.equals(java.util.List.copyOf(event.getDrops())), "death observer did not touch drops");
        };
        NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class,before);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH,LivingDropsEvent.class,cancelDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,true,LivingDropsEvent.class,observe);
        try {
            captain.kill();
            h.assertTrue(!captain.isRemoved()&&captain.deathTime==0&&ledger.confirmedDeath(leader)
                    &&!ledger.hasSquad(leader),"true death is recorded before the removal animation");
            h.assertTrue(NativeRecruitment.reconcile(squad.recruit(),ledger),"loaded recruit can roll back immediately");
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeCommanderDeathObserve");
        } finally {
            NeoForge.EVENT_BUS.unregister(before);
            NeoForge.EVENT_BUS.unregister(cancelDrops);
            NeoForge.EVENT_BUS.unregister(observe);
        }
    }

    @GameTest(template = "smoke")
    public static void nativeCommanderDeathUnload(GameTestHelper h) throws IOException {
        var level = h.getLevel();
        var directory = Files.createDirectories(level.getServer().getWorldPath(LevelResource.ROOT)
                .resolve("tln-commander-test-"+java.util.UUID.randomUUID()));
        var storage = new DimensionDataStorage(directory.toFile(),DataFixers.getDataFixer(),level.registryAccess());
        var ledger = CombatWorldData.get(storage);
        var squad = enlisted(h,ledger);
        var captain = squad.captain();
        var recruit = squad.recruit();
        var leader = captain.getUUID();
        var recruitPos = recruit.blockPosition();
        // Loaded chunk data alone does not guarantee a NeoForge leave event for an entity.
        var commanderPos = java.util.stream.Stream.of(recruitPos.east(16), recruitPos.west(16), recruitPos.north(16), recruitPos.south(16))
                .filter(level::isPositionEntityTicking).findFirst()
                .orElseThrow(() -> new IllegalStateException("GameTest requires an adjacent entity-ticking chunk"));
        captain.setPos(commanderPos.getX()+.5,recruit.getY(),commanderPos.getZ()+.5);
        h.assertTrue(level.getEntity(leader)==captain&&level.getEntity(recruit.getUUID())==recruit
                &&!new ChunkPos(captain.blockPosition()).equals(new ChunkPos(recruitPos)), "tracked entities in different loaded chunks");
        var captainNbt = captain.saveWithoutId(new CompoundTag());
        var recruitFile = directory.resolve("recruit.nbt");
        NbtIo.writeCompressed(recruit.saveWithoutId(new CompoundTag()),recruitFile);
        var returnedCaptain = EntityType.ZOMBIE.create(level);
        var returnedRecruit = EntityType.ZOMBIE.create(level);
        if(returnedCaptain==null||returnedRecruit==null)throw new IllegalStateException("zombie factory");
        returnedCaptain.load(captainNbt);
        Consumer<LivingDeathEvent> cancel = event -> {
            if(event.getEntity()==captain)event.setCanceled(true);
        };
        Consumer<EntityLeaveLevelEvent> leave = event -> {
            if(event.getEntity()==captain||event.getEntity()==returnedCaptain)
                NativeRecruitment.settleRemoval((Mob)event.getEntity(),ledger);
        };
        NeoForge.EVENT_BUS.addListener(EntityLeaveLevelEvent.class,leave);
        try {
            NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class,cancel);
            try { captain.kill(); } finally { NeoForge.EVENT_BUS.unregister(cancel); }
            h.assertTrue(captain.isDeadOrDying()&&!NativeRecruitment.confirmedCommanderDeath(captain),
                    "zero health after a cancelled death is insufficient");
            captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            h.assertTrue(ledger.hasSquad(leader)&&!ledger.confirmedDeath(leader),"cancelled death and unload keep the command");
            recruit.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            h.assertTrue(level.addFreshEntity(returnedCaptain)&&level.getEntity(leader)==returnedCaptain,"commander reloaded and tracked");

            // Only the leave listener is installed in this fixture to exercise the fallback.
            returnedCaptain.kill();
            h.assertTrue(returnedCaptain.deathTime==0&&ledger.hasSquad(leader),"accepted death before animation and removal");
            returnedCaptain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            h.assertTrue(ledger.confirmedDeath(leader)&&!ledger.hasSquad(leader),"unload recorded the already accepted death");
            storage.save();
            IOUtilities.waitUntilIOWorkerComplete();
            h.assertTrue(!ledger.isDirty(),"ledger flushed to disk");
            NativeRecruitment.recordCommanderDeath(returnedCaptain,ledger);
            h.assertTrue(!ledger.isDirty(),"duplicate observation did not dirty the saved ledger");

            var reopened = new DimensionDataStorage(directory.toFile(),DataFixers.getDataFixer(),level.registryAccess());
            var afterRestart = CombatWorldData.get(reopened);
            h.assertTrue(afterRestart.confirmedDeath(leader),"accepted death persisted to disk");
            h.assertTrue(level.getEntity(leader)==null,"commander stays unloaded");
            returnedRecruit.load(NbtIo.readCompressed(recruitFile,NbtAccounter.unlimitedHeap()));
            h.assertTrue(returnedRecruit.getUUID().equals(recruit.getUUID())&&level.addFreshEntity(returnedRecruit),
                    "original recruit entity reloaded first");
            var position = returnedRecruit.position();
            h.assertTrue(NativeRecruitment.reconcile(returnedRecruit,afterRestart)
                    &&!NativeRecruitment.reconcile(returnedRecruit,afterRestart)
                    &&MobState.read(returnedRecruit.getPersistentData()).orElseThrow().equals(squad.original())
                    &&afterRestart.memberCount()==0,"only one restoration from the persisted tombstone");
            h.assertTrue(returnedRecruit.getHealth()==7&&returnedRecruit.position().equals(position)
                    &&returnedRecruit.getMainHandItem().is(Items.IRON_SWORD)
                    &&returnedRecruit.getMainHandItem().getDamageValue()==22,"health, position and equipment preserved");
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeCommanderDeathUnload");
        } finally { NeoForge.EVENT_BUS.unregister(leave); }
    }

    private static Squad enlisted(GameTestHelper h,CombatWorldData ledger) {
        var species = CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var captain = h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        var recruit = h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(3,1,3));
        captain.setBaby(false);
        recruit.setBaby(false);
        var original = new MobState(species.id(),"assault",0,2,Optional.empty(),false);
        original.write(recruit.getPersistentData());
        recruit.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        var sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(22);
        recruit.setItemSlot(EquipmentSlot.MAINHAND,sword);
        recruit.setHealth(7);
        new MobState(species.id(),species.leader(),1,3,Optional.of(captain.getUUID()),false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        h.assertTrue(ledger.open(captain.getUUID())&&NativeRecruitment.enlist(captain,species,ledger,
                new NativeRecruitment.Offer(recruit,"guard"),24),"temporary recruit assigned");
        return new Squad(captain,recruit,original);
    }
}
