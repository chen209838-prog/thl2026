package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.function.Function;
import java.util.function.Predicate;

/** Formation and visible target selection scoped to a verified same-species squad. */
public final class SquadGoals {
    private SquadGoals(){}
    static Mob leader(Mob member,CombatWorldData data,RoleRegistry.Species species){
        if(!NativeSquads.supports(species.id())||!(member.level() instanceof ServerLevel level))return null;
        var state=MobState.read(member.getPersistentData()).orElse(null);
        if(state==null||!state.extra()||!state.species().equals(species.id())||state.leader().isEmpty())return null;
        var id=state.leader().get();
        if(!data.hasSquad(id)||!data.owns(id,NativeConversion.budgetRole(member,state),member.getUUID()))return null;
        if(!(level.getEntity(id) instanceof Mob captain)||captain==member||!captain.isAlive()||member.getType()!=captain.getType()||member.distanceToSqr(captain)>48*48)return null;
        var cs=MobState.read(captain.getPersistentData()).orElse(null);
        return cs!=null&&!cs.extra()&&cs.species().equals(species.id())&&cs.role().equals(species.leader())&&captain.getPersistentData().getBoolean(NativeSquads.LIVE)?captain:null;
    }
    static boolean withinGuardRadius(Mob captain,LivingEntity target){
        return captain.distanceToSqr(target)<=36 && Math.abs(captain.getY()-target.getY())<=3;
    }
    static Vec3 offset(String tactic,float yaw){
        double side=0,forward=0;
        switch(tactic){
            case "assault" -> forward=3;
            case "breach" -> {side=-2;forward=2;}
            case "guard" -> {side=-2;forward=-1;}
            case "control","flank" -> {side=3;forward=1;}
            case "sniper" -> forward=-4;
            case "suppress","ranged_control" -> {side=2;forward=-3;}
            default -> {side=2;forward=-2;}
        }
        double a=Math.toRadians(yaw),sin=Math.sin(a),cos=Math.cos(a);
        return new Vec3(cos*side-sin*forward,0,sin*side+cos*forward);
    }
    static Vec3 offset(String tactic,float yaw,String seat){
        var position=offset(tactic,yaw);
        if(!tactic.equals("guard")||!seat.endsWith("#2"))return position;
        double angle=Math.toRadians(yaw);
        return position.add(4*Math.cos(angle),0,4*Math.sin(angle));
    }
    record GuardPost(BlockPos position,Path path){}

