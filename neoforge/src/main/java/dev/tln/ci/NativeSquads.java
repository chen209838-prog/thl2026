package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.EventHooks;
import java.util.*;
import java.util.function.Predicate;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/** Experimental all-or-nothing land squad executor. Other species await adapters. */
public final class NativeSquads {
    private static final Set<String> LAND=Set.of("minecraft:zombie","minecraft:husk","minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:wither_skeleton","minecraft:pillager","minecraft:spider","minecraft:cave_spider","minecraft:zombie_villager","minecraft:piglin","minecraft:piglin_brute","minecraft:hoglin","minecraft:zoglin","minecraft:zombified_piglin");
    public static final String ATTEMPTED="tln_ci_native_squad_attempted",LIVE="tln_ci_native_squad_live",ELIGIBLE="tln_ci_native_squad_eligible";
    private static final Logger LOGGER=LogUtils.getLogger();
    private NativeSquads(){}
    public static boolean supports(String id){return LAND.contains(id)||NativeMobility.water(id)||id.equals("minecraft:blaze");}
    // The squad muster ring used to be one fixed 2.5..7.5 band for every species, so a hoglin's squad
    // and a spider's squad closed in at exactly the same distance from their captain. Each species now
    // forms its own ring — the heavy beasts muster widest, the ranged family a wider band, the mid
    // ranks a moderate one and the crawlers tightest — while the region/ground/volume checks are
    // unchanged. Pure mapping so a test can assert the species differ; the same all-or-nothing assembly
    // runs and no attribute is written.
    record Ring(double min,double max){}
    static Ring ring(String species){
        return switch(species){
            case "minecraft:hoglin","minecraft:zoglin"->new Ring(4.0,8.5);   // the heavy beasts muster widest
            case "minecraft:guardian"->new Ring(4.0,8.0);
            case "minecraft:blaze"->new Ring(3.0,8.0);
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->new Ring(3.5,7.5);   // the ranged family a wider band
            case "minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:zombified_piglin"->new Ring(3.0,7.0);
            case "minecraft:husk"->new Ring(2.5,6.0);
            case "minecraft:spider","minecraft:cave_spider"->new Ring(2.0,5.0);   // the crawlers muster tightest
            default->new Ring(2.5,7.5);
        };
    }
    // Every captain species announced its muster with one identical reveal — a 600-tick GLOWING glow
    // no matter which species called — so a skeleton captain and a ravager captain lit up for the same
    // spell. Each species now holds its own reveal window: the heavy beasts hold the longest, the mid
    // and nether ranks a touch longer than the baseline, and the crawlers the shortest. Pure mapping so
    // a test can assert the species differ; only the same native timed effect is applied and no damage
    // or attribute is written.
    static int musterGlow(String species){
        return switch(species){
            case "minecraft:ravager"->900;                                          // the heavy ram holds the longest
            case "minecraft:hoglin","minecraft:zoglin","minecraft:guardian"->800;
            case "minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:zombified_piglin"->700;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->650;     // the ranged family a touch longer
            case "minecraft:spider","minecraft:cave_spider"->500;                    // the crawlers fade soonest
            default->600;
        };
    }
    // The muster ring also spread every species over one identical vertical band (a fixed -1..1 step),
    // so a hoglin's squad and a spider's squad stacked exactly as tall. Each species now reads its own
    // rise band — the bulky beasts stack a taller muster, the brute a shallow one, and the crawlers
    // spread dead flat — while every region/ground/volume check is unchanged. Pure mapping so a test
    // can assert the species differ; the same all-or-nothing assembly runs and no attribute is written.
    record Rise(int min,int max){}
    static Rise rise(String species){
        return switch(species){
            case "minecraft:hoglin","minecraft:zoglin"->new Rise(-1,2);      // the bulky beasts stack the tallest muster
            case "minecraft:piglin_brute"->new Rise(0,2);
            case "minecraft:spider","minecraft:cave_spider"->new Rise(0,0);  // the crawlers spread dead flat
            default->new Rise(-1,1);                                         // the baseline (also any unknown species)
        };
    }
    // A captain's muster once gated on one identical territory — two live captains within 48 blocks
    // blocked a third — so a hoglin's muster and a spider's muster were crowded out at exactly the same
    // distance and count, and no captain species owned the ground it claimed. Each species now holds its
    // own territory — the heavy beasts claim the widest, sparsest ground, the ranged and nether ranks a
    // moderate one, and the crawlers pack the densest — while the region/ground/volume checks and the
    // all-or-nothing assembly are unchanged. Pure mapping so a test can assert the species differ; no
    // attribute is written.
    record Territory(double reach,int maxCaptains){}
    static Territory territory(String species){
        return switch(species){
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin"->new Territory(64,1);   // the heavy beasts hold the widest, sparsest ground
            case "minecraft:guardian"->new Territory(60,1);
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->new Territory(56,2);   // the ranged family keep a wider watch
            case "minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:zombified_piglin","minecraft:blaze","minecraft:drowned"->new Territory(52,2);
            case "minecraft:husk"->new Territory(50,2);
            case "minecraft:spider","minecraft:cave_spider"->new Territory(36,3);                  // the crawlers pack the densest
            default->new Territory(48,2);                                                          // the baseline (also any unknown species)
        };
    }
    // The muster ring, rise and territory already differ per species, but the placement search itself
    // still ran on one identical budget — the same 96 candidate tries at one identical 2-block minimum
    // spacing for every species — so a hoglin's ranks packed exactly as tight as a spider's and no
    // species' frame told the search how much room it needs. Each species now searches its own way:
    // the bulky beasts need a wider berth and more tries to find it, the mid ranks a moderate one, and
    // the crawlers pack close on the smallest budget. Pure mapping so a test can assert the species
    // differ; the same physical region/ground/volume checks and the same all-or-nothing assembly run
    // and no attribute is written.
    record Muster(int attempts,double spacing){}
    static Muster muster(String species){
        return switch(species){
            case "minecraft:hoglin","minecraft:zoglin"->new Muster(120,3.0);                        // the bulky beasts need the widest berth
            case "minecraft:ravager"->new Muster(112,3.0);
            case "minecraft:guardian"->new Muster(104,2.8);
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->new Muster(104,2.4);    // the ranged family a wider berth
            case "minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:zombified_piglin"->new Muster(96,2.2);
            case "minecraft:husk"->new Muster(88,2.0);
            case "minecraft:spider","minecraft:cave_spider"->new Muster(72,1.5);                    // the crawlers pack the tightest
            default->new Muster(96,2.0);                                                            // the baseline (also any unknown species)
        };
    }
    static boolean withinRegion(ServerLevel level,BlockPos pos){return !level.dimension().equals(Level.OVERWORLD)||RegionPolicy.region(pos.getX()+.5,pos.getZ()+.5)>=0;}
    static String groundFailure(ServerLevel level,BlockPos pos){
        if(level.isOutsideBuildHeight(pos.below())||level.isOutsideBuildHeight(pos.above()))return "height";
        if(!level.hasChunkAt(pos)||!level.hasChunkAt(pos.below())||!level.hasChunkAt(pos.above()))return "unloaded";
        if(!level.getWorldBorder().isWithinBounds(pos))return "world border";
        if(!level.getBlockState(pos).isAir()||!level.getBlockState(pos.above()).isAir())return "not air";
        var floor=level.getBlockState(pos.below());
        if(!floor.getFluidState().isEmpty()||floor.is(Blocks.MAGMA_BLOCK)||floor.is(Blocks.CACTUS)||floor.is(Blocks.CAMPFIRE)||floor.is(Blocks.SOUL_CAMPFIRE)||floor.is(Blocks.WITHER_ROSE))return "hazardous floor";
        if(!floor.isFaceSturdy(level,pos.below(),Direction.UP))return "unsupported floor";
        return "";
    }
    static boolean safeGround(ServerLevel level,BlockPos pos){return groundFailure(level,pos).isEmpty();}
    static String placementFailure(Mob captain,BlockPos pos){
        var level=(ServerLevel)captain.level();
        if(NativeMobility.water(NativeMobility.id(captain))){
            if(!captain.isInWater())return "captain outside water";
            return NativeMobility.volume(captain,net.minecraft.world.phys.Vec3.atBottomCenterOf(pos),true)?"":"water volume";
        }
        if(NativeMobility.id(captain).equals("minecraft:blaze"))return NativeMobility.volume(captain,net.minecraft.world.phys.Vec3.atBottomCenterOf(pos),false)?"":"air volume";
        return groundFailure(level,pos);
    }
    private static List<BlockPos> spots(Mob captain,int count){
        var level=(ServerLevel)captain.level();var found=new ArrayList<BlockPos>();var rng=captain.getRandom();
        var ring=ring(NativeMobility.id(captain));var rise=rise(NativeMobility.id(captain));
        var muster=muster(NativeMobility.id(captain));
        for(int i=0;i<muster.attempts()&&found.size()<count;i++){
            double a=rng.nextDouble()*Math.PI*2,d=ring.min()+rng.nextDouble()*(ring.max()-ring.min());
            int dy=rng.nextInt(rise.max()-rise.min()+1)+rise.min();
            var p=BlockPos.containing(captain.getX()+Math.cos(a)*d,captain.getY()+dy,captain.getZ()+Math.sin(a)*d);
            if(withinRegion(level,p)&&placementFailure(captain,p).isEmpty()&&found.stream().noneMatch(q->Math.abs(q.getX()-p.getX())<muster.spacing()&&Math.abs(q.getZ()-p.getZ())<muster.spacing()))found.add(p);
        }
        return found;
    }
    public static boolean attempt(Mob captain,MobState state,RoleRegistry.Species species,CombatWorldData data){
        var n=captain.getPersistentData();
        if(n.getBoolean(ATTEMPTED)||state.extra()||!state.role().equals(species.leader())||species.leader().isEmpty()||captain.isBaby())return false;
        n.putBoolean(ATTEMPTED,true);
        captain.addEffect(new MobEffectInstance(MobEffects.GLOWING,musterGlow(state.species()),0,false,false));
        if(!n.getBoolean(ELIGIBLE)||!supports(state.species()))return false;
        var level=(ServerLevel)captain.level();
        if(level.dimension().equals(Level.OVERWORLD)&&Math.floorMod(level.getDayTime(),24000)<12000)return false;
        var territory=territory(state.species());
        int nearby=level.getEntitiesOfClass(Mob.class,captain.getBoundingBox().inflate(territory.reach()),m->m!=captain&&m.getPersistentData().getBoolean(LIVE)).size();
        if(nearby>=territory.maxCaptains())return false; // a species' own territory caps how many captains may crowd in
        return assembleAt(captain,state,species,data,spots(captain,species.slots().size()));
    }
    static boolean assembleAt(Mob captain,MobState state,RoleRegistry.Species species,CombatWorldData data,List<BlockPos> positions){
        var level=(ServerLevel)captain.level();return assembleChecked(captain,state,species,data,positions,p->withinRegion(level,p));
    }
    // Package-private region predicate is an explicit test seam; physical and budget checks are always enforced.
    static boolean assembleChecked(Mob captain,MobState state,RoleRegistry.Species species,CombatWorldData data,List<BlockPos> positions,Predicate<BlockPos> region){
        if(!supports(state.species())||state.extra()||!state.role().equals(species.leader())||species.leader().isEmpty()||captain.isBaby())return false;
        var level=(ServerLevel)captain.level();var slots=species.slots();UUID leader=captain.getUUID();
        if(captain.getPersistentData().getBoolean(LIVE)||slots.isEmpty()||positions.size()!=slots.size()||new HashSet<>(positions).size()!=positions.size()||data.hasSquad(leader)||data.memberCount()+slots.size()>64)return false;
        for(var pos:positions){
            if(!region.test(pos))return false;
            String failure=placementFailure(captain,pos);
            if(!failure.isEmpty()){LOGGER.debug("TLN squad ground rejected {}: {}",pos,failure);return false;}
        }
        if(!data.open(leader))return false;
        var created=new ArrayList<Mob>();
        try{
            for(int i=0;i<slots.size();i++){
                var e=captain.getType().create(level);if(!(e instanceof Mob member))throw new IllegalStateException("create");
                created.add(member);var p=positions.get(i);
                member.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,captain.getYRot(),0);
                if(!level.noCollision(member))throw new IllegalStateException("collision");
                var role=slots.get(i);var memberState=new MobState(state.species(),role,state.stage(),state.tier(),Optional.of(leader),true);
                memberState.write(member.getPersistentData());
                if(!data.claim(leader,role,member.getUUID(),Set.copyOf(slots)))throw new IllegalStateException("reservation");
                EventHooks.finalizeMobSpawn(member,level,level.getCurrentDifficultyAt(p),MobSpawnType.MOB_SUMMONED,null);
                if(member instanceof Zombie z)z.setBaby(false);
                if(member.isBaby())throw new IllegalStateException("baby squad member");
                if(member.isSpawnCancelled()||!level.noCollision(member)||NativeMobility.water(state.species())&&!NativeMobility.volume(member,member.position(),true)||state.species().equals("minecraft:blaze")&&!NativeMobility.volume(member,member.position(),false))throw new IllegalStateException("spawn cancelled or invalid volume");
                NativeEquipment.applyOnce(member,memberState,species);
                if(!level.addFreshEntity(member))throw new IllegalStateException("join cancelled");
            }
            new MobState(state.species(),state.role(),state.stage(),state.tier(),Optional.of(leader),false).write(captain.getPersistentData());
            for(var member:created)SquadGoals.install(member,data,species);
            captain.getPersistentData().putBoolean(LIVE,true);
            return true;
        }catch(RuntimeException e){
            for(var m:created)try{if(!m.isRemoved())m.discard();}catch(RuntimeException cleanup){LOGGER.warn("TLN rollback cleanup: {}",cleanup.toString());}
            state.write(captain.getPersistentData());captain.getPersistentData().remove(LIVE);
            data.close(leader);LOGGER.warn("TLN squad assembly rolled back: {}",e.toString());return false;
        }
    }
}
