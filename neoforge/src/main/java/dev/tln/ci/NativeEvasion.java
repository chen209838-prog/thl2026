package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/**
 * Hit-and-run evasion for the hostile job humanoids. When one of them is struck by anything that is
 * not a direct melee blow — an arrow, a bullet from a firearm mod, a blast — it throws a short
 * sidestep across the line of attack, and when the blows keep landing it looks for a spot that
 * breaks the attacker's own line of sight and hauls there. Every write is either a plain
 * deltaMovement nudge or our own MOVE Goal at the lowest goal priority, so the job skills (which run
 * on higher-priority goals) always win; no navigation contract, damage or attribute is touched. All
 * thresholds are pure mappings so a GameTest can assert the species differ.
 */
public final class NativeEvasion {
    /** The strafe window ends at this game time; only written, never a native key. */
    static final String UNTIL="tln_ci_native_evade_until";
    /** The chosen dodge side (+1/-1), flipped on every fresh hit so the dodger jinks left, then right. */
    static final String SIDE="tln_ci_native_evade_side";
    /** Non-melee blows taken back to back; reaching the species threshold sends the dodger to cover. */
    static final String STREAK="tln_ci_native_evade_streak";
    static final String STREAK_UNTIL="tln_ci_native_evade_streak_until";
    static final String COVER_UNTIL="tln_ci_native_evade_cover_until";
    static final String COVER_NEXT="tln_ci_native_evade_cover_next";
    /** Hostile job ground-dwellers that read the battlefield and dodge. Other species await adapters. */
    private static final Set<String> DODGERS=Set.of(
        "minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:drowned",
        "minecraft:skeleton","minecraft:stray","minecraft:bogged",
        "minecraft:pillager","minecraft:vindicator","minecraft:wither_skeleton",
        "minecraft:piglin","minecraft:piglin_brute","minecraft:zombified_piglin",
        "minecraft:witch","minecraft:evoker");
    static boolean enabled(){return NativeConfig.feature("tln.ci.disableEvasion",NativeConfig.EVASION);}
    static boolean dodger(String species){return DODGERS.contains(species);}
    // A direct melee blow lands from a body the attacker is holding against the victim, so its direct
    // entity is the attacker itself; an arrow, a firearm round, a thrown potion or a blast all arrive
    // through something that is not a living hand. Projectiles and explosions are keyed off their own
    // damage-type tags — a blast's direct entity is still the living exploder, so the tag is the only
    // reliable tell. Environmental damage (fall, fire, drowning) carries no attacker at all and is left
    // alone. Pure predicate so a test can assert the split without a world.
    static boolean nonMelee(DamageSource source){
        if(source==null)return false;
        if(source.is(DamageTypeTags.IS_PROJECTILE)||source.is(DamageTypeTags.IS_EXPLOSION))return true; // an arrow, bullet or blast
        if(source.getEntity()==null)return false;                                                     // environmental damage: nothing to dodge
        return !(source.getDirectEntity() instanceof LivingEntity);                                    // a direct body blow is melee
    }
    // The sidestep used one identical window for every dodger, so a lumbering brute and a skittering
    // skeleton both jinked for the same spell. Each species now reads its own — the quick ranged ranks
    // stay light on their feet longest, the heavy ranks barely twitch. Pure mapping so a test can
    // assert the species differ; only the same deltaMovement nudge is written later.
    static int window(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->14;   // the ranged ranks jink longest
            case "minecraft:piglin","minecraft:zombified_piglin","minecraft:wither_skeleton","minecraft:witch","minecraft:evoker"->12;
            case "minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:drowned"->10;
            default->8;                                                          // the heavy ranks barely twitch
        };
    }
    // The sidestep push was one bare inline literal. Each species now throws its own weight sideways.
    // Pure mapping so a test can assert the species differ; only a deltaMovement nudge is written.
    static double speed(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:witch","minecraft:evoker"->.34;
            case "minecraft:piglin","minecraft:zombified_piglin","minecraft:wither_skeleton"->.30;
            case "minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:drowned"->.28;
            default->.24;                                                        // the heavy ranks push off shortest
        };
    }
    // The sidestep re-fires on one identical cadence for everyone; each species now jinks on its own
    // beat. Pure mapping so a test can assert the species differ; only the same nudge is written.
    static int strafeEvery(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->3;     // the ranged ranks jink soonest
            case "minecraft:piglin","minecraft:zombified_piglin","minecraft:wither_skeleton"->4;
            case "minecraft:witch","minecraft:evoker"->5;
            default->6;                                                          // the heavy ranks jink slowest
        };
    }
    // Two blows count as "back to back" only within one window, which used to be the same for everyone,
    // so a skittering skeleton and a plodding brute chained their cover reaction on the identical beat.
    // Each species now reads its own window. Pure mapping so a test can assert the species differ.
    static int streakWindow(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->40;    // the ranged ranks remember the volley longest
            case "minecraft:piglin","minecraft:zombified_piglin","minecraft:wither_skeleton","minecraft:witch","minecraft:evoker"->34;
            default->28;                                                          // the heavy ranks forget soonest
        };
    }
    // The number of back-to-back blows that sends a dodger diving for cover used to be one identical
    // count. Each species now holds its own nerve — the ranged ranks break soonest, the heavy ranks
    // endure. Pure mapping so a test can assert the species differ.
    static int streakThreshold(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:witch","minecraft:evoker"->2; // the ranged ranks bolt after two
            case "minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:drowned"->3;
            default->4;                                                               // the heavy ranks endure the longest
        };
    }
    // The cover-seeking spell and its re-try throttle were one identical pair for everyone. Each
    // species now commits its own: the ranged ranks search longer and re-scan sooner, the heavy ranks
    // give up quick and re-scan late. Pure mapping so a test can assert the species differ.
    static int coverSeek(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->100;   // the ranged ranks keep looking longest
            case "minecraft:piglin","minecraft:zombified_piglin","minecraft:wither_skeleton","minecraft:witch","minecraft:evoker"->80;
            default->60;                                                           // the heavy ranks give up quick
        };
    }
    static int coverEvery(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->14;    // the ranged ranks re-scan soonest
            case "minecraft:piglin","minecraft:zombified_piglin","minecraft:wither_skeleton","minecraft:witch","minecraft:evoker"->18;
            default->22;                                                           // the heavy ranks re-scan slowest
        };
    }
    // How far out a dodger looks for a cover cell was one identical reach. Each species now reads its
    // own: the heavy ranks cover the widest ground, the skirmishers tuck in. Pure mapping so a test can
    // assert the species differ.
    static double coverReach(String species){
        return switch(species){
            case "minecraft:piglin_brute","minecraft:vindicator","minecraft:evoker"->5.0;   // the broad ranks cover the widest ground
            case "minecraft:zombie","minecraft:husk","minecraft:drowned","minecraft:wither_skeleton","minecraft:witch"->4.0;
            default->3.0;                                                                   // the lean skirmishers tuck in
        };
    }
    // The cover cell only counts when it breaks the attacker's own line of sight, so the dodger must
    // find a spot a block stands between it and the shooter. Pure geometry over a world, so a GameTest
    // can wall the attacker off and assert the cell it reads back.
    static boolean brokeLine(ServerLevel level,LivingEntity attacker,BlockPos pos,Mob mob){
        var eye=Vec3.atBottomCenterOf(pos).add(0,mob.getBbHeight()*.9,0);
        var hit=level.clip(new ClipContext(attacker.getEyePosition(),eye,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob));
        return hit.getType()==HitResult.Type.BLOCK;
    }
    /** Pure: the unit vector 90 degrees off the line toward the target, on the chosen side. */
    static Vec3 lateral(Mob mob,LivingEntity target,int side){
        double dx=target.getX()-mob.getX(),dz=target.getZ()-mob.getZ(),len=Math.hypot(dx,dz);
        if(len<.1)return Vec3.ZERO;
        return new Vec3(-dz/len*side,0,dx/len*side);
    }
    // A non-melee blow: flip the dodge side, open the sidestep window, and chain a streak. Enough blows
    // in a row open the cover-seeking window instead. Called straight off the damage hook; only our own
    // keys are written and no damage or attribute is touched.
    void hit(Mob mob,DamageSource source){
        if(!enabled()||!nonMelee(source)||!(mob.level() instanceof ServerLevel))return;
        if(!mob.getPersistentData().contains(MobState.KEY))return;
        String species=NativeBosses.id(mob);
        if(!dodger(species))return;
        var n=mob.getPersistentData();
        long now=mob.level().getGameTime();
        int side=-(n.contains(SIDE)?n.getInt(SIDE):(mob.getUUID().hashCode()&1)==0?1:-1);
        n.putInt(SIDE,side);
        n.putLong(UNTIL,now+window(species));
        int streak=now<=n.getLong(STREAK_UNTIL)?n.getInt(STREAK)+1:1;
        n.putInt(STREAK,streak);
        n.putLong(STREAK_UNTIL,now+streakWindow(species));
        if(streak>=streakThreshold(species)){
            n.putInt(STREAK,0);
            n.putLong(COVER_UNTIL,now+coverSeek(species));
            n.putLong(COVER_NEXT,0);
        }
    }
    // Called once per server tick after the native AI has stepped. While a cover window is open the
    // dodger hauls for a spot that breaks the shooter's line of sight (through our own low-priority
    // MOVE Goal); otherwise it throws a short sidestep across the line of attack. Yields entirely while
    // a job skill is winding up or a guard is braced, so the job traits stay the higher priority.
    void tick(ServerLevel level,Mob mob,MobState state,int tick,NativeSkills skills){
        if(!enabled()||!dodger(state.species())||!mob.isAlive()||mob.isRemoved()||mob.isPassenger()||mob.isVehicle())return;
        if(skills.casting(mob)||skills.guarding(mob))return;                // the job skills run on higher-priority goals
        var target=NativeBrainTactics.target(mob);
        if(target==null||!target.isAlive()||target.level()!=level)return;
        var n=mob.getPersistentData();
        long now=level.getGameTime();
        if(now<n.getLong(COVER_UNTIL)){
            if(now>=n.getLong(COVER_NEXT)&&seekCover(level,mob,target,state.species()))
                n.putLong(COVER_NEXT,now+coverEvery(state.species()));      // throttle the next scan
            return;
        }
        if(now>=n.getLong(UNTIL))return;
        if(Math.floorMod(tick+mob.getUUID().hashCode(),strafeEvery(state.species()))!=0)return;
        var dir=lateral(mob,target,n.getInt(SIDE));
        if(dir==Vec3.ZERO)return;
        mob.setDeltaMovement(dir.x*speed(state.species()),mob.getDeltaMovement().y,dir.z*speed(state.species()));
    }
    private boolean seekCover(ServerLevel level,Mob mob,LivingEntity target,String species){
        double reach=coverReach(species);
        for(double d:new double[]{reach,reach*.6}){
            for(int s:new int[]{1,-1}){
                var v=lateral(mob,target,s);
                if(v==Vec3.ZERO)continue;
                var at=mob.position().add(v.x*d,0,v.z*d);
                for(int dy:new int[]{0,-1,1}){
                    var pos=BlockPos.containing(at.x,at.y+dy,at.z);
                    if(!NativeSquads.withinRegion(level,pos)||!NativeSquads.safeGround(level,pos))continue;
                    var v3=Vec3.atBottomCenterOf(pos);
                    if(!level.noCollision(mob,mob.getBoundingBox().move(v3.subtract(mob.position()))))continue;
                    if(!brokeLine(level,target,pos,mob))continue;           // only a cell that breaks the shot counts
                    return offer(mob,v3,species);
                }
            }
        }
        return false;
    }
    private static boolean offer(Mob mob,Vec3 at,String species){
        var existing=mob.goalSelector.getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof Cover).map(g->(Cover)g).findFirst();
        Cover goal=existing.orElseGet(()->{var g=new Cover(mob);mob.goalSelector.addGoal(4,g);return g;});
        return goal.offer(at,coverSeek(species));
    }
    /** Our own MOVE Goal, one rung below the job maneuvers, so a job trait always outranks a dodge. */
    static final class Cover extends Goal{
        private final Mob mob;private Vec3 destination;private long expires;private boolean moving;
        Cover(Mob mob){this.mob=mob;setFlags(EnumSet.of(Flag.MOVE));}
        boolean offer(Vec3 at,int hold){
            if(moving||destination!=null&&mob.level().getGameTime()<expires)return false;
            destination=at;expires=mob.level().getGameTime()+hold;return true;
        }
        private boolean valid(){return destination!=null&&mob.level().getGameTime()<expires&&mob.distanceToSqr(destination)>1.0;}
        @Override public boolean canUse(){return valid();}
        @Override public void start(){moving=valid()&&mob.getNavigation().moveTo(destination.x,destination.y,destination.z,1.0);}
        @Override public boolean canContinueToUse(){return moving&&valid()&&!mob.getNavigation().isDone();}
        @Override public void stop(){
            if(moving)mob.getNavigation().stop();
            moving=false;destination=null;
        }
    }
}
