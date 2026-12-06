package dev.tln.ci;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Existing mobs fill persistent vacancies without receiving a second equipment set. */
final class NativeRecruitment {
    static final String ORIGINAL_ROLE = "tln_ci_native_original_role";
    record Offer(Mob mob, String seat) {}
    private record Candidate(Mob mob, MobState state) {}

    private NativeRecruitment() {}

    static boolean commander(Mob captain, RoleRegistry.Species species, CombatWorldData data) {
        var tag = captain.getPersistentData();
        return captain.level() instanceof ServerLevel && captain.isAlive() && captain.isAddedToLevel() && !captain.isBaby()
                && !captain.isPassenger() && !captain.isVehicle()
                && tag.getBoolean(NativeSquads.LIVE) && data.hasSquad(captain.getUUID())
                && NativeSquads.supports(species.id()) && species.id().equals(NativeMobility.id(captain))
                && !NativeBosses.recognized(species.id()) && !NativeMutantCompat.noReward(captain)
                && !species.leader().isEmpty() && MobState.read(tag).filter(state -> !state.extra()
                && state.species().equals(species.id()) && state.role().equals(species.leader())).isPresent();
    }

    static List<Offer> plan(Mob captain, RoleRegistry.Species species, CombatWorldData data, NativeCommandConfig.Settings settings) {
        int limit = Math.min(settings.batchSize(), CombatWorldData.MAX_MEMBERS - data.memberCount());
        if (limit <= 0 || !commander(captain,species,data)) return List.of();
        var level = (ServerLevel)captain.level();
        var leader = captain.getUUID();
        var seats = species.seats();
        var vacant = seats.entrySet().stream().filter(seat -> data.vacant(leader, seat.getKey()))
                .sorted(Comparator.comparing(seat -> !species.role(seat.getValue()).orElseThrow().heavyGuard()))
                .toList();
        if (vacant.isEmpty()) return List.of();

        int range = settings.recruitRange();
        var candidates = level.getEntitiesOfClass(Mob.class, captain.getBoundingBox().inflate(range),
                mob -> nearbyCandidate(captain,mob,range));
        var available = new ArrayList<>(candidates.stream().filter(mob -> data.recruitment(mob.getUUID()) == null)
                .flatMap(mob -> available(mob,species).stream()).toList());
        var offers = new ArrayList<Offer>(limit);
        for (var seat : vacant) {
            var role = species.role(seat.getValue()).orElseThrow();
            var preference = Comparator.comparing((Candidate candidate) ->
                            role.heavyGuard() && !candidate.mob().getOffhandItem().is(Items.SHIELD))
                    .thenComparing(candidate -> !candidate.state().role().equals(role.id()))
                    .thenComparingDouble(candidate -> captain.distanceToSqr(candidate.mob()))
                    .thenComparing(candidate -> candidate.mob().getUUID());
            var candidate = available.stream().min(preference).orElse(null);
            if (candidate == null) break;
            offers.add(new Offer(candidate.mob(),seat.getKey()));
            available.remove(candidate);
            if (offers.size() == limit) break;
        }
        return List.copyOf(offers);
    }

    private static boolean nearbyCandidate(Mob captain, Mob mob, int range) {
        return mob != captain && mob.level() == captain.level() && mob.getType() == captain.getType()
                && mob.isAlive() && mob.isAddedToLevel() && !mob.isBaby() && !mob.isPassenger() && !mob.isVehicle()
                && !mob.hasCustomName() && (mob.getTeam() == null || mob.getTeam() == captain.getTeam())
                && mob.isInWater() == captain.isInWater() && captain.distanceToSqr(mob) <= range * range
                && !NativeMutantCompat.noReward(mob) && !NativeLegacyImport.blocked(mob.getPersistentData());
    }

    static boolean enlist(Mob captain, RoleRegistry.Species species, CombatWorldData data, Offer offer, int range) {
        if (!commander(captain,species,data) || !nearbyCandidate(captain,offer.mob(),range)) return false;
        var seats = species.seats();
        var role = seats.get(offer.seat());
        if (role == null || !data.vacant(captain.getUUID(),offer.seat())) return false;
        var candidate = available(offer.mob(),species).orElse(null);
        if (candidate == null) return false;
        var recruit = new CombatWorldData.Recruitment(captain.getUUID(),offer.seat(),role,candidate.state());
        if (!data.claimRecruit(offer.mob().getUUID(),recruit,seats.keySet())) return false;
        apply(offer.mob(),recruit);
        SquadGoals.install(offer.mob(),data,species);
        return true;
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

    static boolean confirmedCommanderDeath(Mob mob) {
        // Vanilla writes dead inside die(), after the cancelable LivingDeathEvent has returned.
        return mob.dead && mob.isDeadOrDying() && mob.getPersistentData().getBoolean(NativeSquads.LIVE);
    }

    static void recordCommanderDeath(Mob commander, CombatWorldData data) {
        if (confirmedCommanderDeath(commander)) data.captainKilled(commander.getUUID());
    }

    static boolean settleRemoval(Mob mob, CombatWorldData data) {
        var reason = mob.getRemovalReason();
        if (confirmedCommanderDeath(mob)) {
            data.captainKilled(mob.getUUID());
            return true;
        }
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) return false;
        if (!mob.getPersistentData().getBoolean(NativeSquads.LIVE)) return restore(mob, data);
        if (reason == Entity.RemovalReason.KILLED) data.captainKilled(mob.getUUID());
        else data.retire(mob.getUUID());
        return true;
    }
}
