package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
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
public final class NativeHuskAssaultTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos START = new BlockPos(2, 1, 2);
    private static final BlockPos TARGET = new BlockPos(2, 1, 5);

    @GameTest(template = "smoke", timeoutTicks = 70)
    public static void nativeHuskAssaultSweep(GameTestHelper h) {
        var source = husk(h);
        var primary = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        var flank = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 1, 4));
        var behind = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(4, 1, 1));
        source.setTarget(primary);
        var skills = new NativeSkills((level, pos) -> true);
        float primaryHealth = primary.getHealth(), flankHealth = flank.getHealth(), behindHealth = behind.getHealth();
        h.assertTrue(skills.begin(source, primary, "dust_advance", 0),
                "registry profile dispatches the equipped husk to its independent sweep");
        var goal = installed(source);
        long cooldown = source.getPersistentData().getLong(NativeSkills.NEXT);
        var restored = EntityType.HUSK.create(h.getLevel());
        restored.load(source.saveWithoutId(new CompoundTag()));
        h.assertTrue(cooldown == h.getLevel().getGameTime() + NativeHuskAssault.COOLDOWN
                        && restored.getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                "the profession cooldown is consumed immediately and survives entity NBT");
        h.startSequence().thenExecuteAfter(NativeHuskAssault.WINDUP - 2, () -> {
            h.assertTrue(goal.isRunning() && source.isAggressive() && source.getNavigation().isDone(),
                    "the husk braces in place through a real axe windup");
            h.assertTrue(primary.getHealth() == primaryHealth && flank.getHealth() == flankHealth,
                    "the sweep cannot hit during its windup");
        }).thenWaitUntil(() -> h.assertTrue(primary.getHealth() < primaryHealth,
                "the release applies real melee damage to the aimed target"))
                .thenExecute(() -> {
                    h.assertTrue(flank.getHealth() < flankHealth,
                            "the short forward cone can catch one nearby hostile in the same sweep");
                    h.assertTrue(behind.getHealth() == behindHealth,
                            "the sweep cannot hit behind the captured attack direction");
                    h.assertTrue(goal.isRunning() && !source.isAggressive() && source.swinging,
                            "one axe swing releases into stationary recovery");
                    h.assertTrue(!skills.begin(source, primary, "dust_advance", 0),
                            "recovery and the persisted cooldown prevent a duplicate sweep");
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskAssaultSweep");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 60)
    public static void nativeHuskAssaultRulesAndInterrupt(GameTestHelper h) {
        var source = husk(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        var ally = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 4));
        source.setTarget(ally);
        var skills = new NativeSkills((level, pos) -> true);
        h.assertTrue(!skills.begin(source, ally, "dust_advance", 0), "same-faction targets cannot trigger the sweep");
        source.setTarget(target);
        var axe = source.getMainHandItem();
        source.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(!skills.begin(source, target, "dust_advance", 0), "a husk without its registry axe cannot sweep");
        source.setItemSlot(EquipmentSlot.MAINHAND, axe);
        var targetPos = target.position();
        target.setPos(targetPos.x, targetPos.y + 2, targetPos.z);
        h.assertTrue(!skills.begin(source, target, "dust_advance", 0), "a target outside the vertical band cannot be swept");
        target.setPos(targetPos.x, targetPos.y, targetPos.z);
        var outside = new NativeSkills((level, pos) -> false);
        h.assertTrue(!outside.begin(source, target, "dust_advance", 0), "the caster and victim must remain in an allowed region");

        h.runAfterDelay(1, () -> {
            var wall = h.absolutePos(new BlockPos(2, 1, 3));
            h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            h.assertTrue(!skills.begin(source, target, "dust_advance", 0), "a solid wall blocks the aimed melee sweep");
            h.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
            h.runAfterDelay(1, () -> {
                float health = target.getHealth();
                h.assertTrue(skills.begin(source, target, "dust_advance", 0), "a valid target starts the windup");
                var goal = installed(source);
                h.startSequence().thenExecuteAfter(4, () -> {
                    h.assertTrue(goal.isRunning() && source.isAggressive(), "the cast is visibly interruptible before release");
                    Consumer<LivingDamageEvent.Post> interrupt = event -> {
                        if (event.getEntity() == source && event.getNewDamage() > 0) skills.interrupt(source);
                    };
                    NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, interrupt);
                    try {
                        h.assertTrue(source.hurt(h.getLevel().damageSources().generic(), 1), "incoming damage interrupts the brace");
                    } finally {
                        NeoForge.EVENT_BUS.unregister(interrupt);
                    }
                    h.assertTrue(goal.isRunning() && !source.isAggressive() && source.getNavigation().isDone(),
                            "interruption releases the pose and leaves the profession in recovery");
                    h.assertTrue(!skills.begin(source, target, "dust_advance", 0), "an interrupted cast cannot restart");
                }).thenExecuteAfter(NativeHuskAssault.WINDUP + 2, () -> {
                    h.assertTrue(target.getHealth() == health && !source.swinging,
                            "interruption never invokes the melee hit");
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskAssaultRulesAndInterrupt");
                }).thenSucceed();
            });
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 70)
    public static void nativeHuskAssaultDodge(GameTestHelper h) {
        var source = husk(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        source.setTarget(target);
        var skills = new NativeSkills((level, pos) -> true);
        float health = target.getHealth();
        h.assertTrue(skills.begin(source, target, "dust_advance", 0), "the aimed assault begins against a legal target");
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(4, () -> place(h, target, new BlockPos(4, 1, 3)))
                .thenWaitUntil(() -> h.assertTrue(goal.isRunning() && !source.isAggressive(),
                        "the target's side-step misses the locked axe arc and enters recovery"))
                .thenExecute(() -> {
                    h.assertTrue(target.getHealth() == health,
                            "a target outside the forward arc takes no damage");
                    h.assertTrue(source.swinging, "the committed miss still shows its real axe swing");
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskAssaultDodge");
                }).thenSucceed();
    }

    @GameTest(template = "smoke", timeoutTicks = 50)
    public static void nativeHuskAssaultTargetLoss(GameTestHelper h) {
        var source = husk(h);
        var target = h.spawnWithNoFreeWill(EntityType.VILLAGER, TARGET);
        source.setTarget(target);
        var skills = new NativeSkills((level, pos) -> true);
        float health = target.getHealth();
        h.assertTrue(skills.begin(source, target, "dust_advance", 0), "the assault starts while the target is valid");
        var goal = installed(source);
        h.startSequence().thenExecuteAfter(4, () -> source.setTarget(null))
                .thenWaitUntil(() -> h.assertTrue(goal.isRunning() && !source.isAggressive(),
                        "losing the assigned target cancels the windup into recovery"))
                .thenExecute(() -> {
                    h.assertTrue(target.getHealth() == health && !source.swinging,
                            "a cast with an invalid target never releases an axe hit");
                    LOGGER.info("TLN_GAMETEST_PASS nativeHuskAssaultTargetLoss");
                }).thenSucceed();
    }

    private static Mob husk(GameTestHelper h) {
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
        }
        var mob = h.spawn(EntityType.HUSK, START);
        mob.setBaby(false);
        mob.setNoAi(false);
        mob.goalSelector.removeAllGoals(goal -> !(goal instanceof net.minecraft.world.entity.ai.goal.MeleeAttackGoal));
        mob.targetSelector.removeAllGoals(goal -> true);
        place(h, mob, START);
        mob.setYRot(0);
        var species = CombatBootstrap.ROLES.species("minecraft:husk").orElseThrow();
        var state = new MobState(species.id(), "assault", 0, 1, Optional.empty(), false);
        state.write(mob.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(mob, state, species)
                        && mob.getMainHandItem().is(net.minecraft.tags.ItemTags.AXES),
                "the melee sweep uses the existing desert assault equipment definition");
        return mob;
    }

    private static net.minecraft.world.entity.ai.goal.WrappedGoal installed(Mob mob) {
        return mob.goalSelector.getAvailableGoals().stream()
                .filter(wrapped -> wrapped.getGoal() instanceof NativeHuskAssault)
                .findFirst().orElseThrow(() -> new AssertionError("husk assault goal was not installed"));
    }

    private static void place(GameTestHelper h, net.minecraft.world.entity.Entity entity, BlockPos pos) {
        var absolute = h.absolutePos(pos);
        entity.moveTo(absolute.getX() + .5, absolute.getY(), absolute.getZ() + .5, 0, 0);
        entity.setOnGround(true);
    }
}
