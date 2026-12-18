package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.function.Predicate;

/** Dedicated water and flight adapters. No teleport, chunk loading or attribute writes. */
public final class NativeMobility {
    private static final Set<String> WATER=Set.of("minecraft:drowned","minecraft:guardian");
    private static final Set<String> AIR=Set.of("minecraft:blaze","minecraft:ghast","minecraft:vex");
    private static final Set<String> WATER_PROFILES=Set.of("water_advance","water_cover","water_retreat","water_flank");
    private static final Set<String> AIR_PROFILES=Set.of("air_flank","air_cover","air_retreat");
    private NativeMobility(){}
    static String id(Mob mob){return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();}
    static boolean water(String id){return WATER.contains(id);}
    static boolean air(String id){return AIR.contains(id);}
    static boolean special(String profile){return WATER_PROFILES.contains(profile)||AIR_PROFILES.contains(profile);}
    static boolean supports(String id,String profile){return water(id)&&WATER_PROFILES.contains(profile)||air(id)&&AIR_PROFILES.contains(profile);}
    // Every water and flight species used to hold the same fixed 16-block leash before it dropped its
    // swim/fly order, so the drowned and the guardian broke off at exactly the same range. Each species
    // now carries its own engagement leash — the ghast and the guardian hold their firing lines furthest,
    // the blaze next, the drowned mid, and the vex breaks off closest to stay on its target. Pure mapping
    // so a test can assert the species differ; the native swim/fly controls and every volume check stay
    // authoritative and no damage or attribute is written.
    static double leash(String species){
        return switch(species){
            case "minecraft:ghast"->28;    // the artillery flyer holds the longest line
            case "minecraft:guardian"->22; // the sweep holds further than the melee swimmer
            case "minecraft:blaze"->20;
            case "minecraft:drowned"->16;  // the melee swimmer keeps the baseline
            case "minecraft:vex"->14;      // the harasser breaks off closest
            default->16;
        };
    }
    // The swim/fly order's offer window used to be one fixed 20 ticks for every water and flight
    // species, so a drowned's lunge and a ghast's drift were held for the exact same spell before
    // going stale. Each species now keeps its own offer window — the drifting artillery holds longest,
    // the heavy sweeper next, the melee swimmer the baseline and the quick harasser a tighter hold —
    // while the leash, speed, volume and every eligibility check are unchanged. Pure mapping so a test
    // can assert the species differ; only the same native swim/fly request is held and no damage or
    // attribute is written.
    static int hold(String species){
        return switch(species){
            case "minecraft:ghast"->28;    // the drifting artillery holds its order longest
            case "minecraft:guardian"->24; // the heavy sweeper next
            case "minecraft:blaze"->22;
            case "minecraft:drowned"->20;  // the melee swimmer keeps the baseline
            case "minecraft:vex"->16;      // the harasser re-thinks soonest
            default->20;
        };
    }
    // The swim/fly order used to consider itself arrived only within one shared half squared block of
    // its destination for every water and flight species, so a drowned and a ghast both pressed on to
    // the exact same arrival. Each species now releases over its own squared arrival — the drifting
    // artillery settles from wider out, the heavy sweep between, the quick harasser right onto the
    // point — while the leash, hold, volume and every eligibility check are unchanged. Pure mapping so
    // a test can assert the species differ; the value is the squared distance the goal compares against
    // distanceToSqr(); no attribute is written.
    static double arrive(String species){
        return switch(species){
            case "minecraft:ghast"->2.25;   // the drifting artillery settles from wider out
            case "minecraft:guardian"->1.0; // the heavy sweep next
            case "minecraft:vex"->.25;      // the harasser presses right onto the point
            default->.5;                    // the melee swimmer and the blaze keep the baseline
        };
    }
    static boolean waterCell(ServerLevel level,BlockPos p){
        if(level.isOutsideBuildHeight(p)||!level.hasChunkAt(p)||!level.getWorldBorder().isWithinBounds(p))return false;
        var b=level.getBlockState(p);
        return b.getFluidState().is(FluidTags.WATER)&&b.getCollisionShape(level,p).isEmpty();
    }
    static boolean airCell(ServerLevel level,BlockPos p){
        return !level.isOutsideBuildHeight(p)&&level.hasChunkAt(p)&&level.getWorldBorder().isWithinBounds(p)&&level.getBlockState(p).isAir();
    }
    static boolean volume(Mob mob,Vec3 pos,boolean water){
        if(!(mob.level() instanceof ServerLevel level))return false;
        var box=mob.getBoundingBox().move(pos.subtract(mob.position()));
        int minX=(int)Math.floor(box.minX),maxX=(int)Math.floor(box.maxX-1e-6);
        int minY=(int)Math.floor(box.minY),maxY=(int)Math.floor(box.maxY-1e-6);
        int minZ=(int)Math.floor(box.minZ),maxZ=(int)Math.floor(box.maxZ-1e-6);
        // Check every intersected cell before querying collisions; no new chunk loads.
        if((long)(maxX-minX+1)*(maxY-minY+1)*(maxZ-minZ+1)>216)return false;
        for(int x=minX;x<=maxX;x++)for(int y=minY;y<=maxY;y++)for(int z=minZ;z<=maxZ;z++){
            var p=new BlockPos(x,y,z);
            if(water?!waterCell(level,p):!airCell(level,p))return false;
        }
        return level.noCollision(mob,box);
    }
    static boolean eligible(Mob mob,LivingEntity target,String profile){
        if(!supports(id(mob),profile)||mob.isPassenger()||mob.isVehicle()||mob.getTarget()!=target||!NativeSkills.enemy(mob,target))return false;
        if(water(id(mob)))return mob.isInWater()&&target.isInWater();
        return !mob.isInWater();
    }
    // The swim/fly line already gave each species its own forward and lateral multipliers, but every
    // one of them still clamped its vertical component over the identical bare band — a shared
    // `Math.max(-1,Math.min(1,...))` — so the drifting artillery, the melee swimmer and the small
    // harasser all climbed and dived over the exact same column. Each species now rides its own
    // authored column: the ghast drifts the tallest, the guardian a wide one, the blaze peels back
    // steepest, the drowned keeps a tighter one and the vex rides the tightest, while any other
    // species keeps the baseline. Pure geometry, so tests can assert the bands differ; the native
    // swim/fly controls and every volume check stay authoritative.
    record Column(double down,double up){}
    static Column column(String species){
        return switch(species){
            case "minecraft:ghast"->new Column(-1.35,1.35);   // the drifting artillery rides the tallest column
            case "minecraft:guardian"->new Column(-1.15,1.05); // the heavy sweeper rides a wide column
            case "minecraft:blaze"->new Column(-1.25,1.10);    // the blaze peels back steepest
            case "minecraft:drowned"->new Column(-.95,.95);    // the melee swimmer keeps a tighter column
            case "minecraft:vex"->new Column(-.75,.80);        // the small harasser rides the tightest column
            default->new Column(-1,1);                         // any other species keeps the baseline band
        };
    }
    // The swim/fly order already gave each species its own leash, hold, arrival and column, but every
    // one of them still drove its native navigation over the identical bare speed factor `1`, so the
    // drifting artillery, the melee swimmer and the small harasser all travelled at exactly the same
    // pace. Each species now travels at its own authored pace — the small harasser flits fastest, the
    // heavy sweeper next, the blaze briskly, the drifting artillery a measured glide and the melee
    // swimmer the baseline — while the leash, hold, arrival, column, volume and every eligibility
    // check stay unchanged. Pure mapping so a test can assert the species differ; only the same native
    // swim/fly request is issued and no damage or attribute is written.
    static double speed(String species){
        return switch(species){
            case "minecraft:vex"->1.25;      // the small harasser flits fastest
            case "minecraft:guardian"->1.2;  // the heavy sweeper next
            case "minecraft:blaze"->1.15;    // the blaze peels back briskly
            case "minecraft:ghast"->1.05;    // the drifting artillery glides a measured pace
            case "minecraft:drowned"->1.0;   // the melee swimmer keeps the baseline
            default->1.0;                    // any other species keeps the baseline pace
        };
    }
    static Vec3 vector(String profile,Vec3 delta,int side){return vector("","",profile,delta,side);}
    static Vec3 vector(String species,String profile,Vec3 delta,int side){return vector(species,"",profile,delta,side);}
    // Water and flight families no longer share one generic vector: each species swims or flies its own
    // line. The drowned lunges its advance furthest and holds a tight cover; the guardian sweeps the
    // widest flank and a deep cover; the blaze peels back steeply and tucks its cover in closest; the
    // ghast drifts the widest cover and flank; the vex hovers a mid flank. The ghast fields two
    // air_retreat roles too (the 狙击 sniper vs the 反击 counter), so its backpedal is also keyed on the
    // role: the sniper pulls back furthest to hold its firing line while the counter steps back shorter
    // before it turns. Pure geometry, so tests can assert the lines differ; native swim/fly controls and
    // every volume check stay authoritative.
    // Every water and flight profile used to share the identical hard-coded base geometry — a retreat,
    // a flank, a cover and an advance all read the same bare per-profile forward/lateral pair (a bare
    // ternary chain) before the per-species multipliers were applied. Each profile now carries its own
    // authored base line — the retreat backs straight off along its line, the flank steps in a touch and
    // flares wide, the cover holds ground and flares, and the advance drives straight in — while any
    // other water/fly profile keeps the forward baseline. Pure geometry so a test can assert the
    // profiles stay distinct; the native swim/fly controls and every volume check stay authoritative
    // and no attribute or damage is written.
    record Base(double forward,double lateral){}
    static Base base(String profile){
        return switch(profile){
            case "water_retreat","air_retreat"->new Base(-2,0);  // back straight off along its line
            case "water_flank","air_flank"->new Base(1,2);       // step in a touch and flare wide
            case "water_cover","air_cover"->new Base(0,2);       // hold ground and flare
            default->new Base(2,0);                              // the advance and any other profile keep the forward baseline
        };
    }
    static Vec3 vector(String species,String role,String profile,Vec3 delta,int side){
        double len=delta.length(),horizontal=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(!special(profile)||len<.1)return null;
        boolean cover=profile.endsWith("cover");
        var base=base(profile);
        double forward=base.forward(),lateral=base.lateral()*side;
        double forwardMul=switch(species){
            case "minecraft:drowned","minecraft:guardian","minecraft:ghast","minecraft:vex"->2;
            case "minecraft:blaze"->1.5;
            default->1;
        };
        if(profile.equals("air_retreat")&&species.equals("minecraft:ghast"))forwardMul=switch(role){
            case "sniper"->2.5;
            case "counter"->1.25;
            default->2;
        };
        double lateralMul=switch(species){
            case "minecraft:blaze"->.5;
            case "minecraft:vex"->1.5;
            case "minecraft:ghast"->2.5;
            case "minecraft:guardian"->2;
            default->1;
        };
        forward*=forwardMul;lateral*=lateralMul;
        var c=column(species);
        double vertical=cover?0:Math.max(c.down(),Math.min(c.up(),delta.y/len*forward));
        return new Vec3(delta.x/len*forward-(horizontal>.1?delta.z/horizontal*lateral:0),vertical,delta.z/len*forward+(horizontal>.1?delta.x/horizontal*lateral:0));
    }
    static Vec3 destination(Mob mob,LivingEntity target,String profile,Predicate<BlockPos> region){
        if(!eligible(mob,target,profile))return null;
        var offset=vector(id(mob),NativeSkills.roleOf(mob),profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
        if(offset==null)return null;
        var pos=mob.position().add(offset);
        if(!region.test(BlockPos.containing(pos))||!volume(mob,pos,water(id(mob))))return null;
        // Check intermediate volume to prevent flight requests through walls.
        for(int i=1;i<4;i++)if(!volume(mob,mob.position().add(offset.scale(i/4.0)),water(id(mob))))return null;
        return pos;
    }
    static boolean request(Mob mob,LivingEntity target,String profile){
        if(!(mob.level() instanceof ServerLevel level))return false;
        var pos=destination(mob,target,profile,p->NativeSquads.withinRegion(level,p));
        if(pos==null)return false;
        var previous=mob.goalSelector.getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof SwimFly).map(g->(SwimFly)g).findFirst();
        var goal=previous.orElseGet(()->{var g=new SwimFly(mob);mob.goalSelector.addGoal(3,g);return g;});
        return goal.offer(target,profile,pos);
    }
    static final class SwimFly extends Goal{
        private final Mob mob;private LivingEntity target;private String profile;private Vec3 pos;
        private long expires;private boolean moving;
        SwimFly(Mob mob){this.mob=mob;setFlags(EnumSet.of(Flag.MOVE));}
        boolean offer(LivingEntity target,String profile,Vec3 pos){
            if(moving||this.target!=null&&mob.level().getGameTime()<expires)return false;
            this.target=target;this.profile=profile;this.pos=pos;expires=mob.level().getGameTime()+hold(id(mob));return true;
        }
        private boolean valid(){
            double reach=leash(id(mob));
            return target!=null&&pos!=null&&mob.level().getGameTime()<expires&&eligible(mob,target,profile)&&mob.distanceToSqr(target)<=reach*reach&&mob.distanceToSqr(pos)>arrive(id(mob))&&volume(mob,pos,water(id(mob)));
        }
        @Override public boolean canUse(){return valid();}
        @Override public void start(){
            if(!valid())return;
            double pace=speed(id(mob));
            if(water(id(mob)))moving=mob.getNavigation().moveTo(pos.x,pos.y,pos.z,pace);
            else{mob.getMoveControl().setWantedPosition(pos.x,pos.y,pos.z,pace);moving=true;}
        }
        @Override public boolean canContinueToUse(){return moving&&valid()&&(!water(id(mob))||!mob.getNavigation().isDone());}
        @Override public void stop(){
            if(moving){
                if(water(id(mob)))mob.getNavigation().stop();
                else mob.getMoveControl().setWantedPosition(mob.getX(),mob.getY(),mob.getZ(),0);
            }
            moving=false;target=null;pos=null;profile=null;
        }
    }
}
