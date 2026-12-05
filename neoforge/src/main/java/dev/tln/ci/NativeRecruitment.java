package dev.tln.ci;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

import java.util.Comparator;
import java.util.Optional;

/** Existing mobs fill persistent vacancies without receiving a second equipment set. */
final class NativeRecruitment {
    static final String ORIGINAL_ROLE = "tln_ci_native_original_role";
    private static final int RANGE = 24;

    private NativeRecruitment() {}

    static boolean fill(Mob captain, RoleRegistry.Species species, CombatWorldData data) {
        var leader = captain.getUUID();
        if (!(captain.level() instanceof ServerLevel level) || !captain.isAlive()
                || captain.isBaby() || !captain.getPersistentData().getBoolean(NativeSquads.LIVE)
                || !data.hasSquad(leader) || data.memberCount() >= CombatWorldData.MAX_MEMBERS
                || !NativeSquads.supports(species.id())) return false;
        var command = MobState.read(captain.getPersistentData()).orElse(null);
        if (command == null || command.extra() || !command.species().equals(species.id())
                || !command.role().equals(species.leader())) return false;

        var seats = species.seats();
        var vacant = seats.entrySet().stream().filter(seat -> data.vacant(leader, seat.getKey())).toList();
        if (vacant.isEmpty()) return false;

        var candidates = level.getEntitiesOfClass(Mob.class, captain.getBoundingBox().inflate(RANGE), mob ->
                mob != captain && mob.getType() == captain.getType() && mob.isAlive() && !mob.isBaby()
                        && !mob.isPassenger() && !mob.isVehicle() && !mob.hasCustomName()
                        && mob.isInWater() == captain.isInWater() && captain.distanceToSqr(mob) <= RANGE * RANGE
                        && !NativeIllusions.illusion(mob) && !NativeLegacyImport.blocked(mob.getPersistentData()));
        candidates.sort(Comparator.<Mob>comparingDouble(captain::distanceToSqr).thenComparing(Mob::getUUID));
        // Prefer an existing specialist before filling a vacancy by temporary reassignment.
        for (boolean sameRole : new boolean[]{true, false}) {
            for (var mob : candidates) {
                var tag = mob.getPersistentData();
                var state = MobState.read(tag).orElse(null);
                if (state == null || !state.species().equals(species.id()) || state.extra()
                        || state.leader().isPresent() || !tag.getBoolean(NativeEquipment.DONE)
                        || tag.contains(ORIGINAL_ROLE) || tag.getBoolean(NativeConversion.PENDING)
                        || state.role().equals(species.leader())) continue;
                for (var seat : vacant) {
                    if (sameRole != state.role().equals(seat.getValue())
                            || !data.claim(leader, seat.getKey(), mob.getUUID(), seats.keySet())) continue;
                    tag.putString(ORIGINAL_ROLE, state.role());
                    tag.putString(NativeConversion.BUDGET_ROLE, seat.getKey());
                    new MobState(state.species(), seat.getValue(), state.stage(), state.tier(),
                            Optional.of(leader), true).write(tag);
                    SquadGoals.install(mob, data, species);
                    return true;
                }
            }
        }
        return false;
    }

    static void reconcile(Mob mob, CombatWorldData data) {
        if (!mob.getPersistentData().contains(ORIGINAL_ROLE)) return;
        var state = MobState.read(mob.getPersistentData()).orElse(null);
        if (state != null && state.leader().filter(id -> data.hasSquad(id)
                && data.owns(id, NativeConversion.budgetRole(mob, state), mob.getUUID())).isPresent()) return;
        restore(mob, data);
    }

    static void restore(Mob mob, CombatWorldData data) {
        var tag = mob.getPersistentData();
        if (!tag.contains(ORIGINAL_ROLE)) return;
        MobState.read(tag).ifPresent(state -> {
            state.leader().ifPresent(id -> data.release(id, NativeConversion.budgetRole(mob, state), mob.getUUID()));
            new MobState(state.species(), tag.getString(ORIGINAL_ROLE), state.stage(), state.tier(),
                    Optional.empty(), false).write(tag);
        });
        tag.remove(ORIGINAL_ROLE);
        tag.remove(NativeConversion.BUDGET_ROLE);
    }
}
