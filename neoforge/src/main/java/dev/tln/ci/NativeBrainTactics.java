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
        if(!supports(species.id())||target(mob)!=null||mob.isPassenger()||mob.isVehicle()||mob.isInWater())return;
        var brain=mob.getBrain();
        if(!brain.checkMemory(MemoryModuleType.WALK_TARGET,MemoryStatus.VALUE_ABSENT)||brain.checkMemory(MemoryModuleType.AVOID_TARGET,MemoryStatus.VALUE_PRESENT))return;
        var captain=SquadGoals.leader(mob,data,species);
        if(captain==null||target(captain)!=null||captain.isInWater())return;
        var s=MobState.read(mob.getPersistentData()).orElse(null);if(s==null)return;
        var role=species.role(s.role()).orElse(null);if(role==null)return;
        var level=(ServerLevel)mob.level();var at=captain.position().add(SquadGoals.offset(species.id(),role.tactic(),captain.getYRot(),0));
        if(mob.distanceToSqr(at)<park(species.id()))return;
        for(int dy:new int[]{0,-1,1}){
            var pos=BlockPos.containing(at.x,at.y+dy,at.z);
            if(!NativeSquads.withinRegion(level,pos)||!NativeSquads.safeGround(level,pos))continue;
            var v=Vec3.atBottomCenterOf(pos);
            if(!level.noCollision(mob,mob.getBoundingBox().move(v.subtract(mob.position()))))continue;
            brain.setMemoryWithExpiry(MemoryModuleType.WALK_TARGET,new WalkTarget(pos,brainSpeed(species.id()),order("formation").closeEnough()),order("formation").expiry());
            return;
        }
    }
    // Each brain-driven species holds its own reach instead of one shared vector: the breeze dashes
    // short on a brief gust, the piglin sets the baseline, the brute is heavier, the hoglin beast rams
    // further and the undead zoglin charges furthest. Pure geometry so tests can assert the species
    // never collapse onto one line; the WALK_TARGET memory, native melee and anger stay authoritative
    // and no attribute or damage is written by this module.
    static double brainReach(String species){
        return switch(species){
            case "minecraft:breeze"->2;
            case "minecraft:piglin"->3.5;
            case "minecraft:piglin_brute"->5;
            case "minecraft:hoglin"->6.5;
            case "minecraft:zoglin"->8;
            default->3.5;
        };
    }
    // The three flanking brain profiles used to lead onto their cell by bare inline literals — `fx*2`
    // for the rage line, `fx*1` for the ambush and `fx*3` for the hunter — so every brain-driven
    // species, the light breeze and the heavy zoglin alike, drove forward by the identical anonymous
    // amount even though each already carried its own `brainReach` for the lateral. Each flanking
    // profile now reads its own authored lead from one pure mapping; the straight/retreat/cover lines
    // keep reading `brainReach`. Pure geometry; the WALK_TARGET memory, native melee and anger stay
    // authoritative and no attribute or damage is written.
    record Lead(double forward){}
    static Lead lead(String profile){
        return switch(profile){
            case "flank"->new Lead(2);         // the rage line keeps the baseline lead
            case "ambush_flank"->new Lead(1);  // the ambush peels off shorter and wider
            case "hunter_flank"->new Lead(3);  // the hunter drives furthest forward
            default->new Lead(2);              // any other profile keeps the baseline lead
        };
    }
    // The four peeling profiles folded one anonymous step: the decoy and the hunter both pulled their
    // line in by the identical bare `reach-1`, and the ambush and the breach both added the identical
    // bare `reach+2`, so a withdrawing decoy, a tightening hunter, a circling ambush and a driving
    // breach all widened or shrank by the same unnamed amount. Each now reads its own authored margin
    // from one pure mapping: the decoy withdraws the farthest inside its reach, the hunter tightens one
    // step, the ambush circles widest beyond the reach and the breach drives two past it. Pure geometry;
    // the WALK_TARGET memory, native melee and anger stay authoritative and no attribute or damage is
    // written.
    record Margin(double pull,double push){}
    static Margin margin(String profile){
        return switch(profile){
            case "decoy"->new Margin(2.0,0);          // the decoy withdraws the farthest inside its reach
            case "hunter_flank"->new Margin(1.0,0);   // the hunter tightens its lateral one step inside
            case "ambush_flank"->new Margin(0,3.0);   // the ambush circles widest beyond the reach
            case "breach"->new Margin(0,2.0);         // the breach drives two past the reach
            default->new Margin(1.0,0);               // any other profile keeps the one-step pull-in baseline
        };
    }
    static Vec3 brainApproach(String species,String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len,reach=brainReach(species);
        var m=margin(profile);
        return switch(profile){
            case "retreat"->new Vec3(-fx*reach,0,-fz*reach);
            case "decoy"->new Vec3(-fx*Math.max(1,reach-m.pull()),0,-fz*Math.max(1,reach-m.pull()));
            case "cover"->new Vec3(-fz*reach*side,0,fx*reach*side);
            case "flank"->new Vec3(fx*lead("flank").forward()-fz*reach*side,0,fz*lead("flank").forward()+fx*reach*side);
            // The hoglin's ambush and the zoglin's hunter used to reuse the same `flank` line as their
            // rage/rage counterpart. Each now peels off on its own: the ambush circles wide and shallow
            // behind the prey, the hunter drives forward on a tighter lateral. Pure geometry; the
            // WALK_TARGET memory and native melee/anger stay authoritative.
            case "ambush_flank"->new Vec3(fx*lead("ambush_flank").forward()-fz*(reach+m.push())*side,0,fz*lead("ambush_flank").forward()+fx*(reach+m.push())*side);
            case "hunter_flank"->new Vec3(fx*lead("hunter_flank").forward()-fz*Math.max(1,reach-m.pull())*side,0,fz*lead("hunter_flank").forward()+fx*Math.max(1,reach-m.pull())*side);
            case "breach"->new Vec3(fx*(reach+m.push()),0,fz*(reach+m.push()));
            default->new Vec3(fx*reach,0,fz*reach);
        };
    }
    // The brain adapter issues a native walk order two ways — the formation fallback that parks a squad
    // member on the captain's slot, and the taught maneuver that repositions it toward the prey — and
    // both wrote the order's expiry window as a bare literal (forty ticks for the steady hold, twenty
    // for the quick reposition), so the two orders' lifetimes were anonymous numbers. Each now reads
    // its own window from one pure mapping, so a formation holds its slot longer while a maneuver
    // releases sooner for the brain to re-evaluate. Pure mapping so a test can assert the two differ;
    // the WALK_TARGET memory, native melee and anger stay authoritative and no attribute or damage is
    // written.
    // The brain walk order already carried its own expiry, but its close-enough distance — the third
    // walk-target argument that tells the brain when a walking mob has arrived — was still a bare
    // inline literal: the steady formation fallback counted a member parked within two blocks while
    // the taught maneuver released within one, so the two orders' arrival bands were anonymous
    // numbers. Each order now reads its own close-enough band from the same pure mapping. Pure so a
    // test can assert the two differ; the WALK_TARGET memory, native melee and anger stay
    // authoritative and no attribute or damage is written.
    record Order(int expiry,int closeEnough){}
    static Order order(String mode){
        return switch(mode){
            case "formation"->new Order(40,2);   // the steady captain-follow counts a wider arrival band
            case "maneuver"->new Order(20,1);    // a taught reposition releases the instant it is reached
            default->new Order(20,1);            // any other walk order keeps the brief baseline
        };
    }
    // The formation fallback used to consider a member parked on its captain's slot once it lay within
    // one shared bare nine squared blocks, so a breeze and a zoglin both stopped their escort over the
    // exact same three-block band. Each species now keeps its own squared park band — the bulky zoglin
    // needs the widest berth, the hoglin next, the brute a touch more than the baseline and the breeze
    // tucks in tightest — while the WALK_TARGET memory, native melee and anger stay authoritative and
    // no attribute or damage is written. Pure mapping so a test can assert the species differ.
    static double park(String species){
        return switch(species){
            case "minecraft:breeze"->4.0;         // the quick gust tucks in tightest
            case "minecraft:piglin_brute"->12.25; // the brute holds a wider berth
            case "minecraft:hoglin"->16.0;        // the beast next
            case "minecraft:zoglin"->20.25;       // the undead beast the widest
            default->9.0;                         // the piglin and any other species keep the baseline
        };
    }
    // The formation fallback used to be re-checked for every brain-driven species on one shared bare
    // forty-tick beat (the hook's `floorMod(tick+hash,40)` gate), so the quick breeze, the baseline
    // piglin, the brute, the hoglin beast and the undead zoglin all re-formed their escort on the exact
    // same tick and none reacted to its captain's move faster than the rest. Each species now carries
    // its own formation cadence — the breeze snaps its escort back soonest, the baseline piglin keeps
    // the forty-tick beat, the brute a touch slower, the hoglin next and the zoglin slowest — while any
    // other species keeps the baseline. Pure mapping so a test can assert the species differ; the
    // WALK_TARGET memory, native melee and anger stay authoritative and no attribute or damage is
    // written.
    static int formationEvery(String species){
        return switch(species){
            case "minecraft:breeze"->28;          // the quick gust snaps its escort back soonest
            case "minecraft:piglin_brute"->44;    // the brute a touch slower than the baseline
            case "minecraft:hoglin"->48;          // the beast next
            case "minecraft:zoglin"->52;          // the undead beast the slowest
            default->40;                          // the piglin and any other species keep the baseline
        };
    }
    // The brain adapter already gave each brain-driven species its own reach, park band and formation
    // cadence, and each walk order its own expiry, but both native WALK_TARGET writes still carried the
    // identical bare `1.0f` speed — the formation fallback and the taught maneuver — so the quick gust,
    // the baseline piglin, the heavy brute, the hoglin beast and the undead zoglin all walked at the
    // exact same fraction of their own base speed. Each species now walks at its own authored pace —
    // the quick gust dashes fastest, the baseline piglin keeps the band, the heavy brute strides slower,
    // the hoglin beast charges and the undead zoglin charges hardest — while the WALK_TARGET memory,
    // native melee and anger stay authoritative and no attribute or damage is written. Pure mapping so
    // a test can assert the species differ.
    static float brainSpeed(String species){
        return switch(species){
            case "minecraft:breeze"->1.3f;        // the quick gust dashes fastest
            case "minecraft:piglin_brute"->.95f;  // the heavy brute strides slower than the baseline
            case "minecraft:hoglin"->1.1f;        // the beast charges
            case "minecraft:zoglin"->1.15f;       // the undead beast charges hardest
            default->1.0f;                        // the piglin and any other species keep the baseline
        };
    }
    static boolean request(Mob mob,LivingEntity target,String profile){
        if(!eligible(mob,target,profile))return false;
        var level=(ServerLevel)mob.level();
        var offset=brainApproach(NativeBosses.id(mob),profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
        if(offset==null)return false;
        var at=mob.position().add(offset);
        for(int dy:new int[]{0,-1,1}){
            var p=BlockPos.containing(at.x,at.y+dy,at.z);
            if(!NativeSquads.withinRegion(level,p)||!NativeSquads.safeGround(level,p))continue;
            var pos=Vec3.atBottomCenterOf(p);
            if(!level.noCollision(mob,mob.getBoundingBox().move(pos.subtract(mob.position()))))continue;
            mob.getBrain().setMemoryWithExpiry(MemoryModuleType.WALK_TARGET,new WalkTarget(p,brainSpeed(NativeBosses.id(mob)),order("maneuver").closeEnough()),order("maneuver").expiry());
            return true;
        }
        return false;
    }
}
