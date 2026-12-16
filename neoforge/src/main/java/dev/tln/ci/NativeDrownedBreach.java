package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Drowned breachers pry only map-approved barriers that seal a verified water route. */
final class NativeDrownedBreach extends NativeProfessionGoal {
    static final int WINDUP=28, RECOVERY=14, COOLDOWN=280;
    private static final double MAX_RANGE=8, MAX_HEIGHT=2, REACH=2.8;
    private record Attempt(LivingEntity target,BlockPos block,BlockState state,Vec3 origin,long startedAt){}

    private final Drowned mob;
    private final ServerLevel level;
    private final BiPredicate<ServerLevel,BlockPos> region;
    private final Predicate<BlockState> barricades;
    private Attempt attempt;
    private long recoverUntil,nextSwing;
    private int crack=-1;
    private boolean raised;

    NativeDrownedBreach(Drowned mob,ServerLevel level,BiPredicate<ServerLevel,BlockPos> region,
                        Predicate<BlockState> barricades){
        this.mob=mob;this.level=level;this.region=region;this.barricades=barricades;
    }

    static boolean handles(Mob mob,String profile){
        return profile.equals("water_cover")&&mob.getType()==EntityType.DROWNED
                &&MobState.read(mob.getPersistentData()).filter(s->s.species().equals("minecraft:drowned")
                        &&s.role().equals("breach")&&!s.extra()).isPresent();
    }

    private WaterBoundPathNavigation navigation(){return ((DrownedGuardSwim)mob).tln$guardWaterNavigation();}

    private boolean ready(LivingEntity target){
        return mob.level()==level&&target!=null&&mob.getTarget()==target&&mob.isAlive()&&!mob.isRemoved()
                &&!mob.isNoAi()&&!mob.isBaby()&&!mob.isPassenger()&&!mob.isVehicle()
                &&mob.getMainHandItem().is(ItemTags.PICKAXES)&&mob.getOffhandItem().is(ItemTags.AXES)
                &&NativeDrownedGuard.submerged(mob)&&NativeDrownedGuard.wetThreat(target)
                &&Math.abs(mob.getY()-target.getY())<=MAX_HEIGHT&&mob.distanceToSqr(target)<=MAX_RANGE*MAX_RANGE
                &&!NativeIllusions.illusion(target)&&!NativeSkills.controlled(target)&&NativeSkills.hostile(mob,target)
                &&level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                &&region.test(level,mob.blockPosition())&&region.test(level,target.blockPosition())
                &&level.hasChunkAt(mob.blockPosition())&&level.hasChunkAt(target.blockPosition());
    }

