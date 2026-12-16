package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** An axe charge for the ordinary zombie's assault profession. */
final class NativeZombieAssault extends NativeProfessionGoal {
    static final int WINDUP=12, MAX_RUN=34, RECOVERY=10, COOLDOWN=200;
    private static final double MIN_DISTANCE=3, MAX_DISTANCE=7, MAX_HEIGHT=.75, LANE_WIDTH=.9;
    private enum Phase { WINDUP, RUN, RECOVERY }
    private record Charge(LivingEntity target,Vec3 origin,BlockPos end,Vec3 direction,long expires) {}

    private final Zombie mob;
    private final Predicate<BlockPos> region;
    private Charge charge;
    private Phase phase;
    private long until;
    private Path ownedPath;
    private boolean raisedArms;

    NativeZombieAssault(Mob mob,Predicate<BlockPos> region) {
        this.mob=(Zombie)mob;
        this.region=region;
    }

    static boolean handles(Mob mob,String profile) {
        return profile.equals("advance")&&isAssault(mob);
    }

    private static boolean isAssault(Mob mob) {
        return mob.getType()==EntityType.ZOMBIE&&MobState.read(mob.getPersistentData())
                .filter(state->state.species().equals("minecraft:zombie")&&state.role().equals("assault")).isPresent();
    }

    @Override int cooldown(){return COOLDOWN;}

    @Override boolean offer(LivingEntity target) {
        if(active()||mob.isNoAi()||!isAssault(mob)||!combatReady(target)||!mob.onGround())return false;
        var origin=mob.position();
        var delta=target.position().subtract(origin).multiply(1,0,1);
        double distance=delta.length();
        if(distance<MIN_DISTANCE||distance>MAX_DISTANCE)return false;
        var end=BlockPos.containing(origin.add(delta.normalize().scale(distance-1)));
        var direction=Vec3.atBottomCenterOf(end).subtract(origin).multiply(1,0,1).normalize();
        long now=mob.level().getGameTime();
        var proposed=new Charge(target,origin,end,direction,now+WINDUP+MAX_RUN+RECOVERY+2);
        if(route(proposed)==null)return false;
        charge=proposed;
        phase=Phase.WINDUP;
        until=now+WINDUP;
        return true;
    }

    private boolean combatReady(LivingEntity target) {
        return target!=null&&mob.getTarget()==target&&!mob.isBaby()&&!mob.isPassenger()&&!mob.isVehicle()
                &&!mob.isInWater()&&!target.isInWater()&&Math.abs(target.getY()-mob.getY())<=MAX_HEIGHT
                &&mob.getMainHandItem().is(ItemTags.AXES)&&!NativeIllusions.illusion(target)&&NativeSkills.enemy(mob,target);
    }

    private boolean safe(Vec3 at) {
        var pos=BlockPos.containing(at);
        return region.test(pos)&&NativeSquads.safeGround((ServerLevel)mob.level(),pos)
                &&NativeMobility.volume(mob,at,false);
    }

    private static double lateralDistance(Charge run,Vec3 at) {
        var delta=at.subtract(run.origin());
        return Math.abs(delta.x*run.direction().z-delta.z*run.direction().x);
    }

    private Path route(Charge run) {
        var end=Vec3.atBottomCenterOf(run.end());
        int samples=(int)Math.ceil(run.origin().distanceTo(end)*4);
        for(int i=0;i<=samples;i++)if(!safe(run.origin().lerp(end,(double)i/samples)))return null;
        var path=mob.getNavigation().createPath(run.end(),0);
        if(path==null||!path.canReach()||!path.getTarget().equals(run.end()))return null;
        for(int i=0;i<path.getNodeCount();i++){
            var pos=path.getNode(i).asBlockPos();
            var at=Vec3.atBottomCenterOf(pos);
            if(pos.getY()!=run.end().getY()||lateralDistance(run,at)>LANE_WIDTH||!safe(at))return null;
        }
        return path;
    }

    @Override boolean active() {
        if(charge==null)return false;
        long now=mob.level().getGameTime();
        if(!mob.isAlive()||mob.isRemoved()||mob.isNoAi()||!isAssault(mob)||now>=charge.expires()||phase==Phase.RECOVERY&&now>=until){
            stop();
            return false;
        }
        return true;
    }

    @Override public void start(){
        if(phase==Phase.WINDUP){
            mob.setAggressive(true);
            raisedArms=true;
            NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.ZOMBIE_AXE_READY);
        }
    }

    @Override public void tick(){
        if(!active()||phase==Phase.RECOVERY)return;
        long now=mob.level().getGameTime();
        var target=charge.target();
        if(!combatReady(target)){
            interrupt();
            return;
        }
        var end=Vec3.atBottomCenterOf(charge.end());
        mob.getLookControl().setLookAt(end.x,mob.getEyeY(),end.z);
        if(phase==Phase.WINDUP){
            if(mob.distanceToSqr(charge.origin())>.64){
                interrupt();
            }else if(now>=until){
                var path=route(charge);
                if(path==null||!mob.getNavigation().moveTo(path,1.4)){
                    interrupt();
                    return;
                }
                ownedPath=mob.getNavigation().getPath();
                phase=Phase.RUN;
                NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.ZOMBIE_AXE_RUN);
                until=now+MAX_RUN;
            }
            return;
        }
        if(mob.getNavigation().getPath()!=ownedPath||now>=until||lateralDistance(charge,mob.position())>LANE_WIDTH
                ||!safe(mob.position())){
            interrupt();
            return;
        }
        double travelled=mob.position().subtract(charge.origin()).dot(charge.direction());
        if(travelled>=1.5&&lateralDistance(charge,target.position())<=LANE_WIDTH&&mob.isWithinMeleeAttackRange(target)){
            interrupt();
            mob.swing(InteractionHand.MAIN_HAND);
            mob.doHurtTarget(target);
        }else if(ownedPath.isDone()||!safe(Vec3.atBottomCenterOf(ownedPath.getNextNode().asBlockPos())))interrupt();
    }

    @Override void interrupt(){
        if(charge==null||phase==Phase.RECOVERY)return;
        phase=Phase.RECOVERY;
        NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.ZOMBIE_AXE_RECOVER);
        until=mob.level().getGameTime()+RECOVERY;
        releaseMovement();
    }

    private void releaseMovement() {
        if(ownedPath!=null&&mob.getNavigation().getPath()==ownedPath)mob.getNavigation().stop();
        ownedPath=null;
        if(raisedArms)mob.setAggressive(false);
        raisedArms=false;
    }

    @Override public void stop(){
        releaseMovement();
        if(charge!=null)NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.IDLE);
        charge=null;
        phase=null;
    }
}
