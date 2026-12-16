package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.Path;

import java.util.EnumSet;
import java.util.function.Predicate;

/** Bounds movement and melee without changing the neutral mob's target or anger. */
final class NativeNeutralGuard extends Goal {
    private final ZombifiedPiglin guard;
    private final RoleRegistry.Species species;
    private final CombatWorldData data;
    private final Predicate<BlockPos> region;
    private Mob captain;
    private LivingEntity pursuing;
    private boolean returning;
    private int nextPath;
    private Path ownedPath;

    NativeNeutralGuard(ZombifiedPiglin guard,RoleRegistry.Species species,CombatWorldData data,Predicate<BlockPos> region) {
        this.guard=guard;
        this.species=species;
        this.data=data;
        this.region=region;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    static boolean equipped(Mob mob,RoleRegistry.Species species) {
        return mob instanceof ZombifiedPiglin&&species.neutral()&&mob.getOffhandItem().is(Items.SHIELD)
                &&MobState.read(mob.getPersistentData()).filter(MobState::extra)
                .flatMap(state->species.role(state.role())).filter(RoleRegistry.Role::heavyGuard).isPresent();
    }

    static boolean holdsPosition(Mob mob) {
        return mob instanceof ZombifiedPiglin&&mob.goalSelector.getAvailableGoals().stream()
                .anyMatch(goal->goal.isRunning()&&goal.getGoal() instanceof NativeNeutralGuard);
    }

    private boolean shouldHold() {
        var found=equipped(guard,species)&&guard.isAlive()&&!guard.isBaby()&&!guard.isInWater()
                &&!guard.isPassenger()&&!guard.isVehicle()?SquadGoals.leader(guard,data,species):null;
        if(found!=null&&found.isInWater()) found=null;
        if(found!=captain){
            captain=found;
            pursuing=null;
            returning=false;
        }
        if(captain==null)return false;

        var target=guard.getTarget();
        if(target==null){
            pursuing=null;
            return true;
        }

        var settings=NativeCommandConfig.current();
        int leash=settings.pursuitRange(), inner=settings.returnRadius();
        int reach=target==pursuing?leash:settings.interceptRange();
        double distance=guard.distanceToSqr(captain);
        if(!guard.isAngry()||!guard.isAngryAt(target)||target.isInWater()||!NativeSkills.enemy(guard,target)
                ||NativeSkills.allied(captain,target)||NativeIllusions.illusion(target)
                ||Math.abs(target.getY()-captain.getY())>settings.verticalRange()
                ||captain.distanceToSqr(target)>reach*reach||guard.distanceToSqr(target)>leash*leash
                ||distance>leash*leash||returning&&distance>inner*inner){
            returning=true;
            pursuing=null;
            return true;
        }
        returning=false;
        pursuing=target;
        return false;
    }

    @Override public boolean canUse() { return shouldHold(); }
    @Override public boolean canContinueToUse() { return shouldHold(); }
    @Override public void start() { nextPath=guard.tickCount; repath(); }
    @Override public void tick() { if(guard.tickCount>=nextPath)repath(); }

    private void repath() {
        nextPath=guard.tickCount+20;
        var state=MobState.read(guard.getPersistentData()).orElse(null);
        if(captain==null||state==null)return;
        var post=SquadGoals.guardPost(guard,captain,NativeConversion.budgetRole(guard,state),captain.getYRot(),false,region);
        var navigation=guard.getNavigation();
        if(post!=null&&post.path()!=null&&navigation.moveTo(post.path(),1.0)){
            ownedPath=navigation.getPath();
        }else stop();
    }

    @Override public void stop() {
        if(ownedPath!=null&&guard.getNavigation().getPath()==ownedPath)guard.getNavigation().stop();
        ownedPath=null;
    }
}
