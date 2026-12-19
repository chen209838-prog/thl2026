package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/**
 * Humanoid siege adapter. A hostile job humanoid that is chasing a target will leap a one- to
 * two-block gap that opens up along its own attack path, and — like a zombie siege piling onto a
 * wall — will use the shoulders of nearby same-faction allies to haul itself up toward a target
 * that stands above it. Both moves are plain deltaMovement nudges emitted once the native AI has
 * run (mirroring {@link NativeTerrain}), so no navigation contract, attribute, damage or chunk
 * load is touched. Every threshold is a pure mapping so a GameTest can assert the species differ.
 */
public final class NativeSiege {
    /** Hostile job humanoids that may leap a gap or climb a stack. Other species await adapters. */
    private static final Set<String> HUMANOIDS=Set.of(
        "minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:drowned",
        "minecraft:skeleton","minecraft:stray","minecraft:bogged",
        "minecraft:pillager","minecraft:vindicator","minecraft:wither_skeleton",
        "minecraft:piglin","minecraft:piglin_brute","minecraft:zombified_piglin");
    static boolean humanoid(String species){return HUMANOIDS.contains(species);}
    static String id(Mob mob){return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();}
    // The gap leap used one identical one-block reach for every humanoid, so a sprinting stray and a
    // lumbering piglin brute all cleared the exact same ditch even though their frames differ. Each
    // species now reads its own authored leap: the light ranged and undead skirmishers bound across
    // the two-block gaps while the heavy brutes clear only a single step. Pure mapping so a test can
    // assert the species differ; only a deltaMovement nudge is written and no attribute is changed.
    static int leapGap(String species){
        return switch(species){
            case "minecraft:zombie_villager","minecraft:piglin_brute","minecraft:vindicator","minecraft:pillager"->1; // the bulky ranks clear a single step
            default->2;                                                                                              // the skirmishers bound the wider gap
        };
    }
    // The gap leap also fired on one identical cadence for every humanoid, so the whole pack hopped on
    // the same beat. Each species now leaps on its own beat — the quick ranged and spider-fast ranks
    // sooner, the heavy ranks later. Pure mapping so a test can assert the species differ; only the
    // same deltaMovement nudge is written and no attribute is changed.
    static int leapEvery(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->9;                       // the ranged marksmen bound soonest
            case "minecraft:zombified_piglin","minecraft:piglin","minecraft:wither_skeleton"->11;
            case "minecraft:zombie","minecraft:drowned","minecraft:husk"->13;
            default->15;                                                                             // the heavy ranks leap on the slowest beat
        };
    }
    // The leap's forward speed and lift were bare inline constants shared by every humanoid, so the
    // hop distance and height never reflected the frame. Each species now authors its own push. Pure
    // mapping so a test can assert the species differ; only a deltaMovement nudge is written.
    static double leapSpeed(String species){
        return switch(species){
            case "minecraft:drowned","minecraft:stray"->.34;   // the light ranks throw themselves furthest
            case "minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:skeleton"->.30;
            case "minecraft:wither_skeleton","minecraft:piglin"->.28;
            default->.24;                                       // the heavy ranks push off the shortest
        };
    }
    static double leapLift(String species){
        return switch(species){
            case "minecraft:drowned","minecraft:stray"->.44;    // the light ranks clear the tallest lip
            case "minecraft:skeleton","minecraft:piglin_brute"->.42;
            default->.40;                                       // the baseline hop lift
        };
    }
    // The human-ladder climb used one identical lift for every species and grew with no authored cap,
    // so any number of piled allies launched a brute exactly as high as a skirmisher. Each species now
    // reads its own lift and its own ceiling for how many shoulders it will climb. Pure mapping so a
    // test can assert the species differ; only a deltaMovement nudge is written and no attribute is
    // changed.
    static double stackLift(String species){
        return switch(species){
            case "minecraft:zombie","minecraft:husk"->.22;      // the classic siege undead climb the best
            case "minecraft:zombie_villager","minecraft:drowned"->.20;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->.19;
            case "minecraft:piglin","minecraft:zombified_piglin"->.21;
            default->.18;                                       // the heavy ranks haul the least
        };
    }
    static int stackMax(String species){
        return switch(species){
            case "minecraft:zombie","minecraft:husk"->5;         // the siege undead pile the highest
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->4;
            case "minecraft:piglin","minecraft:zombified_piglin","minecraft:zombie_villager"->4;
            default->3;                                         // the heavy ranks tire after three
        };
    }
    // The climb also considered itself stacked on one identical cadence for every species. Each now
    // re-hauls on its own beat. Pure mapping so a test can assert the species differ; only the same
    // deltaMovement nudge is written.
    static int stackEvery(String species){
        return switch(species){
            case "minecraft:zombie","minecraft:husk"->10;        // the siege undead haul the fastest
            case "minecraft:drowned","minecraft:skeleton","minecraft:stray","minecraft:bogged"->12;
            default->14;                                        // the heavy ranks re-haul slowest
        };
    }
    // The stack partner search used one identical reach for every humanoid, so a brute scanned as
    // tightly as a skeleton. Each species now watches its own berth. Pure mapping so a test can assert
    // the species differ; the same ally filter is applied over the scanned set.
    static double stackReach(String species){
        return switch(species){
            case "minecraft:piglin_brute","minecraft:vindicator"->2.0;   // the broad ranks watch widest
            case "minecraft:zombie","minecraft:husk","minecraft:drowned"->1.6;
            default->1.3;                                                // the lean skirmishers scan tightest
        };
    }
    // The wall-hugging push that keeps the climbing mob pressed against the obstacle was one bare
    // inline literal. Each species now authors its own. Pure mapping so a test can assert the species
    // differ; only a deltaMovement nudge is written.
    static double climbPush(String species){
        return switch(species){
            case "minecraft:zombie","minecraft:husk"->.14;
            case "minecraft:piglin","minecraft:zombified_piglin"->.13;
            default->.12;
        };
    }
    /** True when a block lies ahead of the mob at chest height and would stop its stride. */
    private static boolean wallAhead(ServerLevel level,Mob mob,Vec3 dir){
        var pos=BlockPos.containing(mob.getX()+dir.x,mob.getEyeY()-.5,mob.getZ()+dir.z);
        var state=level.getBlockState(pos);
        return !state.isAir()&&!state.getCollisionShape(level,pos).isEmpty();
    }
    /** True when the given cell holds standable ground with two blocks of headroom. */
    private static boolean standable(ServerLevel level,BlockPos pos){
        if(level.isOutsideBuildHeight(pos)||level.isOutsideBuildHeight(pos.above())||!level.hasChunkAt(pos))return false;
        var floor=level.getBlockState(pos.below());
        if(!floor.isFaceSturdy(level,pos.below(),Direction.UP)||!floor.getFluidState().isEmpty())return false;
        return level.getBlockState(pos).isAir()&&level.getBlockState(pos.above()).isAir();
    }
    // A gap of 1..2 blocks (or a one-block step up) sits ahead when the ground vanishes for a run of
    // cells and resumes at a standable landing within the species' own bound. Pure geometry over a
    // world, so a GameTest can drill a ditch and assert the width it reads back.
    static int gapAhead(ServerLevel level,BlockPos from,double dx,double dz,int max){
        int run=0;
        for(int d=1;d<=max+1;d++){
            var p=BlockPos.containing(from.getX()+.5+dx*d,from.getY(),from.getZ()+.5+dz*d);
            if(standable(level,p)||standable(level,p.above()))return run;   // same level or a single step up
            run++;
        }
        return -1;                                                          // nothing landable within the bound
    }
    private static Vec3 toward(Mob mob,Vec3 to){
        double dx=to.x-mob.getX(),dz=to.z-mob.getZ(),len=Math.sqrt(dx*dx+dz*dz);
        return len<.1?Vec3.ZERO:new Vec3(dx/len,0,dz/len);
    }
    // Called once per server tick after the native AI has stepped. Leaps a gap, or hauls up a stack,
    // for a live humanoid that is chasing a target; every move is a plain deltaMovement nudge.
    void tick(ServerLevel level,Mob mob,MobState state,int tick){
        if(!humanoid(state.species())||!mob.isAlive()||mob.isRemoved()||mob.isPassenger()||mob.isVehicle())return;
        var target=mob.getTarget();
        if(target==null||!target.isAlive()||target.isRemoved()||target.level()!=level)return;
        if(!mob.onGround())return;
        String species=state.species();
        var dir=toward(mob,target.position());
        if(dir==Vec3.ZERO)return;
        // The human ladder: a target above the mob, a wall in the way and a shoulder of a same-faction
        // ally to climb on. More piled allies lift the mob higher, up to the species' own ceiling.
        if(target.getY()>=mob.getY()+2&&wallAhead(level,mob,dir)&&Math.floorMod(tick+mob.getUUID().hashCode(),stackEvery(species))==0){
            double reach=stackReach(species);
            int stacked=(int)level.getEntitiesOfClass(Mob.class,mob.getBoundingBox().inflate(reach,1,reach),a->
                a!=mob&&a.isAlive()&&a.onGround()&&NativeSkills.allied(mob,a)).stream().count();
            if(stacked>0){
                double lift=stackLift(species)*Math.min(stacked,stackMax(species));
                mob.setDeltaMovement(dir.x*climbPush(species),lift,dir.z*climbPush(species));
                return;
            }
        }
        // The gap leap: ground opens ahead for one or two cells and resumes within this species' bound.
        if(Math.floorMod(tick+mob.getUUID().hashCode(),leapEvery(species))!=0)return;
        int gap=gapAhead(level,mob.blockPosition(),dir.x,dir.z,leapGap(species));
        if(gap<=0||gap>leapGap(species))return;
        mob.setDeltaMovement(dir.x*leapSpeed(species),leapLift(species),dir.z*leapSpeed(species));
    }
}
