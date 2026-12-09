package dev.tln.ci.mixin;

import dev.tln.ci.NativeProfessionVisuals;
import dev.tln.ci.ProfessionVisualAccess;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({Zombie.class, AbstractSkeleton.class, Spider.class, AbstractPiglin.class, AbstractIllager.class})
abstract class ZombieProfessionVisualMixin implements ProfessionVisualAccess {
    @Unique private NativeProfessionVisuals.State tln$visual = NativeProfessionVisuals.State.NONE;

    @Override public NativeProfessionVisuals.State tln$professionVisual() { return tln$visual; }
    @Override public void tln$setProfessionVisual(NativeProfessionVisuals.State state) { tln$visual = state; }
}
