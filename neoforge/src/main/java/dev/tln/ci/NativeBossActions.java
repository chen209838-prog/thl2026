package dev.tln.ci;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import java.util.Comparator;
import java.util.Set;

/** Distinct Boss actions that preserve native attack and revival systems. */
public final class NativeBossActions {
    private static final Set<String> MINIONS=Set.of("minecraft:zombie","minecraft:husk","minecraft:zombie_villager");
    private NativeBossActions(){}
    static double range(String profile){
        return switch(profile){
            case "warden_darkness","warden_roar","elder_pressure","elder_reverse","mutant_guard_call"->100;
            case "mutant_grab"->16;
            default->-1;
        };
    }
    static boolean eligible(Mob source,LivingEntity target,String profile){
        if(source.getTarget()!=target||!NativeSkills.enemy(source,target))return false;
        String id=NativeBosses.id(source);
        return switch(profile){
            case "warden_darkness","warden_roar"->id.equals(NativeBosses.WARDEN);
            case "elder_pressure","elder_reverse"->id.equals(NativeBosses.ELDER)&&Boolean.getBoolean("tln.ci.elderUtility")&&source.isInWater()&&target.isInWater();
            case "mutant_grab","mutant_guard_call"->id.equals(NativeBosses.MUTANT_ZOMBIE);
            default->false;
        };
    }
    static boolean execute(Mob source,LivingEntity target,String profile){
        if(!eligible(source,target,profile)||source.distanceToSqr(target)>range(profile))return false;
        var level=(ServerLevel)source.level();
        switch(profile){
            case "warden_darkness"->{
                return NativeSkills.effect(source,target,MobEffects.DARKNESS,60);
            }
            case "warden_roar"->{
                if(!NativeSkills.effect(source,target,MobEffects.MOVEMENT_SLOWDOWN,40))return false;
                if(!target.isPassenger())target.knockback(.45,source.getX()-target.getX(),source.getZ()-target.getZ());
                level.sendParticles(ParticleTypes.SONIC_BOOM,source.getX(),source.getY()+source.getBbHeight()*.7,source.getZ(),1,0,0,0,0);
                return true;
            }
            case "elder_pressure"->{
                return NativeSkills.effect(source,target,MobEffects.MOVEMENT_SLOWDOWN,60);
            }
            case "elder_reverse","mutant_grab"->{
                if(!NativeSkills.effect(source,target,MobEffects.MOVEMENT_SLOWDOWN,40))return false;
                if(!target.isPassenger())target.knockback(.35,target.getX()-source.getX(),target.getZ()-source.getZ());
                return true;
            }
            case "mutant_guard_call"->{
                // Existing undead only; no extra minion creation or duplicate drops.
                var minions=level.getEntitiesOfClass(Mob.class,source.getBoundingBox().inflate(8),m->m!=source&&m.isAlive()&&MINIONS.contains(NativeBosses.id(m))&&m.getTarget()==target&&m.distanceToSqr(source)<=64&&NativeSkills.enemy(m,target));
                minions.sort(Comparator.comparingDouble(m->m.distanceToSqr(source)));
                int count=0;
                for(var minion:minions){
                    if(count>=4)break;
                    var n=minion.getPersistentData();
                    n.putUUID(NativeTactics.ORDER_TARGET,target.getUUID());n.putLong(NativeTactics.ORDER_UNTIL,level.getGameTime()+100);
                    level.sendParticles(ParticleTypes.ENCHANT,minion.getX(),minion.getY()+1,minion.getZ(),6,.3,.3,.3,.02);count++;
                }
                return count>0;
            }
            default->{return false;}
        }
    }
}
