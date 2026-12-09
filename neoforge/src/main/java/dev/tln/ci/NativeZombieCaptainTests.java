package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeZombieCaptainTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeZombieCaptainRally(GameTestHelper h) {
        var setup = setup(h);
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(!engine.begin(setup.captain(), setup.target(), "rally", 0),
                "a captain without an open squad cannot rally");
        setup.data().open(setup.captain().getUUID());
        h.assertTrue(!engine.begin(setup.captain(), setup.target(), "rally", 1),
                "a captain without a registered member cannot rally");
        registerMember(setup, setup.ally());
        setup.captain().setTarget(setup.ally());
        h.assertTrue(!engine.begin(setup.captain(), setup.ally(), "rally", 1),
                "a same-faction target cannot trigger the rally");
        setup.captain().setTarget(setup.target());
        var sword = setup.captain().getMainHandItem();
        setup.captain().setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!engine.begin(setup.captain(), setup.target(), "rally", 1),
                "the captain must use its generated sword to rally");
        setup.captain().setItemSlot(EquipmentSlot.MAINHAND, sword);
        h.assertTrue(engine.begin(setup.captain(), setup.target(), "rally", 2),
                "a registered zombie captain starts the dedicated rally cast");
        h.assertTrue(setup.ally().getEffect(MobEffects.ABSORPTION) == null,
                "rally has no early effect during its sword-swing windup");
        long cooldown = setup.captain().getPersistentData().getLong(NativeSkills.NEXT);
        h.assertTrue(cooldown >= setup.captain().level().getGameTime() + NativeZombieCaptain.COOLDOWN,
                "the rally cooldown is persisted when the action begins");
        engine.tick(2 + NativeZombieCaptain.WINDUP - 1);
        h.assertTrue(setup.ally().getEffect(MobEffects.ABSORPTION) == null,
                "no defensive effect is applied before the windup completes");
        engine.tick(2 + NativeZombieCaptain.WINDUP);
        h.assertTrue(setup.ally().hasEffect(MobEffects.ABSORPTION),
                "the ledger-owned squad member gets the real absorption effect");
        h.assertTrue(!setup.outsider().hasEffect(MobEffects.ABSORPTION),
                "an unregistered same-faction mob is not buffed");
        h.assertTrue(NativeTactics.ordered(setup.ally(), setup.target()),
                "the existing rally order mark is preserved");
        h.assertTrue(setup.captain().hasEffect(MobEffects.ABSORPTION),
                "the captain is included in the defensive rally");
        var loaded = EntityType.ZOMBIE.create(h.getLevel());
        loaded.load(setup.captain().saveWithoutId(new CompoundTag()));
        h.assertTrue(loaded.getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                "saving and loading the captain preserves the spent cooldown");
        engine.clear();
        setup.data().close(setup.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeZombieCaptainRally");
    }

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeZombieCaptainInterrupt(GameTestHelper h) {
        var setup = setup(h);
        setup.data().open(setup.captain().getUUID());
        registerMember(setup, setup.ally());
        var engine = new NativeSkills((level, pos) -> true);
        h.assertTrue(engine.begin(setup.captain(), setup.target(), "rally", 0), "valid rally starts");
        var zombie = (net.minecraft.world.entity.monster.Zombie) setup.captain();
        h.assertTrue(NativeProfessionVisuals.state(zombie).phase() == NativeProfessionVisuals.Phase.ZOMBIE_RALLY,
                "the sword pose starts with the real rally");
        Consumer<LivingDamageEvent.Post> interrupt = event -> {
            if (event.getEntity() == setup.captain() && event.getNewDamage() > 0)
                engine.interrupt(setup.captain());
        };
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
        try {
            h.assertTrue(setup.captain().hurt(h.getLevel().damageSources().generic(), 1),
                    "real damage interrupts the rally windup");
        } finally {
            NeoForge.EVENT_BUS.unregister(interrupt);
        }
        engine.tick(NativeZombieCaptain.WINDUP + 1);
        h.assertTrue(setup.ally().getEffect(MobEffects.ABSORPTION) == null,
                "an interrupted windup never applies the buff");
        h.assertTrue(setup.captain().getPersistentData().getLong(NativeSkills.NEXT)
                        > h.getLevel().getGameTime(),
                "interruption keeps the cooldown consumed");
        engine.clear();
        setup.data().close(setup.captain().getUUID());
        h.succeed();
        LOGGER.info("TLN_GAMETEST_PASS nativeZombieCaptainInterrupt");
    }

    private record Squad(Mob captain, Mob ally, Mob outsider, Mob target, CombatWorldData data) {}

    private static Squad setup(GameTestHelper h) {
        var captain = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        captain.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        var id = captain.getUUID();
        new MobState("minecraft:zombie", "captain", 0, 1, Optional.of(id), false)
                .write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE, true);
        captain.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var ally = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(2, 1, 4));
        var outsider = h.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(4, 1, 2));
        new MobState("minecraft:skeleton", "assault", 0, 1, Optional.empty(), false)
                .write(outsider.getPersistentData());
        outsider.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 4));
        captain.setTarget(target);
        ally.setTarget(target);
        var data = CombatWorldData.get(((net.minecraft.server.level.ServerLevel) captain.level()).getServer());
        return new Squad(captain, ally, outsider, target, data);
    }

    private static void registerMember(Squad squad, Mob member) {
        var allowed = CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow().seats().keySet();
        squad.data().claim(squad.captain().getUUID(), "guard", member.getUUID(), allowed);
        member.getPersistentData().putString(NativeConversion.BUDGET_ROLE, "guard");
        member.getPersistentData().putBoolean(NativeEquipment.DONE, true);
        new MobState("minecraft:skeleton", "assault", 0, 1,
                Optional.of(squad.captain().getUUID()), true).write(member.getPersistentData());
    }
}
