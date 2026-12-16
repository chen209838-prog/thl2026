package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.function.Predicate;

/** Calls one wounded squad member back behind the captain while the guards hold their posts. */
final class NativeVillagerCaptain extends NativeProfessionGoal {
    static final int WINDUP = 18, RECOVERY = 12, COOLDOWN = 280, WITHDRAWAL_TICKS = 65;
    private static final int MAX_PATH_NODES = 20;
    private final ZombieVillager captain;
    private final CombatWorldData ledger;
    private final Predicate<BlockPos> region;
    private LivingEntity enemy;
    private ZombieVillager member;
    private long releaseAt, expiresAt, nextSwing, recoverUntil;

    NativeVillagerCaptain(ZombieVillager captain, CombatWorldData ledger, Predicate<BlockPos> region) {
        this.captain = captain;
        this.ledger = ledger;
        this.region = region;
    }

    static boolean handles(Mob mob, String profile) {
        return profile.equals("rally") && mob.getType() == EntityType.ZOMBIE_VILLAGER
                && MobState.read(mob.getPersistentData()).filter(state ->
                        state.species().equals("minecraft:zombie_villager") && state.role().equals("captain")
                                && !state.extra()).isPresent();
    }

    static boolean withdrawing(Mob mob) {
        return mob.goalSelector.getAvailableGoals().stream().anyMatch(goal ->
                goal.getGoal() instanceof Withdrawal withdrawal && withdrawal.isPending());
    }

    private boolean safeCaptain() {
        return handles(captain, "rally") && captain.isAlive() && !captain.isRemoved() && !captain.isNoAi()
                && !captain.isBaby() && !captain.isConverting() && !captain.isInLava()
                && NativeTactics.canMove(captain) && captain.getMainHandItem().is(ItemTags.SWORDS)
                && captain.getPersistentData().getBoolean(NativeSquads.LIVE)
                && ledger.hasSquad(captain.getUUID()) && region.test(captain.blockPosition());
    }

    private boolean validEnemy(LivingEntity target) {
        return target != null && captain.getTarget() == target && captain.distanceToSqr(target) <= 100
                && Math.abs(captain.getY() - target.getY()) <= 2 && region.test(target.blockPosition())
                && !NativeIllusions.illusion(target) && NativeSkills.enemy(captain, target);
    }

    private boolean validMember(ZombieVillager ally) {
        if (ally == null || ally == captain || ally.level() != captain.level() || !ally.isAlive()
                || ally.isRemoved() || ally.isConverting() || ally.isNoAi() || ally.isBaby()
                || !NativeTactics.canMove(ally) || ally.isInLava() || ally.distanceToSqr(captain) > 64
                || Math.abs(ally.getY() - captain.getY()) > 2 || !region.test(ally.blockPosition())
                || !ally.getPersistentData().getBoolean(NativeEquipment.DONE)
                || NativeIllusions.illusion(ally)) return false;
        return MobState.read(ally.getPersistentData()).filter(state ->
                        state.species().equals("minecraft:zombie_villager") && state.extra()
                                && !state.role().equals("guard") && !state.role().equals("captain")
                                && state.leader().filter(captain.getUUID()::equals).isPresent()
                                && ledger.owns(captain.getUUID(), NativeConversion.budgetRole(ally, state), ally.getUUID()))
                .isPresent();
    }

    private static float healthFraction(Mob mob) {
        return mob.getHealth() / mob.getMaxHealth();
    }

    @Override int cooldown() { return COOLDOWN; }

    @Override boolean offer(LivingEntity target) {
        if (active() || !safeCaptain() || !validEnemy(target)) return false;
        member = captain.level().getEntitiesOfClass(ZombieVillager.class, captain.getBoundingBox().inflate(8, 2, 8),
                        ally -> healthFraction(ally) < .7f && validMember(ally) && !withdrawing(ally))
                .stream().min(Comparator.comparingDouble(NativeVillagerCaptain::healthFraction)
                        .thenComparing(Mob::getUUID)).orElse(null);
        if (member == null) return false;
        enemy = target;
        expiresAt = captain.level().getGameTime() + WINDUP + 8;
        return true;
    }

    @Override boolean active() {
        long now = captain.level().getGameTime();
        if (!safeCaptain() || (enemy == null && now >= recoverUntil)) {
            stop();
            return false;
        }
        if (enemy != null && (now >= expiresAt || !validEnemy(enemy) || !validMember(member))) interrupt();
        return true;
    }

