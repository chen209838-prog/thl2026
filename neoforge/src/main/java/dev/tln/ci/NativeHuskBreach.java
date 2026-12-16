package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Husk breachers use a two-tool pry sequence to clear only explicitly approved, protected barriers. */
final class NativeHuskBreach extends NativeProfessionGoal {
    static final int WINDUP = 30, RECOVERY = 16, COOLDOWN = 280;
    private static final double REACH = 2.4, MAX_RANGE = 7, MAX_HEIGHT = 1;
    private record Attempt(LivingEntity target, BlockPos block, BlockState state, Vec3 origin, long startedAt) {}

    private final Mob mob;
    private final ServerLevel level;
    private final BiPredicate<ServerLevel, BlockPos> region;
    private final Predicate<BlockState> barricades;
    private Attempt attempt;
    private long recoverUntil, nextSwing;
    private int crack = -1;
    private boolean raised;

    NativeHuskBreach(Mob mob, ServerLevel level, BiPredicate<ServerLevel, BlockPos> region,
                     Predicate<BlockState> barricades) {
        this.mob = mob;
        this.level = level;
        this.region = region;
        this.barricades = barricades;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("breach") && mob.getType() == EntityType.HUSK
                && MobState.read(mob.getPersistentData()).filter(state -> state.species().equals("minecraft:husk")
                && state.role().equals("breach") && !state.extra()).isPresent();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isNoAi() || !ready(target)) return false;
        var block = obstruction(target);
        if (block == null) return false;
        var state = level.getBlockState(block);
        if (!allows(block, state) || hasRoute(target)) return false;
        attempt = new Attempt(target, block, state, mob.position(), level.getGameTime());
        return true;
    }

    private boolean ready(LivingEntity target) {
        return target != null && mob.getTarget() == target && mob.isAlive() && !mob.isRemoved()
                && !mob.isBaby() && !mob.isPassenger() && !mob.isVehicle() && !mob.isInWater() && !mob.isInLava()
                && mob.getMainHandItem().is(ItemTags.PICKAXES) && mob.getOffhandItem().is(ItemTags.AXES)
                && Math.abs(mob.getY() - target.getY()) <= MAX_HEIGHT && mob.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE
                && !NativeIllusions.illusion(target) && NativeSkills.enemy(mob, target)
                && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && region.test(level, mob.blockPosition()) && region.test(level, target.blockPosition())
                && level.getBlockCollisions(mob, mob.getBoundingBox().move(0, -.04, 0)).iterator().hasNext();
    }

    private BlockPos obstruction(LivingEntity target) {
        var from = mob.position().add(0, .65, 0);
        var to = target.position().add(0, .65, 0);
        var min = BlockPos.containing(Math.min(from.x, to.x), Math.min(from.y, to.y), Math.min(from.z, to.z));
        var max = BlockPos.containing(Math.max(from.x, to.x), Math.max(from.y, to.y), Math.max(from.z, to.z));
        if (!level.hasChunksAt(min, max)) return null;
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
        var pos = hit.getBlockPos();
        return hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceToSqr(from) <= REACH * REACH
                && pos.getY() == mob.getBlockY() && level.hasChunkAt(pos) ? pos : null;
    }

    private InteractionHand toolFor(BlockState state) {
        if (mob.getMainHandItem().isCorrectToolForDrops(state)) return InteractionHand.MAIN_HAND;
        if (mob.getOffhandItem().isCorrectToolForDrops(state)) return InteractionHand.OFF_HAND;
        return null;
    }

    private boolean allows(BlockPos pos, BlockState state) {
        var tool = toolFor(state);
        if (!barricades.test(state) || state.hasBlockEntity() || !state.getFluidState().isEmpty() || tool == null
                || !state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(BlockTags.MINEABLE_WITH_AXE)
                || !region.test(level, pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        float hardness = state.getDestroySpeed(level, pos);
        return hardness > 0 && hardness <= 5 && state.canEntityDestroy(level, pos, mob);
    }

    private boolean hasRoute(LivingEntity target) {
        var path = mob.getNavigation().createPath(target, 0);
        return path != null && path.canReach();
    }

    @Override boolean active() {
        if (attempt == null && recoverUntil == 0) return false;
        long now = level.getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || mob.level() != level || !handles(mob, "breach")
                || (attempt == null ? now >= recoverUntil : now > attempt.startedAt() + WINDUP + 4)) {
            stop();
            return false;
        }
        return true;
    }

    @Override public void start() {
        if (attempt == null) return;
        mob.getNavigation().stop();
        mob.setAggressive(true);
        raised = true;
        nextSwing = level.getGameTime();
    }

    private boolean unchanged(Attempt cast) {
        return ready(cast.target()) && mob.distanceToSqr(cast.origin()) <= .49
                && cast.block().equals(obstruction(cast.target()))
                && level.getBlockState(cast.block()) == cast.state() && allows(cast.block(), cast.state());
    }

    @Override public void tick() {
        if (!active() || attempt == null) return;
        var cast = attempt;
        if (!unchanged(cast)) {
            interrupt();
            return;
        }
        long now = level.getGameTime();
        var at = Vec3.atCenterOf(cast.block());
        mob.getLookControl().setLookAt(at.x, at.y, at.z);
        if (now >= nextSwing) {
            long elapsed = now - cast.startedAt();
            // The desert variant visibly alternates axe and pickaxe before its final pry.
            mob.swing(elapsed < WINDUP / 2 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
            nextSwing = now + 8;
        }
        long elapsed = now - cast.startedAt();
        if (elapsed >= WINDUP) finish(cast);
        else {
            int stage = (int) (elapsed * 10 / WINDUP);
            if (stage != crack) {
                level.destroyBlockProgress(mob.getId(), cast.block(), stage);
                crack = stage;
            }
        }
    }

    private void finish(Attempt cast) {
        var tool = toolFor(cast.state());
        var stack = tool == InteractionHand.OFF_HAND ? mob.getOffhandItem() : mob.getMainHandItem();
        interrupt();
        if (tool == null || hasRoute(cast.target()) || !EventHooks.canEntityGrief(level, mob)
                || !EventHooks.onEntityDestroyBlock(mob, cast.block(), cast.state())) return;
        // Protection callbacks may change the role, tool, target, or block while dispatching.
        var currentTool = tool == InteractionHand.OFF_HAND ? mob.getOffhandItem() : mob.getMainHandItem();
        if (currentTool == stack && handles(mob, "breach") && unchanged(cast)
                && level.destroyBlock(cast.block(), false, mob)) {
            stack.hurtAndBreak(1, mob, tool == InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
        }
    }

    @Override void interrupt() {
        if (attempt == null) return;
        releasePose();
        attempt = null;
        recoverUntil = level.getGameTime() + RECOVERY;
    }

    private void releasePose() {
        if (attempt != null && crack >= 0) level.destroyBlockProgress(mob.getId(), attempt.block(), -1);
        crack = -1;
        if (raised) mob.setAggressive(false);
        raised = false;
    }

    @Override public void stop() {
        releasePose();
        attempt = null;
        recoverUntil = 0;
    }
}

