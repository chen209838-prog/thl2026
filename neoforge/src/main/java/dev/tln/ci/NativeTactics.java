package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.function.Predicate;

/** Tactical requests are transient, bounded, and owned by a MOVE Goal. */
public final class NativeTactics {
    static final String ORDER_TARGET="tln_ci_native_order_target", ORDER_UNTIL="tln_ci_native_order_until";
    private static final Set<String> LAND=Set.of("minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:pillager","minecraft:vindicator","minecraft:wither_skeleton","minecraft:spider","minecraft:cave_spider","minecraft:ravager","minecraft:zombified_piglin","minecraft:evoker","minecraft:creeper");
    private static final Set<String> MOVES=Set.of("advance","dust_advance","breach","retreat","flank","cover","decoy","ambush_flank","hunter_flank");
    private NativeTactics(){}
    static boolean movement(String profile){return MOVES.contains(profile);}
    static boolean command(String profile){return profile.equals("rally")||profile.equals("mark")||profile.equals("chain_signal");}
    // The command roles used to share one order shape: rally gathered at 16 blocks for 80 ticks while
    // mark and chain_signal were byte-identical (12 blocks for 100 ticks). Each now carries its own
    // order: rally gathers the widest squad for the shortest window, mark pins a focused order, and
    // chain_signal calls the tightest, longest synchronisation. Pure mapping so a test can assert the
    // three are distinct; the same order keys are written and no damage is ever written.
    record Order(double radius,int ticks){}
    static Order commandOrder(String profile){
        return switch(profile){
            case "rally"->new Order(16,80);
            case "mark"->new Order(12,100);
            case "chain_signal"->new Order(8,120);
            default->null;
        };
    }
    // The three command profiles also ordered one identical eight-ally muster cap no matter how wide
    // their gathering reached, so a rally, a focused mark and a chain signal all called the exact same
    // number of squadmates even though their radii already differ. Each now caps its own muster: the
    // rally sweeps in the most, the focused mark holds the baseline, and the tight chain signal syncs
    // the fewest. Pure mapping so a test can assert the three differ; issue writes only the same order
    // keys and no damage.
    static int commandMax(String profile){
        return switch(profile){
            case "rally"->10;         // the rally sweeps in the most squadmates
            case "chain_signal"->6;   // the tight synchronisation calls the fewest
            default->8;               // the focused mark and any other command keep the baseline
        };
    }
    // A captain's rally is its own: each captain species gathers its squad over its own radius and
    // window instead of all sharing the base `rally` shape, and the three `mark` bearers likewise pin
    // their own focus. Profiles without a per-species split keep their base order. Pure mapping so a
    // test can assert the species differ; issue writes only the same order keys and no damage.
    static Order order(String species,String profile){
        // The three `mark` (聚焦标记) bearers used to issue one identical focus order (12 blocks / 100t).
        // Each now pins its own: the skeleton's tactical mark holds a mid lane, the pillager's
        // demolition mark spreads widest and briefly, the shulker's tracker mark stays the tightest and
        // longest. Other command profiles keep their base order. Pure mapping so a test can assert the
        // three differ; issue writes only the same native order keys and no damage.
        if(profile.equals("mark"))return switch(species){
            case "minecraft:skeleton"->new Order(12,100);
            case "minecraft:pillager"->new Order(14,96);
            case "minecraft:shulker"->new Order(10,104);
            default->commandOrder("mark");
        };
        if(!profile.equals("rally"))return commandOrder(profile);
        // The three bosses that field a rally (尸骸暴君/白骨君王/深海君主) used to fall through to the base
        // captain rally (16 blocks / 80t), so all three mustered their minions on one identical order.
        // Each now gathers its own: the 尸骸暴君 sweeps the widest horde call briefly, the 白骨君王 holds
        // its summons on the longest leash, and the 深海君主 musters widest of all across the water. Pure
        // mapping so a test can assert the bosses differ; issue writes only the same order keys and no
        // damage.
        return switch(species){
            case NativeBosses.MUTANT_ZOMBIE->new Order(24,72);
            case NativeBosses.MUTANT_SKELETON->new Order(18,120);
            case NativeBosses.ELDER->new Order(28,96);
            case "minecraft:zombie"->new Order(16,80);
            case "minecraft:husk"->new Order(15,82);
            case "minecraft:drowned"->new Order(14,84);
            case "minecraft:zombie_villager"->new Order(15,78);
            case "minecraft:skeleton"->new Order(18,76);
            case "minecraft:stray"->new Order(20,74);
            case "minecraft:bogged"->new Order(13,86);
            case "minecraft:spider"->new Order(12,88);
            case "minecraft:cave_spider"->new Order(11,90);
            case "minecraft:witch"->new Order(17,72);
            case "minecraft:pillager"->new Order(19,70);
            case "minecraft:evoker"->new Order(22,68);
            case "minecraft:piglin"->new Order(16,79);
            case "minecraft:piglin_brute"->new Order(18,77);
            case "minecraft:wither_skeleton"->new Order(20,75);
            case "minecraft:blaze"->new Order(14,83);
            case "minecraft:hoglin"->new Order(21,73);
            case "minecraft:zoglin"->new Order(23,71);
            case "minecraft:zombified_piglin"->new Order(16,81);
            case "minecraft:guardian"->new Order(17,85);
            case "minecraft:shulker"->new Order(19,69);
            case "minecraft:breeze"->new Order(13,87);
            default->commandOrder("rally");
        };
    }
    static boolean canMove(Mob mob){
        return LAND.contains(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())&&!mob.isPassenger()&&!mob.isVehicle()&&!mob.isInWater();
    }
    static boolean supports(String species,String profile){return command(profile)||movement(profile)&&LAND.contains(species);}
    static boolean ordered(Mob mob,LivingEntity target){
        var n=mob.getPersistentData();
        return n.hasUUID(ORDER_TARGET)&&n.getUUID(ORDER_TARGET).equals(target.getUUID())&&mob.level().getGameTime()<n.getLong(ORDER_UNTIL);
    }
    static int issue(Mob source,LivingEntity target,String profile){
        var order=order(NativeBosses.id(source),profile);
        if(order==null||NativeBrainTactics.target(source)!=target||!NativeSkills.enemy(source,target))return 0;
        var level=(ServerLevel)source.level();double radius=order.radius();
        int count=0;
        for(var ally:level.getEntitiesOfClass(Mob.class,source.getBoundingBox().inflate(radius),m->
            m!=source&&m.isAlive()&&m.distanceToSqr(source)<=radius*radius&&NativeBrainTactics.target(m)==target&&NativeSkills.allied(source,m)&&
            m.getPersistentData().getBoolean(NativeEquipment.DONE)&&MobState.read(m.getPersistentData()).filter(s->!s.role().isEmpty()).isPresent())){
            if(count>=commandMax(profile))break;
            if(!NativeSkills.enemy(ally,target))continue;
            var n=ally.getPersistentData();n.putUUID(ORDER_TARGET,target.getUUID());
            n.putLong(ORDER_UNTIL,level.getGameTime()+order.ticks());count++;
        }
        return count;
    }
    // The `cover` role's assault-partner search used one fixed 12-block net (`inflate(12)` / `<=144`)
    // for every species, so a ravager looking for its covering partner scanned exactly as far as a
    // spider. Each species now reads its own partner reach — the heavy beasts watch furthest for their
    // cover and the crawlers tuck in closest. Pure mapping so a test can assert the species differ;
    // the same assault-tactic partner filter and the `ordered` shortcut are unchanged.
    static double partnerReach(String species){
        return switch(species){
            case "minecraft:ravager"->16;
            case "minecraft:hoglin","minecraft:zoglin"->15;
            case "minecraft:pillager","minecraft:vindicator"->13;
            case "minecraft:husk"->10;
            case "minecraft:spider","minecraft:cave_spider"->9;
            default->12;
        };
    }
    static boolean hasAssaultPartner(Mob mob,LivingEntity target){
        if(ordered(mob,target))return true;
        var level=(ServerLevel)mob.level();
        double reach=partnerReach(NativeBosses.id(mob));
        return !level.getEntitiesOfClass(Mob.class,mob.getBoundingBox().inflate(reach),x->x!=mob&&x.isAlive()&&x.distanceToSqr(mob)<=reach*reach&&
            NativeBrainTactics.target(x)==target&&NativeSkills.allied(mob,x)&&MobState.read(x.getPersistentData()).flatMap(s->CombatBootstrap.ROLES.species(s.species()).flatMap(d->d.role(s.role()))).filter(r->r.tactic().equals("assault")).isPresent()).isEmpty();
    }
    static boolean eligible(Mob mob,LivingEntity target,String profile){
        return movement(profile)&&canMove(mob)&&mob.getTarget()==target&&NativeSkills.enemy(mob,target)&&(!profile.equals("cover")||hasAssaultPartner(mob,target));
    }
    // The land maneuver used to hand every moving species the identical line: a zombie, a skeleton
    // kiter, a skittering spider and a charging ravager all stepped forward and flared sideways by the
    // same constants. Each species now shapes its own line on top of the per-profile base geometry:
    // the ravager charges furthest forward and narrowest, the creeper rushes its approach and tucks its
    // flare in, the spiders skitter widest while barely advancing, the skeleton family holds back the
    // longest range and flares its flank out, the husk pushes a touch harder, the evoker keeps its
    // casting distance, and the vindicator edges its flank wide. Pure geometry, so tests can assert the
    // species never collapse; the MOVE Goal and every collision/region check stay authoritative.
    record Line(double forward,double lateral){}
    // Every moving profile used to share the identical hard-coded base geometry — a retreat, a decoy, a
    // cover, a flank, an ambush and a hunter all read the same bare per-profile forward/lateral pair
    // before the species multipliers were applied. Each profile now carries its own authored base line —
    // the retreat backs straight off, the decoy withdraws while flaring, the cover holds ground and
    // flares, the flank steps in and wide, the ambush barely advances at its widest, the hunter drives
    // in the furthest — while an unlisted profile keeps the forward baseline. Pure geometry so a test
    // can assert the profiles stay distinct; the MOVE Goal and every collision/region check stay
    // authoritative and no attribute or damage is written.
    static Line base(String profile){
        return switch(profile){
            case "retreat"->new Line(-3,0);      // back straight off, no flare
            case "decoy"->new Line(-2,2);        // withdraw while flaring sideways
            case "cover"->new Line(0,2);         // hold ground and flare
            case "flank"->new Line(2,3);         // step in and wide
            case "ambush_flank"->new Line(1,4);  // barely advance at the widest circle
            case "hunter_flank"->new Line(3,2);  // drive in the furthest
            default->new Line(3,0);              // the advance and any unlisted profile keep the forward baseline
        };
    }
    static Line line(String species,String profile){
        Line base=base(profile);
        double forwardMul=switch(species){
            case "minecraft:ravager"->1.4;
            case "minecraft:creeper"->1.25;
            case "minecraft:husk"->1.1;
            case "minecraft:wither_skeleton"->1.05;
            case "minecraft:spider","minecraft:cave_spider","minecraft:zombie_villager"->.95;
            case "minecraft:evoker"->.9;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->.85;
            default->1.0;
        };
        double lateralMul=switch(species){
            case "minecraft:spider","minecraft:cave_spider"->1.5;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->1.3;
            case "minecraft:vindicator"->1.15;
            case "minecraft:wither_skeleton"->1.1;
            case "minecraft:creeper"->.85;
            case "minecraft:ravager"->.6;
            default->1.0;
        };
        return new Line(base.forward()*forwardMul,base.lateral()*lateralMul);
    }
    // Every moving species used to offer its maneuver over one identical 30-tick window, so a zombie's
    // advance, a husk's push, a ravager's ram and a spider's flank all stayed valid for the same spell.
    // Each species now commits its own window — the heavy charges hold longest and the skittering
    // flankers flicker in briefest. Pure mapping so a test can assert the species differ; the MOVE Goal
    // still runs its own collision and eligibility checks and no attribute or damage is written.
    static int hold(String species){
        return switch(species){
            case "minecraft:ravager"->44;                                   // the heavy ram commits longest
            case "minecraft:creeper"->38;
            case "minecraft:husk","minecraft:zombie_villager"->34;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->34;   // the ranged family holds its lane
            case "minecraft:vindicator"->32;
            case "minecraft:zombified_piglin"->28;
            case "minecraft:spider","minecraft:cave_spider"->22;            // the skittering flankers flicker in briefest
            default->30;
        };
    }
    // The land maneuver used to consider itself arrived only within one shared squared block of its
    // destination for every species, so a ravager and a spider both pressed on to the exact same
    // one-block arrival. Each species now releases its maneuver over its own squared arrival — the
    // broad bodies settle from wider out, the skitterers press right onto the point — while the MOVE
    // Goal's own eligibility, range and collision contracts are unchanged. Pure mapping so a test can
    // assert the species differ; the value is the squared distance the goal compares against
    // distanceToSqr(); no attribute is written.
    static double arrive(String species){
        return switch(species){
            case "minecraft:ravager"->4.0;                                  // the broad beast settles from two blocks out
            case "minecraft:hoglin","minecraft:zoglin","minecraft:creeper"->2.25;
            case "minecraft:spider","minecraft:cave_spider"->0.25;          // the skitterers press right onto the point
            default->1.0;                                                   // the baseline one-block arrival
        };
    }
    // Every moving species used to drive its maneuver at one identical navigation-speed factor — a bare
    // inline `1` at the MOVE Goal's `moveTo` — so a zombie's advance, a ravager's ram, a spider's flank
    // and a skeleton's kiting all stepped at the exact same fraction of their own base speed even
    // though each already carries its own line, hold and arrival. Each species now drives its own: the
    // heavy ram pushes its charge hardest, the skittering flankers flicker fastest, the ranged family
    // holds a measured pace, and the plain zombie and any unlisted species keep the baseline. Pure
    // mapping so a test can assert the species differ; only our own MOVE Goal's speed factor moves, the
    // mob's own speed attribute is never touched, and no damage or attribute is written.
    static double moveSpeed(String species){
        return switch(species){
            case "minecraft:ravager"->1.25;                                       // the heavy ram drives its charge hardest
            case "minecraft:spider","minecraft:cave_spider"->1.3;                 // the skittering flankers flicker fastest
            case "minecraft:creeper"->1.2;                                        // the rushing charge bursts forward
            case "minecraft:vindicator"->1.15;
            case "minecraft:zombie_villager"->1.1;
            case "minecraft:wither_skeleton"->1.05;
            case "minecraft:skeleton","minecraft:bogged","minecraft:evoker"->.9;  // the ranged family holds a measured pace
            case "minecraft:stray"->.85;                                          // the frost kiter holds back the most
            default->1.0;                                                         // the plain zombie and any unlisted species keep the baseline
        };
    }
    static Vec3 vector(String profile,Vec3 delta,int side){return vector("",profile,delta,side);}
    static Vec3 vector(String species,String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(!movement(profile)||len<.1)return null;
        var line=line(species,profile);
        double forward=line.forward(),lateral=line.lateral()*side;
        return new Vec3(delta.x/len*forward-delta.z/len*lateral,0,delta.z/len*forward+delta.x/len*lateral);
    }
    static Vec3 destination(Mob mob,LivingEntity target,String profile,Predicate<BlockPos> region){
        if(!eligible(mob,target,profile))return null;
        int side=(mob.getUUID().hashCode()&1)==0?1:-1;
        var offset=vector(NativeBosses.id(mob),profile,target.position().subtract(mob.position()),side);if(offset==null)return null;
        var level=(ServerLevel)mob.level();var at=mob.position().add(offset);
        for(int dy:new int[]{0,-1,1}){
            var pos=BlockPos.containing(at.x,at.y+dy,at.z);
            if(!region.test(pos)||!NativeSquads.safeGround(level,pos))continue;
            var v=Vec3.atBottomCenterOf(pos);
            if(level.noCollision(mob,mob.getBoundingBox().move(v.subtract(mob.position()))))return v;
        }
        return null;
    }
    static boolean request(Mob mob,LivingEntity target,String profile){
        if(!(mob.level() instanceof ServerLevel level))return false;
        return requestChecked(mob,target,profile,p->NativeSquads.withinRegion(level,p));
    }
    // Role-specific geometry (creeper charge/siege/ambush) offers an explicit destination; the MOVE
    // Goal still runs its own eligibility and collision checks, so no bypass of the movement contract.
    static boolean requestRoute(Mob mob,LivingEntity target,String profile,Vec3 at){
        if(!(mob.level() instanceof ServerLevel level)||at==null||!eligible(mob,target,profile))return false;
        if(!level.noCollision(mob,mob.getBoundingBox().move(at.subtract(mob.position()))))return false;
        var existing=mob.goalSelector.getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof Maneuver).map(g->(Maneuver)g).findFirst();
        Maneuver goal=existing.orElseGet(()->{var g=new Maneuver(mob);mob.goalSelector.addGoal(3,g);return g;});
        return goal.offer(target,at,profile);
    }
    static boolean requestChecked(Mob mob,LivingEntity target,String profile,Predicate<BlockPos> region){
        var at=destination(mob,target,profile,region);
        if(at==null)return false;
        var existing=mob.goalSelector.getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof Maneuver).map(g->(Maneuver)g).findFirst();
        Maneuver goal=existing.orElseGet(()->{var g=new Maneuver(mob);mob.goalSelector.addGoal(3,g);return g;});
        return goal.offer(target,at,profile);
    }
    static final class Maneuver extends Goal{
        private final Mob mob;private LivingEntity target;private Vec3 destination;private String profile;
        private long expires;private boolean moving;
        Maneuver(Mob mob){this.mob=mob;setFlags(EnumSet.of(Flag.MOVE));}
        boolean offer(LivingEntity t,Vec3 at,String skill){
            if(moving||target!=null&&mob.level().getGameTime()<expires)return false;
            target=t;destination=at;profile=skill;expires=mob.level().getGameTime()+hold(NativeBosses.id(mob));return true;
        }
        private boolean valid(){
            return target!=null&&destination!=null&&mob.level().getGameTime()<expires&&eligible(mob,target,profile)&&
                mob.distanceToSqr(target)<=NativeSkills.range(profile)&&mob.distanceToSqr(destination)>arrive(NativeBosses.id(mob));
        }
        @Override public boolean canUse(){return valid();}
        @Override public void start(){moving=valid()&&mob.getNavigation().moveTo(destination.x,destination.y,destination.z,moveSpeed(NativeBosses.id(mob)));}
        @Override public boolean canContinueToUse(){return moving&&valid()&&!mob.getNavigation().isDone();}
        @Override public void stop(){
            if(moving)mob.getNavigation().stop();
            moving=false;target=null;destination=null;profile=null;
        }
    }
}
