package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/** Water-bound, ledger-scoped command signal for drowned captains. */
final class NativeDrownedCaptain {
    static final int WINDUP = 24, COOLDOWN = 300, ORDER_TICKS = 100;
    private static final double TARGET_RANGE = 12, SQUAD_RANGE = 8;
    private static final int MAX_MEMBERS = 4, MAX_PATH_NODES = 128;

    private NativeDrownedCaptain() {}

    static boolean handles(Mob mob, String profile) {
        return profile.equals("rally") && mob.getType() == EntityType.DROWNED
                && MobState.read(mob.getPersistentData()).filter(state -> state.species().equals("minecraft:drowned")
                        && state.role().equals("captain") && !state.extra()).isPresent();
    }

    static boolean eligible(Mob captain, LivingEntity target, CombatWorldData squads,
                            BiPredicate<ServerLevel, BlockPos> region) {
        if (!validSignal(captain, target, squads, region)) return false;
        return !members(captain, squads, region).isEmpty();
    }

    static boolean canSignal(Mob captain, LivingEntity target, CombatWorldData squads,
                             BiPredicate<ServerLevel, BlockPos> region) {
        if (!validSignal(captain, target, squads, region)) return false;
        return members(captain, squads, region).stream().anyMatch(member -> reachable(member, target, region));
    }

    private static boolean validSignal(Mob captain, LivingEntity target, CombatWorldData squads,
                                       BiPredicate<ServerLevel, BlockPos> region) {
        if (!(captain instanceof Drowned) || !(captain.level() instanceof ServerLevel level)
                || !captainReady(captain, squads) || target == null || captain.getTarget() != target
                || captain.distanceToSqr(target) > TARGET_RANGE * TARGET_RANGE
                || Math.abs(captain.getY() - target.getY()) > 3
                || !NativeDrownedGuard.wetThreat(target)
                || !region.test(level, captain.blockPosition()) || !region.test(level, target.blockPosition())
                || !NativeSkills.enemy(captain, target)) return false;
        return NativeDrownedGuard.submerged(captain);
    }

    private static boolean captainReady(Mob captain, CombatWorldData squads) {
        return captain.getType() == EntityType.DROWNED && captain.isAlive() && !captain.isRemoved()
                && !captain.isNoAi() && !captain.isBaby() && !captain.isPassenger() && !captain.isVehicle()
                && captain.getMainHandItem().is(Items.TRIDENT)
                && captain.getPersistentData().getBoolean(NativeEquipment.DONE)
                && captain.getPersistentData().getBoolean(NativeSquads.LIVE)
                && MobState.read(captain.getPersistentData()).filter(state -> state.species().equals("minecraft:drowned")
                        && state.role().equals("captain") && !state.extra()
                        && state.leader().filter(captain.getUUID()::equals).isPresent()).isPresent()
                && squads.hasSquad(captain.getUUID());
    }

    private static List<Drowned> members(Mob captain, CombatWorldData squads,
                                         BiPredicate<ServerLevel, BlockPos> region) {
        if (!(captain.level() instanceof ServerLevel level) || !captainReady(captain, squads)) return List.of();
        var species = CombatBootstrap.ROLES.species("minecraft:drowned").orElseThrow();
        var result = new ArrayList<Drowned>(MAX_MEMBERS);
        for (var member : level.getEntitiesOfClass(Drowned.class, captain.getBoundingBox().inflate(SQUAD_RANGE), mob ->
                mob != captain && mob.isAlive() && !mob.isRemoved()
                        && mob.distanceToSqr(captain) <= SQUAD_RANGE * SQUAD_RANGE
                        && NativeSkills.allied(captain, mob) && !NativeIllusions.illusion(mob)
                        && !NativeBosses.recognized(NativeBosses.id(mob))
                        && mob.getPersistentData().getBoolean(NativeEquipment.DONE)
                        && NativeDrownedGuard.submerged(mob)
                        && region.test(level, mob.blockPosition())
                        && MobState.read(mob.getPersistentData()).filter(state -> state.species().equals("minecraft:drowned")
                                && state.extra() && state.leader().filter(captain.getUUID()::equals).isPresent()
                                && species.role(state.role()).isPresent()).isPresent())) {
            String seat = member.getPersistentData().getString(NativeConversion.BUDGET_ROLE);
            if (!seat.isEmpty() && squads.owns(captain.getUUID(), seat, member.getUUID())) {
                result.add(member);
                if (result.size() >= MAX_MEMBERS) break;
            }
        }
        return result;
    }

    private static boolean reachable(Drowned member, LivingEntity target,
                                     BiPredicate<ServerLevel, BlockPos> region) {
        if (!(member.level() instanceof ServerLevel level) || !(member instanceof DrownedGuardSwim swim)
                || !NativeDrownedGuard.submerged(member) || !NativeDrownedGuard.wetThreat(target)) return false;
        WaterBoundPathNavigation navigation = swim.tln$guardWaterNavigation();
        Path path = navigation.createPath(target, 0);
        if (path == null || !path.canReach() || path.getNodeCount() > MAX_PATH_NODES) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            BlockPos pos = path.getNode(i).asBlockPos();
            if (!region.test(level, pos) || !NativeMobility.volume(member, Vec3.atBottomCenterOf(pos), true)) return false;
        }
        return true;
    }

    static int execute(Mob captain, LivingEntity target, CombatWorldData squads,
                       BiPredicate<ServerLevel, BlockPos> region) {
        if (!validSignal(captain, target, squads, region)) return 0;
        var reachable = members(captain, squads, region).stream()
                .filter(member -> reachable(member, target, region)).toList();
        if (reachable.isEmpty()) return 0;
        long until = captain.level().getGameTime() + ORDER_TICKS;
        int ordered = 0;
        for (var member : reachable) {
            if (!NativeSkills.enemy(member, target)) continue;
            member.setTarget(target);
            var data = member.getPersistentData();
            data.putUUID(NativeTactics.ORDER_TARGET, target.getUUID());
            data.putLong(NativeTactics.ORDER_UNTIL, until);
            ordered++;
        }
        return ordered;
    }
}

