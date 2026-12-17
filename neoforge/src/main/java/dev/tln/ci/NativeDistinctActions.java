package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;
import java.util.Set;

/** Species-aware extensions. Native fallback is explicit, never silently counted as a custom skill. */
public final class NativeDistinctActions {
    private static final Set<String> DECOYS=Set.of("minecraft:enderman","minecraft:evoker","minecraft:vex");
    private static final Set<String> CREEPER_PROFILES=Set.of("native_charge","native_siege","native_ambush");
    private static final Set<String> MAGMA_PROFILES=Set.of("advance","flank");
    private NativeDistinctActions(){}
    static boolean handles(String species,String profile){
        return species.equals("minecraft:creeper")&&CREEPER_PROFILES.contains(profile)||
            species.equals("minecraft:magma_cube")&&MAGMA_PROFILES.contains(profile)||
            DECOYS.contains(species)&&profile.equals("decoy")||
            species.equals("minecraft:shulker")&&profile.equals("native_anchor");
    }
    static double range(String profile){
        return switch(profile){case "native_charge","native_siege","native_ambush","native_anchor"->100;default->-1;};
    }
    static boolean eligible(Mob mob,LivingEntity target,String profile){
        if(!handles(NativeBosses.id(mob),profile)||NativeBrainTactics.target(mob)!=target||!NativeSkills.enemy(mob,target)||mob.isPassenger()||mob.isVehicle())return false;
        double distance=mob.distanceToSqr(target);
        if(mob instanceof Creeper c)return !c.isIgnited()&&c.getSwellDir()<=0&&distance>=9;
        if(mob instanceof MagmaCube)return mob.onGround()&&!mob.isInWater();
        if(mob instanceof Shulker)return distance<=100;
        return true;
    }
    static boolean execute(Mob mob,LivingEntity target,String profile){
        if(!eligible(mob,target,profile))return false;
        var level=(ServerLevel)mob.level();
        var delta=target.position().subtract(mob.position());
        if(mob instanceof Creeper){
            // Charge advances, siege approaches the current enemy, ambush shifts sideways.
            // Native swell/ignite and mobGriefing remain authoritative.
            String move=profile.equals("native_ambush")?"flank":"advance";
            return NativeTactics.request(mob,target,move);
        }
        if(mob instanceof MagmaCube){
            var v=NativeTactics.vector(profile,delta,(mob.getUUID().hashCode()&1)==0?1:-1);
            if(v==null)return false;
            var dest=mob.position().add(v);
            if(!NativeSquads.withinRegion(level,BlockPos.containing(dest))||!NativeSquads.safeGround(level,BlockPos.containing(dest)))return false;
            if(!NativeMobility.volume(mob,dest.add(0,1,0),false))return false;
            // A native-size hop request; no speed or jump attributes changed.
            mob.getMoveControl().setWantedPosition(dest.x,dest.y,dest.z,1);
            mob.getJumpControl().jump();
            return true;
        }
        if(mob instanceof Shulker){
            // Keep attachment and native relocation intact. Defensive peek is a distinct anchor response.
            Shulker shulker=(Shulker)mob;
            shulker.setRawPeekAmount(0);
            // Native relocation validates an attachment surface and world rules; never creates a new shulker.
            return shulker.teleportSomewhere();
        }
        // Decoy particles only, no extra living entities, drops, or target replacement.
        level.sendParticles(ParticleTypes.POOF,mob.getX(),mob.getY()+mob.getBbHeight()*.5,mob.getZ(),32,.6,.5,.6,.02);
        if(NativeBosses.id(mob).equals("minecraft:vex"))return NativeMobility.request(mob,target,"air_retreat");
        if(NativeBosses.id(mob).equals("minecraft:enderman"))return NativeSpecialSkills.teleport(mob,target,p->NativeSquads.withinRegion(level,p));
        return NativeTactics.request(mob,target,"decoy");
    }
}
