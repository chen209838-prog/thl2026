package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;

import java.util.function.Predicate;

/** A lead-weighted chain jab down a verified submerged lane for drowned controllers. */
final class NativeDrownedControl extends NativeProfessionGoal {
    static final int WINDUP=16, RECOVERY=10, COOLDOWN=240, SLOW_TICKS=50;
    private static final double MIN_RANGE=2.0, MAX_RANGE=7.0, MAX_HEIGHT=1.5;
    private record Jab(LivingEntity target,Vec3 origin,Vec3 endpoint,long releaseAt) {}

    private final Drowned mob;
    private final Predicate<BlockPos> region;
    private Jab pending;
    private long recoverUntil;
    private boolean raised;

    NativeDrownedControl(Drowned mob,Predicate<BlockPos> region){this.mob=mob;this.region=region;}

    static boolean handles(Mob mob,String profile){
        return profile.equals("pull")&&mob.getType()==EntityType.DROWNED
                &&MobState.read(mob.getPersistentData()).filter(s->s.species().equals("minecraft:drowned")
                        &&s.role().equals("control")&&!s.extra()).isPresent();
    }

    private WaterBoundPathNavigation navigation(){return ((DrownedGuardSwim)mob).tln$guardWaterNavigation();}
    private boolean ready(LivingEntity target){
        if(!(mob.level() instanceof ServerLevel level)||target==null||mob.getTarget()!=target
                ||!mob.isAlive()||mob.isRemoved()||mob.isNoAi()||mob.isBaby()||mob.isPassenger()||mob.isVehicle()
                ||!mob.getMainHandItem().is(Items.CHAIN)||!mob.getOffhandItem().is(Items.LEAD)
                ||!NativeDrownedGuard.submerged(mob)
                ||!NativeDrownedGuard.wetThreat(target)||Math.abs(target.getY()-mob.getY())>MAX_HEIGHT
                ||NativeSkills.controlled(target)||NativeIllusions.illusion(target)||!NativeSkills.enemy(mob,target))return false;
        if(!region.test(mob.blockPosition())||!region.test(target.blockPosition())
                ||!level.hasChunkAt(mob.blockPosition())||!level.hasChunkAt(target.blockPosition()))return false;
        double d=mob.distanceToSqr(target);
        return d>=MIN_RANGE*MIN_RANGE&&d<=MAX_RANGE*MAX_RANGE;
    }

    private boolean reachable(LivingEntity target){
        Path path=navigation().createPath(target,0);
        if(path==null||!path.canReach()||path.getNodeCount()>96)return false;
        for(int i=path.getNextNodeIndex();i<path.getNodeCount();i++){
            BlockPos pos=path.getNode(i).asBlockPos();
            if(!region.test(pos)||!mob.level().hasChunkAt(pos)
                    ||!NativeMobility.volume(mob,Vec3.atBottomCenterOf(pos),true))return false;
        }
        return true;
    }

    @Override int cooldown(){return COOLDOWN;}
    @Override boolean offer(LivingEntity target){
        if(active()||!ready(target)||!reachable(target))return false;
        pending=new Jab(target,mob.position(),target.getBoundingBox().getCenter(),mob.level().getGameTime()+WINDUP);
        return true;
    }

    @Override boolean active(){
        if(pending==null&&recoverUntil==0)return false;
        long now=mob.level().getGameTime();
        if(!mob.isAlive()||mob.isRemoved()||mob.isNoAi()||!handles(mob,"pull")
                ||pending==null&&now>=recoverUntil||pending!=null&&now>pending.releaseAt()+RECOVERY){stop();return false;}
        return true;
    }

    @Override public void start(){
        if(pending==null)return;
        navigation().stop();NativeDrownedGuard.swimIntent(mob,true);mob.setAggressive(true);raised=true;
        NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.CHAIN_READY);
    }

    @Override public void tick(){
        if(!active()||pending==null)return;
        Jab jab=pending;
        if(!ready(jab.target())||mob.position().distanceToSqr(jab.origin())>.36){interrupt();return;}
        mob.getLookControl().setLookAt(jab.endpoint().x,jab.endpoint().y,jab.endpoint().z,30,30);
        if(mob.level().getGameTime()<jab.releaseAt())return;
        mob.swing(InteractionHand.MAIN_HAND,true);
        NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.CHAIN_RELEASE);
        strike(jab);
        pending=null;recoverUntil=mob.level().getGameTime()+RECOVERY;release();
    }

    private void strike(Jab jab){
        LivingEntity target=jab.target();
        if(!(mob.level() instanceof ServerLevel level)||!ready(target)||!reachable(target))return;
        Vec3 from=mob.position().add(0,mob.getBbHeight()*.62,0);
        Vec3 end=jab.endpoint();
        if(Math.abs(end.y-from.y)>MAX_HEIGHT+1.0)return;
        int samples=Math.max(1,(int)Math.ceil(from.distanceTo(end)/.25));
        for(int i=0;i<=samples;i++){
            Vec3 point=from.lerp(end,(double)i/samples);
            BlockPos pos=BlockPos.containing(point);
            if(!region.test(pos)||!level.hasChunkAt(pos)||!NativeMobility.volume(mob,point,true))return;
        }
        var block=level.clip(new ClipContext(from,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob));
        if(block.getType()!=net.minecraft.world.phys.HitResult.Type.MISS)return;
        AABB swept=new AABB(from,end).inflate(.35);
        if(!level.hasChunksAt(BlockPos.containing(swept.minX,swept.minY,swept.minZ),
                BlockPos.containing(swept.maxX,swept.maxY,swept.maxZ)))return;
        EntityHitResult hit=ProjectileUtil.getEntityHitResult(level,mob,from,end,swept,
                e->e instanceof LivingEntity living&&living.isAlive()&&e.isPickable(),0);
        if(hit==null||hit.getEntity()!=target||!ready(target))return;
        if(mob.doHurtTarget(target)&&target.isAlive())
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,SLOW_TICKS,1,false,true,true),mob);
    }

    @Override void interrupt(){
        if(pending==null)return;
        pending=null;recoverUntil=mob.level().getGameTime()+RECOVERY;release();
        NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.IDLE);
    }
    private void release(){
        navigation().stop();if(raised)mob.setAggressive(false);raised=false;NativeDrownedGuard.swimIntent(mob,false);
    }
    @Override public void stop(){
        release();pending=null;recoverUntil=0;
        if (NativeProfessionVisuals.state(mob).outfit() == NativeProfessionVisuals.Outfit.CONTROL)
            NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.IDLE);
    }
}
