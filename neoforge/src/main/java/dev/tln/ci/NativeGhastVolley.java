package dev.tln.ci;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.phys.Vec3;

/**
 * Enhanced AI's ghast volley, reworked onto the native foundation: a ghast's single fireball is
 * broadened into a three-shot spread the moment it enters the world. It authors no projectile class
 * and touches no explosion stat of its own — it recognises the vanilla fireball by its owner, then
 * spawns two more vanilla {@link LargeFireball}s on rotated headings with the ghast's own explosion
 * power — so the blast, the damage and the griefing rule all stay the vanilla ones. The heading
 * rotation is a pure mapping so a GameTest can assert the spread with no world.
 */
public final class NativeGhastVolley {
    /** Branded onto every fireball of a volley so a shot is never broadened twice. */
    static final String BRAND="tln_ci_ghast_volley";
    /** The half-angle, in degrees, each outer shot is flung off the ghast's aim. */
    static final double SPREAD=14.0;
    static boolean enabled(){return NativeConfig.feature("tln.ci.disableGhastVolley",NativeConfig.GHAST_VOLLEY);}

    /** Pure: rotate a projectile heading around the vertical axis by the given degrees. */
    static Vec3 spread(Vec3 dir,double degrees){
        double r=Math.toRadians(degrees),cos=Math.cos(r),sin=Math.sin(r);
        return new Vec3(dir.x*cos-dir.z*sin,dir.y,dir.x*sin+dir.z*cos);
    }

    /** Widen a ghast's own fireball into a volley as it joins the world; other projectiles pass through. */
    void join(Entity entity){
        if(!enabled()||!(entity instanceof LargeFireball ball))return;
        var n=ball.getPersistentData();
        if(n.getBoolean(BRAND))return;
        if(!(ball.getOwner() instanceof Ghast ghast)||!(ball.level() instanceof ServerLevel level))return;
        Vec3 dir=ball.getDeltaMovement();
        if(dir.lengthSqr()<1e-6)return;
        n.putBoolean(BRAND,true);
        int power=ghast.getExplosionPower();
        for(double angle:new double[]{-SPREAD,SPREAD}){
            LargeFireball extra=new LargeFireball(level,ghast,spread(dir,angle),power);
            extra.setPos(ball.getX(),ball.getY(),ball.getZ());
            extra.getPersistentData().putBoolean(BRAND,true);
            level.addFreshEntity(extra);
        }
    }
}
