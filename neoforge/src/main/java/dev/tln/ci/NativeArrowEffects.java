package dev.tln.ci;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

/** Additional short effects only after confirmed ordinary arrow damage. */
public final class NativeArrowEffects {
    static final String NEXT="tln_ci_native_arrow_next";
    private NativeArrowEffects(){}
    static boolean hit(Projectile arrow,LivingEntity victim,RoleRegistry registry){
        if(!(arrow.level() instanceof ServerLevel level)||!NativeProjectileDefense.arrow(BuiltInRegistries.ENTITY_TYPE.getKey(arrow.getType()).toString())||
            !(arrow.getOwner() instanceof Mob mob)||mob.getTarget()!=victim||!NativeSkills.enemy(mob,victim))return false;
        var tag = arrow.getPersistentData();
        if (tag.hasUUID(NativeSkeletonBowSkill.SUPPRESSION_TARGET)) {
            return tag.getUUID(NativeSkeletonBowSkill.SUPPRESSION_TARGET).equals(victim.getUUID())
                    && mob instanceof net.minecraft.world.entity.monster.Skeleton skeleton
                    && NativeSkeletonBowSkill.hasRole(skeleton, "suppress")
                    && NativeSkills.effect(mob, victim, MobEffects.MOVEMENT_SLOWDOWN, 40);
        }
        var state=MobState.read(mob.getPersistentData()).orElse(null);
        if(state==null||!state.species().equals(NativeBosses.id(mob))||!mob.getPersistentData().getBoolean(NativeEquipment.DONE)||
            level.getGameTime()<mob.getPersistentData().getLong(NEXT))return false;
        var role=registry.species(state.species()).flatMap(s->s.role(state.role())).orElse(null);
        if(role==null||!role.tactic().equals("ranged_control"))return false;
        var effect=switch(state.species()){
            case "minecraft:skeleton"->MobEffects.WEAKNESS;
            case "minecraft:stray"->MobEffects.MOVEMENT_SLOWDOWN;
            case "minecraft:bogged"->MobEffects.POISON;
            default->null;
        };
        if(effect==null||!NativeSkills.effect(mob,victim,effect,40))return false;
        mob.getPersistentData().putLong(NEXT,level.getGameTime()+240);return true;
    }
}
