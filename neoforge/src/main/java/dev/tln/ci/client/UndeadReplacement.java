package dev.tln.ci.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * GeckoLib "replaced entity" avatar for a vanilla undead mob. It does not own a body: it rides the
 * vanilla zombie/skeleton entity and only supplies the skeleton rig plus a tiny state machine
 * (idle / walk / attack), so the native AI, hitboxes, loot and attributes all stay vanilla. The
 * attack state reuses the vanilla swing flag, so this still reflects the native attack timing.
 */
public abstract class UndeadReplacement implements GeoReplacedEntity {
    private static final RawAnimation IDLE=RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK=RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK=RawAnimation.begin().thenPlay("attack");
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        controllers.add(new AnimationController<>(this,"movement",4,state->
                state.setAndContinue(state.isMoving()?WALK:IDLE)));
        controllers.add(new AnimationController<>(this,"attack",1,state->{
            Entity entity=state.getData(DataTickets.ENTITY);
            if(entity instanceof LivingEntity living&&living.swinging){
                return state.setAndContinue(ATTACK);
            }
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache(){
        return cache;
    }

    /** Drives the vanilla {@code minecraft:zombie}. */
    public static final class Zombie extends UndeadReplacement {
        @Override
        public EntityType<?> getReplacingEntityType(){
            return EntityType.ZOMBIE;
        }
    }

    /** Drives the vanilla {@code minecraft:skeleton}. */
    public static final class Skeleton extends UndeadReplacement {
        @Override
        public EntityType<?> getReplacingEntityType(){
            return EntityType.SKELETON;
        }
    }
}
