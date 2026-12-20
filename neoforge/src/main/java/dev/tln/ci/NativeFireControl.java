package dev.tln.ci;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

/**
 * Fire discipline for the hostile job archers and lobbers. A native shooter that is about to loose an
 * arced shot — an arrow or a thrown flask — holds it when a same-faction ally stands in the corridor
 * between the muzzle and the intended victim, so a skeleton no longer lobs an arrow down onto a zombie
 * that wandered into the line. The module authors no projectile and touches no explosion or damage: it
 * simply cancels the vanilla projectile's own join when the shot would cross an ally, and only for the
 * arced shots that can actually drop from above. Every threshold is a pure mapping so a GameTest can
 * assert the species differ and the corridor can be asserted with no world at all.
 */
public final class NativeFireControl {
    /** The shooters that read the muzzle corridor before loosing an arced shot. */
    private static final Set<String> DISCIPLINED=Set.of(
        "minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:pillager",
        "minecraft:piglin","minecraft:drowned","minecraft:witch");
    static boolean enabled(){return NativeConfig.feature("tln.ci.disableFireControl",NativeConfig.FIRE_CONTROL);}
    static boolean disciplined(String species){return DISCIPLINED.contains(species);}
    // The muzzle corridor used to be one identical half-width for every shooter, so a skeleton's tight
    // lane and a witch's wide flask arc swept the exact same band. Each species now reads its own — the
    // lobbers sweep widest, the crossbows a middle band and the bows the tightest — while the ally
    // filter and the suppression stay the same. Pure mapping so a test can assert the species differ; no
    // projectile or damage is authored.
    static double corridor(String species){
        return switch(species){
            case "minecraft:witch"->1.4;                                        // the flask lobs over a wide arc
            case "minecraft:piglin","minecraft:drowned"->1.1;                   // the crossbows sweep a middle band
            default->0.9;                                                       // the bows thread the tightest lane
        };
    }
    // The corridor's vertical tolerance was one identical band too, so a shooter treated an ally one
    // step up the slope the same as one straight ahead. Each species now reads its own; the lobbers
    // tolerate the widest drop. Pure mapping so a test can assert the species differ.
    static double band(String species){
        return switch(species){
            case "minecraft:witch"->1.8;                                        // the lob drops from the widest arc
            case "minecraft:piglin","minecraft:drowned"->1.5;
            default->1.2;                                                       // the flat bows tolerate the least
        };
    }
    // The corridor check also ran out to one identical engagement reach for everyone. Each species now
    // reads its own — the ranged ranks check the longest lane, the close lobbers the shortest. Pure
    // mapping so a test can assert the species differ.
    static double range(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->36; // the bows read the longest lane
            case "minecraft:piglin","minecraft:drowned"->28;
            default->22;                                                        // the close lobbers read the shortest
        };
    }
    /** Pure: does a body at {@code p} sit inside the muzzle corridor running from {@code a} to {@code b}? */
    static boolean blocks(Vec3 a,Vec3 b,Vec3 p,double corridor,double band){
        Vec3 d=b.subtract(a);double len2=d.lengthSqr();
        if(len2<1e-6)return false;
        double t=p.subtract(a).dot(d)/len2;
        if(t<=0||t>=1)return false;                                             // only a body strictly between the two counts
        Vec3 c=a.add(d.scale(t));
        return Math.abs(c.y-p.y)<=band&&Math.hypot(c.x-p.x,c.z-p.z)<=corridor;
    }
    // Any same-faction body — other than the shooter and the intended victim — sitting in the corridor
    // means the arced shot could drop onto it, so the shot is held. World lookup only; the pure corridor
    // test above does the deciding.
    static boolean allyInCorridor(ServerLevel level,Mob shooter,LivingEntity victim,String species){
        Vec3 a=shooter.getEyePosition();
        Vec3 b=victim.position().add(0,victim.getBbHeight()*.5,0);
        double len=a.distanceTo(b);
        if(len<1||len>range(species))return false;
        double corridor=corridor(species),band=band(species);
        var box=new AABB(a,b).inflate(corridor,band,corridor);
        return level.getEntitiesOfClass(Mob.class,box,m->m!=shooter&&m!=victim&&m.isAlive()&&!NativeIllusions.illusion(m)&&NativeSkills.allied(shooter,m))
            .stream().anyMatch(m->blocks(a,b,m.position().add(0,m.getBbHeight()*.5,0),corridor,band));
    }
    // Called as a projectile joins the world. Only an arced shot (arrow or thrown flask) from a
    // disciplined native shooter, aimed at a live victim across an ally, is suppressed — and the module
    // cancels the vanilla spawn rather than authoring a projectile of its own.
    boolean suppress(Entity entity){
        if(!enabled()||!(entity instanceof Projectile p))return false;
        if(!(entity instanceof AbstractArrow)&&!(entity instanceof ThrowableProjectile))return false; // only shots that arc
        if(!(p.getOwner() instanceof Mob shooter)||!(shooter.level() instanceof ServerLevel level))return false;
        String species=NativeBosses.id(shooter);
        if(!disciplined(species))return false;
        var victim=shooter.getTarget();
        if(victim==null||!victim.isAlive()||victim.level()!=level)return false;
        return allyInCorridor(level,shooter,victim,species);
    }
}
