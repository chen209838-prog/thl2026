package dev.tln.ci;

import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;

/** Runtime swim intent owned by the active drowned guard target goal. */
public interface DrownedGuardSwim {
    boolean tln$isGuardSwimming();
    void tln$setGuardSwimming(boolean active);
    void tln$setShieldSwimming(boolean active);
    WaterBoundPathNavigation tln$guardWaterNavigation();
}
