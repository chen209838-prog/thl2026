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
    // Every mutant-arrow mode used to weave with one shared inline blend (.85 current velocity / .15
    // toward the mark / .12 sideways) and hard-coded window ages, so the 尸骸暴君's three shots flew the
    // same weave and only their special ages told them apart. Each mode now carries its own authored
    // arc: the homing bolt floats low on a quarter of its launch speed then commits dead straight, the
    // seeker blends a firm guide across its own window, and the default weave drifts widest the whole
    // flight. Pure mapping so a test can assert the modes differ; tick still only rewrites the arrow's
    // own delta movement and never damage or arrow count.
    // The homing bolt's launch commit still floored at one bare inline `.2` — the minimum fraction of
    // its own launch speed it would fly at once it committed — while every other steering value already
    // reads its own authored arc (hold/guide/drift/launch). The arc now also carries its own
    // launch-commit floor, so the homing bolt's minimum commit speed is its own authored property and
    // the modes that never float on a launch speed carry no floor. Pure so a test can assert it is its
    // own floor; tick still only rewrites the arrow's own delta movement and never damage or arrow
    // count.
    record Arc(double hold,double guide,double drift,double launch,double launchFloor,int from,int to){}
    static Arc arc(int mode){
        return switch(mode){
            case 1->new Arc(1,0,0,.25,.2,0,5);      // float low, then commit at the release tick
            case 2->new Arc(.55,.45,0,0,0,8,16);    // blend a firm guide across the seek window
            default->new Arc(.85,.15,.12,0,0,0,32); // drift widest around the prey, the whole flight
        };
    }
    // The three arrow modes already wove their own arcs, but they still all expired on one shared
    // inline thirty-two-tick lifetime and leashed to the boss over one identical thirty-two-block
    // squared reach, so the homing bolt, the seeker and the weave died and broke tether at the exact
    // same moment and distance. Each mode now carries its own flight budget: the homing bolt commits
    // fast so it leashes tightest and shortest, the seeker hunts on a moderate one, and the default
    // weave drifts widest so it flies the longest. Pure mapping so a test can assert the modes differ;
    // tick still only rewrites the arrow's own delta movement and never damage or arrow count.
    record Leash(int age,double reach){}
    static Leash leash(int mode){
        return switch(mode){
            case 1->new Leash(24,24);   // the homing bolt commits fast, so it leashes tightest and shortest
            case 2->new Leash(28,28);   // the seeker hunts on a moderate leash
            case 0->new Leash(40,40);   // the default weave drifts widest, so it keeps the longest leash
            default->new Leash(32,32);  // an unknown mode keeps the baseline leash
        };
    }
    // The three arrow modes wove their own arcs and flew their own leashes, but they still steered
    // inside one shared inline speed clamp — a bare `Math.min(2.8,Math.max(.2,...))` on both the live
    // delta length and the homing bolt's launch commit — so the homing bolt, the seeker and the weave
    // were all bounded identically. Each mode now steers within its own authored clamp. Pure mapping
    // so a test can assert the modes differ; tick still only rewrites the arrow's own delta movement
    // and never damage or arrow count.
    record Speed(double cap,double floor){}
    static Speed speed(int mode){
        return switch(mode){
            case 1->new Speed(3.0,.25);   // the homing bolt commits fastest, so it steers over the widest clamp
            case 2->new Speed(2.6,.16);   // the seeker hunts over a moderate clamp
            case 0->new Speed(2.2,.1);    // the slow weave drifts over the gentlest clamp
            default->new Speed(2.8,.2);   // an unknown mode keeps the baseline clamp
        };
    }
    private static Vec3 steer(Arc a,Projectile p,Vec3 v,Vec3 desired,Vec3 initial,double speed){
        double side=(p.getUUID().hashCode()&1)==0?1:-1;
        Vec3 perpendicular=new Vec3(-desired.z,0,desired.x);
        Vec3 blend=v.normalize().scale(a.hold()).add(desired.scale(a.guide())).add(perpendicular.scale(a.drift()*side)).normalize();
        return blend.scale(a.launch()>0?Math.max(a.launchFloor(),a.launch()*initial.length()):speed);
    }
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
            var leash=leash(s.mode());
            if(age>leash.age()||p.distanceToSqr(boss)>leash.reach()*leash.reach()||p.getDeltaMovement().lengthSqr()<.002){shots.remove(p.getUUID());continue;}
            var sp=speed(s.mode());
            Vec3 v=p.getDeltaMovement();double speed=Math.min(sp.cap(),Math.max(sp.floor(),v.length()));
            Vec3 desired=target.getEyePosition().subtract(p.position()).normalize();
            Vec3 next;
            var a=arc(s.mode());
            if(age>=a.from()&&age<=a.to())next=steer(a,p,v,desired,s.initial(),speed);
            // Commit dead straight toward the originally selected target, not a different entity or the shooter.
            else if(s.mode()==1&&age==a.to()+1)next=desired.scale(Math.min(sp.cap(),Math.max(sp.floor(),s.initial().length())));
            else next=steer(arc(0),p,v,desired,s.initial(),speed);
            var dest=BlockPos.containing(p.position().add(next));
            if(!level.hasChunkAt(dest)||!level.getWorldBorder().isWithinBounds(dest)){shots.remove(p.getUUID());continue;}
            p.setDeltaMovement(next);p.hurtMarked=true;
        }
    }
    void leave(Entity e){shots.remove(e.getUUID());}
    void clear(){shots.clear();}
}
