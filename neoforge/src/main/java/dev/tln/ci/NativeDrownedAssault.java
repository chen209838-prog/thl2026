package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** A trident-led, water-lane charge owned by the drowned assault profession. */
final class NativeDrownedAssault extends NativeProfessionGoal {
    static final int WINDUP=12, MAX_RUN=18, RECOVERY=10, COOLDOWN=220;
    private static final double MIN_DISTANCE=2.5, MAX_DISTANCE=8, LANE_WIDTH=1.25;
    private enum Phase { WINDUP, RUN, RECOVERY }
    private record Charge(LivingEntity target,Vec3 origin,Vec3 direction,long expires) {}

    private final Drowned mob;
    private final Predicate<BlockPos> region;
    private Charge charge;
    private Phase phase;
    private long until;
    private long hitPoseUntil;
    private boolean raised;

    NativeDrownedAssault(Drowned mob,Predicate<BlockPos> region){this.mob=mob;this.region=region;}

    static boolean handles(Mob mob,String profile){
        return profile.equals("water_advance")&&mob.getType()==EntityType.DROWNED
                &&MobState.read(mob.getPersistentData()).filter(s->s.species().equals("minecraft:drowned")
                        &&s.role().equals("assault")&&!s.extra()).isPresent();
    }

    private boolean ready(LivingEntity target){
        return target!=null&&mob.getTarget()==target&&!mob.isBaby()&&!mob.isPassenger()&&!mob.isVehicle()
                &&mob.getMainHandItem().is(net.minecraft.world.item.Items.TRIDENT)
                &&NativeDrownedGuard.submerged(mob)&&NativeDrownedGuard.wetThreat(target)
                &&Math.abs(target.getY()-mob.getY())<=1.5&&NativeSkills.enemy(mob,target);
    }

    @Override int cooldown(){return COOLDOWN;}

    @Override boolean offer(LivingEntity target){
        if(active()||mob.isNoAi()||!handles(mob,"water_advance")||!ready(target))return false;
        var delta=target.position().subtract(mob.position()).multiply(1,0,1);
        double distance=delta.length();
        if(distance<MIN_DISTANCE||distance>MAX_DISTANCE)return false;
        var direction=delta.normalize();
        var proposed=new Charge(target,mob.position(),direction,mob.level().getGameTime()+WINDUP+MAX_RUN+RECOVERY+2);
        if(route(proposed)==null)return false;
        charge=proposed;phase=Phase.WINDUP;until=mob.level().getGameTime()+WINDUP;
        return true;
    }

    private WaterBoundPathNavigation navigation(){return ((DrownedGuardSwim)mob).tln$guardWaterNavigation();}

    private boolean safe(BlockPos pos){
        var at=Vec3.atBottomCenterOf(pos);
        return region.test(pos)&&NativeMobility.volume(mob,at,true);
    }

    private boolean safe(Vec3 at){return safe(BlockPos.containing(at))&&NativeMobility.volume(mob,at,true);}

    private Path route(Charge run){
        Path path=navigation().createPath(run.target(),0);
        if(path==null||!path.canReach()||path.getNodeCount()>96)return null;
        for(int i=path.getNextNodeIndex();i<path.getNodeCount();i++){
            var node=path.getNode(i).asBlockPos();
            if(!safe(node))return null;
        }
        return path;
    }

    private double lateral(Vec3 at){
        var d=at.subtract(charge.origin());
        return Math.abs(d.x*charge.direction().z-d.z*charge.direction().x);
    }

    private double forward(Vec3 at){return at.subtract(charge.origin()).dot(charge.direction());}

    @Override boolean active(){
        if(charge==null)return false;
        long now=mob.level().getGameTime();
        if(!mob.isAlive()||mob.isRemoved()||mob.isNoAi()||!handles(mob,"water_advance")
                ||now>=charge.expires()||phase==Phase.RECOVERY&&now>=until){stop();return false;}
        if (hitPoseUntil != 0 && now >= hitPoseUntil) {
            hitPoseUntil = 0;
            NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.CHARGE_RECOVER);
        }
        return true;
    }

    @Override public void start(){
        if(phase==Phase.WINDUP){
            NativeDrownedGuard.swimIntent(mob,true);mob.setAggressive(true);raised=true;
            NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.CHARGE_READY);
        }
    }

    @Override public void tick(){
        if(!active()||phase==Phase.RECOVERY)return;
        long now=mob.level().getGameTime();var target=charge.target();
        if(!ready(target)||!NativeDrownedGuard.submerged(mob)){interrupt();return;}
        mob.getLookControl().setLookAt(charge.origin().x+charge.direction().x*4,mob.getEyeY(),charge.origin().z+charge.direction().z*4);
        if(phase==Phase.WINDUP){
            if(mob.position().distanceToSqr(charge.origin())>.64){interrupt();return;}
            if(now>=until){
                if(route(charge)==null){interrupt();return;}
                navigation().stop();phase=Phase.RUN;until=now+MAX_RUN;
                NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.CHARGING);
            }
            return;
        }
        if(now>=until||!safe(mob.position())
                ||lateral(mob.position())>LANE_WIDTH*1.8||lateral(target.position())>LANE_WIDTH){interrupt();return;}
        if(forward(mob.position())>=.8&&mob.isWithinMeleeAttackRange(target)
                &&mob.getSensing().hasLineOfSight(target)&&NativeSkills.enemy(mob,target)){
            mob.swing(InteractionHand.MAIN_HAND);
            boolean hit = mob.doHurtTarget(target);
            if (phase == Phase.RUN) recover(hit);
        }else{
            var next=mob.position().add(charge.direction().scale(.55));
            if(!safe(next)){interrupt();return;}
            var velocity=mob.getDeltaMovement();
            mob.setDeltaMovement(charge.direction().x*.55,Math.max(-.04,Math.min(.04,velocity.y)),charge.direction().z*.55);
            mob.hasImpulse=true;
        }
    }

    @Override void interrupt(){
        if(charge==null || (phase==Phase.RECOVERY && hitPoseUntil==0)) return;
        recover(false);
    }

    private void recover(boolean hit) {
        long now = mob.level().getGameTime();
        if (phase != Phase.RECOVERY) until = now + RECOVERY;
        phase = Phase.RECOVERY;
        hitPoseUntil = hit ? now + 4 : 0;
        release();
        NativeProfessionVisuals.phase(mob, hit ? NativeProfessionVisuals.Phase.CHARGE_HIT
                : NativeProfessionVisuals.Phase.IDLE);
    }

    private void release(){
        navigation().stop();if(raised)mob.setAggressive(false);raised=false;
        NativeDrownedGuard.swimIntent(mob,false);
    }

    @Override public void stop(){
        release();charge=null;phase=null;hitPoseUntil=0;
        var visual = NativeProfessionVisuals.state(mob);
        if (visual.outfit() == NativeProfessionVisuals.Outfit.ASSAULT)
            NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.IDLE);
    }
}
