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
    // Vanilla SwellGoal engages its fuse within 3 blocks; outside that the creeper keeps its distance.
    private static final double DETONATE_SQR=9.0;
    private NativeDistinctActions(){}
    // Creeper roles are independent: charge rushes straight in, siege breaches with a longer lunge,
    // ambush circles to the flank. Each maps to a distinct MOVE primitive and every approach is
    // collision-checked by the MOVE Goal. Native swell/ignite and mobGriefing stay authoritative.
    static String creeperMove(String profile){
        return switch(profile){case "native_charge"->"advance";case "native_siege"->"breach";case "native_ambush"->"flank";default->"";};
    }
    // Siege and ambush hold the fuse during the approach so a premature native swell cannot abort the
    // run; charge leaves it alone. The held value is the same field vanilla SwellGoal itself drives.
    static boolean creeperHoldsFuse(String profile){return profile.equals("native_siege")||profile.equals("native_ambush");}
    /** Role-specific approach destination, or null when the roles cannot act. Package-private for tests. */
    static Vec3 creeperDestination(Creeper creeper,LivingEntity target,String profile){
        var delta=target.position().subtract(creeper.position());
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        int side=(creeper.getUUID().hashCode()&1)==0?1:-1;
        return switch(creeperMove(profile)){
            case "advance"->creeper.position().add(fx*3,0,fz*3);
            case "breach"->creeper.position().add(fx*5,0,fz*5);
            case "flank"->creeper.position().add(fx*2-fz*3*side,0,fz*2+fx*3*side);
            default->null;
        };
    }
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
            // Charge rushes straight in, siege breaches with a longer lunge, ambush circles to the
            // flank; siege/ambush hold the fuse so the run is not aborted early. Native swell/ignite
            // and mobGriefing remain authoritative; the destination is a MOVE Goal request.
            var creeper=(Creeper)mob;
            var at=creeperDestination(creeper,target,profile);
            if(at==null)return false;
            if(creeperHoldsFuse(profile)&&creeper.distanceToSqr(target)>DETONATE_SQR)creeper.setSwellDir(-1);
            return NativeTactics.requestRoute(creeper,target,creeperMove(profile),at);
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
