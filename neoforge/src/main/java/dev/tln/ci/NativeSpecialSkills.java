package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import java.util.*;
import java.util.function.Predicate;

/** Native special actions, never generates extra mounts, clones or terrain. */
public final class NativeSpecialSkills {
    private static final Set<String> RIDERS=Set.of("minecraft:zombie","minecraft:husk","minecraft:skeleton","minecraft:stray","minecraft:bogged");
    private NativeSpecialSkills(){}
    // Every special action used to share one inline provision envelope: the charged creeper's 充能
    // commit and the enderman's 传送 flank both opened at the identical 144 (a twelve-block reach), so a
    // creeper would prime its fused blast from as far as an enderman blinks and neither read as its own
    // action. Each action now carries its own authored envelope: the charged commit opens a little wider
    // than a plain charge (its arming reach is deliberately wider than the native swell gate) but only
    // close in, the blink is a long prey-relative reposition, the snare opens at close quarters and the
    // fang ring wards the whole cell. Pure mapping so a test can assert the two armed roles differ; only
    // the native powered/fuse state, the native randomTeleport and the native fangs are ever driven and
    // no damage or attribute is written.
    static double range(String profile){
        return switch(profile){
            case "charge_power"->81;    // the charged commit opens wider than a plain charge, yet close in
            case "teleport_flank"->144; // the blink is a long prey-relative reposition
            case "mount"->64;           // the snare opens at close quarters
            case "fang_zone"->100;      // the fang ring wards the whole cell
            default->-1;                // an unknown profile is not a special action at all
        };
    }
    static boolean supported(Mob mob,String profile){
        return switch(profile){
            case "charge_power"->mob instanceof Creeper;
            case "teleport_flank"->mob instanceof EnderMan;
            case "mount"->mob instanceof Spider;
            case "fang_zone"->mob instanceof Evoker;
            default->false;
        };
    }
    static boolean eligible(Mob mob,LivingEntity target,String profile){
        if(!supported(mob,profile)||mob.getTarget()!=target||!NativeSkills.enemy(mob,target)||mob.isPassenger()||mob.isVehicle())return false;
        return switch(profile){
            case "charge_power"->mob instanceof Creeper c&&!c.isPowered()&&!c.isIgnited()&&c.getSwellDir()<=0;
            case "teleport_flank"->!mob.isInWater();
            case "mount"->rider(mob,target)!=null;
            case "fang_zone"->!target.isInWater();
            default->false;
        };
    }
    // The spider and cave_spider 寄生 roles shared one identical mount grab (a 2.5-block search radius
    // and a 2.5² eligibility reach). Each spider now snares a passenger over its own reach — the big
    // spider extends wider, while the small cave spider only mounts at close quarters. Pure mapping so
    // a test can assert the two differ; only the native startRiding is driven and no damage, attribute
    // or extra mount is ever written.
    record Mount(double radius,double reachSqr){}
    static Mount mountReach(String species){
        return switch(species){
            case "minecraft:spider"->new Mount(3.0,9.0);
            case "minecraft:cave_spider"->new Mount(2.0,4.0);
            default->new Mount(2.5,6.25);
        };
    }
    // The creeper's charged (充能) role used to be a bare powered-flag flip — a native prototype. It now
    // primes a genuine charge: the creeper is powered AND, being an assault, arms its own native fuse
    // (the field vanilla SwellGoal itself drives) once the empowered blast can land. The arming reach
    // is deliberately wider than the swell gate and the opposite of the siege/ambush hold, so the
    // charged role reads as a distinct "commit" fuse policy. That signature, though, was still a bare
    // `charge()` factory returning one fixed pair (`powered` true and a 5-block arming reach) no matter
    // the skill that primed it — the exact analogue of the evoker's fang ring whose own shape had already
    // been authored per profile. The charge now reads its own authored signature keyed on the skill that
    // primes it, so a skill that primes no charge reads an idle signature. Pure mapping so a test can
    // read the shape; only the native powered state and the native swell direction are driven and no
    // damage or attribute is written.
    record Charge(boolean powered,double armRange){}
    static Charge charge(String profile){
        return switch(profile){
            case "charge_power"->new Charge(true,5.0); // the charged commit powers up and arms its own fuse close in
            default->new Charge(false,0);              // any other skill primes no charge at all
        };
    }
    static boolean power(Creeper c,String profile){
        if(!charge(profile).powered()||c.isPowered()||c.isIgnited()||c.getSwellDir()>0)return false;
        CompoundTag n=new CompoundTag();c.addAdditionalSaveData(n);
        n.putBoolean("powered",true);c.readAdditionalSaveData(n);
        return c.isPowered();
    }
    // The charged role commits rather than holds: once the empowered blast can land — its arming reach
    // is deliberately wider than the native swell gate — it powers itself and arms its own native fuse
    // by driving the same swell direction vanilla SwellGoal reads. That is the opposite of the
    // siege/ambush hold. Only the native powered state and the native swell direction are driven;
    // explosion and mobGriefing stay authoritative.
    static boolean commit(Creeper c,LivingEntity target,String profile){
        if(c.distanceToSqr(target)>charge(profile).armRange()*charge(profile).armRange())return false;
        if(!c.isPowered()&&!power(c,profile))return false;
        c.setSwellDir(1);
        return c.getSwellDir()>0;
    }
    static boolean riderEligible(Mob spider,Mob m,LivingEntity target){
        return m!=spider&&m.isAlive()&&!m.isBaby()&&!m.isPassenger()&&!m.isVehicle()&&!m.isInWater()&&
            RIDERS.contains(NativeBosses.id(m))&&m.distanceToSqr(spider)<=mountReach(NativeBosses.id(spider)).reachSqr()&&m.getTarget()==target&&
            NativeSkills.allied(spider,m)&&NativeSkills.enemy(m,target)&&spider.getSensing().hasLineOfSight(m);
    }
    static Mob rider(Mob spider,LivingEntity target){
        if(!(spider.level() instanceof ServerLevel level)||spider.isVehicle()||spider.isPassenger())return null;
        return level.getEntitiesOfClass(Mob.class,spider.getBoundingBox().inflate(mountReach(NativeBosses.id(spider)).radius()),m->riderEligible(spider,m,target))
            .stream().min(Comparator.comparingDouble(m->m.distanceToSqr(spider))).orElse(null);
    }
    static boolean mount(Mob spider,LivingEntity target){
        if(!(spider instanceof Spider)||!eligible(spider,target,"mount"))return false;
        var rider=rider(spider,target);return rider!=null&&rider.startRiding(spider,true);
    }
    // The enderman's two blink roles used to resolve to the identical prey-relative flank (3 blocks
    // straight out from the target): the 追猎 hunter and the 幻影 phantom both blinked to the same cell.
    // Each now bolts along its own line — the hunter cuts in wide and slightly forward to head the prey
    // off, while the phantom slips a short, tight step back past a rear flank. Pure geometry so a test
    // can assert the two differ; only the native randomTeleport (with its own event and destination
    // validation) is driven and no damage is written.
    record Blink(double flank,double back){}
    static Blink blink(String species,String role){
        if(species.equals("minecraft:enderman"))return switch(role){
            case "hunter"->new Blink(5,1);
            case "phantom"->new Blink(2,-2);
            default->new Blink(3,0);
        };
        return new Blink(3,0);
    }
    static boolean teleport(Mob mob,LivingEntity target,String role,Predicate<BlockPos> region){
        if(!eligible(mob,target,"teleport_flank"))return false;
        var level=(ServerLevel)mob.level();
        var delta=target.position().subtract(mob.position());
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);if(len<.1)return false;
        var blink=blink(NativeBosses.id(mob),role);
        double fx=delta.x/len,fz=delta.z/len,nx=-delta.z/len,nz=delta.x/len;
        int side=(mob.getUUID().hashCode()&1)==0?1:-1;
        for(int sign:new int[]{side,-side}){
            var p=BlockPos.containing(target.getX()+nx*blink.flank()*sign+fx*blink.back(),target.getY(),target.getZ()+nz*blink.flank()*sign+fz*blink.back());
            if(!region.test(p)||!NativeSquads.safeGround(level,p))continue;
            var at=Vec3.atBottomCenterOf(p);
            if(!level.noCollision(mob,mob.getBoundingBox().move(at.subtract(mob.position()))))continue;
            // Vanilla teleport event and destination validation still run. Never moves the target.
            return mob.randomTeleport(at.x,at.y,at.z,true);
        }
        return false;
    }
    // The evoker's earth role used to fire only a short three-fang line straight across the prey — a
    // checked prototype, not a real zone. It now wards the whole cell with a full ring of native
    // fangs, one per sector, each still checked for region and safe ground before it is spawned.
    // The ring shape, though, was still a bare factory — `fangRing()` returned one fixed eight-point
    // ring of radius 1.5 no matter the skill and its fangs all armed on one inline eight-tick warmup,
    // the exact analogue of the elder's pressure cage whose own ring (points, radius, motes) was
    // already authored per profile. The fang ring now reads its own authored signature, keyed on the
    // skill that lays it, so a skill that wards nothing lays no ring. Pure mapping so a test can
    // assert the fang ring is its own shape and not the elder's cage; only the same native EvokerFangs
    // entities are spawned and no damage or attribute is ever written.
    record FangRing(int count,double radius,int warmup){}
    static FangRing fangRing(String profile){
        return switch(profile){
            case "fang_zone"->new FangRing(8,1.5,8);   // the earth caster wards the whole cell, points arming on its own beat
            default->new FangRing(0,0,0);              // any other skill wards no ring at all
        };
    }
    static boolean fangs(Mob mob,LivingEntity target,Predicate<BlockPos> region){
        if(!eligible(mob,target,"fang_zone"))return false;
        var level=(ServerLevel)mob.level();
        var ring=fangRing("fang_zone");
        int spawned=0;
        for(int i=0;i<ring.count();i++){
            double angle=i*(2*Math.PI/ring.count());
            var p=BlockPos.containing(target.getX()+Math.cos(angle)*ring.radius(),target.getY(),target.getZ()+Math.sin(angle)*ring.radius());
            if(!region.test(p)||!NativeSquads.safeGround(level,p))continue;
            // Each fang faces the centre of the cell so the ring closes in on the prey.
            var fang=new EvokerFangs(level,p.getX()+.5,p.getY(),p.getZ()+.5,(float)(angle+Math.PI),ring.warmup(),mob);
            if(level.addFreshEntity(fang))spawned++;
        }
        return spawned>0;
    }
    static boolean execute(Mob mob,LivingEntity target,String profile){
        if(!eligible(mob,target,profile))return false;
        var level=(ServerLevel)mob.level();
        return switch(profile){
            case "charge_power"->commit((Creeper)mob,target,profile);
            case "mount"->mount(mob,target);
            case "teleport_flank"->teleport(mob,target,NativeSkills.roleOf(mob),p->NativeSquads.withinRegion(level,p));
            case "fang_zone"->fangs(mob,target,p->NativeSquads.withinRegion(level,p));
            default->false;
        };
    }
    static void explosion(ExplosionEvent.Detonate event){
        if(!(event.getLevel() instanceof ServerLevel)||!(event.getExplosion().getDirectSourceEntity() instanceof Creeper c))return;
        var state=MobState.read(c.getPersistentData()).orElse(null);
        if(state!=null&&state.species().equals("minecraft:creeper")&&state.role().equals("shock"))
            event.getAffectedBlocks().clear();
    }
}
