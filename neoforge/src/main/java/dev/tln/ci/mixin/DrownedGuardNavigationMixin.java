package dev.tln.ci.mixin;

import dev.tln.ci.DrownedGuardSwim;
import dev.tln.ci.DrownedVisualAccess;
import dev.tln.ci.NativeProfessionVisuals;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Drowned.class)
abstract class DrownedGuardNavigationMixin implements DrownedGuardSwim, DrownedVisualAccess {
    @Shadow @Final protected WaterBoundPathNavigation waterNavigation;
    @Unique private boolean tln$guardSwimming;
    @Unique private boolean tln$shieldSwimming;
    @Unique private NativeProfessionVisuals.State tln$professionVisual = NativeProfessionVisuals.State.NONE;

    @Override public NativeProfessionVisuals.State tln$professionVisual() { return tln$professionVisual; }
    @Override public void tln$setProfessionVisual(NativeProfessionVisuals.State state) { tln$professionVisual = state; }

    @Override public boolean tln$isGuardSwimming() { return tln$guardSwimming; }
    @Override public void tln$setGuardSwimming(boolean active) { tln$guardSwimming = active; }
    @Override public void tln$setShieldSwimming(boolean active) { tln$shieldSwimming = active; }
    @Override public WaterBoundPathNavigation tln$guardWaterNavigation() { return waterNavigation; }

    @Inject(method = "wantsToSwim", at = @At("HEAD"), cancellable = true)
    private void tln$swimWhileGuarding(CallbackInfoReturnable<Boolean> cir) {
        if (tln$guardSwimming || tln$shieldSwimming) cir.setReturnValue(true);
    }
}