    private BlockPos obstruction(LivingEntity target){
        Vec3 from=mob.getEyePosition(),to=target.getBoundingBox().getCenter();
        var min=BlockPos.containing(Math.min(from.x,to.x),Math.min(from.y,to.y),Math.min(from.z,to.z));
        var max=BlockPos.containing(Math.max(from.x,to.x),Math.max(from.y,to.y),Math.max(from.z,to.z));
        if(!level.hasChunksAt(min,max))return null;
        var hit=level.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob));
        return hit.getType()==HitResult.Type.BLOCK&&hit.getLocation().distanceToSqr(from)<=REACH*REACH
                &&level.hasChunkAt(hit.getBlockPos())?hit.getBlockPos():null;
    }

    private InteractionHand toolFor(BlockState state){
        if(mob.getMainHandItem().isCorrectToolForDrops(state))return InteractionHand.MAIN_HAND;
        if(mob.getOffhandItem().isCorrectToolForDrops(state))return InteractionHand.OFF_HAND;
        return null;
    }

    private boolean allows(BlockPos pos,BlockState state){
        InteractionHand tool=toolFor(state);
        if(!barricades.test(state)||state.hasBlockEntity()||!state.getFluidState().isEmpty()||tool==null
                ||!state.is(BlockTags.MINEABLE_WITH_PICKAXE)&&!state.is(BlockTags.MINEABLE_WITH_AXE)
                ||!region.test(level,pos)||!level.hasChunkAt(pos)||!level.getWorldBorder().isWithinBounds(pos))return false;
        float hardness=state.getDestroySpeed(level,pos);
        return hardness>0&&hardness<=5&&state.canEntityDestroy(level,pos,mob);
    }

    private boolean hasRoute(LivingEntity target){
        PathResult result=waterPath(target);
        return result.reachable();
    }

    private record PathResult(boolean reachable){}

    private PathResult waterPath(LivingEntity target){
        var path=navigation().createPath(target,0);
        if(path==null||!path.canReach()||path.getNodeCount()>96)return new PathResult(false);
        for(int i=path.getNextNodeIndex();i<path.getNodeCount();i++){
            BlockPos node=path.getNode(i).asBlockPos();
            if(!region.test(level,node)||!level.hasChunkAt(node)
                    ||!NativeMobility.volume(mob,Vec3.atBottomCenterOf(node),true))return new PathResult(false);
        }
        return new PathResult(true);
    }

    @Override int cooldown(){return COOLDOWN;}
    @Override boolean offer(LivingEntity target){
        if(active()||!ready(target))return false;
        BlockPos block=obstruction(target);
        if(block==null)return false;
        BlockState state=level.getBlockState(block);
        if(!allows(block,state)||hasRoute(target))return false;
        attempt=new Attempt(target,block,state,mob.position(),level.getGameTime());
        return true;
    }

    @Override boolean active(){
        if(attempt==null&&recoverUntil==0)return false;
        long now=level.getGameTime();
        if(!mob.isAlive()||mob.isRemoved()||mob.isNoAi()||mob.level()!=level||!handles(mob,"water_cover")
                ||(attempt==null?now>=recoverUntil:now>attempt.startedAt()+WINDUP+4)){stop();return false;}
        return true;
    }

    @Override public void start(){
        if(attempt==null)return;
        navigation().stop();NativeDrownedGuard.swimIntent(mob,true);mob.setAggressive(true);raised=true;
        nextSwing=level.getGameTime();
    }

    private boolean unchanged(Attempt cast){
        return ready(cast.target())&&mob.position().distanceToSqr(cast.origin())<=.49
                &&cast.block().equals(obstruction(cast.target()))&&level.getBlockState(cast.block())==cast.state()
                &&allows(cast.block(),cast.state())&&!hasRoute(cast.target());
    }

    @Override public void tick(){
        if(!active()||attempt==null)return;
        Attempt cast=attempt;
        if(!unchanged(cast)){interrupt();return;}
        long now=level.getGameTime();var at=Vec3.atCenterOf(cast.block());
        mob.getLookControl().setLookAt(at.x,at.y,at.z);
        if(now>=nextSwing){
            boolean axe = now - cast.startedAt() < WINDUP / 2;
            mob.swing(axe ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
            NativeProfessionVisuals.phase(mob, axe ? NativeProfessionVisuals.Phase.BREACH_AXE
                    : NativeProfessionVisuals.Phase.BREACH_PICK);
            nextSwing=now+8;
        }
        long elapsed=now-cast.startedAt();
        if(elapsed>=WINDUP)finish(cast);
        else{
            int stage=(int)(elapsed*10/WINDUP);
            if(stage!=crack){level.destroyBlockProgress(mob.getId(),cast.block(),stage);crack=stage;}
        }
    }

    private void finish(Attempt cast){
        InteractionHand tool=toolFor(cast.state());
        var stack=tool==InteractionHand.OFF_HAND?mob.getOffhandItem():mob.getMainHandItem();
        interrupt();
        if(tool==null||hasRoute(cast.target())||!EventHooks.canEntityGrief(level,mob)
                ||!EventHooks.onEntityDestroyBlock(mob,cast.block(),cast.state()))return;
        var current=tool==InteractionHand.OFF_HAND?mob.getOffhandItem():mob.getMainHandItem();
        if(current==stack&&handles(mob,"water_cover")&&unchanged(cast)
                &&level.destroyBlock(cast.block(),false,mob)){
            stack.hurtAndBreak(1,mob,tool==InteractionHand.OFF_HAND?EquipmentSlot.OFFHAND:EquipmentSlot.MAINHAND);
            NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.BREACH_RECOVER);
        }
    }

    @Override void interrupt(){
        if(attempt==null)return;
        releasePose();attempt=null;recoverUntil=level.getGameTime()+RECOVERY;
        NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.IDLE);
    }

    private void releasePose(){
        if(attempt!=null&&crack>=0)level.destroyBlockProgress(mob.getId(),attempt.block(),-1);
        crack=-1;if(raised)mob.setAggressive(false);raised=false;navigation().stop();
        NativeDrownedGuard.swimIntent(mob,false);
    }

    @Override public void stop(){
        releasePose();attempt=null;recoverUntil=0;
        if(NativeProfessionVisuals.state(mob).outfit()==NativeProfessionVisuals.Outfit.BREACH)
            NativeProfessionVisuals.phase(mob, NativeProfessionVisuals.Phase.IDLE);
    }
}
