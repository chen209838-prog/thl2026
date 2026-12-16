package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.Predicate;

final class NativeDrownedGuard extends Goal {
    private final Drowned guard;
    private final RoleRegistry.Species species;
    private final CombatWorldData data;
    private final Predicate<BlockPos> region;
    private final WaterBoundPathNavigation navigation;
    private Path ownedPath;
    private int nextRoute;

    NativeDrownedGuard(Drowned guard,RoleRegistry.Species species,CombatWorldData data,Predicate<BlockPos> region) {
        this.guard=guard;
        this.species=species;
        this.data=data;
        this.region=region;
        this.navigation=((DrownedGuardSwim)guard).tln$guardWaterNavigation();
        setFlags(EnumSet.of(Flag.MOVE));
    }

    static void swimIntent(Mob mob,boolean active) {
        if(mob instanceof Drowned drowned){
            ((DrownedGuardSwim)drowned).tln$setGuardSwimming(active);
            drowned.updateSwimming();
        }
    }

    static boolean submerged(Mob mob) {
        return mob.isInWater()&&swimVolume(mob,mob.position());
    }

    private static boolean swimVolume(Mob mob,Vec3 at) {
        if(!NativeMobility.volume(mob,at,true))return false;
        // A flowing cell can carry the water tag while its surface is below the entity.
        var box=mob.getBoundingBox().move(at.subtract(mob.position()));
        int top=Mth.floor(box.maxY-1e-6);
        var level=mob.level();
        for(int x=Mth.floor(box.minX);x<=Mth.floor(box.maxX-1e-6);x++){
            for(int z=Mth.floor(box.minZ);z<=Mth.floor(box.maxZ-1e-6);z++){
                var cell=new BlockPos(x,top,z);
                if(top+level.getFluidState(cell).getHeight(level,cell)+1e-6<box.maxY)return false;
            }
        }
        return true;
    }

    static boolean wetThreat(LivingEntity target) {
        var pos=target.blockPosition();
        return target.isInWater()&&target.level().hasChunkAt(pos)&&target.level().getFluidState(pos).is(FluidTags.WATER);
    }

    @Override public boolean canUse() {
        return ((DrownedGuardSwim)guard).tln$isGuardSwimming()&&guard.isInWater()&&guard.getTarget()==null;
    }
    @Override public boolean canContinueToUse() { return canUse(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() { nextRoute=guard.tickCount; tick(); }

    @Override public void tick() {
        var captain=SquadGoals.leader(guard,data,species);
        if(captain==null||!submerged(captain)||!submerged(guard)){
            stop();
            return;
        }
        if(ownedPath!=null&&!ownedPath.isDone()&&!safe(ownedPath.getNextNode().asBlockPos()))stop();
        if(guard.tickCount<nextRoute)return;
        nextRoute=guard.tickCount+20;
        var state=MobState.read(guard.getPersistentData()).orElseThrow();
        var post=SquadGoals.guardPost(guard,captain,NativeConversion.budgetRole(guard,state),captain.getYRot(),true,
                region,this::safeRoute);
        if(post==null||post.path()==null){
            stop();
        }else if(navigation.moveTo(post.path(),1.0)){
            // PathNavigation can retain its previous path when the replacement is identical.
            ownedPath=navigation.getPath();
        }else stop();
    }

    private boolean safe(BlockPos pos) {
        return region.test(pos)&&swimVolume(guard,Vec3.atBottomCenterOf(pos));
    }

    private Path safeRoute(BlockPos destination) {
        if(!safe(destination))return null;
        var path=navigation.createPath(destination,0);
        if(path==null||!path.canReach())return null;
        for(int i=path.getNextNodeIndex();i<path.getNodeCount();i++){
            if(!safe(path.getNode(i).asBlockPos()))return null;
        }
        return path;
    }

    @Override public void stop() {
        if(ownedPath!=null&&navigation.getPath()==ownedPath)navigation.stop();
        ownedPath=null;
    }
}
