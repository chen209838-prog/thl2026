package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import java.lang.reflect.Field;
import java.util.*;
import org.slf4j.Logger;

/** Optional integration against the actual 1.21.1 Mutant Monsters registry and TrackSummonerGoal. */
public final class NativeMutantCompat {
    static final String MINION="tln_ci_native_mutant_summoner",NO_REWARD="tln_ci_native_no_reward",LIVES="tln_ci_native_last_lives",DOWN="tln_ci_native_downed";
    static final String ARROW="mutantmonsters:mutant_arrow",ICE="mutantmonsters:throwable_block";
    private static final String TRACK="fuzs.mutantmonsters.world.entity.ai.goal.TrackSummonerGoal";
    private static final Set<String> SUMMONER_HOSTS=Set.of("minecraft:zombie","minecraft:husk","minecraft:zombie_villager");
    private static final Logger LOGGER=LogUtils.getLogger();
    private static boolean warned;
    private NativeMutantCompat(){}
    // The summoner-identify scan and the tyrant lifecycle vigil were both re-run for every mob on one
    // shared bare twenty-tick poll (the hook's `floorMod(tick+hash,20)` gate), so the husk, the plain
    // zombie, the zombie villager host and the downed tyrant were all re-read on the exact same beat.
    // Each species now keeps its own scan cadence — the tyrant watches its lives quickest, the villager
    // host re-reads its summon soonest, the husk shrugs the slowest — while the plain zombie and any
    // species outside the summoner family keep the baseline. Pure mapping so a test can assert the
    // species never collapse onto one beat; the read-only native lifecycle inspection and the existing
    // summoner-goal hook stay authoritative and no lives, attribute or damage is ever written.
    static int scanEvery(String species){
        return switch(species){
            case NativeBosses.MUTANT_ZOMBIE->16;   // the tyrant watches its lives quickest
            case "minecraft:zombie_villager"->18;  // the villager host re-reads its summon soonest
            case "minecraft:husk"->24;             // the husk shrugs the slowest
            default->20;                           // the plain zombie and any other species keep the baseline
        };
    }
    static void identify(Mob mob){
        if(!SUMMONER_HOSTS.contains(NativeBosses.id(mob))||mob.getPersistentData().hasUUID(MINION))return;
        for(var wrapped:mob.goalSelector.getAvailableGoals()){
            var goal=wrapped.getGoal();if(!goal.getClass().getName().equals(TRACK))continue;
            try{
                Field field=goal.getClass().getDeclaredField("mutantZombie");field.setAccessible(true);
                if(field.get(goal) instanceof Mob owner&&NativeBosses.MUTANT_ZOMBIE.equals(NativeBosses.id(owner))){
                    var n=mob.getPersistentData();n.putUUID(MINION,owner.getUUID());n.putBoolean(NO_REWARD,true);
                    for(var slot:EquipmentSlot.values())mob.setDropChance(slot,0);
                }
            }catch(ReflectiveOperationException|RuntimeException e){if(!warned){warned=true;LOGGER.warn("TLN mutant summon hook unavailable: {}",e.toString());}}
            return;
        }
    }
    static boolean minion(Mob mob,Mob boss){
        var n=mob.getPersistentData();
        return mob.isAlive()&&n.hasUUID(MINION)&&n.getUUID(MINION).equals(boss.getUUID())&&mob.level()==boss.level();
    }
    static List<Mob> minions(Mob boss,double radius){
        if(!(boss.level() instanceof ServerLevel level))return List.of();
        return level.getEntitiesOfClass(Mob.class,boss.getBoundingBox().inflate(radius),m->minion(m,boss)&&boss.distanceToSqr(m)<=radius*radius);
    }
    /** Wider, idle-inclusive horde call: commands up to max existing minions onto the boss target for the given hold. */
    static int horde(Mob boss,LivingEntity target,double radius,int max,int ticks){
        if(!NativeBosses.MUTANT_ZOMBIE.equals(NativeBosses.id(boss))||!boss.isAlive()||target==null||!(boss.level() instanceof ServerLevel level))return 0;
        var list=minions(boss,radius);
        list.sort(Comparator.comparingDouble(m->m.distanceToSqr(boss)));
        int count=0;
        var mark=NativeBossActions.musterMark("mutant_horde");
        for(var minion:list){
            if(count>=max)break;
            var n=minion.getPersistentData();
            n.putUUID(NativeTactics.ORDER_TARGET,target.getUUID());n.putLong(NativeTactics.ORDER_UNTIL,level.getGameTime()+ticks);
            level.sendParticles(ParticleTypes.ENCHANT,minion.getX(),minion.getY()+mark.height(),minion.getZ(),NativeBossActions.muster("mutant_horde").motes(),mark.spread(),mark.spread(),mark.spread(),mark.speed());
            count++;
        }
        return count;
    }
    static boolean noReward(Entity entity){return NativeIllusions.illusion(entity)||entity.getPersistentData().getBoolean(NO_REWARD);}
    // The tyrant's revive synergy used to surge every surviving minion for one identical 100-tick
    // speed window and re-point all of them for the same 100 ticks, so the husk, the plain zombie and
    // the zombie villager all rejoined the fight exactly the same way. Each minion species now surges
    // on its own window — the husk shrugs off the downing longest, the plain zombie holds the
    // baseline, the zombie villager rallies briefly. Pure mapping so a test can assert the species
    // differ; only the native timed MOVEMENT_SPEED effect and the same existing order keys are
    // written and no attribute, damage or lives are ever touched.
    static int reviveSurge(String species){
        return switch(species){
            case "minecraft:husk"->140;
            case "minecraft:zombie_villager"->70;
            default->100;   // the plain zombie and any unrecognised minion keep the baseline
        };
    }
    // The tyrant's downing vigil used to march every idle nearby guard back onto the boss over one
    // anonymous nine-block squared reach (a bare inline >9), so the husk, the plain zombie and the
    // zombie villager all closed in from the exact same standoff. Each minion species now keeps its
    // own vigil band — the husk holds a wider watch, the zombie villager huddles in tightest, the
    // plain zombie keeps the baseline. Pure mapping so a test can assert the species differ; only
    // the same native MOVE goal request is issued and no attribute, damage or lives are ever touched.
    static double guardClose(String species){
        return switch(species){
            case "minecraft:husk"->12.25;          // the husk keeps the widest vigil
            case "minecraft:zombie_villager"->4.0; // the villager huddles in tightest
            default->9.0;                          // the plain zombie and any unrecognised minion keep the baseline
        };
    }
    // The tyrant's downing vigil already gave each minion species its own standoff band (guardClose),
    // but the march itself was still issued at one shared bare `1` speed, so the husk, the plain zombie
    // and the zombie villager all padded back onto the boss at the exact same pace. Each minion species
    // now pads back at its own pace — the zombie villager scurries back quickest, the husk trudges its
    // wider vigil slower — while the plain zombie and any unrecognised minion keep the baseline. Pure
    // mapping so a test can assert the species differ; only the same native MOVE goal request is issued
    // and no attribute, damage or lives are ever touched.
    static double guardSpeed(String species){
        return switch(species){
            case "minecraft:zombie_villager"->1.15; // the villager scurries back quickest
            case "minecraft:husk"->.9;              // the husk trudges its wider vigil slower
            default->1.0;                           // the plain zombie and any unrecognised minion keep the baseline
        };
    }
    // The tyrant's downing-and-revive talent mustered its minions over a bare inline eight blocks — used
    // at both the downing guard and the revive surge — and flared its comeback with a bare inline
    // twenty-four ENCHANT motes, the same summoner whose skill musters already read their own authored
    // reaches (musterReach) and muzzle (muster). The revive now reads its own authored signature from
    // one pure mapping, so the guard reach and the comeback flare are a species property rather than
    // anonymous numbers; a species that fields no revive summons nothing. Pure mapping so a test can
    // assert the revive differs from the skill musters; only the same native MOVEMENT_SPEED surge, the
    // same order keys and the same ENCHANT motes are written and no attribute, damage or lives are
    // ever touched.
    record Revive(double reach,int motes){}
    static Revive revive(String species){
        return switch(species){
            case NativeBosses.MUTANT_ZOMBIE->new Revive(8,24);   // the tyrant musters its guards and flares its comeback
            default->new Revive(0,0);                            // a species with no revive summons nothing
        };
    }
    // The tyrant's comeback flare already read its guard reach and its mote count from revive(species),
    // but the burst itself was still thrown from a bare inline `+1` body offset over a bare inline
    // `.8`-wide scatter at `.03` — the last anonymous comeback burst in the summoner's kit, while its
    // every muster mark already reads an authored envelope (musterMark). The flare now reads its own
    // authored envelope from one pure mapping. Pure so a test can assert it differs from the skill
    // muster marks; only the same native ENCHANT motes are sent and no attribute, damage or lives are
    // ever written.
    record ReviveFlare(double height,double spread,double speed){}
    static ReviveFlare reviveFlare(String species){
        return switch(species){
            case NativeBosses.MUTANT_ZOMBIE->new ReviveFlare(1.0,.8,.03);   // the tyrant flares its comeback wide and fast
            default->new ReviveFlare(0,0,0);                                // a species with no revive flares nothing
        };
    }
    static void lifecycle(Mob boss){
        if(!NativeBosses.MUTANT_ZOMBIE.equals(NativeBosses.id(boss))||!(boss.level() instanceof ServerLevel level))return;
        // The upstream NBT contains Lives and VanishTime. Read-only; never write lives/death timers.
        CompoundTag nativeData=new CompoundTag();boss.addAdditionalSaveData(nativeData);
        if(!nativeData.contains("Lives"))return;
        var n=boss.getPersistentData();int lives=nativeData.getInt("Lives");
        var revive=revive(NativeBosses.id(boss));
        if(!boss.isAlive()&&lives>0){
            n.putBoolean(DOWN,true);
            // Existing native summoner goal remains authoritative. Position nearby minions defensively.
            for(var guard:minions(boss,revive.reach()))if(guard.getTarget()==null&&guard.distanceToSqr(boss)>guardClose(NativeBosses.id(guard)))guard.getNavigation().moveTo(boss,guardSpeed(NativeBosses.id(guard)));
        }else if(boss.isAlive()&&n.getBoolean(DOWN)){
            n.remove(DOWN);var flare=reviveFlare(NativeBosses.id(boss));level.sendParticles(ParticleTypes.ENCHANT,boss.getX(),boss.getY()+flare.height(),boss.getZ(),revive.motes(),flare.spread(),flare.spread(),flare.spread(),flare.speed());
            // Revive synergy: surviving minions surge and rejoin the fight, driven by the boss target.
            var t=boss.getTarget();
            for(var minion:minions(boss,revive.reach())){
                int surge=reviveSurge(NativeBosses.id(minion));
                minion.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,surge,0,false,false,false));
                if(t!=null&&NativeSkills.enemy(minion,t)){
                    var mn=minion.getPersistentData();mn.putUUID(NativeTactics.ORDER_TARGET,t.getUUID());mn.putLong(NativeTactics.ORDER_UNTIL,level.getGameTime()+surge);
                }
            }
        }
        n.putInt(LIVES,lives);
    }
    static boolean sacrifice(Mob boss){
        if(!NativeBosses.MUTANT_ZOMBIE.equals(NativeBosses.id(boss))||!boss.isAlive()||boss.isOnFire()||boss.getHealth()>=boss.getMaxHealth())return false;
        var m=minions(boss,NativeBossActions.musterReach("mutant_consume")).stream().min(Comparator.comparingDouble(x->x.distanceToSqr(boss))).orElse(null);
        if(m==null)return false;
        m.discard();boss.heal(2); // same amount as upstream periodic regeneration, never adds lives
        return true;
    }
    // The tyrant's corpse shield once scanned with bare inline literals — a four-block search, a
    // half-angle front cone and a 120-tick re-arm — the very shape the snow bodyguard's interception
    // and the bonelord's bone shield already read from their authored records, yet the third
    // projectile protector kept anonymous numbers. The corpse shield now reads its own authored
    // signature. Pure mapping so a test can assert the three protectors differ; only the same native
    // projectile cancellation and cooldown stamp are written, the nearest front minion is still
    // discarded and no damage is ever written.
    record CorpseShield(double radius,double front,int cooldown){}
    static CorpseShield corpseShield(String species){
        return switch(species){
            case NativeBosses.MUTANT_ZOMBIE->new CorpseShield(4.0,.5,120);   // the tyrant steps a front bodyguard in
            default->new CorpseShield(0,1,0);                                // a species with no corpse shield carries none
        };
    }
    static boolean corpseShield(Mob boss,Projectile p,LivingEntity owner){
        if(!NativeBosses.MUTANT_ZOMBIE.equals(NativeBosses.id(boss))||boss.getTarget()!=owner||!NativeSkills.enemy(boss,owner))return false;
        var profile=corpseShield(NativeBosses.id(boss));
        if(profile.radius()<=0)return false;
        var n=boss.getPersistentData();long now=boss.level().getGameTime();
        if(now<n.getLong("tln_ci_native_corpse_shield_next"))return false;
        var incoming=owner.position().subtract(boss.position()).normalize();
        var shield=minions(boss,profile.radius()).stream().filter(m->m.position().subtract(boss.position()).normalize().dot(incoming)>profile.front()).min(Comparator.comparingDouble(m->m.distanceToSqr(boss))).orElse(null);
        if(shield==null)return false;
        shield.discard();n.putLong("tln_ci_native_corpse_shield_next",now+profile.cooldown());return true;
    }
}
