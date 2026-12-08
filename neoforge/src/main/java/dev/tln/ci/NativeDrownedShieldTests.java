package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeDrownedShieldTests {
    private static final BlockPos GUARD = new BlockPos(3, 1, 3);
    private static final BlockPos FRONT = new BlockPos(3, 1, 4);
    private record Scene(Drowned guard, Mob threat, NativeSkills skills) {
        void consider() { skills.consider(guard, CombatBootstrap.ROLES, -guard.getUUID().hashCode()); }
    }

    @GameTest(template = "smoke", timeoutTicks = 70)
    public static void nativeDrownedShieldBash(GameTestHelper h) {
        var s = scene(h);
        h.runAfterDelay(3, () -> {
            var swim = (DrownedGuardSwim) s.guard();
            NativeDrownedGuard.swimIntent(s.guard(), true);
            long cooldown = h.getLevel().getGameTime() + NativeDrownedShield.COOLDOWN;
            s.consider();
            var health = s.guard().getHealth();
            var threatHealth = s.threat().getHealth();
            var before = s.threat().getZ();
            h.assertTrue(s.guard().getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                    "the normal profession scheduler starts the shield and consumes cooldown");
            s.guard().goalSelector.tick();
            h.assertTrue(s.guard().isUsingItem() && !s.guard().isBlocking(), "the real shield has a raise time");
            h.assertTrue(NativeProfessionVisuals.state(s.guard()).phase() == NativeProfessionVisuals.Phase.RAISE,
                    "the network snapshot begins with the actual raise");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.guard().isBlocking(), "the shield reaches vanilla blocking state"))
                    .thenExecuteAfter(2, () -> {
                        h.assertTrue(NativeProfessionVisuals.state(s.guard()).phase() == NativeProfessionVisuals.Phase.BLOCK,
                                "the block pose follows the real shield window");
                        Consumer<LivingShieldBlockEvent> listener = s.skills()::shieldBlock;
                        NeoForge.EVENT_BUS.addListener(LivingShieldBlockEvent.class, listener);
                        try {
                            h.assertTrue(!s.guard().hurt(h.getLevel().damageSources().mobAttack(s.threat()), 6)
                                            && s.guard().getHealth() == health,
                                    "vanilla handles a real frontal block");
                        } finally {
                            NeoForge.EVENT_BUS.unregister(listener);
                        }
                        h.assertTrue(!NativeSkills.controlled(s.threat()), "the shield bash has a separate delay");
                        h.assertTrue(NativeProfessionVisuals.state(s.guard()).phase() == NativeProfessionVisuals.Phase.BASH_WINDUP,
                                "a real block publishes a separate bash windup");
                    }).thenWaitUntil(() -> h.assertTrue(NativeSkills.controlled(s.threat()), "the real block arms a bash"))
                    .thenExecute(() -> {
                        h.assertTrue(s.threat().getDeltaMovement().z > .35,
                                "the shield bash adds a new outward impulse after vanilla's block");
                        h.assertTrue(NativeProfessionVisuals.state(s.guard()).phase() == NativeProfessionVisuals.Phase.BASH,
                                "the bash pose starts with the physical knockback");
                    })
                    .thenWaitUntil(() -> h.assertTrue(s.threat().getZ() > before + .15, "the bash displaces its attacker"))
                    .thenExecute(() -> {
                        h.assertTrue(s.threat().getHealth() == threatHealth && !s.guard().isUsingItem()
                                        && s.guard().getNavigation().isDone() && swim.tln$isGuardSwimming(),
                                "the bash adds no damage and releases its own stance without clearing formation swim");
                        var restored = EntityType.DROWNED.create(h.getLevel());
                        restored.load(s.guard().saveWithoutId(new CompoundTag()));
                        h.assertTrue(restored.getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                                "the cooldown survives NBT reload");
                        pass("nativeDrownedShieldBash");
                    }).thenSucceed();
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeDrownedShieldRearDamage(GameTestHelper h) {
        var s = scene(h);
        var rear = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 1, 1));
        place(h, rear, new BlockPos(3, 1, 1));
        h.runAfterDelay(3, () -> {
            s.consider();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.guard().isBlocking(), "shield is raised"))
                    .thenExecute(() -> {
                        float health = s.guard().getHealth();
                        Consumer<LivingDamageEvent.Post> listener = event -> {
                            if (event.getEntity() == s.guard() && event.getNewDamage() > 0) s.skills().interrupt(s.guard());
                        };
                        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, listener);
                        try {
                            h.assertTrue(s.guard().hurt(h.getLevel().damageSources().mobAttack(rear), 6),
                                    "rear melee damage bypasses vanilla blocking");
                        } finally {
                            NeoForge.EVENT_BUS.unregister(listener);
                        }
                        h.assertTrue(s.guard().getHealth() < health && !s.guard().isUsingItem(),
                                "real damage interrupts the shield stance immediately");
                        h.assertTrue(NativeProfessionVisuals.state(s.guard()).phase() == NativeProfessionVisuals.Phase.IDLE,
                                "real damage clears the stance sent to clients");
                    }).thenExecuteAfter(NativeDrownedShield.BASH_DELAY + 2, () -> {
                        h.assertTrue(!NativeSkills.controlled(s.threat()) && !NativeSkills.controlled(rear)
                                        && !s.skills().begin(s.guard(), s.threat(), "shield", 0),
                                "the back hit never arms a bash and the cast stays spent");
                        pass("nativeDrownedShieldRearDamage");
                    }).thenSucceed();
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeDrownedShieldWaterRules(GameTestHelper h) {
        var s = scene(h);
        var allyPos = new BlockPos(5, 1, 3);
        var ally = h.spawnWithNoFreeWill(EntityType.DROWNED, allyPos);
        place(h, ally, allyPos);
        h.runAfterDelay(3, () -> {
            s.guard().setTarget(ally);
            h.assertTrue(!s.skills().begin(s.guard(), ally, "shield", 0), "a submerged ally cannot start the stance");
            s.guard().setTarget(s.threat());
            var sword = s.guard().getMainHandItem();
            s.guard().setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            h.assertTrue(!s.skills().begin(s.guard(), s.threat(), "shield", 0), "the registry sword is required");
            s.guard().setItemSlot(EquipmentSlot.MAINHAND, sword);
            h.assertTrue(!new NativeSkills((level, pos) -> false).begin(s.guard(), s.threat(), "shield", 0),
                    "the stance respects region policy");
            s.consider();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.guard().isBlocking(), "a legal wet target starts the stance"))
                    .thenExecute(() -> place(h, s.threat(), FRONT.above(5)))
                    .thenWaitUntil(() -> h.assertTrue(!s.guard().isUsingItem(), "a dry target cancels the stance"))
                    .thenExecute(() -> {
                        h.assertTrue(!NativeSkills.controlled(s.threat()), "losing water contact never arms a bash");
                        pass("nativeDrownedShieldWaterRules");
                    }).thenSucceed();
        });
    }

    private static Scene scene(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(x, y, z), Blocks.WATER);
        }
        var guard = h.spawn(EntityType.DROWNED, GUARD);
        guard.setBaby(false);
        guard.goalSelector.removeAllGoals(goal -> true);
        guard.targetSelector.removeAllGoals(goal -> true);
        place(h, guard, GUARD);
        var species = CombatBootstrap.ROLES.species("minecraft:drowned").orElseThrow();
        var state = new MobState(species.id(), "guard", 1, 2, Optional.empty(), false);
        state.write(guard.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(guard, state, species)
                        && guard.getMainHandItem().is(ItemTags.SWORDS) && guard.getOffhandItem().is(Items.SHIELD),
                "registry equips the drowned guard with its sword and shield");
        var threat = h.spawnWithNoFreeWill(EntityType.VILLAGER, FRONT);
        place(h, threat, FRONT);
        guard.setTarget(threat);
        return new Scene(guard, threat, new NativeSkills((level, pos) -> true));
    }

    private static void place(GameTestHelper h, Mob mob, BlockPos pos) {
        var absolute = h.absolutePos(pos);
        mob.moveTo(absolute.getX() + .5, absolute.getY(), absolute.getZ() + .5, 0, 0);
        mob.setNoGravity(true);
    }

    private static void pass(String test) { LogUtils.getLogger().info("TLN_GAMETEST_PASS {}", test); }
}
