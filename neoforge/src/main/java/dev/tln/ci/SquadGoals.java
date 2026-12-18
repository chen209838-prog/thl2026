package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;

/** Only idle movement and visible target sharing, scoped to a verified same-species squad. */
public final class SquadGoals {
    private SquadGoals(){}
    // A squad member used to hold its captain's link over one fixed 48-block leash for every species,
    // so a skeleton member and a ravager member stayed tied to the captain at exactly the same range.
    // Each species now keeps its own muster leash — the heavy beasts hold the widest ground, the
    // ranged family and the nether rank a touch wider than the baseline, the crawlers tuck in
    // closest — while the same-species, live-captain and paid-seat checks are unchanged. Pure mapping
    // so a test can assert the species differ; only a read-only membership query, no attribute is written.
    static double leaderLeash(String species){
        return switch(species){
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin","minecraft:guardian"->64;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->56;
            case "minecraft:piglin","minecraft:piglin_brute","minecraft:witch","minecraft:pillager","minecraft:evoker","minecraft:wither_skeleton"->52;
            case "minecraft:spider","minecraft:cave_spider"->40;
            default->48;   // the plain zombie/husk and any unrecognised species keep the baseline
        };
    }
    // Every squad member re-checked its captain and re-adopted a shared target on one identical
    // 20-tick window, and re-pathed on one identical 40, so a skittering flanker reacted to its
    // captain's move exactly as slowly as a lumbering beast. Each species now reacts on its own beat —
    // the heavy beasts lumber after the captain, the ranged family tracks steady and the skitterers
    // snap to the captain soonest, while the basic undead keep the baseline — and the repath stays
    // twice the recheck. Pure mapping so a test can assert the species differ; only the goal's own
    // timestamps change and no damage or attribute is written.
    static int react(String species){
        return switch(species){
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin"->30;   // the heavy beasts lumber after the captain
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->18;   // the ranged family tracks the captain steady
            case "minecraft:spider","minecraft:cave_spider","minecraft:vex"->12;  // the skitterers snap to the captain
            default->20;                                                          // the baseline beat
        };
    }
    // A marching squad member used to break into its follow move at one shared 3-block gap and settle
    // at one shared 1.5-block gap for every species, so a ravager and a spider both started and stopped
    // their escort run over the identical band. Each species now keeps its own docking band — the heavy
    // beasts break from furthest and settle while still broad of the seat, the skitterers tuck in
    // tightest — while the goal still only issues a MOVE request and no attribute is written. Pure
    // mapping so a test can assert the species differ; the two values are the squared engage/settle
    // distances the goal compares against distanceToSqr().
    record Dock(double engage,double settle){}
    static Dock dock(String species){
        return switch(species){
            case "minecraft:ravager"->new Dock(16.0,6.25);                        // the heavy ram breaks from furthest and settles broad
            case "minecraft:hoglin","minecraft:zoglin","minecraft:guardian"->new Dock(12.25,4.0);
            case "minecraft:spider","minecraft:cave_spider"->new Dock(6.25,1.0);  // the skitterers tuck in tightest
            default->new Dock(9.0,2.25);                                          // the baseline band (3 blocks in, 1.5 out)
        };
    }
    // The blaze and the water escorts used to stack their vertical escort seats on one identical
    // inline shape — every third slot dropped one-and-a-half blocks (`(slot%3-1)*1.5`) — so the draught
    // kiter and the drowned/guardian escorts all fanned their seats the same way while every
    // neighbouring escort geometry (dock, react, focus, formation, seatFan) already reads an authored
    // record. Each vertical escort now reads its own authored band. Pure mapping so a test can assert
    // the species differ; only the escort destination's vertical offset moves and no attribute, damage
    // or navigation is written.
    record Band(int span,double step){}
    static Band seatBand(String species){
        return switch(species){
            case "minecraft:blaze"->new Band(5,1.2);      // the draught kiter sprawls its seats over the widest band
            case "minecraft:drowned"->new Band(3,1.35);   // the drowned stacks a gentle band
            case "minecraft:guardian"->new Band(3,1.1);   // the guardian keeps a tight column
            default->new Band(3,1.5);                     // any other vertical escort keeps the baseline
        };
    }
    // The escort run already gave each species its own rack-up band (`dock`), re-check beat (`react`),
    // muster leash (`leaderLeash`) and vertical seat band (`seatBand`), but both follow moves — the
    // blaze's flight control and every walker's navigation — still issued at the identical bare `1` /
    // `1.0` speed, so the skittering flankers, the heavy beasts, the ranged family and the plain
    // undead all closed on their captain's seat at the exact same fraction of their own base speed.
    // Each species now marches at its own pace — the skitterers flit fastest, the heavy beasts pound
    // their escort forward hardest, the draught kiter glides briskly, the ranged family tracks steady
    // — while the undead baseline and any unlisted species keep the baseline. Pure mapping so a test
    // can assert the species differ; only the goal's own MOVE request speed changes and no attribute
    // or damage is written.
    static double followSpeed(String species){
        return switch(species){
            case "minecraft:spider","minecraft:cave_spider","minecraft:vex"->1.3;             // the skitterers flit fastest
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin","minecraft:guardian"->1.2; // the heavy beasts pound their escort forward hardest
            case "minecraft:blaze"->1.1;                                                      // the draught kiter glides briskly
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->1.05;             // the ranged family tracks steady
            default->1.0;                                                                     // the baseline undead and any other species keep the baseline
        };
    }
    static Mob leader(Mob member,CombatWorldData data,RoleRegistry.Species species){
        if(!NativeSquads.supports(species.id())||!(member.level() instanceof ServerLevel level))return null;
        var state=MobState.read(member.getPersistentData()).orElse(null);
        if(state==null||!state.extra()||!state.species().equals(species.id())||state.leader().isEmpty())return null;
        var id=state.leader().get();
        if(!data.hasSquad(id)||!data.owns(id,state.role(),member.getUUID()))return null;
        double leash=leaderLeash(species.id());
        if(!(level.getEntity(id) instanceof Mob captain)||captain==member||!captain.isAlive()||member.getType()!=captain.getType()||member.distanceToSqr(captain)>leash*leash)return null;
        var cs=MobState.read(captain.getPersistentData()).orElse(null);
        return cs!=null&&!cs.extra()&&cs.species().equals(species.id())&&cs.role().equals(species.leader())&&captain.getPersistentData().getBoolean(NativeSquads.LIVE)?captain:null;
    }
    // The guard protection radius used to be one fixed 6-block / 3-rise box for every captain, so a
    // ravager's escort guarded exactly as far as a spider's. Each captain species now protects its own
    // volume — the heavy beasts (ravager, hoglin, zoglin) and the deep guardian hold the widest ring,
    // the mid captains (skeleton/stray/bogged, piglin/brute, witch/pillager, evoker, wither skeleton)
    // a touch wider than the 6-block baseline, and the low crawlers (spider/cave_spider) tuck in
    // closest — while the vertical rise scales with the species' bulk. Pure mapping so a test can
    // assert the species differ; the same poached-target guard read only and no attribute is written.
    record Guard(double radius,double rise){}
    static Guard guard(String species){
        double radius=switch(species){
            case "minecraft:ravager"->9.0;
            case "minecraft:hoglin","minecraft:zoglin","minecraft:guardian"->8.0;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->7.0;
            case "minecraft:piglin","minecraft:piglin_brute"->7.0;
            case "minecraft:witch","minecraft:pillager","minecraft:evoker","minecraft:wither_skeleton"->7.0;
            case "minecraft:spider","minecraft:cave_spider"->5.0;
            default->6.0;
        };
        double rise=switch(species){
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin","minecraft:guardian"->4.0;
            case "minecraft:spider","minecraft:cave_spider"->2.0;
            default->3.0;
        };
        return new Guard(radius,rise);
    }
    static boolean withinGuardRadius(Mob captain,LivingEntity target){
        var guard=guard(NativeBosses.id(captain));
        return captain.distanceToSqr(target)<=guard.radius()*guard.radius()&&Math.abs(captain.getY()-target.getY())<=guard.rise();
    }
    // A squad member used to adopt its captain's shared target over one fixed 16-block leash for
    // every species, so a skeleton member and a ravager member engaged that target at exactly the
    // same range. Each species now holds its own engagement leash — the heavy beasts reach the
    // furthest, the ranged family and the piglin rank keep a wider watch, and the crawlers and light
    // undead engage closest — while the poached-target, guard and line-of-sight checks are unchanged.
    // Pure mapping so a test can assert the species differ; the goal still only adopts the captain's
    // existing target and no damage or attribute is written.
    static double focus(String species){
        return switch(species){
            case "minecraft:ravager"->22;                                   // the heavy ram reaches furthest
            case "minecraft:hoglin","minecraft:zoglin","minecraft:guardian"->20;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->18;   // the ranged family watches widest
            case "minecraft:piglin","minecraft:piglin_brute"->18;
            case "minecraft:wither_skeleton"->17;
            case "minecraft:zombie_villager"->15;
            case "minecraft:spider","minecraft:cave_spider"->14;            // the crawlers engage closest
            case "minecraft:husk"->13;                                      // the light undead watch tightest
            default->16;
        };
    }
    /**
     * Fixed escort seat index for a role, derived purely from the species registry so it is identical
     * every time it is queried. Two same-tactic roles (e.g. vindicator heavy/guard, zombified_piglin
     * revenge/hunter) get distinct seats, and releasing or re-claiming a sibling never moves a member.
     */
    static int seat(String role,RoleRegistry.Species species){
        String tactic=species.role(role).map(RoleRegistry.Role::tactic).orElse(null);
        if(tactic==null)return 0;
        int index=0;
        for(var r:species.roles()){
            if(!r.tactic().equals(tactic))continue;
            if(r.id().equals(role))return index;
            index++;
        }
        return 0;
    }
    // The escort ring used to be one shape per tactic for every species: a skeleton, a zombie, a
    // piglin and a ravager all took the exact same `assault` seat, the same `guard` brace and the
    // same `sniper` rear. Each species now forms its own ring — the heavy beasts (ravager, hoglin,
    // zoglin) escort widest, the ranged and crawling species hold a wider, looser ring, and the
    // light undead tuck in closest — while the seat index still fans same-tactic roles apart. Pure
    // geometry so a test can assert the species differ; the escort is still a MOVE Goal request and
    // no attribute is written.
    //
    // The base seat was also shared across whole tactic families: `control` and `flank` both landed
    // on one lateral point, `suppress` and `ranged_control` on one rear point, and every unlisted
    // tactic (`command`, `support`, `medic`) fell through to a single default. Because seat() counts
    // per tactic, that made two different tactics both take seat 0 — so a skeleton's `suppress` and
    // `ranged_control` escorts, a spider's `flank` and `control`, and a witch's medic/support/command
    // all collapsed onto one spot. Each tactic now keeps its own base seat, so no two tactics share
    // an escort point while the species scale and the fan-out are unchanged.
    record Formation(double side,double forward){}
    static Formation formation(String species,String tactic){
        double side,forward;
        switch(tactic){
            case "assault" -> {side=0;forward=3;}
            case "breach" -> {side=-2;forward=2;}
            case "guard" -> {side=-2;forward=-1;}
            case "flank" -> {side=3;forward=1;}
            case "control" -> {side=3;forward=-1;}       // holds the lateral ground a step behind the flank
            case "sniper" -> {side=0;forward=-4;}
            case "suppress" -> {side=2;forward=-3;}
            case "ranged_control" -> {side=3;forward=-4;} // a wider, deeper suppressive rail than the suppress line
            case "support" -> {side=0;forward=-2;}
            case "medic" -> {side=-2;forward=-2;}
            default -> {side=2;forward=-2;}               // command and any unknown tactic
        }
        double scale=switch(species){
            case "minecraft:ravager"->1.4;
            case "minecraft:hoglin","minecraft:zoglin"->1.3;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->1.2;
            case "minecraft:spider","minecraft:cave_spider"->1.15;
            case "minecraft:piglin_brute"->1.1;
            case "minecraft:zombie_villager"->.95;
            case "minecraft:husk"->.9;
            default->1.0;
        };
        return new Formation(side*scale,forward*scale);
    }
    // The escort ring already shaped each species' base seat, but every species fanned its same-tactic
    // siblings apart by the identical 2-block stride, so a ravager's second seat spread exactly as far
    // as a spider's. Each species now spreads its extra seats by its own stride — the heavy beasts fan
    // widest and the crawlers tuck in tight. Pure mapping so a test can assert the species differ; the
    // seat index, the ring rotation and role ownership are unchanged.
    static double seatFan(String species){
        return switch(species){
            case "minecraft:ravager"->2.8;
            case "minecraft:hoglin","minecraft:zoglin"->2.5;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->2.4;
            case "minecraft:piglin_brute"->2.2;
            case "minecraft:husk"->1.7;
            case "minecraft:spider","minecraft:cave_spider"->1.4;
            default->2.0;
        };
    }
    static Vec3 offset(String tactic,float yaw){return offset("",tactic,yaw,0);}
    static Vec3 offset(String tactic,float yaw,int seat){return offset("",tactic,yaw,seat);}
    static Vec3 offset(String species,String tactic,float yaw,int seat){
        var ring=formation(species,tactic);
        double side=ring.side(),forward=ring.forward();
        // Seat 0 keeps the species' base offset; later seats fan out laterally so same-tactic
        // members never collapse onto one point. Role ownership and equipment are untouched.
        if(seat>0)side+=((seat&1)==1?1:-1)*seatFan(species)*((seat+1)/2);
        double a=Math.toRadians(yaw),sin=Math.sin(a),cos=Math.cos(a);
        return new Vec3(cos*side-sin*forward,0,sin*side+cos*forward);
    }
    public static void install(Mob mob,CombatWorldData data,RoleRegistry.Species species){
        var s=MobState.read(mob.getPersistentData()).orElse(null);
        if(s==null||!s.extra()||!NativeSquads.supports(species.id())||NativeBrainTactics.supports(species.id()))return;
        if(mob.goalSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof Follow))
            mob.goalSelector.addGoal(6,new Follow(mob,data,species));
        if(!species.neutral()&&mob.targetSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof ShareTarget))
            mob.targetSelector.addGoal(4,new ShareTarget(mob,data,species));
    }
    static final class Follow extends Goal{
        private final Mob mob;private final CombatWorldData data;private final RoleRegistry.Species species;
        private Vec3 destination;private int nextCheck,nextPath;private boolean moving;
        Follow(Mob mob,CombatWorldData data,RoleRegistry.Species species){this.mob=mob;this.data=data;this.species=species;setFlags(EnumSet.of(Flag.MOVE));}
        private Vec3 destination(){
            if(mob.getTarget()!=null||mob.isPassenger()||mob.isVehicle())return null;
            var captain=leader(mob,data,species);if(captain==null)return null;
            boolean water=NativeMobility.water(species.id());
            if(water?(!mob.isInWater()||!captain.isInWater()):(mob.isInWater()||captain.isInWater()))return null;
            var state=MobState.read(mob.getPersistentData()).orElseThrow();
            var role=species.role(state.role()).orElse(null);if(role==null)return null;
            var at=captain.position().add(offset(species.id(),role.tactic(),captain.getYRot(),seat(state.role(),species)));
            var level=(ServerLevel)mob.level();
            if(species.id().equals("minecraft:blaze")||water){
                var band=seatBand(species.id());
                int slot=species.slots().indexOf(state.role());
                var v=at.add(0,(slot%band.span()-band.span()/2)*band.step(),0);
                return NativeSquads.withinRegion(level,BlockPos.containing(v))&&NativeMobility.volume(mob,v,water)?v:null;
            }
            for(int dy:new int[]{0,-1,1}){
                var p=BlockPos.containing(at.x,at.y+dy,at.z);
                if(NativeSquads.withinRegion(level,p)&&NativeSquads.safeGround(level,p))return Vec3.atBottomCenterOf(p);
            }
            return null;
        }
        @Override public boolean canUse(){
            if(mob.tickCount<nextCheck)return false;nextCheck=mob.tickCount+react(species.id());
            destination=destination();return destination!=null&&mob.distanceToSqr(destination)>dock(species.id()).engage();
        }
        @Override public void start(){moving=false;repath();}
        private void repath(){
            nextPath=mob.tickCount+react(species.id())*2;
            if(destination==null){if(moving)mob.getNavigation().stop();moving=false;return;}
            boolean wasMoving=moving;
            double pace=followSpeed(species.id());
            if(species.id().equals("minecraft:blaze")){mob.getMoveControl().setWantedPosition(destination.x,destination.y,destination.z,pace);moving=true;}
            else moving=mob.getNavigation().moveTo(destination.x,destination.y,destination.z,pace);
            if(!moving&&wasMoving)mob.getNavigation().stop();
        }
        @Override public boolean canContinueToUse(){
            return moving&&mob.getTarget()==null&&leader(mob,data,species)!=null&&(species.id().equals("minecraft:blaze")||!mob.getNavigation().isDone())&&destination!=null&&mob.distanceToSqr(destination)>dock(species.id()).settle();
        }
        @Override public void tick(){
            if(mob.tickCount>=nextPath){destination=destination();repath();}
        }
        @Override public void stop(){if(moving){if(species.id().equals("minecraft:blaze"))mob.getMoveControl().setWantedPosition(mob.getX(),mob.getY(),mob.getZ(),0);else mob.getNavigation().stop();}moving=false;destination=null;}
    }
    static final class ShareTarget extends Goal{
        private final Mob mob;private final CombatWorldData data;private final RoleRegistry.Species species;
        private int nextCheck;private LivingEntity selected;
        ShareTarget(Mob mob,CombatWorldData data,RoleRegistry.Species species){this.mob=mob;this.data=data;this.species=species;setFlags(EnumSet.of(Flag.TARGET));}
        private LivingEntity candidate(){
            if(mob.getTarget()!=null)return null;
            var captain=leader(mob,data,species);if(captain==null)return null;
            double leash=focus(species.id());
            var t=captain.getTarget();
            if(t==null||t==mob||t==captain||!t.isAlive()||t.getType()==mob.getType()||NativeSkills.allied(mob,t)||!mob.canAttack(t)||mob.distanceToSqr(t)>leash*leash||!mob.getSensing().hasLineOfSight(t))return null;
            // Guards must not inherit a target outside the captain's protection radius.
            var memberState=MobState.read(mob.getPersistentData()).orElse(null);
            if(memberState!=null&&species.role(memberState.role()).map(r->r.tactic().equals("guard")).orElse(false)
                    &&!withinGuardRadius(captain,t))return null;
            if(t instanceof Player p&&(p.isCreative()||p.isSpectator()))return null;
            if(NativeMobility.water(species.id())&&(!mob.isInWater()||!t.isInWater()))return null;
            var state=MobState.read(t.getPersistentData()).orElse(null);
            if(state!=null&&state.leader().filter(captain.getUUID()::equals).isPresent())return null;
            return t;
        }
        @Override public boolean canUse(){if(mob.tickCount<nextCheck)return false;nextCheck=mob.tickCount+react(species.id());selected=candidate();return selected!=null;}
        @Override public void start(){var now=candidate();if(now!=null&&now==selected)mob.setTarget(now);}
        @Override public boolean canContinueToUse(){return false;}
        @Override public void stop(){selected=null;}
    }
}
