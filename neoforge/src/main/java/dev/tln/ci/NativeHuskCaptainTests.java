package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeHuskCaptainTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeHuskCaptainSandSignal(GameTestHelper h) {
        var squad = setup(h);
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(!engine.begin(squad.captain(), squad.target(), "rally", 0),
                "the desert captain cannot issue an order before a ledger member is registered");
        register(squad);
        h.assertTrue(engine.begin(squad.captain(), squad.target(), "rally", 0),
                "a sword-bearing ledger captain starts its desert signal");
        h.assertTrue(!engine.begin(squad.captain(), squad.target(), "rally", 0),
                "an active signal cannot be duplicated");
        long cooldown = squad.captain().getPersistentData().getLong(NativeSkills.NEXT);
        h.assertTrue(cooldown >= squad.captain().level().getGameTime() + NativeHuskCaptain.COOLDOWN,
                "the command cooldown is persisted at the start of the windup");
        h.assertTrue(squad.member().getTarget() == null && !NativeTactics.ordered(squad.member(), squad.target()),
                "the squad does not receive the target before the signal resolves");
        engine.tick(NativeHuskCaptain.WINDUP - 1);
        h.assertTrue(squad.member().getTarget() == null, "the final windup tick still precedes the order");
        engine.tick(NativeHuskCaptain.WINDUP);
        h.assertTrue(squad.member().getTarget() == squad.target()
                        && NativeTactics.ordered(squad.member(), squad.target()),
                "the real sword signal directs the registered member to attack the selected enemy");
        h.assertTrue(!NativeTactics.ordered(squad.outsider(), squad.target())
                        && squad.outsider().getTarget() == null,
                "an unregistered same-faction outsider is not commanded");
        h.assertTrue(squad.member().getEffect(MobEffects.ABSORPTION) == null,
                "the desert command does not reuse the zombie captain's defensive rally buff");
        var restored = EntityType.HUSK.create(h.getLevel());
        restored.load(squad.captain().saveWithoutId(new CompoundTag()));
        h.assertTrue(restored.getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                "saving and reloading preserves the spent signal cooldown");
        engine.clear();
        squad.data().close(squad.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeHuskCaptainSandSignal");
    }

    @GameTest(template = "smoke", timeoutTicks = 80)
    public static void nativeHuskCaptainMemberBoundary(GameTestHelper h) {
        var squad = setup(h);
        register(squad);
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(engine.begin(squad.captain(), squad.target(), "rally", 0), "a valid ledger squad starts its signal");
        var at = squad.member().position();
        squad.member().setPos(at.x + 10, at.y, at.z);
        engine.tick(1);
        h.assertTrue(squad.member().getTarget() == null
                        && !NativeTactics.ordered(squad.member(), squad.target()),
                "a member outside the live captain radius invalidates the pending signal");
        engine.tick(NativeHuskCaptain.WINDUP + 1);
        h.assertTrue(squad.member().getTarget() == null, "an invalidated signal cannot execute later");
        h.assertTrue(squad.captain().getPersistentData().getLong(NativeSkills.NEXT)
                        >= squad.captain().level().getGameTime() + NativeHuskCaptain.COOLDOWN - 2,
                "rejected execution cannot refund the already-spent cooldown");
        engine.clear();
        squad.data().close(squad.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeHuskCaptainMemberBoundary");
    }

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeHuskCaptainInterrupt(GameTestHelper h) {
        var squad = setup(h);
        register(squad);
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(engine.begin(squad.captain(), squad.target(), "rally", 0), "the ledger-backed signal begins");
        Consumer<LivingDamageEvent.Post> interrupt = event -> {
            if (event.getEntity() == squad.captain() && event.getNewDamage() > 0) engine.interrupt(squad.captain());
        };
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
        try {
            h.assertTrue(squad.captain().hurt(h.getLevel().damageSources().generic(), 1),
                    "real damage interrupts the signal windup");
        } finally {
            NeoForge.EVENT_BUS.unregister(interrupt);
        }
        engine.tick(NativeHuskCaptain.WINDUP + 1);
        h.assertTrue(squad.member().getTarget() == null
                        && !NativeTactics.ordered(squad.member(), squad.target()),
                "an interrupted signal does not issue its squad order");
        h.assertTrue(squad.captain().getPersistentData().getLong(NativeSkills.NEXT)
                        > h.getLevel().getGameTime(),
                "interruption keeps the cooldown consumed");
        var restored = EntityType.HUSK.create(h.getLevel());
        restored.load(squad.captain().saveWithoutId(new CompoundTag()));
        h.assertTrue(restored.getPersistentData().getLong(NativeSkills.NEXT)
                        == squad.captain().getPersistentData().getLong(NativeSkills.NEXT),
                "the interruption cooldown survives an entity save/load round trip");
        engine.clear();
        squad.data().close(squad.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeHuskCaptainInterrupt");
    }

    private record Squad(Mob captain, Mob member, Mob outsider, Mob target, CombatWorldData data) {}

    private static Squad setup(GameTestHelper h) {
        var captain = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 2));
        captain.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        var captainId = captain.getUUID();
        new MobState("minecraft:husk", "captain", 0, 1, Optional.of(captainId), false)
                .write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE, true);
        captain.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var member = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 4));
        new MobState("minecraft:husk", "guard", 0, 1, Optional.of(captainId), true)
                .write(member.getPersistentData());
        member.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var outsider = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 2));
        new MobState("minecraft:husk", "assault", 0, 1, Optional.empty(), false)
                .write(outsider.getPersistentData());
        outsider.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        captain.setTarget(target);
        var data = CombatWorldData.get(((ServerLevel) captain.level()).getServer());
        return new Squad(captain, member, outsider, target, data);
    }

    private static void register(Squad squad) {
        var seats = CombatBootstrap.ROLES.species("minecraft:husk").orElseThrow().seats();
        if (!squad.data().open(squad.captain().getUUID())
                || !squad.data().claim(squad.captain().getUUID(), "guard", squad.member().getUUID(), seats.keySet()))
            throw new AssertionError("could not register husk captain's guard seat");
        squad.member().getPersistentData().putString(NativeConversion.BUDGET_ROLE, "guard");
    }
}

