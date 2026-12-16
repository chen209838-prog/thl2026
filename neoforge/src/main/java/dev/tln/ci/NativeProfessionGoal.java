package dev.tln.ci;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** A profession action that owns movement and aim for its duration. */
abstract class NativeProfessionGoal extends Goal {
    NativeProfessionGoal() {
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    abstract boolean offer(LivingEntity target);
    abstract int cooldown();
    abstract boolean active();
    abstract void interrupt();

    @Override public final boolean canUse() { return active(); }
    @Override public final boolean canContinueToUse() { return active(); }
    @Override public final boolean requiresUpdateEveryTick() { return true; }
}
