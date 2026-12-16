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
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeDrownedCaptainTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final RoleRegistry.Species SPECIES = CombatBootstrap.ROLES.species("minecraft:drowned").orElseThrow();

    @GameTest(template = "smoke", timeoutTicks = 120)
    public static void nativeDrownedCaptainTidalSignal(GameTestHelper h) {
        var squad = setup(h);
        h.runAfterDelay(2, () -> {
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(!engine.begin(squad.captain(), squad.target(), "rally", 0),
                "a submerged trident captain cannot signal before a roster seat is registered");
        register(squad);
        h.assertTrue(NativeDrownedGuard.submerged(squad.captain()), "captain body is fully inside loaded source water: pos="
                + squad.captain().position() + " inWater=" + squad.captain().isInWater() + " volume="
                + NativeMobility.volume(squad.captain(), squad.captain().position(), true) + " box="
                + squad.captain().getBoundingBox());
        h.assertTrue(NativeDrownedGuard.wetThreat(squad.target()), "selected target is inside water");
        h.assertTrue(NativeDrownedCaptain.eligible(squad.captain(), squad.target(), squad.data(), (level, pos) -> true),
                "captain, enemy, and registered submerged seat pass the command eligibility checks");
        h.assertTrue(engine.begin(squad.captain(), squad.target(), "rally", 0),
                "a reachable drowned roster member can receive the underwater signal");
        h.assertTrue(!engine.begin(squad.captain(), squad.target(), "rally", 0),
                "an active tide signal cannot be duplicated");
        long cooldown = squad.captain().getPersistentData().getLong(NativeSkills.NEXT);
        h.assertTrue(cooldown >= squad.captain().level().getGameTime() + NativeDrownedCaptain.COOLDOWN,
                "the cooldown is written when the trident windup starts");
        h.assertTrue(!NativeTactics.ordered(squad.member(), squad.target()),
                "the roster has no captain order before the signal resolves");
        engine.tick(NativeDrownedCaptain.WINDUP - 1);
        h.assertTrue(!NativeTactics.ordered(squad.member(), squad.target()),
                "the final windup tick still precedes the order");
        engine.tick(NativeDrownedCaptain.WINDUP);
        h.assertTrue(squad.member().getTarget() == squad.target()
                        && NativeTactics.ordered(squad.member(), squad.target()),
                "a valid signal gives the reachable drowned guard a real underwater combat target");
        h.assertTrue(!NativeTactics.ordered(squad.outsider(), squad.target()),
                "an unregistered drowned outside the squad ledger is not commanded");
        var restored = EntityType.DROWNED.create(h.getLevel());
        restored.load(squad.captain().saveWithoutId(new CompoundTag()));
        h.assertTrue(restored.getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                "the tide-signal cooldown survives entity save/load");
        engine.clear();
        squad.data().close(squad.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeDrownedCaptainTidalSignal");
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 120)
    public static void nativeDrownedCaptainWaterBoundary(GameTestHelper h) {
        var squad = setup(h);
        h.runAfterDelay(2, () -> {
        register(squad);
        var engine = new NativeSkills((level, pos) -> true);
        var captainAt = squad.captain().position();
        squad.captain().setPos(captainAt.x, captainAt.y + 5, captainAt.z);
        h.assertTrue(!engine.begin(squad.captain(), squad.target(), "rally", 0),
                "a captain above the water surface cannot issue a tide signal");
        squad.captain().setPos(captainAt.x, captainAt.y, captainAt.z);
        var targetAt = squad.target().position();
        squad.target().setPos(targetAt.x, targetAt.y + 5, targetAt.z);
        h.assertTrue(!engine.begin(squad.captain(), squad.target(), "rally", 0),
                "a dry target is excluded from an underwater command");
        squad.target().setPos(targetAt.x, targetAt.y, targetAt.z);
        h.assertTrue(engine.begin(squad.captain(), squad.target(), "rally", 0),
                "the command starts while its captain, target and registered member are submerged");
        var memberAt = squad.member().position();
        squad.member().setPos(memberAt.x, memberAt.y + 5, memberAt.z);
        engine.tick(1);
        engine.tick(NativeDrownedCaptain.WINDUP + 1);
        h.assertTrue(!NativeTactics.ordered(squad.member(), squad.target()),
                "a roster member that leaves the water before completion is not ordered");
        h.assertTrue(squad.captain().getPersistentData().getLong(NativeSkills.NEXT) > h.getLevel().getGameTime(),
                "invalidating the water boundary does not refund cooldown");
        engine.clear();
        squad.data().close(squad.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeDrownedCaptainWaterBoundary");
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 120)
    public static void nativeDrownedCaptainUnreachableSquad(GameTestHelper h) {
        var squad = setup(h);
        h.runAfterDelay(2, () -> {
        register(squad);
        h.assertTrue(NativeDrownedGuard.submerged(squad.captain())
                        && NativeDrownedGuard.submerged(squad.member())
                        && NativeDrownedGuard.wetThreat(squad.target()),
                "the unreachable-path case starts with every actor in water");
        for (int z = 0; z < 5; z++) for (int y = 1; y <= 4; y++)
            h.setBlock(new BlockPos(3, y, z), Blocks.STONE);
        h.assertTrue(!NativeDrownedCaptain.canSignal(squad.captain(), squad.target(), squad.data(), (level, pos) -> true),
                "a roster member with no water path through the sealed stone partition cannot receive an order");
        h.assertTrue(squad.captain().getPersistentData().getLong(NativeSkills.NEXT) == 0,
                "an unreachable squad does not spend its skill cooldown");
        squad.data().close(squad.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeDrownedCaptainUnreachableSquad");
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 120)
    public static void nativeDrownedCaptainInterrupt(GameTestHelper h) {
        var squad = setup(h);
        h.runAfterDelay(2, () -> {
        register(squad);
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(engine.begin(squad.captain(), squad.target(), "rally", 0), "the ledger-backed tide signal begins");
        h.assertTrue(NativeProfessionVisuals.state((net.minecraft.world.entity.monster.Drowned) squad.captain()).phase()
                        == NativeProfessionVisuals.Phase.CAPTAIN_SIGNAL, "the pose starts with the real signal");
        Consumer<LivingDamageEvent.Post> interrupt = event -> {
            if (event.getEntity() == squad.captain() && event.getNewDamage() > 0) engine.interrupt(squad.captain());
        };
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
        try {
            h.assertTrue(squad.captain().hurt(h.getLevel().damageSources().generic(), 1),
                    "real damage interrupts the trident signal windup");
        } finally {
            NeoForge.EVENT_BUS.unregister(interrupt);
        }
        engine.tick(NativeDrownedCaptain.WINDUP + 1);
        h.assertTrue(NativeProfessionVisuals.state((net.minecraft.world.entity.monster.Drowned) squad.captain()).phase()
                        == NativeProfessionVisuals.Phase.IDLE, "damage clears the raised trident pose");
        h.assertTrue(!NativeTactics.ordered(squad.member(), squad.target()),
                "an interrupted tide signal does not issue a squad order");
        var restored = EntityType.DROWNED.create(h.getLevel());
        restored.load(squad.captain().saveWithoutId(new CompoundTag()));
        h.assertTrue(restored.getPersistentData().getLong(NativeSkills.NEXT)
                        == squad.captain().getPersistentData().getLong(NativeSkills.NEXT),
                "the interrupted command cooldown remains persistent");
        engine.clear();
        squad.data().close(squad.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeDrownedCaptainInterrupt");
        });
    }

    private record Squad(Drowned captain, Drowned member, Drowned outsider, Mob target, CombatWorldData data) {}

    private static Squad setup(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        }
        for (int y = 1; y <= 4; y++) for (int edge = -1; edge <= 5; edge++) {
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(-1, y, edge)), Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(5, y, edge)), Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge, y, -1)), Blocks.GLASS.defaultBlockState());
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(edge, y, 5)), Blocks.GLASS.defaultBlockState());
        }
        var captain = h.spawnWithNoFreeWill(EntityType.DROWNED, new BlockPos(2, 1, 2));
        place(h, captain, new BlockPos(2, 1, 2));
        captain.setNoGravity(true);
        captain.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
        var captainId = captain.getUUID();
        new MobState(SPECIES.id(), SPECIES.leader(), 1, 2, Optional.of(captainId), false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE, true);
        captain.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var member = h.spawnWithNoFreeWill(EntityType.DROWNED, new BlockPos(2, 1, 4));
        place(h, member, new BlockPos(2, 1, 4));
        member.setNoGravity(true);
        new MobState(SPECIES.id(), "guard", 1, 2, Optional.of(captainId), true).write(member.getPersistentData());
        member.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var outsider = h.spawnWithNoFreeWill(EntityType.DROWNED, new BlockPos(0, 1, 2));
        place(h, outsider, new BlockPos(0, 1, 2));
        outsider.setNoGravity(true);
        new MobState(SPECIES.id(), "assault", 1, 2, Optional.empty(), false).write(outsider.getPersistentData());
        outsider.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var target = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(4, 1, 4));
        place(h, target, new BlockPos(4, 1, 4));
        target.setNoGravity(true);
        captain.setTarget(target);
        var data = CombatWorldData.get(((ServerLevel) captain.level()).getServer());
        return new Squad(captain, member, outsider, target, data);
    }

    private static void place(GameTestHelper h, Mob mob, BlockPos pos) {
        var at = h.absolutePos(pos);
        mob.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
    }

    private static void register(Squad squad) {
        var seats = SPECIES.seats();
        if (!squad.data().open(squad.captain().getUUID())
                || !squad.data().claim(squad.captain().getUUID(), "guard", squad.member().getUUID(), seats.keySet()))
            throw new AssertionError("could not register drowned captain's guard seat");
        squad.member().getPersistentData().putString(NativeConversion.BUDGET_ROLE, "guard");
    }
}