    @Override public void start() {
        if (enemy == null) return;
        captain.getNavigation().stop();
        long now = captain.level().getGameTime();
        releaseAt = now + WINDUP;
        expiresAt = releaseAt + 4;
        nextSwing = now;
    }

    @Override public void tick() {
        if (!active() || enemy == null) return;
        captain.getLookControl().setLookAt(enemy);
        long now = captain.level().getGameTime();
        if (now >= releaseAt) {
            if (healthFraction(member) < .7f) issueWithdrawal();
            interrupt();
        } else if (now >= nextSwing) {
            captain.swing(InteractionHand.MAIN_HAND, true);
            nextSwing = now + 6;
        }
    }

    private void issueWithdrawal() {
        var existing = member.goalSelector.getAvailableGoals().stream().map(goal -> goal.getGoal())
                .filter(Withdrawal.class::isInstance).map(Withdrawal.class::cast).findFirst().orElse(null);
        if (existing != null && existing.isPending()) return;
        Vec3 forward = enemy.position().subtract(captain.position()).multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < .99) return;
        Vec3 behind = captain.position().subtract(forward.scale(3));
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        var level = (ServerLevel) captain.level();
        for (int lateral : new int[]{2, -2, 0}) {
            BlockPos post = BlockPos.containing(behind.add(side.scale(lateral)));
            if (!safeNode(level, post) || member.distanceToSqr(Vec3.atBottomCenterOf(post)) < 1) continue;
            Path path = member.getNavigation().createPath(post, 0);
            if (!safePath(level, path, post)) continue;
            // The navigation keeps its old path if the new nodes match. Store the actual path on start.
            if (existing != null) member.goalSelector.removeGoal(existing);
            member.goalSelector.addGoal(1, new Withdrawal(member, this, enemy, path));
            return;
        }
    }

    private boolean safeNode(ServerLevel level, BlockPos node) {
        return level.hasChunkAt(node) && region.test(node) && NativeSquads.safeGround(level, node)
                && Math.abs(captain.getY() - node.getY()) <= 2;
    }

    private boolean safePath(ServerLevel level, Path path, BlockPos post) {
        if (path == null || !path.canReach() || !path.getTarget().equals(post)
                || path.getNodeCount() > MAX_PATH_NODES) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            BlockPos node = path.getNode(i).asBlockPos();
            if (!safeNode(level, node) || node.equals(captain.blockPosition())) return false;
        }
        return true;
    }

    @Override void interrupt() {
        if (enemy == null) return;
        stop();
        recoverUntil = captain.level().getGameTime() + RECOVERY;
    }

    @Override public void stop() {
        enemy = null;
        member = null;
        releaseAt = expiresAt = nextSwing = recoverUntil = 0;
    }

    private static final class Withdrawal extends Goal {
        private final ZombieVillager ally;
        private NativeVillagerCaptain command;
        private LivingEntity threat;
        private final long deadline;
        private Path path;
        private Path ownedPath;

        Withdrawal(ZombieVillager ally, NativeVillagerCaptain command, LivingEntity threat, Path path) {
            this.ally = ally;
            this.command = command;
            this.threat = threat;
            this.path = path;
            deadline = ally.level().getGameTime() + WITHDRAWAL_TICKS;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        boolean isPending() {
            if (path != null && ally.level().getGameTime() >= deadline) stop();
            return path != null;
        }

        @Override public boolean canUse() {
            if (!isPending()) return false;
            if (command.safeCaptain() && command.validEnemy(threat) && command.validMember(ally)
                    && !path.isDone() && command.safeNode((ServerLevel) ally.level(), path.getNextNode().asBlockPos())
                    && command.safeNode((ServerLevel) ally.level(), path.getTarget())) return true;
            stop();
            return false;
        }

        @Override public void start() {
            if (canUse() && ally.getNavigation().moveTo(path, 1.15)) {
                ownedPath = ally.getNavigation().getPath();
                path = ownedPath;
            } else stop();
        }

        @Override public boolean canContinueToUse() {
            return ownedPath != null && ally.getNavigation().getPath() == ownedPath && canUse();
        }

        @Override public void stop() {
            if (ownedPath != null && ally.getNavigation().getPath() == ownedPath) ally.getNavigation().stop();
            ownedPath = null;
            path = null;
            command = null;
            threat = null;
        }
    }
}
