package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Piglin guards use the vanilla Brain to attack and receive a bounded formation walk order. */
final class NativeBrainGuards {
    private final Map<UUID, WalkTarget> posts = new HashMap<>();

    static boolean equipped(Mob mob, RoleRegistry.Species species) {
        return mob instanceof AbstractPiglin && mob.getOffhandItem().is(Items.SHIELD)
                && MobState.read(mob.getPersistentData()).filter(MobState::extra)
                .flatMap(state -> species.role(state.role())).filter(RoleRegistry.Role::heavyGuard).isPresent();
    }

    private static Mob commander(Mob guard, RoleRegistry.Species species, CombatWorldData data) {
        if (!guard.isAlive() || !equipped(guard,species) || guard.isInWater() || guard.isPassenger() || guard.isVehicle())
            return null;
        var brain = guard.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.AVOID_TARGET) || brain.hasMemoryValue(MemoryModuleType.ADMIRING_ITEM))
            return null;
        var captain = SquadGoals.leader(guard,data,species);
        return captain!=null&&!captain.isInWater()?captain:null;
    }

    private static boolean boundedTarget(Mob guard, Mob captain, LivingEntity target, int range,
                                         NativeCommandConfig.Settings settings) {
        int leash = settings.pursuitRange();
        return target!=null && target.isAlive() && target.level()==guard.level() && !target.isInWater()
                && guard.distanceToSqr(captain)<=leash*leash && captain.distanceToSqr(target)<=range*range
                && guard.distanceToSqr(target)<=leash*leash && Math.abs(target.getY()-captain.getY())<=settings.verticalRange()
                && guard.canAttack(target) && !NativeSkills.allied(guard,target) && !NativeSkills.allied(captain,target)
                && !NativeIllusions.illusion(target) && !(target instanceof Player p&&(p.isCreative()||p.isSpectator()));
    }

    static boolean permitsNewTarget(Mob guard, RoleRegistry.Species species, CombatWorldData data, LivingEntity target) {
        var captain = commander(guard,species,data);
        if (captain==null) return true;
        var settings = NativeCommandConfig.current();
        return guard.distanceToSqr(captain)<=settings.returnRadius()*settings.returnRadius()
                && boundedTarget(guard,captain,target,settings.interceptRange(),settings);
    }

    void tick(Mob guard, RoleRegistry.Species species, CombatWorldData data, boolean refresh, Predicate<BlockPos> region) {
        var captain = commander(guard,species,data);
        if (captain==null) {
            clearPost(guard);
            return;
        }
        var brain = guard.getBrain();
        var target = NativeBrainTactics.target(guard);
        var settings = NativeCommandConfig.current();
        if (target!=null) {
            clearPost(guard);
            if (boundedTarget(guard,captain,target,settings.pursuitRange(),settings)) return;
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            var chase = brain.getMemory(MemoryModuleType.WALK_TARGET).orElse(null);
            if (chase!=null && chase.getTarget() instanceof EntityTracker tracker && tracker.getEntity()==target)
                clearWalk(guard,chase);
        }
        var owned = posts.get(guard.getUUID());
        if (owned!=null&&brain.getMemory(MemoryModuleType.WALK_TARGET).orElse(null)!=owned) posts.remove(guard.getUUID());
        if (!refresh || posts.size()>=CombatWorldData.MAX_MEMBERS
                || !brain.checkMemory(MemoryModuleType.WALK_TARGET,MemoryStatus.VALUE_ABSENT)) return;

        var state = MobState.read(guard.getPersistentData()).orElseThrow();
        float yaw = captain.getYRot();
        var threat = NativeBrainTactics.target(captain);
        if (boundedTarget(guard,captain,threat,settings.interceptRange(),settings)&&guard.getSensing().hasLineOfSight(threat)) {
            yaw = (float)Math.toDegrees(Math.atan2(captain.getX()-threat.getX(),threat.getZ()-captain.getZ()));
        }
        var post = SquadGoals.guardPost(guard,captain,NativeConversion.budgetRole(guard,state),yaw,false,region);
        if (post==null||post.path()==null) return;
        var walk = new WalkTarget(post.position(),1.0f,0);
        brain.setMemoryWithExpiry(MemoryModuleType.WALK_TARGET,walk,40L);
        posts.put(guard.getUUID(),walk);
    }

    void clearPost(Mob guard) {
        var owned = posts.remove(guard.getUUID());
        if (owned!=null && guard.getBrain().getMemory(MemoryModuleType.WALK_TARGET).orElse(null)==owned)
            clearWalk(guard,owned);
    }

    private static void clearWalk(Mob guard, WalkTarget walk) {
        guard.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        if (walk.getTarget().currentBlockPosition().equals(guard.getNavigation().getTargetPos())) guard.getNavigation().stop();
    }

    void clear() { posts.clear(); }
}
