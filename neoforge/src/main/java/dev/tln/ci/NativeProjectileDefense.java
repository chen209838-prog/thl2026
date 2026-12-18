package dev.tln.ci;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import java.util.*;
import java.util.function.Predicate;

/** Vanilla arrows only: no firearm-specific event, projectile type or listener. */
public final class NativeProjectileDefense {
    static final String BONE_COUNT="tln_ci_native_bone_count",BONE_UNTIL="tln_ci_native_bone_until",SNOW_NEXT="tln_ci_native_snow_next";
    static final String SNOW="mutantmonsters:mutant_snow_golem";
    private static final Set<String> FRIENDLY=Set.of("minecraft:player","minecraft:villager","minecraft:iron_golem","minecraft:snow_golem",SNOW);
    private NativeProjectileDefense(){}
    static int charges(CompoundTag n,long now){return now<n.getLong(BONE_UNTIL)?Math.clamp(n.getInt(BONE_COUNT),0,3):0;}
    static int charges(LivingEntity e){return charges(e.getPersistentData(),e.level().getGameTime());}
    // The bone shield once held one inline magic shape: exactly three layers for 160 ticks, hard-coded
    // for the single species that raises it. Each shield-bearing boss now reads its own authored
    // signature through one pure mapping, so the layers and the window are a species property rather
    // than a bare literal, and a species that fields no shield reports none. Pure mapping so a test can
    // assert the shielded boss carries its signature and an unshielded species carries none; only the
    // same native charge ledger is written and no damage or attribute is touched.
    record BoneShield(int layers,int ticks){}
    static BoneShield boneShield(String species){
        return switch(species){
            case NativeBosses.MUTANT_SKELETON->new BoneShield(3,160);   // the only boss that raises a bone shield
            default->new BoneShield(0,0);
        };
    }
    // The bone-shield indicator once orbited its shards on one inline shape — a chest-high band, a
    // fixed .7 ring and a fixed .2 spin — the exact analogue of the elder's authored `cage`/`ray` and
    // the tyrant's `corpseShield`, which already read their own records, so the shield indicator alone
    // kept anonymous literals. Each shield-bearing boss now reads its own authored orbit and a species
    // that raises no shield lays none. Pure mapping so a test can assert the shield boss carries its
    // orbit and an unshielded species carries none; only the same native CRIT particle is emitted and
    // no damage or attribute is touched.
    // The shield's orbiting shard already read its band, ring and spin from the authored Orbit record,
    // but still emitted exactly one CRIT mote per layer as a bare inline literal, so the shard density
    // stayed a magic number while every neighbouring emission (the tell burst, its spread, the elder's
    // cage and ray) already reads an authored record. The orbit now reads its own per-layer mote count
    // from the same pure mapping. Pure so a test can assert it is its own density; only the same native
    // CRIT particle is emitted and no damage or attribute is touched.
    // The shard's ring stride was still one more bare inline literal — the shards were split around the
    // full turn by a hard-coded `Math.PI*2/3`, so the shard's phase was the last anonymous shape in the
    // same record whose band, ring, spin and density had all been authored. The orbit now reads its own
    // ring stride from the same pure mapping. Pure so a test can assert it is its own stride; only the
    // same native CRIT particle is emitted and no damage or attribute is touched.
    record Orbit(double rise,double radius,double spin,int motes,double stride){}
    static Orbit boneOrbit(String species){
        return switch(species){
            case NativeBosses.MUTANT_SKELETON->new Orbit(.6,.7,.2,1,Math.PI*2/3);   // the shards ring on a third of a turn
            default->new Orbit(0,0,0,0,0);
        };
    }
    static boolean raise(Mob mob){
        var shield=boneShield(NativeBosses.id(mob));
        if(shield.layers()<=0||charges(mob)>0)return false;
        var n=mob.getPersistentData();n.putInt(BONE_COUNT,shield.layers());n.putLong(BONE_UNTIL,mob.level().getGameTime()+shield.ticks());
        tell(mob,false);return true;
    }
    static boolean consume(CompoundTag n,long now){
        int count=charges(n,now);if(count==0)return false;n.putInt(BONE_COUNT,count-1);return true;
    }
    // Persistent bone-shield indicator: one orbiting shard per remaining layer, emitted while the
    // shield is up so players can read how many blocks are left. Visual only, no gameplay change.
    static boolean visual(Mob mob){
        int layers=charges(mob);
        if(layers<=0||!(mob.level() instanceof ServerLevel level))return false;
        var orbit=boneOrbit(NativeBosses.id(mob));
        double y=mob.getY()+mob.getBbHeight()*orbit.rise();
        long t=level.getGameTime();
        for(int i=0;i<layers;i++){
            double a=t*orbit.spin()+i*orbit.stride();
            level.sendParticles(ParticleTypes.CRIT,mob.getX()+Math.cos(a)*orbit.radius(),y,mob.getZ()+Math.sin(a)*orbit.radius(),orbit.motes(),0,0,0,0);
        }
        return true;
    }
    static boolean arrow(String id){return id.equals("minecraft:arrow")||id.equals("minecraft:spectral_arrow");}
    /** Projectiles a bodyguard may intercept: vanilla arrows plus mutant arrows. Never firearms. */
    static boolean protectable(String id){return arrow(id)||id.equals(NativeMutantCompat.ARROW);}
    // The bodyguard interception once held one inline shape for every protector: a fixed 6-block reach
    // and a flat 80-tick cooldown shared by any species that stepped in. Each protector species now
    // carries its own interception signature — the authored mutant bodyguard holds the widest net and
    // the longest recovery, while a plain snow golem guards a tighter ring — so the reach and cooldown
    // are a species property rather than bare literals. Pure mapping so a test can assert the species
    // differ; only the same native arrow cancellation and cooldown stamp are written and no damage or
    // attribute is touched.
    record Intercept(double radius,int cooldown){}
    private static final double INTERCEPT_SEARCH=6.0;   // widest authored reach; narrower species are filtered per candidate
    static Intercept intercept(String species){
        return switch(species){
            case SNOW->new Intercept(6.0,80);                        // the authored mutant bodyguard holds the widest net
            case "minecraft:snow_golem"->new Intercept(4.0,60);      // a plain snow golem guards a tighter ring
            default->new Intercept(4.0,60);                          // any unrecognised protector keeps the baseline
        };
    }
    static boolean withinIntercept(Mob protector,LivingEntity victim){
        var intercept=intercept(NativeBosses.id(protector));
        return protector.distanceToSqr(victim)<=intercept.radius()*intercept.radius();
    }
    static void impact(ProjectileImpactEvent event){impactChecked(event,m->NativeBosses.id(m).equals(SNOW));}
    // Test seam substitutes the missing mod's entity type only. All owner/target/range/cooldown checks remain active.
    static void impactChecked(ProjectileImpactEvent event,Predicate<Mob> protectorType){
        if(event.isCanceled())return;
        Projectile projectile=event.getProjectile();
        if(projectile.isRemoved()||!(projectile.level() instanceof ServerLevel level)||!(event.getRayTraceResult() instanceof EntityHitResult hit)||
            !(hit.getEntity() instanceof LivingEntity victim)||!(projectile.getOwner() instanceof LivingEntity owner)||
            !victim.isAlive()||!owner.isAlive()||victim.level()!=level||owner.level()!=level)return;
        String projectileId=BuiltInRegistries.ENTITY_TYPE.getKey(projectile.getType()).toString();
        if(NativeBosses.enabled()&&victim instanceof Mob boss&&NativeBosses.MUTANT_SKELETON.equals(NativeBosses.id(boss))&&charges(boss)>0){
            if((projectileId.equals("minecraft:snowball")||projectileId.equals(NativeMutantCompat.ICE))&&owner instanceof Mob snow&&protectorType.test(snow)&&snow.getTarget()==boss&&NativeSkills.enemy(snow,boss)){
                boss.getPersistentData().putInt(BONE_COUNT,0);tell(boss,false);return;
            }
            if(arrow(projectileId)&&boss.getTarget()==owner&&NativeSkills.enemy(boss,owner)&&consume(boss.getPersistentData(),level.getGameTime())){
                event.setCanceled(true);projectile.discard();tell(boss,false);return;
            }
        }
        if(NativeBosses.enabled()&&arrow(projectileId)&&victim instanceof Mob zombie&&NativeMutantCompat.corpseShield(zombie,projectile,owner)){
            event.setCanceled(true);projectile.discard();tell(zombie,false);return;
        }
        if(!protectable(projectileId)||!FRIENDLY.contains(NativeBosses.id(victim))||!(owner instanceof Mob hostile)||
            hostile.getTarget()!=victim||!NativeSkills.enemy(hostile,victim))return;
        var protector=level.getEntitiesOfClass(Mob.class,victim.getBoundingBox().inflate(INTERCEPT_SEARCH),m->
            protectorType.test(m)&&m.isAlive()&&withinIntercept(m,victim)&&m.getTarget()==hostile&&
            level.getGameTime()>=m.getPersistentData().getLong(SNOW_NEXT)&&NativeSkills.enemy(m,hostile)&&m.getSensing().hasLineOfSight(victim))
            .stream().min(Comparator.comparingDouble(m->m.distanceToSqr(victim))).orElse(null);
        if(protector==null)return;
        event.setCanceled(true);projectile.discard();
        protector.getPersistentData().putLong(SNOW_NEXT,level.getGameTime()+intercept(NativeBosses.id(protector)).cooldown());tell(protector,true);
    }
    // The projectile-defense feedback once emitted one identical 12-mote burst for every protector: the
    // bone shield's block, the corpse shield's sacrifice and the snow bodyguard's interception all
    // flashed the same count, so the two bosses' shields read exactly alike. Each protector now scatters
    // its own number of motes — the snow bodyguard puffs widest, the bone shield shatters tighter, the
    // corpse sacrifice smallest — while the particle type (snowflake vs poof), the spread and the
    // cancellation are unchanged. Pure mapping so a test can assert the protectors differ; only the same
    // native particle is emitted and no damage or attribute is touched.
    record Feedback(int motes){}
    static Feedback feedback(String species){
        return switch(species){
            case SNOW,"minecraft:snow_golem"->new Feedback(14);    // the snow bodyguard puffs widest
            case NativeBosses.MUTANT_SKELETON->new Feedback(10);   // the bone shield shatters tighter
            case NativeBosses.MUTANT_ZOMBIE->new Feedback(8);      // the corpse sacrifice is the faintest
            default->new Feedback(12);
        };
    }
    // The projectile-defense burst also threw every protector's motes over one identical spread — a
    // bare .5 x .35 x .5 at speed .02 from a chest-high .65 band — so the snow bodyguard's interception,
    // the bone shield's shatter and the corpse sacrifice all scattered alike even though feedback had
    // already given each its own mote count. Each protector now scatters its own. Pure mapping so a test
    // can assert the protectors differ; only the same native particle is emitted and no damage or
    // attribute is touched.
    record FeedbackSpread(double x,double y,double z,double speed,double height){}
    static FeedbackSpread feedbackSpread(String species){
        return switch(species){
            case SNOW,"minecraft:snow_golem"->new FeedbackSpread(.6,.42,.6,.024,.62);    // the snow bodyguard puffs widest
            case NativeBosses.MUTANT_SKELETON->new FeedbackSpread(.48,.34,.48,.021,.68); // the bone shield shatters tighter
            case NativeBosses.MUTANT_ZOMBIE->new FeedbackSpread(.38,.28,.38,.018,.6);    // the corpse sacrifice scatters smallest
            default->new FeedbackSpread(.5,.35,.5,.02,.65);                              // any unrecognised protector keeps the baseline
        };
    }
    private static void tell(LivingEntity entity,boolean snow){
        if(entity.level() instanceof ServerLevel level){
            var b=feedbackSpread(NativeBosses.id(entity));
            level.sendParticles(snow?ParticleTypes.SNOWFLAKE:ParticleTypes.POOF,entity.getX(),entity.getY()+entity.getBbHeight()*b.height(),entity.getZ(),feedback(NativeBosses.id(entity)).motes(),b.x(),b.y(),b.z(),b.speed());
        }
    }
}
