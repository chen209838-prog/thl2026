package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Species-aware extensions. Native fallback is explicit, never silently counted as a custom skill. */
public final class NativeDistinctActions {
    private static final Set<String> DECOYS=Set.of("minecraft:enderman","minecraft:evoker","minecraft:vex");
    private static final Set<String> CREEPER_PROFILES=Set.of("native_charge","native_siege","native_ambush");
    private static final Set<String> MAGMA_PROFILES=Set.of("advance","flank");
    private static final Set<String> RAVAGER_PROFILES=Set.of("advance","breach","cover","repel","protect");
    private static final Set<String> PILLAGER_PROFILES=Set.of("retreat","cover","flank");
    private static final Set<String> VINDICATOR_PROFILES=Set.of("advance","flank","breach");
    private static final Set<String> RANGED_SPECIES=Set.of("minecraft:skeleton","minecraft:stray","minecraft:bogged");
    private static final Set<String> RANGED_PROFILES=Set.of("retreat","cover","flank");
    private static final Set<String> ZPIGLIN_SPECIES=Set.of("minecraft:zombified_piglin");
    private static final Set<String> ZPIGLIN_PROFILES=Set.of("advance","flank","hunter_flank");
    private static final Set<String> INFANTRY_SPECIES=Set.of("minecraft:zombie","minecraft:husk","minecraft:zombie_villager");
    private static final Set<String> INFANTRY_PROFILES=Set.of("advance","dust_advance","breach");
    private static final Set<String> SPIDER_SPECIES=Set.of("minecraft:spider","minecraft:cave_spider");
    private static final Set<String> SPIDER_PROFILES=Set.of("flank");
    private static final Set<String> WITHER_SKELETON_SPECIES=Set.of("minecraft:wither_skeleton");
    private static final Set<String> WITHER_SKELETON_PROFILES=Set.of("flank");
    private NativeDistinctActions(){}
    // Creeper roles are independent: charge rushes straight in, siege breaches with a longer lunge,
    // ambush circles to the flank. Each maps to a distinct MOVE primitive and every approach is
    // collision-checked by the MOVE Goal. Native swell/ignite and mobGriefing stay authoritative.
    static String creeperMove(String profile){
        return switch(profile){case "native_charge"->"advance";case "native_siege"->"breach";case "native_ambush"->"flank";default->"";};
    }
    // Siege and ambush hold the fuse during the approach so a premature native swell cannot abort the
    // run; charge leaves it alone. The held value is the same field vanilla SwellGoal itself drives.
    static boolean creeperHoldsFuse(String profile){return profile.equals("native_siege")||profile.equals("native_ambush");}
    // Vanilla SwellGoal engages its fuse within 3 blocks; outside that a holding creeper keeps its
    // distance. Both holding roles used to read the exact same 3-block standoff, so a breaching siege
    // and a flanking ambush released the native fuse at the identical range. Each holding role now
    // commits from its own standoff — the siege breaches from a wider reach, the ambush keeps the fuse
    // down until it is right on the prey. Squared units, so a test can assert the roles differ; only
    // the native swell direction is steered here and no attribute or damage is written.
    static double detonateStandoffSqr(String profile){
        return switch(profile){
            case "native_siege"->12.25;
            case "native_ambush"->6.25;
            default->9.0;
        };
    }
    // The creeper's three roles (charge/siege/ambush) all gated their engage on one shared inline
    // squared three-block standoff (`distance>=9`), so a breaching siege, a circling ambush and a
    // rushing charge all opened from the exact same near gate even though each already authored its
    // own fuse-release standoff (detonateStandoffSqr). Each role now reads its own authored minimum
    // engage distance: the siege needs the most room to build its breach, the ambush circles from the
    // middle and the charge opens at point-blank. Squared units, so a test can assert the roles
    // differ; only the eligibility near gate moves and no attribute or damage is written.
    static double engageSqr(String profile){
        return switch(profile){
            case "native_siege"->9.0;    // the breaching siege needs the most room to build up
            case "native_ambush"->6.25;  // the circling ambush opens from the middle gate
            case "native_charge"->4.0;   // the rush opens at point-blank
            default->9.0;                // any other profile keeps the baseline near gate
        };
    }
    // The creeper's ambush, the pillager's scout and the spider's web-spinner all circled out onto the
    // exact same `2`-forward by `3`-lateral flank cell, so three different species' flanking move drove
    // to byte-identical destinations even though each already ran its own MOVE primitive. Each species
    // now cuts its own wide flank. The vindicator's executioner and the zombified piglin's revenge
    // hunter later collapsed onto one identical `1`-forward by `4`-lateral cell for the same reason, so
    // both melee flankers now read from this same authored table. The cave spider's tight flank was
    // still a bare inline `3`-forward by `1`-lateral while its sibling the web-spinner read this table,
    // so it now reads its own authored cell here too. The wither skeleton's soul swordsman was the last
    // melee flanker still written as a bare inline `3`-forward by `4`-lateral cut while every sibling
    // read this table, so it now reads its own authored cell here as well. Pure geometry so a test can
    // assert the species differ; it is still a MOVE Goal request and no attribute or damage is written.
    record Flank(double forward,double lateral){}
    static Flank flankLine(String species){
        return switch(species){
            case "minecraft:creeper"->new Flank(2,3);             // the ambush loops in closest
            case "minecraft:pillager"->new Flank(3,5);            // the scout circles widest
            case "minecraft:spider"->new Flank(2.5,2);            // the web-spinner cuts in flatter
            case "minecraft:cave_spider"->new Flank(3,1);         // the cave dweller dashes in tight on a longer lead
            case "minecraft:vindicator"->new Flank(1,4);          // the executioner swings wide off a short lead
            case "minecraft:zombified_piglin"->new Flank(2,5);    // the revenge hunter cuts its own wide cell
            case "minecraft:wither_skeleton"->new Flank(3,4);     // the soul swordsman drives a longer, wider cut
            default->new Flank(2,3);                              // the baseline and any unknown species
        };
    }
    // The husk's dust assault (`dust_advance`) and the zombified piglin's soul-hunter (`hunter_flank`)
    // both cut in on the exact same `3`-forward by `2`-lateral diagonal, so two different species' wide
    // cuts drove to byte-identical destinations even though each already ran its own MOVE primitive.
    // Each now reads its own authored diagonal from one pure mapping. Pure geometry so a test can
    // assert the species differ; it is still a MOVE Goal request and no attribute or damage is written.
    static Flank diagonalCut(String species){
        return switch(species){
            case "minecraft:husk"->new Flank(3,2);              // the dust assault swirls wide off the advance
            case "minecraft:zombified_piglin"->new Flank(4,2.5); // the soul-hunter cuts its own wider diagonal
            default->new Flank(3,2);                            // the baseline and any unknown species
        };
    }
    // The creeper's straight charge and breaching siege wrote their run as bare inline `fx*3`/`fx*5` —
    // the exact generic melee baseline (`straightReach` default), so a creeper charged and breached to
    // the identical destination as any generic undead even though it already carried its own flank cell
    // and detonate standoff. Each role now reads its own authored lunge. Pure geometry so a test can
    // assert the charge/siege leave the melee baseline; still a MOVE Goal request and no attribute or
    // damage is written.
    record CreeperLunge(double charge,double siege){}
    static CreeperLunge creeperLunge(){
        return new CreeperLunge(1.5,4.8); // slips in close to detonate, breaches on its own long run
    }
    /** Role-specific approach destination, or null when the roles cannot act. Package-private for tests. */
    static Vec3 creeperDestination(Creeper creeper,LivingEntity target,String profile){
        var delta=target.position().subtract(creeper.position());
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        int side=(creeper.getUUID().hashCode()&1)==0?1:-1;
        var f=flankLine("minecraft:creeper");
        var l=creeperLunge();
        return switch(creeperMove(profile)){
            case "advance"->creeper.position().add(fx*l.charge(),0,fz*l.charge());
            case "breach"->creeper.position().add(fx*l.siege(),0,fz*l.siege());
            case "flank"->creeper.position().add(fx*f.forward()-fz*f.lateral()*side,0,fz*f.forward()+fx*f.lateral()*side);
            default->null;
        };
    }
    // The three decoy species each escape their own way rather than sharing one retreat: the enderman
    // blinks to a flank of the prey, the evoker withdraws behind its summons, the vex slips away
    // through the air. The doubles themselves are shaped per species in NativeIllusions.
    static String decoyMove(String species){
        return switch(species){
            case "minecraft:enderman"->"teleport";
            case "minecraft:vex"->"air_retreat";
            default->"retreat";
        };
    }
    // The three decoy species each escape their own way, but they all left behind the identical
    // 32-mote POOF, so the enderman's blink, the evoker's withdrawal and the vex's slip read exactly
    // the same. Each now leaves its own decoy signature: the enderman vanishes in the widest burst,
    // the evoker a full fan and the vex the faintest. Pure mapping so a test can assert the species
    // differ; only the same POOF particle type is sent and no entity, loot or damage is created.
    static int decoyBurst(String species){
        return switch(species){
            case "minecraft:enderman"->36;
            case "minecraft:evoker"->28;
            case "minecraft:vex"->20;
            default->32;
        };
    }
    // The three decoy species each left the identical .6 x .5 x .6 POOF at speed .02, so the enderman's
    // blink, the evoker's withdrawal and the vex's slip read exactly the same burst even though
    // decoyBurst had already given each its own mote count. Each now scatters its own. Pure mapping so
    // a test can assert the species differ; only the same POOF particle type is sent and no entity,
    // loot or damage is created.
    static NativeSkills.Spread decoySpread(String species){
        return switch(species){
            case "minecraft:enderman"->new NativeSkills.Spread(.85,.7,.85,.028); // the blink leaves the widest puff
            case "minecraft:evoker"->new NativeSkills.Spread(.7,.55,.7,.023);    // the withdrawal a full fan
            case "minecraft:vex"->new NativeSkills.Spread(.45,.38,.45,.016);     // the slip the faintest
            default->new NativeSkills.Spread(.6,.5,.6,.02);                      // the baseline and any unknown species
        };
    }
    // The three decoy species each leave their own mote count and scatter their own envelope, but every
    // one of them still popped that POOF from the identical .5-of-body band, so a differently-sized frame
    // erupted from the same fraction of its height. Each now emits from its own band on its own frame.
    // Pure mapping so a test can assert the species differ; only the same POOF particle is sent and no
    // entity, loot or damage is created.
    static double decoyEmit(String species){
        return switch(species){
            case "minecraft:enderman"->.62;  // the tall blink pops high on its frame
            case "minecraft:evoker"->.46;    // the withdrawal puffs from mid-chest
            case "minecraft:vex"->.68;       // the small slip emerges near its crown
            default->.5;                     // the baseline and any unknown species
        };
    }
    // The cube's two roles leap differently: jump pounces straight at the prey, lava hops onto a
    // lateral flanking cell. Both cells were still bare inline literals — the sole DistinctAction whose
    // leap geometry had not been authored as a record while every sibling reads its own — so each now
    // reads its own pure line. Pure geometry; the hop still runs through the native move/jump controls
    // and the same region/ground/volume checks, and no speed or jump attribute is changed.
    record MagmaLeap(double pounce,double forward,double lateral){}
    static MagmaLeap magmaLine(){
        return new MagmaLeap(4,2,4); // jump pounces straight; lava swings wider than it leads
    }
    static Vec3 magmaLeap(String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        var l=magmaLine();
        return switch(profile){
            case "flank"->new Vec3(fx*l.forward()-fz*l.lateral()*side,0,fz*l.forward()+fx*l.lateral()*side);
            default->new Vec3(fx*l.pounce(),0,fz*l.pounce());
        };
    }
    // The pounce and the lateral lava hop also drove their native move request at the identical bare
    // speed `1`, so the straight pounce and the wide swinging hop read the exact same pace even after
    // magmaLine had already given each its own leap cells. Each role now reads its own authored hop
    // speed and the fallback keeps the baseline. Pure mapping; no speed or jump attribute is changed.
    static double magmaSpeed(String profile){
        return switch(profile){
            case "advance"->1.15;  // the jump pounces briskly straight at the prey
            case "flank"->.9;      // the lava hop swings wide at a calmer pace
            default->1.0;          // any other cube role keeps the baseline hop speed
        };
    }
    // jump pounces straight at the prey, lava hops to a lateral flanking cell; both keep the native
    // hop and the same ground/volume gates. The region gate is injected so the hop is headlessly
    // verifiable (as NativeTactics.requestChecked does); production passes withinRegion. No attribute
    // is touched. Callers must have established eligibility.
    static boolean magmaHop(MagmaCube mob,LivingEntity target,String profile,ServerLevel level,Predicate<BlockPos> region){
        var location=magmaLeap(profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
        if(location==null)return false;
        var dest=mob.position().add(location);
        if(!region.test(BlockPos.containing(dest))||!NativeSquads.safeGround(level,BlockPos.containing(dest)))return false;
        if(!NativeMobility.volume(mob,dest.add(0,1,0),false))return false;
        // A native-size hop request; no speed or jump attributes changed.
        mob.getMoveControl().setWantedPosition(dest.x,dest.y,dest.z,magmaSpeed(profile));
        mob.getJumpControl().jump();
        return true;
    }
    // The straight charge (`advance`) and breach (`breach`) lines used to be one constant reach each —
    // `fx*3` and `fx*5` — for every melee species, so an undead assault, a zombie villager's push, a
    // zombified piglin's rush, a vindicator's charge and a ravager's ram all resolved to the exact
    // same step. Each species now commits its own straight reach, so the professions are independent
    // rather than one generic advance. Pure units; the MOVE Goal still runs its own collision and
    // eligibility checks and no attribute or damage is written.
    static double straightReach(String species,String profile){
        boolean breach=profile.equals("breach");
        return switch(species){
            case "minecraft:ravager"->breach?5.5:4.0;
            case "minecraft:husk"->breach?4.5:3.0;
            case "minecraft:zombified_piglin"->3.5;
            case "minecraft:vindicator"->breach?4.0:2.0;
            case "minecraft:zombie_villager"->breach?3.5:2.5;
            default->breach?5.0:3.0;
        };
    }
    // The ravager's war (cover) and guard (protect) roles were the last two of its five that still
    // wrote their geometry as bare inline cells (`fx*1` and `fx*1-fz*2*side`) while the ram and siege
    // already read the authored straightReach. The war holds a short suppression lope and the guard
    // braces one step out onto a wide lateral cell; each now reads its own authored line. Pure geometry
    // so tests can assert the war/guard leave bare constants; no attribute or explosion is touched.
    record RavagerLine(double lope,double brace,double braceLateral){}
    static RavagerLine ravagerLine(){
        return new RavagerLine(1,1,2); // the war lopes just short of contact; the guard braces one step out onto a wide cell
    }
    // The ravager's five roles each commit to their own line instead of a shared advance: ram drives
    // straight through the prey, siege makes the longest breaching run, war holds a short suppression
    // lope, shock plants and unleashes the native roar, guard braces to the protected ally's flank.
    // Pure geometry so tests can assert the four approaches differ; no attribute or explosion touched.
    static Vec3 ravagerApproach(String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        double r=straightReach("minecraft:ravager",profile);
        var l=ravagerLine();
        return switch(profile){
            case "breach"->new Vec3(fx*r,0,fz*r);
            case "cover"->new Vec3(fx*l.lope(),0,fz*l.lope());
            case "protect"->new Vec3(fx*l.brace()-fz*l.braceLateral()*side,0,fz*l.brace()+fx*l.braceLateral()*side);
            case "advance"->new Vec3(fx*r,0,fz*r);
            default->null;
        };
    }
    // Each approach runs through a distinct MOVE primitive; shock does not advance at all.
    static String ravagerMove(String profile){
        return switch(profile){
            case "breach"->"breach";
            case "cover"->"cover";
            case "protect"->"flank";
            case "advance"->"advance";
            default->"";
        };
    }
    // The shock role raises the native stunned event; vanilla aiStep then owns the private roar that
    // applies the native strong knockback and melee burst within four blocks. Only the public entity
    // event is raised here, so no damage, knockback or attribute is written by this module.
    static boolean ravagerShock(Ravager ravager){
        if(ravager.getStunnedTick()>0||ravager.getRoarTick()>0||ravager.getAttackTick()>0)return false;
        ravager.handleEntityEvent((byte)39);
        return true;
    }
    // The pillagers' three mobile roles each break contact their own way instead of sharing one
    // retreat: the marksman falls straight back down the firing lane, the gunner sidesteps into cover,
    // the scout circles out onto a flank. The retreat and cover used the exact same `4`-back and
    // `3`-lateral cells as the skeleton family's baseline ranged roles, so a crossbowman and a bowman
    // broke contact identically even though their flanks were already split; the marksman/gunner now
    // read their own authored line. Pure geometry so tests can assert the three lines differ and the
    // pillager no longer collapses onto the bow baseline; the native charge flag the roles hold is the
    // same field vanilla RangedCrossbowAttackGoal drives, and this module never spawns a projectile,
    // writes arrow damage or changes an attribute.
    record PillagerLine(double back,double cover){}
    static PillagerLine pillagerLine(){
        return new PillagerLine(5,4); // the crossbowman backs off further and sidesteps wider than the bow baseline
    }
    static Vec3 pillagerApproach(String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        var f=flankLine("minecraft:pillager");
        var line=pillagerLine();
        return switch(profile){
            case "retreat"->new Vec3(-fx*line.back(),0,-fz*line.back());
            case "cover"->new Vec3(-fz*line.cover()*side,0,fx*line.cover()*side);
            case "flank"->new Vec3(fx*f.forward()-fz*f.lateral()*side,0,fz*f.forward()+fx*f.lateral()*side);
            default->null;
        };
    }
    // Each role runs its own MOVE primitive, so the relocation is a distinct goal request rather than a
    // shared withdrawal.
    static String pillagerMove(String profile){
        return switch(profile){case "retreat"->"retreat";case "cover"->"cover";case "flank"->"flank";default->"";};
    }
    // The marksman keeps the crossbow drawn while withdrawing and the scout keeps it drawn while
    // circling; the gunner lets vanilla own its own charge cadence. The flag written is the same one
    // vanilla RangedCrossbowAttackGoal toggles, so the native shot stays authoritative.
    static boolean pillagerHoldsCharge(String profile){return profile.equals("retreat")||profile.equals("flank");}
    // The vindicator's three melee roles each close their own way instead of sharing one advance: the
    // berserker charges straight into melee range, the engineer makes the longest breaching run at the
    // prey, the executioner swings wide onto a lateral execution cell. Pure geometry so tests can
    // assert the three lines differ; each is still a MOVE Goal request that runs its own collision and
    // eligibility checks. No attribute, damage or equipment is written by this module.
    static Vec3 vindicatorApproach(String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        double r=straightReach("minecraft:vindicator",profile);
        var f=flankLine("minecraft:vindicator");
        return switch(profile){
            case "advance"->new Vec3(fx*r,0,fz*r);
            case "breach"->new Vec3(fx*r,0,fz*r);
            case "flank"->new Vec3(fx*f.forward()-fz*f.lateral()*side,0,fz*f.forward()+fx*f.lateral()*side);
            default->null;
        };
    }
    // Each role runs its own MOVE primitive, so the closure is a distinct goal request rather than a
    // shared charge.
    static String vindicatorMove(String profile){
        return switch(profile){case "advance"->"advance";case "breach"->"breach";case "flank"->"flank";default->"";};
    }
    // The skeleton family's ranged roles each break contact along their own line instead of one shared
    // retreat: the sniper backpedals straight down its firing lane, the skeleton suppressor sidesteps
    // into cover, the skirmisher circles wide onto the flank. Species bias keeps the frost kiter
    // furthest out and the bogged closest in. The bias itself is one pure per-species signature so the
    // cover (suppress) line is species-flavoured too, not just the retreat; native bow draw, arrow and
    // damage stay authoritative and no attribute is written. The skirmisher's flank lead was the last
    // cell still a bare inline `fx*2` while its back/wide/cover already read the per-species signature,
    // so the lead is now authored into the same record and the frost kiter leads furthest out, the
    // bogged closest in.
    record Ranging(double back,double wide,double cover,double forward){}
    static Ranging ranging(String species){
        return switch(species){
            case "minecraft:stray"->new Ranging(6,4,5,2.5);   // the frost kiter leads furthest out
            case "minecraft:bogged"->new Ranging(2,2,1,1.5);  // the bogged skirmisher leads closest in
            default->new Ranging(4,3,3,2);                    // the baseline and any unknown species
        };
    }
    static Vec3 rangedApproach(String species,String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        var r=ranging(species);
        return switch(profile){
            case "retreat"->new Vec3(-fx*r.back(),0,-fz*r.back());
            case "cover"->new Vec3(-fz*r.cover()*side,0,fx*r.cover()*side);
            case "flank"->new Vec3(fx*r.forward()-fz*r.wide()*side,0,fz*r.forward()+fx*r.wide()*side);
            default->null;
        };
    }
    // Each role runs its own MOVE primitive, so the break-contact is a distinct goal request rather
    // than a shared withdrawal.
    static String rangedMove(String profile){
        return switch(profile){case "retreat"->"retreat";case "cover"->"cover";case "flank"->"flank";default->"";};
    }
    // The zombified piglin's roles split its aggression two ways: the blood role charges straight into
    // melee range, the revenge/hunter roles swing wide onto a flanking cell to cut the prey off. Pure
    // geometry so tests can assert the two lines differ; the native melee, fire immunity and anger stay
    // authoritative and no attribute, damage or anger value is written by this module.
    static Vec3 zombifiedPiglinApproach(String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        double r=straightReach("minecraft:zombified_piglin",profile);
        var f=flankLine("minecraft:zombified_piglin");
        return switch(profile){
            case "advance"->new Vec3(fx*r,0,fz*r);
            case "flank"->new Vec3(fx*f.forward()-fz*f.lateral()*side,0,fz*f.forward()+fx*f.lateral()*side);
            // The soul-hunter used to reuse the revenge role's identical wide flank. It now drives
            // forward on a tighter lateral of its own. Pure geometry; native melee/fire immunity and
            // anger stay authoritative.
            case "hunter_flank"->{
                var d=diagonalCut("minecraft:zombified_piglin");
                yield new Vec3(fx*d.forward()-fz*d.lateral()*side,0,fz*d.forward()+fx*d.lateral()*side);
            }
            default->null;
        };
    }
    // Each role runs its own MOVE primitive, so the closure is a distinct goal request rather than a
    // shared charge.
    static String zombifiedPiglinMove(String profile){
        return switch(profile){case "advance"->"advance";case "flank"->"flank";case "hunter_flank"->"flank";default->"";};
    }
    // The undead infantry's three roles used to collapse onto one forward step; now the assault
    // charges straight into melee, the husk's dust assault (dust_advance) swirls wide, and the breach
    // makes the longest breaching run. The straight reach is keyed on the species too, so a zombie's
    // assault and a zombie villager's differ rather than sharing one step. Pure geometry so tests can
    // assert the three lines differ; each runs through its own MOVE primitive and native melee/
    // attributes stay authoritative.
    static Vec3 infantryApproach(String species,String profile,Vec3 delta,int side){
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        double r=straightReach(species,profile);
        return switch(profile){
            case "advance"->new Vec3(fx*r,0,fz*r);
            case "dust_advance"->{
                var d=diagonalCut(species);
                yield new Vec3(fx*d.forward()-fz*d.lateral()*side,0,fz*d.forward()+fx*d.lateral()*side);
            }
            case "breach"->new Vec3(fx*r,0,fz*r);
            default->null;
        };
    }
    // Each role runs its own MOVE primitive, so the closure is a distinct goal request rather than a
    // shared advance.
    static String infantryMove(String profile){
        return switch(profile){case "advance"->"advance";case "dust_advance"->"dust_advance";case "breach"->"breach";default->"";};
    }
    // The spider family's hunter flank used to collapse onto one shared lateral step; now the
    // web-spinner encircles wide while the cave dweller dashes in tight. Both cells are authored in the
    // shared flankLine table so neither species carries an anonymous literal. Pure geometry so tests can
    // assert the two lines differ; both run the shared flank MOVE primitive and native melee, venom
    // and climbing stay authoritative.
    static Vec3 spiderApproach(String species,String profile,Vec3 delta,int side){
        if(!profile.equals("flank"))return null;
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        var f=flankLine(species);
        return switch(species){
            case "minecraft:spider","minecraft:cave_spider"->new Vec3(fx*f.forward()-fz*f.lateral()*side,0,fz*f.forward()+fx*f.lateral()*side);
            default->null;
        };
    }
    // Both hunters run the shared flank MOVE primitive; only the approach line differs by species.
    static String spiderMove(String profile){return profile.equals("flank")?"flank":"";}
    // The wither skeleton's soul swordsman used to share the generic flank step; now it drives a
    // longer, wider cut-in of its own, read from the same authored flankLine table every other melee
    // flanker reads rather than a bare inline cell. Pure geometry so a test can assert the line differs
    // from the generic and matches its authored cell; it still runs the shared flank MOVE primitive and
    // the native melee, fire/wither immunity and attributes stay authoritative — no damage or attribute
    // is written here.
    static Vec3 witherSkeletonApproach(String profile,Vec3 delta,int side){
        if(!profile.equals("flank"))return null;
        double len=Math.sqrt(delta.x*delta.x+delta.z*delta.z);
        if(len<.1)return null;
        double fx=delta.x/len,fz=delta.z/len;
        var f=flankLine("minecraft:wither_skeleton");
        return new Vec3(fx*f.forward()-fz*f.lateral()*side,0,fz*f.forward()+fx*f.lateral()*side);
    }
    // The soul swordsman runs the shared flank MOVE primitive; only its approach line is its own.
    static String witherSkeletonMove(String profile){return profile.equals("flank")?"flank":"";}
    // The shulker's deliberate anchor searched a bare inline grid: both prey-relative flanks crossed
    // with an anonymous distance ring {3,4,2,5} and vertical spread {0,1,-1,2}. Pure geometry so a
    // test can assert the shulker carries its own anchor shape; a species that fields no anchor lays
    // no cells. No world access here.
    record Anchor(int[] distances,int[] rise){}
    static Anchor anchor(String species){
        return switch(species){
            case "minecraft:shulker"->new Anchor(new int[]{3,4,2,5},new int[]{0,1,-1,2}); // two flanks ringed near-out
            default->new Anchor(new int[0],new int[0]);                                   // a species with no anchor lays nothing
        };
    }
    // Ordered, bounded candidate cells for a deliberate flank anchor: the two prey-relative flanks,
    // nearest first, each with a small vertical spread. Pure: no world access, so tests can assert it.
    static List<BlockPos> anchorCandidates(Shulker shulker,LivingEntity target){
        var origin=shulker.blockPosition();
        double dx=shulker.getX()-target.getX(),dz=shulker.getZ()-target.getZ(),len=Math.sqrt(dx*dx+dz*dz);
        double ux=len<.1?-Math.sin(Math.toRadians(shulker.getYRot())):dx/len;
        double uz=len<.1?Math.cos(Math.toRadians(shulker.getYRot())):dz/len;
        var anchor=anchor(NativeBosses.id(shulker));
        List<BlockPos> out=new ArrayList<>();
        for(double[] flank:new double[][]{{-uz,ux},{uz,-ux}})
            for(int dist:anchor.distances())
                for(int dy:anchor.rise())
                    out.add(new BlockPos((int)Math.floor(shulker.getX()+flank[0]*dist),origin.getY()+dy,(int)Math.floor(shulker.getZ()+flank[1]*dist)));
        return out;
    }
    // The shift role braces (pending peek closed, native implementation) and relocates to a checked
    // flank surface instead of a blind random hop, firing the same teleport event as vanilla; when no
    // candidate attaches it falls back to the native relocation. Never creates a second shulker.
    static boolean shulkerAnchor(Shulker shulker,LivingEntity target){
        if(!(shulker.level() instanceof ServerLevel level))return false;
        shulker.setRawPeekAmount(0);
        for(var cell:anchorCandidates(shulker,target)){
            if(level.isOutsideBuildHeight(cell)||!level.isEmptyBlock(cell)||!level.getWorldBorder().isWithinBounds(cell))continue;
            if(!level.noCollision(shulker,new AABB(cell).deflate(1.0E-6))||shulker.findAttachableSurface(cell)==null)continue;
            var event=new EntityTeleportEvent.EnderEntity(shulker,cell.getX()+.5,cell.getY(),cell.getZ()+.5);
            if(NeoForge.EVENT_BUS.post(event).isCanceled())continue;
            var to=BlockPos.containing(event.getTargetX(),event.getTargetY(),event.getTargetZ());
            if(level.isOutsideBuildHeight(to)||!level.isEmptyBlock(to)||!level.getWorldBorder().isWithinBounds(to)||
                !level.noCollision(shulker,new AABB(to).deflate(1.0E-6)))continue;
            Direction face=shulker.findAttachableSurface(to);
            if(face==null)continue;
            shulker.setAttachFace(face);
            shulker.setPos(to.getX()+.5,to.getY(),to.getZ()+.5);
            level.gameEvent(GameEvent.TELEPORT,to,GameEvent.Context.of(shulker));
            shulker.setRawPeekAmount(0);
            return true;
        }
        return shulker.teleportSomewhere();
    }
    static boolean handles(String species,String profile){
        return species.equals("minecraft:creeper")&&CREEPER_PROFILES.contains(profile)||
            species.equals("minecraft:magma_cube")&&MAGMA_PROFILES.contains(profile)||
            species.equals("minecraft:ravager")&&RAVAGER_PROFILES.contains(profile)||
            species.equals("minecraft:pillager")&&PILLAGER_PROFILES.contains(profile)||
            species.equals("minecraft:vindicator")&&VINDICATOR_PROFILES.contains(profile)||
            RANGED_SPECIES.contains(species)&&RANGED_PROFILES.contains(profile)||
            ZPIGLIN_SPECIES.contains(species)&&ZPIGLIN_PROFILES.contains(profile)||
            INFANTRY_SPECIES.contains(species)&&INFANTRY_PROFILES.contains(profile)||
            SPIDER_SPECIES.contains(species)&&SPIDER_PROFILES.contains(profile)||
            WITHER_SKELETON_SPECIES.contains(species)&&WITHER_SKELETON_PROFILES.contains(profile)||
            DECOYS.contains(species)&&profile.equals("decoy")||
            species.equals("minecraft:shulker")&&profile.equals("native_anchor");
    }
    // The four distinct actions — the creeper's charge/siege/ambush and the shulker's anchor — all
    // offered over one identical squared ten-block envelope (100), so a breaching siege, a flanking
    // ambush, a rushing charge and the shulker's rigid relocation all engaged the exact same distance
    // out even though each role already carried its own approach line. Each now engages over its own
    // authored envelope: the siege commits from the furthest reach, the shulker relocates over its own
    // near-out ring, the ambush circles from the middle and the charge rushes straight in from the
    // closest. Pure mapping so a test can assert the four differ; only the offer gate moves and no
    // damage or attribute is written.
    static double range(String profile){
        return switch(profile){
            case "native_siege"->144;    // the breaching siege commits from the furthest reach
            case "native_anchor"->121;   // the shulker relocates over its own near-out ring
            case "native_ambush"->100;   // the flanking ambush circles from the middle
            case "native_charge"->64;    // the charge rushes straight in from the closest
            default->-1;
        };
    }
    static boolean eligible(Mob mob,LivingEntity target,String profile){
        if(!handles(NativeBosses.id(mob),profile)||NativeBrainTactics.target(mob)!=target||!NativeSkills.enemy(mob,target)||mob.isPassenger()||mob.isVehicle())return false;
        double distance=mob.distanceToSqr(target);
        if(mob instanceof Creeper c)return !c.isIgnited()&&c.getSwellDir()<=0&&distance>=engageSqr(profile);
        if(mob instanceof MagmaCube)return mob.onGround()&&!mob.isInWater();
        if(mob instanceof Shulker)return distance<=range("native_anchor");
        if(mob instanceof Ravager r)return !profile.equals("repel")||r.getStunnedTick()==0&&r.getRoarTick()==0;
        if(RANGED_SPECIES.contains(NativeBosses.id(mob)))return !mob.isInWater();
        if(INFANTRY_SPECIES.contains(NativeBosses.id(mob)))return !mob.isInWater();
        if(SPIDER_SPECIES.contains(NativeBosses.id(mob)))return !mob.isInWater();
        if(WITHER_SKELETON_SPECIES.contains(NativeBosses.id(mob)))return !mob.isInWater();
        return true;
    }
    static boolean execute(Mob mob,LivingEntity target,String profile){
        if(!eligible(mob,target,profile))return false;
        var level=(ServerLevel)mob.level();
        if(mob instanceof Creeper){
            // Charge rushes straight in, siege breaches with a longer lunge, ambush circles to the
            // flank; siege/ambush hold the fuse so the run is not aborted early. Native swell/ignite
            // and mobGriefing remain authoritative; the destination is a MOVE Goal request.
            var creeper=(Creeper)mob;
            var at=creeperDestination(creeper,target,profile);
            if(at==null)return false;
            if(creeperHoldsFuse(profile)&&creeper.distanceToSqr(target)>detonateStandoffSqr(profile))creeper.setSwellDir(-1);
            return NativeTactics.requestRoute(creeper,target,creeperMove(profile),at);
        }
        if(mob instanceof MagmaCube){return magmaHop((MagmaCube)mob,target,profile,level,p->NativeSquads.withinRegion(level,p));}
        if(mob instanceof Pillager p){
            // The three mobile roles each relocate along their own line; the marksman/scout keep the
            // native crossbow charge held while they reposition and the gunner leaves it to vanilla.
            // No projectile is spawned and no damage or attribute is written here.
            var at=pillagerApproach(profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            if(pillagerHoldsCharge(profile)&&!p.isChargingCrossbow())p.setChargingCrossbow(true);
            return NativeTactics.requestRoute(p,target,pillagerMove(profile),p.position().add(at));
        }
        if(mob instanceof Vindicator v){
            // The three melee roles each close along their own line through a distinct MOVE primitive.
            // Native melee, equipment and attributes stay authoritative; no damage is written here.
            var at=vindicatorApproach(profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            return NativeTactics.requestRoute(v,target,vindicatorMove(profile),v.position().add(at));
        }
        if(mob instanceof Shulker)return shulkerAnchor((Shulker)mob,target);
        if(mob instanceof Ravager r){
            // shock plants and raises the native roar; the four movement roles each run their own
            // approach line through a distinct MOVE primitive. Native roar/knockback stay authoritative.
            if(profile.equals("repel"))return ravagerShock(r);
            var at=ravagerApproach(profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            return NativeTactics.requestRoute(r,target,ravagerMove(profile),r.position().add(at));
        }
        if(RANGED_SPECIES.contains(NativeBosses.id(mob))){
            // The skeleton family's ranged roles each break contact along their own line through a
            // distinct MOVE primitive; the native bow's draw, arrow and damage stay authoritative.
            var at=rangedApproach(NativeBosses.id(mob),profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            return NativeTactics.requestRoute(mob,target,rangedMove(profile),mob.position().add(at));
        }
        if(ZPIGLIN_SPECIES.contains(NativeBosses.id(mob))){
            // Blood charges straight into melee; revenge/hunter circle wide onto a flank. Native melee,
            // fire immunity and anger stay authoritative — no damage, attribute or anger is written.
            var at=zombifiedPiglinApproach(profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            return NativeTactics.requestRoute(mob,target,zombifiedPiglinMove(profile),mob.position().add(at));
        }
        if(INFANTRY_SPECIES.contains(NativeBosses.id(mob))){
            // Assault charges straight, the husk's dust assault swirls wide, breach makes the longest run.
            // Native melee, equipment and attributes stay authoritative; no damage is written here.
            var at=infantryApproach(NativeBosses.id(mob),profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            return NativeTactics.requestRoute(mob,target,infantryMove(profile),mob.position().add(at));
        }
        if(SPIDER_SPECIES.contains(NativeBosses.id(mob))){
            // The web-spinner encircles wide; the cave dweller dashes in tight. Both run the shared flank
            // MOVE primitive; native melee, venom and climbing stay authoritative, no damage written here.
            var at=spiderApproach(NativeBosses.id(mob),profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            return NativeTactics.requestRoute(mob,target,spiderMove(profile),mob.position().add(at));
        }
        if(WITHER_SKELETON_SPECIES.contains(NativeBosses.id(mob))){
            // The soul swordsman cuts in on its own longer, wider line through the shared flank MOVE
            // primitive; native melee, fire/wither immunity and attributes stay authoritative.
            var at=witherSkeletonApproach(profile,target.position().subtract(mob.position()),(mob.getUUID().hashCode()&1)==0?1:-1);
            if(at==null)return false;
            return NativeTactics.requestRoute(mob,target,witherSkeletonMove(profile),mob.position().add(at));
        }
        // Decoy particles only, no extra living entities, drops, or target replacement. Each species
        // escapes its own way; the doubles themselves are shaped per species in NativeIllusions.
        var spread=decoySpread(NativeBosses.id(mob));
        level.sendParticles(ParticleTypes.POOF,mob.getX(),mob.getY()+mob.getBbHeight()*decoyEmit(NativeBosses.id(mob)),mob.getZ(),decoyBurst(NativeBosses.id(mob)),spread.x(),spread.y(),spread.z(),spread.speed());
        return switch(decoyMove(NativeBosses.id(mob))){
            case "teleport"->NativeSpecialSkills.teleport(mob,target,NativeSkills.roleOf(mob),p->NativeSquads.withinRegion(level,p));
            case "air_retreat"->NativeMobility.request(mob,target,"air_retreat");
            default->NativeTactics.request(mob,target,"retreat");
        };
    }
}
