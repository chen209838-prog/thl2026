package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Alters only existing upstream mutant arrows; bounded trajectory, no extra damage or arrow count. */
public final class NativeMutantArrows {
    private record Shot(Projectile arrow,Mob boss,UUID target,int mode,long born,Vec3 initial){}
    private final Map<UUID,Shot> shots=new LinkedHashMap<>();
    void join(Entity e){
        if(!(e instanceof Projectile p)||!(p.level() instanceof ServerLevel level)||shots.size()>=48||
            !BuiltInRegistries.ENTITY_TYPE.getKey(p.getType()).toString().equals(NativeMutantCompat.ARROW)||
            !(p.getOwner() instanceof Mob boss)||!NativeBosses.MUTANT_SKELETON.equals(NativeBosses.id(boss)))return;
        int phase=boss.getPersistentData().getInt(NativeBosses.PHASE);var target=boss.getTarget();
        if(phase<2||target==null||!NativeSkills.enemy(boss,target))return;
        int mode=phase==2?0:Math.floorMod(p.getUUID().hashCode(),phase==3?2:3);
        shots.put(p.getUUID(),new Shot(p,boss,target.getUUID(),mode,level.getGameTime(),p.getDeltaMovement()));
    }
    void tick(){
        for(var s:List.copyOf(shots.values())){
            var p=s.arrow();var boss=s.boss();
            if(!(p.level() instanceof ServerLevel level)||p.isRemoved()||!boss.isAlive()||boss.level()!=level||
                !(level.getEntity(s.target()) instanceof LivingEntity target)||boss.getTarget()!=target||!NativeSkills.enemy(boss,target)){
                shots.remove(p.getUUID());continue;
            }
            long age=level.getGameTime()-s.born();
            if(age>32||p.distanceToSqr(boss)>32*32||p.getDeltaMovement().lengthSqr()<.002){shots.remove(p.getUUID());continue;}
            Vec3 v=p.getDeltaMovement();double speed=Math.min(2.8,Math.max(.2,v.length()));
            Vec3 desired=target.getEyePosition().subtract(p.position()).normalize();
            Vec3 next;
            if(s.mode()==1&&age<=5)next=v.normalize().scale(Math.max(.2,s.initial().length()*.25));
            else if(s.mode()==1&&age==6)next=desired.scale(Math.min(2.8,Math.max(.2,s.initial().length())));
            else if(s.mode()==2&&age>=8&&age<=16){
                // Turn back toward the originally selected target, not a different entity or the shooter.
                next=v.normalize().scale(.55).add(desired.scale(.45)).normalize().scale(speed);
            }else{
                double side=(p.getUUID().hashCode()&1)==0?1:-1;
                Vec3 perpendicular=new Vec3(-desired.z,0,desired.x);
                next=v.normalize().scale(.85).add(desired.scale(.15)).add(perpendicular.scale(.12*side)).normalize().scale(speed);
            }
            var dest=BlockPos.containing(p.position().add(next));
            if(!level.hasChunkAt(dest)||!level.getWorldBorder().isWithinBounds(dest)){shots.remove(p.getUUID());continue;}
            p.setDeltaMovement(next);p.hurtMarked=true;
        }
    }
    void leave(Entity e){shots.remove(e.getUUID());}
    void clear(){shots.clear();}
}
