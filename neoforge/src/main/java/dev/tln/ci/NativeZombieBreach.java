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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Mines one explicitly approved barricade when the current target has no open path. */
final class NativeZombieBreach extends NativeProfessionGoal {
    static final TagKey<Block> BARRICADES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, "breachable_barricades"));
    static final int WINDUP = 24, RECOVERY = 12, COOLDOWN = 240;
    private static final double REACH = 2.6, MAX_RANGE = 8, MAX_HEIGHT = 1;
    private record Attempt(LivingEntity target, BlockPos block, BlockState state, Vec3 origin, long startedAt) {}

    private final Mob mob;
    private final ServerLevel level;
    private final BiPredicate<ServerLevel,BlockPos> region;
    private final Predicate<BlockState> barricades;
    private Attempt pending;
    private long recoverUntil, nextSwing;
    private int crack = -1;
    private boolean raisedArms;

    NativeZombieBreach(Mob mob, ServerLevel level, BiPredicate<ServerLevel,BlockPos> region, Predicate<BlockState> barricades) {
        this.mob = mob;
        this.level = level;
        this.region = region;
        this.barricades = barricades;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("breach") && isBreacher(mob);
    }

    private static boolean isBreacher(Mob mob) {
        return mob.getType() == EntityType.ZOMBIE && MobState.read(mob.getPersistentData())
                .filter(state -> state.species().equals("minecraft:zombie") && state.role().equals("breach")).isPresent();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || mob.isNoAi() || !isBreacher(mob) || !ready(target)) return false;
        var block = obstruction(target);
        if (block == null) return false;
        var state = level.getBlockState(block);
        if (!allows(block, state) || hasRoute(target)) return false;
        pending = new Attempt(target, block, state, mob.position(), level.getGameTime());
        return true;
    }

    private boolean ready(LivingEntity target) {
        return target != null && mob.getTarget() == target && !mob.isBaby() && !mob.isPassenger() && !mob.isVehicle()
                && !mob.isInWater() && !mob.isInLava() && mob.getMainHandItem().is(ItemTags.PICKAXES)
                && Math.abs(mob.getY() - target.getY()) <= MAX_HEIGHT && mob.distanceToSqr(target) <= MAX_RANGE * MAX_RANGE
                && !NativeIllusions.illusion(target) && NativeSkills.hostile(mob, target)
                && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && region.test(level, mob.blockPosition()) && region.test(level, target.blockPosition())
                && level.getBlockCollisions(mob, mob.getBoundingBox().move(0, -.04, 0)).iterator().hasNext();
    }

    private BlockPos obstruction(LivingEntity target) {
        var from = mob.position().add(0, .7, 0);
        var to = target.position().add(0, .7, 0);
        var min = BlockPos.containing(Math.min(from.x, to.x), Math.min(from.y, to.y), Math.min(from.z, to.z));
        var max = BlockPos.containing(Math.max(from.x, to.x), Math.max(from.y, to.y), Math.max(from.z, to.z));
        if (!level.hasChunksAt(min, max)) return null;
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
        var pos = hit.getBlockPos();
        return hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceToSqr(from) <= REACH * REACH
                && pos.getY() == mob.getBlockY() && level.hasChunkAt(pos) ? pos : null;
    }

    private boolean allows(BlockPos pos, BlockState state) {
        if (!barricades.test(state) || !state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.hasBlockEntity()
                || !state.getFluidState().isEmpty() || !mob.getMainHandItem().isCorrectToolForDrops(state)
                || !region.test(level, pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        float hardness = state.getDestroySpeed(level, pos);
        return hardness > 0 && hardness <= 5 && state.canEntityDestroy(level, pos, mob);
    }

    private boolean hasRoute(LivingEntity target) {
        var path = mob.getNavigation().createPath(target, 0);
        return path != null && path.canReach();
    }

    @Override boolean active() {
        if (pending == null && recoverUntil == 0) return false;
        long now = level.getGameTime();
        if (!mob.isAlive() || mob.isRemoved() || mob.isNoAi() || mob.level() != level || !isBreacher(mob)
                || (pending == null ? now >= recoverUntil : now > pending.startedAt() + WINDUP + 4)) {
            stop();
            return false;
        }
        return true;
    }

    @Override public void start() {
        if (pending == null) return;
        mob.getNavigation().stop();
        mob.setAggressive(true);
        raisedArms = true;
        nextSwing = level.getGameTime();
    }

    private boolean unchanged(Attempt attempt) {
        return ready(attempt.target()) && mob.distanceToSqr(attempt.origin()) <= .49
                && attempt.block().equals(obstruction(attempt.target()))
                && level.getBlockState(attempt.block()) == attempt.state() && allows(attempt.block(), attempt.state());
    }

    @Override public void tick() {
        if (!active() || pending == null) return;
        var attempt = pending;
        if (!unchanged(attempt)) {
            interrupt();
            return;
        }
        long now = level.getGameTime();
        var at = Vec3.atCenterOf(attempt.block());
        mob.getLookControl().setLookAt(at.x, at.y, at.z);
        if (now >= nextSwing) {
            mob.swing(InteractionHand.MAIN_HAND, true);
            nextSwing = now + 7;
        }
        long elapsed = now - attempt.startedAt();
        if (elapsed >= WINDUP) {
            finish(attempt);
        } else {
            int stage = (int) (elapsed * 10 / WINDUP);
            if (stage != crack) {
                level.destroyBlockProgress(mob.getId(), attempt.block(), stage);
                crack = stage;
            }
        }
    }

    private void finish(Attempt attempt) {
        var tool = mob.getMainHandItem();
        interrupt();
        if (hasRoute(attempt.target()) || !EventHooks.canEntityGrief(level, mob)
                || !EventHooks.onEntityDestroyBlock(mob, attempt.block(), attempt.state())) return;
        // Protection listeners can replace the block or the tool while the event is dispatched.
        if (mob.getMainHandItem() == tool && isBreacher(mob) && unchanged(attempt)
                && level.destroyBlock(attempt.block(), false, mob)) {
            tool.hurtAndBreak(1, mob, EquipmentSlot.MAINHAND);
        }
    }

    @Override void interrupt() {
        if (pending == null) return;
        releasePose();
        pending = null;
        recoverUntil = level.getGameTime() + RECOVERY;
    }

    private void releasePose() {
        if (pending != null && crack >= 0) level.destroyBlockProgress(mob.getId(), pending.block(), -1);
        crack = -1;
        if (raisedArms) mob.setAggressive(false);
        raisedArms = false;
    }

    @Override public void stop() {
        releasePose();
        pending = null;
        recoverUntil = 0;
    }
}
