package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/** Squad-ledger defensive rally unique to the ordinary zombie captain. */
final class NativeZombieCaptain {
    static final int WINDUP = 16, COOLDOWN = 240, EFFECT_TICKS = 80;
    private static final double TARGET_RANGE = 12, SQUAD_RANGE = 8;
    private static final int MAX_ALLIES = 4;

    private NativeZombieCaptain() {}

    static boolean handles(Mob mob, String profile) {
        return profile.equals("rally") && mob.getType() == EntityType.ZOMBIE
                && MobState.read(mob.getPersistentData())
                    .filter(state -> state.species().equals("minecraft:zombie")
                            && state.role().equals("captain") && !state.extra())
                    .isPresent();
    }

    static boolean eligible(Mob captain, LivingEntity target, CombatWorldData squads,
            BiPredicate<ServerLevel, BlockPos> region) {
        if (!(captain.level() instanceof ServerLevel level) || !captainReady(captain, squads)
                || target == null || captain.getTarget() != target
                || captain.distanceToSqr(target) > TARGET_RANGE * TARGET_RANGE
                || Math.abs(captain.getY() - target.getY()) > 3
                || !region.test(level, captain.blockPosition())
                || !region.test(level, target.blockPosition())
                || !NativeSkills.enemy(captain, target)) return false;
        return !members(captain, squads, region).isEmpty();
    }

    private static boolean captainReady(Mob captain, CombatWorldData squads) {
        return captain.getType() == EntityType.ZOMBIE && captain.isAlive() && !captain.isRemoved()
                && !captain.isNoAi() && !captain.isBaby() && !captain.isPassenger() && !captain.isVehicle()
                && captain.getMainHandItem().is(ItemTags.SWORDS)
                && captain.getPersistentData().getBoolean(NativeSquads.LIVE)
                && MobState.read(captain.getPersistentData())
                    .filter(state -> state.species().equals("minecraft:zombie")
                            && state.role().equals("captain") && !state.extra()
                            && state.leader().filter(captain.getUUID()::equals).isPresent())
                    .isPresent()
                && squads.hasSquad(captain.getUUID());
    }

    private static List<Mob> members(Mob captain, CombatWorldData squads,
            BiPredicate<ServerLevel, BlockPos> region) {
        if (!(captain.level() instanceof ServerLevel level) || !captainReady(captain, squads)) return List.of();
        var result = new ArrayList<Mob>(MAX_ALLIES);
        for (var ally : level.getEntitiesOfClass(Mob.class, captain.getBoundingBox().inflate(SQUAD_RANGE), mob ->
                mob != captain && mob.isAlive() && !mob.isRemoved()
                        && mob.distanceToSqr(captain) <= SQUAD_RANGE * SQUAD_RANGE
                        && NativeSkills.allied(captain, mob) && !NativeIllusions.illusion(mob)
                        && !NativeBosses.recognized(NativeBosses.id(mob))
                        && mob.getPersistentData().getBoolean(NativeEquipment.DONE)
                        && region.test(level, mob.blockPosition())
                        && MobState.read(mob.getPersistentData()).filter(state ->
                                state.leader().filter(captain.getUUID()::equals).isPresent()
                                        && !state.role().isEmpty()).isPresent())) {
            String seat = ally.getPersistentData().getString(NativeConversion.BUDGET_ROLE);
            if (!seat.isEmpty() && squads.owns(captain.getUUID(), seat, ally.getUUID())) {
                result.add(ally);
                if (result.size() >= MAX_ALLIES) break;
            }
        }
        return result;
    }

    static int execute(Mob captain, LivingEntity target, CombatWorldData squads,
            BiPredicate<ServerLevel, BlockPos> region) {
        if (!eligible(captain, target, squads, region)) return 0;
        var members = members(captain, squads, region);
        captain.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, EFFECT_TICKS, 0, false, true, true), captain);
        for (var ally : members)
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, EFFECT_TICKS, 0, false, true, true), captain);
        // Preserve the existing scoped rally order alongside the defensive squad effect.
        NativeTactics.issue(captain, target, "rally");
        return members.size();
    }
}