    static GuardPost guardPost(Mob mob,Mob captain,String seat,float yaw,boolean water,Predicate<BlockPos> region){
        return guardPost(mob,captain,seat,yaw,water,region,pos->mob.getNavigation().createPath(pos,0));
    }
    static GuardPost guardPost(Mob mob,Mob captain,String seat,float yaw,boolean water,Predicate<BlockPos> region,
                               Function<BlockPos,Path> route){
        var level=(ServerLevel)mob.level();
        double angle=Math.toRadians(yaw);
        int front=seat.endsWith("#2")?-2:2;
        var fallback=new Vec3(-Math.sin(angle)*front,0,Math.cos(angle)*front);
        for(var direction:new Vec3[]{offset("guard",yaw,seat),fallback}){
            var at=captain.position().add(direction);
            for(int dy:new int[]{0,-1,1}){
                var pos=BlockPos.containing(at.x,at.y+dy,at.z);
                if(!region.test(pos))continue;
                var center=Vec3.atBottomCenterOf(pos);
                boolean safe=water?NativeMobility.volume(mob,center,true):NativeSquads.safeGround(level,pos)
                        &&level.noCollision(mob,mob.getBoundingBox().move(center.subtract(mob.position())));
                if(!safe)continue;
                if(mob.distanceToSqr(center)<=1)return new GuardPost(pos,null);
                var path=route.apply(pos);
                if(path!=null&&path.canReach())return new GuardPost(pos,path);
            }
        }
        return null;
    }
    private static boolean equippedGuard(Mob mob,RoleRegistry.Species species){
        return !species.neutral()&&mob.getOffhandItem().is(Items.SHIELD)
                &&MobState.read(mob.getPersistentData()).flatMap(s->species.role(s.role()))
                .filter(RoleRegistry.Role::heavyGuard).isPresent();
    }
    public static void install(Mob mob,CombatWorldData data,RoleRegistry.Species species){
        var s=MobState.read(mob.getPersistentData()).orElse(null);
        if(s==null||!s.extra()||!NativeSquads.supports(species.id())||NativeBrainTactics.supports(species.id()))return;
        if(mob.goalSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof Follow))
            mob.goalSelector.addGoal(6,new Follow(mob,data,species));
        if(!species.neutral()&&mob.targetSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof ShareTarget))
            mob.targetSelector.addGoal(4,new ShareTarget(mob,data,species));
        if(!species.neutral()&&species.roles().stream().anyMatch(RoleRegistry.Role::heavyGuard)
                &&mob.targetSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof GuardTarget))
            mob.targetSelector.addGoal(0,new GuardTarget(mob,data,species));
        if(mob instanceof Drowned drowned&&mob.goalSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof NativeDrownedGuard))
            mob.goalSelector.addGoal(4,new NativeDrownedGuard(drowned,species,data,pos->NativeSquads.withinRegion((ServerLevel)mob.level(),pos)));
        if(mob instanceof ZombifiedPiglin piglin&&mob.goalSelector.getAvailableGoals().stream().noneMatch(g->g.getGoal() instanceof NativeNeutralGuard))
            mob.goalSelector.addGoal(1,new NativeNeutralGuard(piglin,species,data,pos->NativeSquads.withinRegion((ServerLevel)mob.level(),pos)));
    }
    static final class Follow extends Goal{
        private final Mob mob;private final CombatWorldData data;private final RoleRegistry.Species species;
        private final Predicate<BlockPos> region;
        private Path guardPath;
        private Vec3 destination;private int nextCheck,nextPath;private boolean moving;
        Follow(Mob mob,CombatWorldData data,RoleRegistry.Species species){
            this(mob,data,species,pos->NativeSquads.withinRegion((ServerLevel)mob.level(),pos));
        }
        Follow(Mob mob,CombatWorldData data,RoleRegistry.Species species,Predicate<BlockPos> region){
            this.mob=mob;this.data=data;this.species=species;this.region=region;setFlags(EnumSet.of(Flag.MOVE));
        }
        private Vec3 destination(){
            guardPath=null;
            if(mob.getTarget()!=null||mob.isPassenger()||mob.isVehicle())return null;
            if(mob instanceof Drowned&&equippedGuard(mob,species))return null;
            if(NativeNeutralGuard.equipped(mob,species))return null;
            var captain=leader(mob,data,species);if(captain==null)return null;
            boolean water=NativeMobility.water(species.id());
            if(water?(!mob.isInWater()||!captain.isInWater()):(mob.isInWater()||captain.isInWater()))return null;
            var state=MobState.read(mob.getPersistentData()).orElseThrow();
            var role=species.role(state.role()).orElse(null);if(role==null)return null;
            String seat=NativeConversion.budgetRole(mob,state);
            if(equippedGuard(mob,species)){
                var post=guardPost(mob,captain,seat,captain.getYRot(),water,region);
                if(post==null)return null;
                guardPath=post.path();
                return Vec3.atBottomCenterOf(post.position());
            }
            var formation=offset(role.tactic(),captain.getYRot(),seat);
            var at=captain.position().add(formation);
            var level=(ServerLevel)mob.level();
            if(species.id().equals("minecraft:blaze")){
                var v=at.add(0,(species.slots().indexOf(state.role())%3-1)*1.5,0);
                return region.test(BlockPos.containing(v))&&NativeMobility.volume(mob,v,false)?v:null;
            }
            if(water){
                int slot=species.slots().indexOf(state.role());
                var v=at.add(0,(slot%3-1)*1.5,0);
                return region.test(BlockPos.containing(v))&&NativeMobility.volume(mob,v,true)?v:null;
            }
            for(int dy:new int[]{0,-1,1}){
                var p=BlockPos.containing(at.x,at.y+dy,at.z);
                if(region.test(p)&&NativeSquads.safeGround(level,p))return Vec3.atBottomCenterOf(p);
            }
            return null;
        }
        @Override public boolean canUse(){
            if(mob.tickCount<nextCheck)return false;nextCheck=mob.tickCount+20;
            destination=destination();return destination!=null&&mob.distanceToSqr(destination)>(guardPath==null?9:1);
        }
        @Override public void start(){moving=false;repath();}
        private void repath(){
            nextPath=mob.tickCount+40;
            if(destination==null){if(moving)mob.getNavigation().stop();moving=false;return;}
            boolean wasMoving=moving;
            if(species.id().equals("minecraft:blaze")){mob.getMoveControl().setWantedPosition(destination.x,destination.y,destination.z,1);moving=true;}
            else if(guardPath!=null)moving=mob.getNavigation().moveTo(guardPath,1.0);
            else if(!equippedGuard(mob,species))moving=mob.getNavigation().moveTo(destination.x,destination.y,destination.z,1.0);
            else moving=false;
            if(!moving&&wasMoving)mob.getNavigation().stop();
        }
        @Override public boolean canContinueToUse(){
            return moving&&mob.getTarget()==null&&leader(mob,data,species)!=null&&(species.id().equals("minecraft:blaze")||!mob.getNavigation().isDone())&&destination!=null&&mob.distanceToSqr(destination)>(guardPath==null?2.25:1);
        }
        @Override public void tick(){
            if(mob.tickCount>=nextPath){destination=destination();repath();}
        }
        @Override public void stop(){if(moving){if(species.id().equals("minecraft:blaze"))mob.getMoveControl().setWantedPosition(mob.getX(),mob.getY(),mob.getZ(),0);else mob.getNavigation().stop();}moving=false;destination=null;guardPath=null;}
    }
    static final class GuardTarget extends Goal{
        private static final int SCAN_INTERVAL=10;
        private final Mob mob;
        private final CombatWorldData data;
        private final RoleRegistry.Species species;
        private Mob captain;
        private LivingEntity assigned;
        private boolean returning;
        private int nextScan;

        GuardTarget(Mob mob,CombatWorldData data,RoleRegistry.Species species){
            this.mob=mob;this.data=data;this.species=species;setFlags(EnumSet.of(Flag.TARGET));
        }
        private Mob commander(){
            if(!equippedGuard(mob,species)||mob.isPassenger()||mob.isVehicle())return null;
            var found=leader(mob,data,species);
            if(found!=null&&mob instanceof Drowned
                    &&(!NativeDrownedGuard.submerged(mob)||!NativeDrownedGuard.submerged(found)))return null;
            return found!=null&&mob.isInWater()==NativeMobility.water(species.id())
                    &&found.isInWater()==mob.isInWater()?found:null;
        }
        private boolean inRange(LivingEntity target,int range,NativeCommandConfig.Settings settings){
            return target!=null&&target.isInWater()==captain.isInWater()
                    && (!(mob instanceof Drowned)||NativeDrownedGuard.wetThreat(target))
                    && captain.distanceToSqr(target)<=range*range
                    && mob.distanceToSqr(target)<=settings.pursuitRange()*settings.pursuitRange()
                    && Math.abs(target.getY()-captain.getY())<=settings.verticalRange()&&NativeSkills.enemy(mob,target)
                    && !NativeIllusions.illusion(target)&&!NativeSkills.allied(captain,target);
        }
        @Override public boolean canUse(){captain=commander();return captain!=null;}
        @Override public boolean canContinueToUse(){return captain!=null&&commander()==captain;}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void start(){
            returning=false;
            nextScan=mob.tickCount;
            NativeDrownedGuard.swimIntent(mob,true);
            tick();
        }
        @Override public void tick(){
            if(captain==null)return;
            var settings=NativeCommandConfig.current();
            int leash=settings.pursuitRange(), intercept=settings.interceptRange(), vertical=settings.verticalRange();
            double distance=mob.distanceToSqr(captain);
            if(assigned!=null){
                if(mob.getTarget()==assigned&&distance<=leash*leash&&inRange(assigned,leash,settings))return;
                clearAssigned();
                returning=true;
            }
            var current=mob.getTarget();
            if(current!=null){
                if(distance<=leash*leash&&inRange(current,leash,settings))return;
                if(mob.tickCount<nextScan)return;
                nextScan=mob.tickCount+SCAN_INTERVAL;
                mob.setTarget(null);
                if(mob.getTarget()!=null)return;
            }
            if(distance>leash*leash)returning=true;
            if(returning&&distance>settings.returnRadius()*settings.returnRadius())return;
            returning=false;
            if(mob.tickCount<nextScan)return;
            nextScan=mob.tickCount+SCAN_INTERVAL;

            var target=captain.getTarget();
            if(!inRange(target,intercept,settings)){
                target=captain.getLastHurtByMob();
                if(captain.tickCount-captain.getLastHurtByMobTimestamp()>60||!inRange(target,intercept,settings)){
                    var level=(ServerLevel)mob.level();
                    target=level.getEntitiesOfClass(Mob.class,captain.getBoundingBox().inflate(intercept,vertical,intercept),
                                    enemy->NativeBrainTactics.target(enemy)==captain&&inRange(enemy,intercept,settings)).stream()
                            .min(Comparator.comparingDouble(captain::distanceToSqr)).orElse(null);
                }
            }
            if(target!=null){
                mob.setTarget(target);
                if(mob.getTarget()==target)assigned=target;
            }
        }
        private void clearAssigned(){
            if(assigned!=null&&mob.getTarget()==assigned)mob.setTarget(null);
            assigned=null;
        }
        @Override public void stop(){clearAssigned();captain=null;NativeDrownedGuard.swimIntent(mob,false);}
    }
    static final class ShareTarget extends Goal{
        private final Mob mob;private final CombatWorldData data;private final RoleRegistry.Species species;
        private int nextCheck;private LivingEntity selected;
        ShareTarget(Mob mob,CombatWorldData data,RoleRegistry.Species species){this.mob=mob;this.data=data;this.species=species;setFlags(EnumSet.of(Flag.TARGET));}
        private LivingEntity candidate(){
            if(mob.getTarget()!=null||equippedGuard(mob,species))return null;
            var captain=leader(mob,data,species);if(captain==null)return null;
            var t=captain.getTarget();
            if(t==null||t==mob||t==captain||!t.isAlive()||t.getType()==mob.getType()||NativeSkills.allied(mob,t)||!mob.canAttack(t)||mob.distanceToSqr(t)>16*16||!mob.getSensing().hasLineOfSight(t))return null;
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
        @Override public boolean canUse(){if(mob.tickCount<nextCheck)return false;nextCheck=mob.tickCount+20;selected=candidate();return selected!=null;}
        @Override public void start(){var now=candidate();if(now!=null&&now==selected)mob.setTarget(now);}
        @Override public boolean canContinueToUse(){return false;}
        @Override public void stop(){selected=null;}
    }
}
