package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Enhanced AI's terrain work, reworked onto the native foundation. A native mob can now smash the
 * glass, doors, trapdoors and fence gates that stand in its way, a breaching role mines straight
 * through a pickaxe wall, every land mob mounts the ladder or vine it is chasing up, and the water
 * dwellers surge through their element. Nothing here authors a block or a stat of its own: the
 * demolition only calls vanilla {@code destroyBlock} under the {@code mobGriefing} rule, the climb and
 * the swim only nudge the mob's own delta movement, and the lab stays inert until it is switched on.
 */
public final class NativeTerrain {
    private static final double BASE_DRIFT=0.06;
    static boolean demolition(){return NativeConfig.feature("tln.ci.disableDemolition",NativeConfig.DEMOLITION);}
    static boolean mobility(){return NativeConfig.feature("tln.ci.disableMobility",NativeConfig.MOBILITY);}

    // --- pure mappings ---------------------------------------------------------------------------
    /** The brittle blockers a mob may simply smash: glass, doors, trapdoors and fence gates. */
    static boolean breakable(BlockState state){
        return state.is(BlockTags.IMPERMEABLE)||state.is(BlockTags.DOORS)||state.is(BlockTags.TRAPDOORS)||state.is(BlockTags.FENCE_GATES);
    }
    /** The solid wall a breaching role tunnels through — pickaxe and shovel ground only. */
    static boolean mineable(BlockState state){
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE)||state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }
    /** Which role tunnels a wall instead of merely smashing a door. */
    static boolean breacher(String role){return "breach".equals(role);}
    /** How often a species swings at the block ahead, so a wall falls on a per species beat. */
    static int demolishEvery(String species){
        return switch(species){
            case "minecraft:vindicator","minecraft:pillager"->30;                          // the raiders swing soonest
            case "minecraft:zombie","minecraft:husk","minecraft:drowned","minecraft:zombie_villager"->40;
            default->50;                                                                    // any other tunneler keeps the baseline
        };
    }
    /** The ladder/vine climb speed per species; zero means the mob never mounts one. */
    static double climbSpeed(String species){
        return switch(species){
            case "minecraft:ghast","minecraft:blaze","minecraft:vex"->0;                     // a flier has no use for a ladder
            case "minecraft:spider","minecraft:cave_spider","minecraft:silverfish"->0.18;    // the crawlers mount quickest
            case "minecraft:zombie","minecraft:husk","minecraft:drowned","minecraft:zombie_villager"->0.15;
            default->0.14;
        };
    }
    static boolean climbs(String species){return climbSpeed(species)>0;}
    /** The swim multiplier per species; every swimmer crosses a touch quicker, the dwellers surge. */
    static double swimFactor(String species){
        return switch(species){
            case "minecraft:drowned","minecraft:guardian","minecraft:elder_guardian"->2.2;   // the deep dwellers surge
            case "minecraft:turtle","minecraft:axolotl","minecraft:cod","minecraft:salmon","minecraft:tropical_fish","minecraft:pufferfish","minecraft:tadpole","minecraft:squid","minecraft:glow_squid","minecraft:dolphin"->1.8;
            default->1.25;                                                                   // every other swimmer crosses a touch quicker
        };
    }
    static boolean aquatic(String species){return swimFactor(species)>1.25;}
    /** Pure: raise a drifting body's horizontal speed up to a floor; never invents motion from a stop. */
    static Vec3 faster(Vec3 v,double factor){
        double h=Math.hypot(v.x,v.z);
        if(h<=1e-6)return v;
        double floor=BASE_DRIFT*Math.max(1.0,factor);
        if(h>=floor)return v;
        double s=floor/h;
        return new Vec3(v.x*s,v.y,v.z*s);
    }

    // --- driver ----------------------------------------------------------------------------------
    void tick(ServerLevel level,Mob mob,MobState state,int tick){
        if(!mob.isAlive())return;
        String id=NativeBosses.id(mob);
        if(mobility()){climb(mob,id);swim(mob,id);}
        if(demolition()&&mob.getTarget()!=null){
            int every=demolishEvery(id);
            if(Math.floorMod(tick+mob.getUUID().hashCode(),every)==0)demolish(level,mob,state);
        }
    }
    /** Smash the brittle blocker — or, for a breaching role, tunnel the pickaxe wall — straight ahead. */
    void demolish(ServerLevel level,Mob mob,MobState state){
        if(!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING))return; // the vanilla switch stays authoritative
        BlockPos ahead=mob.blockPosition().relative(mob.getDirection());
        BlockState blocker=level.getBlockState(ahead);
        if(breakable(blocker)||(breacher(state.role())&&mineable(blocker)))
            level.destroyBlock(ahead,false,mob); // no drops: the mob smashes through, it does not strip the world
    }
    /** Mount the ladder or vine a mob is chasing its quarry up; a grounded pace, never a launch. */
    void climb(Mob mob,String id){
        double pace=climbSpeed(id);
        if(pace<=0||!mob.onClimbable())return;
        var target=mob.getTarget();
        if(target==null||target.getY()<=mob.getY())return; // only climb toward a quarry above
        Vec3 v=mob.getDeltaMovement();
        if(v.y<pace)mob.setDeltaMovement(v.x,pace,v.z);
        mob.fallDistance=0;
    }
    void swim(Mob mob,String id){
        double factor=swimFactor(id);
        if(factor<=1.0||!mob.isInWater())return;
        mob.setDeltaMovement(faster(mob.getDeltaMovement(),factor));
    }
}
