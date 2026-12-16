package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

/** Cooperative Brain adapter: never creates or replaces ATTACK_TARGET or anger. */
public final class NativeBrainTactics {
    private static final Set<String> BRAIN=Set.of("minecraft:piglin","minecraft:piglin_brute","minecraft:hoglin","minecraft:zoglin","minecraft:breeze");
    private NativeBrainTactics(){}
    static boolean supports(String species){return BRAIN.contains(species);}
    static LivingEntity target(Mob mob){
        if(!supports(NativeBosses.id(mob)))return mob.getTarget();
        var brain=mob.getBrain();
        if(brain.checkMemory(MemoryModuleType.ATTACK_TARGET,MemoryStatus.VALUE_PRESENT))
            return brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
        return null;
    }
    static boolean eligible(Mob mob,LivingEntity target,String profile){
        if(!supports(NativeBosses.id(mob))||!NativeTactics.movement(profile)||mob.isPassenger()||mob.isVehicle()||mob.isInWater()||target(mob)!=target||!NativeSkills.enemy(mob,target))return false;
        // Never overwrite an existing native walk order, avoidance or panic.
        var brain=mob.getBrain();
        return brain.checkMemory(MemoryModuleType.WALK_TARGET,MemoryStatus.VALUE_ABSENT)&&
            !brain.checkMemory(MemoryModuleType.AVOID_TARGET,MemoryStatus.VALUE_PRESENT)&&
            (!profile.equals("cover")||NativeTactics.hasAssaultPartner(mob,target));
    }
    static void formation(Mob mob,RoleRegistry.Species species,CombatWorldData data){
        if(!supports(species.id())||NativeBrainGuards.equipped(mob,species)||target(mob)!=null||mob.isPassenger()||mob.isVehicle()||mob.isInWater())return;
        var brain=mob.getBrain();
        if(!brain.checkMemory(MemoryModuleType.WALK_TARGET,MemoryStatus.VALUE_ABSENT)||brain.checkMemory(MemoryModuleType.AVOID_TARGET,MemoryStatus.VALUE_PRESENT))return;
        var captain=SquadGoals.leader(mob,data,species);
        if(captain==null||target(captain)!=null||captain.isInWater())return;
        var s=MobState.read(mob.getPersistentData()).orElse(null);if(s==null)return;
        var role=species.role(s.role()).orElse(null);if(role==null)return;
        var level=(ServerLevel)mob.level();
        var at=captain.position().add(SquadGoals.offset(role.tactic(),captain.getYRot(),NativeConversion.budgetRole(mob,s)));
        if(mob.distanceToSqr(at)<9)return;
        for(int dy:new int[]{0,-1,1}){
            var pos=BlockPos.containing(at.x,at.y+dy,at.z);
            if(!NativeSquads.withinRegion(level,pos)||!NativeSquads.safeGround(level,pos))continue;
            var v=Vec3.atBottomCenterOf(pos);
            if(!level.noCollision(mob,mob.getBoundingBox().move(v.subtract(mob.position()))))continue;
            brain.setMemoryWithExpiry(MemoryModuleType.WALK_TARGET,new WalkTarget(pos,1.0f,2),40L);
            return;
        }
    }
    static boolean request(Mob mob,LivingEntity target,String profile){
        if(!eligible(mob,target,profile))return false;
        var level=(ServerLevel)mob.level();
        var offset=NativeTactics.vector(profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
        if(offset==null)return false;
        var at=mob.position().add(offset);
        for(int dy:new int[]{0,-1,1}){
            var p=BlockPos.containing(at.x,at.y+dy,at.z);
            if(!NativeSquads.withinRegion(level,p)||!NativeSquads.safeGround(level,p))continue;
            var pos=Vec3.atBottomCenterOf(p);
            if(!level.noCollision(mob,mob.getBoundingBox().move(pos.subtract(mob.position()))))continue;
            mob.getBrain().setMemoryWithExpiry(MemoryModuleType.WALK_TARGET,new WalkTarget(p,1.0f,1),20L);
            return true;
        }
        return false;
    }
}
