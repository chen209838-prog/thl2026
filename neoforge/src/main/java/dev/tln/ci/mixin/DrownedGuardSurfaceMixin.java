package dev.tln.ci.mixin;

import dev.tln.ci.DrownedGuardSwim;
import net.minecraft.world.entity.monster.Drowned;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The vanilla surfacing goal has no MOVE flag and can otherwise replace a guard's swim path. */
@Mixin(targets = "net.minecraft.world.entity.monster.Drowned$DrownedSwimUpGoal")
abstract class DrownedGuardSurfaceMixin {
    @Shadow @Final private Drowned drowned;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void tln$skipSurfacingWhileGuarding(CallbackInfoReturnable<Boolean> cir) {
        if (((DrownedGuardSwim)drowned).tln$isGuardSwimming()) cir.setReturnValue(false);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tln$skipExistingSurfaceOrder(CallbackInfo ci) {
        if (((DrownedGuardSwim)drowned).tln$isGuardSwimming()) ci.cancel();
    }
}
