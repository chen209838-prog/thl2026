package dev.tln.ci;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.Optional;

/** Existing mobs fill persistent vacancies without receiving a second equipment set. */
final class NativeRecruitment {
    static final String ORIGINAL_ROLE = "tln_ci_native_original_role";
    private static final int RANGE = 24;
    private record Candidate(Mob mob, MobState state) {}

    private NativeRecruitment() {}

    static Optional<Mob> fill(Mob captain, RoleRegistry.Species species, CombatWorldData data) {
        var leader = captain.getUUID();
        if (!(captain.level() instanceof ServerLevel level) || !captain.isAlive()
                || captain.isBaby() || !captain.getPersistentData().getBoolean(NativeSquads.LIVE)
                || !data.hasSquad(leader) || data.memberCount() >= CombatWorldData.MAX_MEMBERS
                || !NativeSquads.supports(species.id()) || NativeBosses.recognized(NativeMobility.id(captain))
                || NativeMutantCompat.noReward(captain)) return Optional.empty();
        var command = MobState.read(captain.getPersistentData()).orElse(null);
        if (command == null || command.extra() || !command.species().equals(species.id())
                || !command.role().equals(species.leader())) return Optional.empty();

        var seats = species.seats();
        var vacant = seats.entrySet().stream().filter(seat -> data.vacant(leader, seat.getKey()))
                .sorted(Comparator.comparing(seat -> !species.role(seat.getValue()).orElseThrow().heavyGuard()))
                .toList();
        if (vacant.isEmpty()) return Optional.empty();

        var candidates = level.getEntitiesOfClass(Mob.class, captain.getBoundingBox().inflate(RANGE), mob ->
                mob != captain && mob.getType() == captain.getType() && mob.isAlive() && !mob.isBaby()
                        && !mob.isPassenger() && !mob.isVehicle() && !mob.hasCustomName()
                        && mob.isInWater() == captain.isInWater() && captain.distanceToSqr(mob) <= RANGE * RANGE
                        && !NativeMutantCompat.noReward(mob) && !NativeLegacyImport.blocked(mob.getPersistentData()));
        var available = candidates.stream().flatMap(mob -> available(mob,species).stream()).toList();
        if (available.isEmpty()) return Optional.empty();
        for (var seat : vacant) {
            var role = species.role(seat.getValue()).orElseThrow();
            var preference = Comparator.comparing((Candidate candidate) ->
                            role.heavyGuard() && !candidate.mob().getOffhandItem().is(Items.SHIELD))
                    .thenComparing(candidate -> !candidate.state().role().equals(role.id()))
                    .thenComparingDouble(candidate -> captain.distanceToSqr(candidate.mob()))
                    .thenComparing(candidate -> candidate.mob().getUUID());
            for (var candidate : available.stream().sorted(preference).toList()) {
                var mob = candidate.mob();
                var recruit = new CombatWorldData.Recruitment(leader, seat.getKey(), role.id(), candidate.state());
                if (!data.claimRecruit(mob.getUUID(), recruit, seats.keySet())) continue;
                apply(mob, recruit);
                SquadGoals.install(mob, data, species);
                return Optional.of(mob);
            }
        }
        return Optional.empty();
    }

    private static Optional<Candidate> available(Mob mob,RoleRegistry.Species species){
        var tag=mob.getPersistentData();
        if(!tag.getBoolean(NativeEquipment.DONE)||tag.contains(ORIGINAL_ROLE)||tag.getBoolean(NativeConversion.PENDING))
            return Optional.empty();
        return MobState.read(tag).filter(state->state.species().equals(species.id())&&!state.extra()
                        &&state.leader().isEmpty()&&!state.role().equals(species.leader()))
                .map(state->new Candidate(mob,state));
    }

    static boolean reconcile(Mob mob, CombatWorldData data) {
        var tag = mob.getPersistentData();
        var recruit = data.recruitment(mob.getUUID());
        if (recruit != null) {
            if (!data.hasSquad(recruit.captain()) || !NativeMobility.id(mob).equals(recruit.original().species()))
                return restore(mob, data);
            if (tag.contains(ORIGINAL_ROLE) && tag.getString(ORIGINAL_ROLE).equals(recruit.original().role())
                    && tag.getString(NativeConversion.BUDGET_ROLE).equals(recruit.seat())
                    && MobState.read(tag).filter(recruit.assigned()::equals).isPresent()) return false;
            apply(mob, recruit);
            return true;
        }
        if (!tag.contains(ORIGINAL_ROLE)) return false;
        // Existing saves recorded temporary roles in entity NBT and held only the seat in SavedData.
        var state = MobState.read(tag).orElse(null);
        if (state != null && state.extra() && state.leader().isPresent()) {
            var legacy = new CombatWorldData.Recruitment(state.leader().get(),
                    NativeConversion.budgetRole(mob, state), state.role(), original(mob, state));
            if (data.rememberRecruit(mob.getUUID(), legacy)) return false;
        }
        return restore(mob, data);
    }

    private static void apply(Mob mob, CombatWorldData.Recruitment recruit) {
        var tag = mob.getPersistentData();
        tag.putString(ORIGINAL_ROLE, recruit.original().role());
        tag.putString(NativeConversion.BUDGET_ROLE, recruit.seat());
        tag.putBoolean(NativeEquipment.DONE, true);
        tag.remove(NativeConversion.PENDING);
        recruit.assigned().write(tag);
    }

    static boolean restore(Mob mob, CombatWorldData data) {
        var tag = mob.getPersistentData();
        var recruit = data.recruitment(mob.getUUID());
        if (recruit != null) {
            data.release(recruit.captain(), recruit.seat(), mob.getUUID());
            if (NativeMobility.id(mob).equals(recruit.original().species())) recruit.original().write(tag);
        } else if (tag.contains(ORIGINAL_ROLE)) {
            MobState.read(tag).ifPresent(state -> {
                state.leader().ifPresent(id -> data.release(id, NativeConversion.budgetRole(mob, state), mob.getUUID()));
                original(mob, state).write(tag);
            });
        } else return false;
        tag.remove(ORIGINAL_ROLE);
        tag.remove(NativeConversion.BUDGET_ROLE);
        return true;
    }

    private static MobState original(Mob mob, MobState state) {
        return new MobState(state.species(), mob.getPersistentData().getString(ORIGINAL_ROLE),
                state.stage(), state.tier(), Optional.empty(), false);
    }

    static boolean settleRemoval(Mob mob, CombatWorldData data) {
        var reason = mob.getRemovalReason();
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) return false;
        if (!mob.getPersistentData().getBoolean(NativeSquads.LIVE)) return restore(mob, data);
        if (reason == Entity.RemovalReason.KILLED) data.captainKilled(mob.getUUID());
        else data.retire(mob.getUUID());
        return true;
    }
}
