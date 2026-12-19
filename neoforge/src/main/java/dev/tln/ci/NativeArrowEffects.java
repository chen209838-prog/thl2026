package dev.tln.ci;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;

/** Additional short effects only after confirmed ordinary arrow damage. */
public final class NativeArrowEffects {
    static final String NEXT="tln_ci_native_arrow_next";
    private NativeArrowEffects(){}
    // The skill-tactical arrow used to hand every ranged_control species the same 40-tick effect and
    // the same 240-tick cooldown, so the skeleton's hex, the stray's frost and the bogged's venom all
    // read identically apart from the effect holder. Each now carries its own window and cooldown: the
    // skeleton's hex is the shortest and quickest to refresh, the frost kiter's slow lasts longest and
    // the bogged's venom sits between. Only the native timed effect is applied, and only after a
    // confirmed ordinary arrow hit; no damage or attribute is written. Pure mapping so tests can assert
    // the three never collapse.
    record ArrowHit(Holder<MobEffect> effect,int ticks,int cooldown){}
    static ArrowHit arrowHit(String species){
        return switch(species){
            case "minecraft:skeleton"->new ArrowHit(MobEffects.WEAKNESS,44,220);
            case "minecraft:stray"->new ArrowHit(MobEffects.MOVEMENT_SLOWDOWN,60,240);
            case "minecraft:bogged"->new ArrowHit(MobEffects.POISON,30,260);
            default->null;
        };
    }
    static boolean hit(Projectile arrow,LivingEntity victim,RoleRegistry registry){
        if(!(arrow.level() instanceof ServerLevel level)||!NativeProjectileDefense.arrow(BuiltInRegistries.ENTITY_TYPE.getKey(arrow.getType()).toString())||
            !(arrow.getOwner() instanceof Mob mob)||mob.getTarget()!=victim||!NativeSkills.enemy(mob,victim))return false;
        var state=MobState.read(mob.getPersistentData()).orElse(null);
        if(state==null||!state.species().equals(NativeBosses.id(mob))||!mob.getPersistentData().getBoolean(NativeEquipment.DONE)||
            level.getGameTime()<mob.getPersistentData().getLong(NEXT))return false;
        var role=registry.species(state.species()).flatMap(s->s.role(state.role())).orElse(null);
        if(role==null||!role.tactic().equals("ranged_control"))return false;
        var hit=arrowHit(state.species());
        if(hit==null||!NativeSkills.effect(mob,victim,hit.effect(),hit.ticks()))return false;
        NativeCombatFx.arrowHit(victim,state.species());
        mob.getPersistentData().putLong(NEXT,level.getGameTime()+hit.cooldown());return true;
    }
}
