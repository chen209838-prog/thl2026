package dev.tln.ci;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Vanilla-only cast/release audio and landing-impact motes for the native hostile-mob skill engine.
 *
 * <p>The engine already gave each species its own flourish, spread, windup and cadence, but every one
 * of them was silent and every landing spark was the same shared mote. This is the audio/impact layer
 * only: every clip and every mote is chosen by a pure mapping (no world access) so the headless
 * GameTests can assert the tables with no level, and the emit helpers read nothing but those mappings
 * plus the entity's own position. No damage, attribute, AI or native authority is touched, and playback
 * stays range-bounded because {@link ServerLevel#playSound} and {@link ServerLevel#sendParticles} only
 * ever reach watching clients.
 */
final class NativeCombatFx {
    private NativeCombatFx(){}

    /** A vanilla sound cue: the clip, its volume and its pitch. */
    record Cue(SoundEvent sound,float volume,float pitch){}

    // --- Cast wind-up ---
    // The wind-up before a queued skill landed used to be silent, so a player only learned a blow was
    // coming when it already hit. Each caster now telegraphs its wind-up with its own vanilla voice —
    // the throaty undead, the drawn bow of the ranged family, the sonic brace of the deep bosses each
    // read apart before the effect resolves — while the friendly support roles ring a soft chime
    // instead of a combat voice. Pure mapping, so the tables are asserted without a world.
    static Cue castCue(String species,String profile){
        return switch(profile){
            case "medic","support","ward"->new Cue(SoundEvents.AMETHYST_BLOCK_CHIME,.7f,1.5f); // the friendly signals ring soft
            default->castVoice(species);
        };
    }
    private static Cue castVoice(String species){
        return switch(species){
            case "minecraft:warden"->new Cue(SoundEvents.WARDEN_SONIC_CHARGE,.9f,.7f);
            case "minecraft:elder_guardian"->new Cue(SoundEvents.ELDER_GUARDIAN_CURSE,1f,.85f);
            case "minecraft:evoker"->new Cue(SoundEvents.EVOKER_PREPARE_ATTACK,.9f,1f);
            case "minecraft:witch"->new Cue(SoundEvents.WITCH_DRINK,.8f,1.05f);
            case "minecraft:vex"->new Cue(SoundEvents.VEX_CHARGE,.85f,1f);
            case "minecraft:ravager"->new Cue(SoundEvents.RAVAGER_ROAR,1f,.8f);
            case "minecraft:piglin_brute"->new Cue(SoundEvents.PIGLIN_BRUTE_ANGRY,.9f,.9f);
            case "minecraft:piglin"->new Cue(SoundEvents.PIGLIN_ANGRY,.9f,1f);
            case "minecraft:zombified_piglin"->new Cue(SoundEvents.ZOMBIFIED_PIGLIN_ANGRY,.9f,.9f);
            case "minecraft:hoglin"->new Cue(SoundEvents.HOGLIN_ANGRY,1f,.9f);
            case "minecraft:zoglin"->new Cue(SoundEvents.ZOGLIN_ANGRY,1f,.9f);
            case "minecraft:blaze"->new Cue(SoundEvents.BLAZE_BURN,.8f,1f);
            case "minecraft:ghast"->new Cue(SoundEvents.GHAST_WARN,1f,.85f);
            case "minecraft:magma_cube"->new Cue(SoundEvents.MAGMA_CUBE_SQUISH,.9f,.9f);
            case "minecraft:enderman"->new Cue(SoundEvents.ENDERMAN_SCREAM,.9f,.9f);
            case "minecraft:shulker"->new Cue(SoundEvents.SHULKER_OPEN,1f,.9f);
            case "minecraft:breeze"->new Cue(SoundEvents.BREEZE_INHALE,1f,1f);
            case "minecraft:guardian"->new Cue(SoundEvents.GUARDIAN_AMBIENT,.9f,1f);
            case "minecraft:skeleton"->new Cue(SoundEvents.SKELETON_AMBIENT,.7f,.9f);
            case "minecraft:stray"->new Cue(SoundEvents.STRAY_AMBIENT,.7f,.9f);
            case "minecraft:bogged"->new Cue(SoundEvents.BOGGED_AMBIENT,.7f,.9f);
            case "minecraft:wither_skeleton"->new Cue(SoundEvents.WITHER_SKELETON_AMBIENT,.8f,.85f);
            case "minecraft:spider","minecraft:cave_spider"->new Cue(SoundEvents.SPIDER_AMBIENT,.7f,1.1f);
            case "minecraft:creeper"->new Cue(SoundEvents.CREEPER_PRIMED,.9f,1f);
            case "minecraft:drowned"->new Cue(SoundEvents.DROWNED_AMBIENT,.8f,.9f);
            case "minecraft:husk"->new Cue(SoundEvents.HUSK_AMBIENT,.8f,.85f);
            case "minecraft:zombie_villager"->new Cue(SoundEvents.ZOMBIE_VILLAGER_AMBIENT,.8f,.85f);
            case "minecraft:pillager"->new Cue(SoundEvents.PILLAGER_AMBIENT,.9f,1f);
            case "minecraft:vindicator"->new Cue(SoundEvents.VINDICATOR_AMBIENT,.9f,.95f);
            case "minecraft:wither"->new Cue(SoundEvents.WITHER_AMBIENT,1f,.8f);
            case "minecraft:ender_dragon"->new Cue(SoundEvents.ENDER_DRAGON_GROWL,1f,.9f);
            default->new Cue(SoundEvents.ZOMBIE_AMBIENT,.7f,.85f); // the basic undead and any unknown species
        };
    }

    // --- Release / landing ---
    // The queued skill resolved in silence too; each profile now lands with its own vanilla clip — the
    // zones wash with their own element's sound, the control family thuds and the supports ring — so a
    // landed skill reads apart from the next. An unlisted profile keeps the generic strike. Pure mapping,
    // so the tables are asserted without a world.
    static Cue releaseCue(String profile){
        return switch(profile){
            case "fire_zone"->new Cue(SoundEvents.BLAZE_SHOOT,.9f,.7f);
            case "frost_zone"->new Cue(SoundEvents.GLASS_BREAK,.9f,1.2f);
            case "poison_zone"->new Cue(SoundEvents.SPIDER_HURT,.7f,.7f);
            case "void_zone"->new Cue(SoundEvents.ENDERMAN_TELEPORT,1f,.7f);
            case "web_zone"->new Cue(SoundEvents.SPIDER_STEP,.9f,.8f);
            case "sand_zone"->new Cue(SoundEvents.HUSK_HURT,.8f,.6f);
            case "mist_zone"->new Cue(SoundEvents.WITCH_THROW,.9f,1f);
            case "shield"->new Cue(SoundEvents.SHIELD_BLOCK,.9f,.9f);
            case "bone_shield"->new Cue(SoundEvents.SKELETON_STEP,.9f,1.1f);
            case "medic"->new Cue(SoundEvents.PLAYER_LEVELUP,.7f,1.4f);
            case "support"->new Cue(SoundEvents.WITCH_THROW,.9f,1.1f);
            case "ward"->new Cue(SoundEvents.BEACON_POWER_SELECT,1f,1.3f);
            case "weakness"->new Cue(SoundEvents.ILLUSIONER_CAST_SPELL,.9f,1f);
            case "pull"->new Cue(SoundEvents.SHULKER_TELEPORT,1f,.8f);
            case "repel"->new Cue(SoundEvents.PLAYER_ATTACK_KNOCKBACK,1f,.9f);
            case "protect"->new Cue(SoundEvents.PLAYER_ATTACK_STRONG,1f,.85f);
            case "shock"->new Cue(SoundEvents.TRIDENT_HIT,1f,.8f);
            default->new Cue(SoundEvents.PLAYER_ATTACK_STRONG,.9f,1f);
        };
    }

    // --- Landing motes ---
    // A landed skill scatters its own burst over the struck body so the impact reads apart by element;
    // an unlisted profile keeps the baseline poof. Pure mapping (no world access), so the tables are
    // asserted without a level.
    record Impact(ParticleOptions mote,int motes,double spread,double speed,double height){}
    static Impact impact(String profile){
        return switch(profile){
            case "fire_zone"->new Impact(ParticleTypes.FLAME,22,.9,0.06,.4);
            case "frost_zone"->new Impact(ParticleTypes.SNOWFLAKE,20,.8,.04,.4);
            case "poison_zone"->new Impact(ParticleTypes.ITEM_SLIME,16,.7,.05,.35);
            case "void_zone"->new Impact(ParticleTypes.PORTAL,20,.9,.06,.5);
            case "web_zone"->new Impact(ParticleTypes.CRIT,14,.6,.05,.3);
            case "sand_zone"->new Impact(ParticleTypes.DUST_PLUME,18,.9,.05,.35);
            case "mist_zone"->new Impact(ParticleTypes.CLOUD,22,1.0,.03,.5);
            case "shield"->new Impact(ParticleTypes.CRIT,10,.45,.04,.5);
            case "bone_shield"->new Impact(ParticleTypes.CRIT,12,.5,.04,.5);
            case "medic"->new Impact(ParticleTypes.HAPPY_VILLAGER,10,.5,.03,.5);
            case "support"->new Impact(ParticleTypes.ENCHANT,12,.6,.03,.5);
            case "ward"->new Impact(ParticleTypes.END_ROD,14,.7,.03,.6);
            case "weakness"->new Impact(ParticleTypes.WITCH,14,.6,.04,.5);
            case "shock"->new Impact(ParticleTypes.CRIT,16,.7,.08,.4);
            case "pull"->new Impact(ParticleTypes.CLOUD,12,.6,.05,.4);
            case "repel"->new Impact(ParticleTypes.CLOUD,12,.7,.06,.4);
            case "protect"->new Impact(ParticleTypes.ENCHANTED_HIT,12,.6,.05,.4);
            default->new Impact(ParticleTypes.POOF,10,.5,.04,.5);
        };
    }

    // --- Confirmed ranged hit ---
    // The skill-tactical arrow already applied its timed native effect on a confirmed hit but flashed
    // nothing, so the kiter's frost, the archer's hex and the bogged's venom all landed invisibly. Each
    // now flashes its own element on the victim. Pure mapping, so the tables are asserted without a world.
    record ArrowFlash(SoundEvent sound,ParticleOptions mote){}
    static ArrowFlash arrowFlash(String species){
        return switch(species){
            case "minecraft:skeleton"->new ArrowFlash(SoundEvents.ILLUSIONER_CAST_SPELL,ParticleTypes.WITCH);
            case "minecraft:stray"->new ArrowFlash(SoundEvents.GLASS_BREAK,ParticleTypes.SNOWFLAKE);
            case "minecraft:bogged"->new ArrowFlash(SoundEvents.SPIDER_HURT,ParticleTypes.ITEM_SLIME);
            default->new ArrowFlash(SoundEvents.ARROW_HIT,ParticleTypes.CRIT);
        };
    }

    // --- Emitters: audio and particles only, bounded to watching clients ---

    /** Play the caster's own wind-up telegraph at its chest band. */
    static void cast(Mob mob,String profile){
        if(!(mob.level() instanceof ServerLevel level)||level.players().isEmpty())return;
        play(level,mob,castCue(NativeBosses.id(mob),profile));
    }

    /** Play the profile's own landing clip when a queued skill resolves. */
    static void release(LivingEntity entity,String profile){
        if(!(entity.level() instanceof ServerLevel level)||level.players().isEmpty())return;
        play(level,entity,releaseCue(profile));
    }

    /** Scatter the landing burst over a struck target's own body. */
    static void impactOn(LivingEntity target,String profile){
        if(!(target.level() instanceof ServerLevel level)||level.players().isEmpty())return;
        var f=impact(profile);
        level.sendParticles(f.mote(),target.getX(),target.getY()+target.getBbHeight()*f.height(),target.getZ(),f.motes(),f.spread(),f.spread()*.7,f.spread(),f.speed());
    }

    /** Flash the confirmed ranged hit's own element and accent on the victim. */
    static void arrowHit(LivingEntity victim,String species){
        if(!(victim.level() instanceof ServerLevel level)||level.players().isEmpty())return;
        var f=arrowFlash(species);
        level.sendParticles(f.mote(),victim.getX(),victim.getY()+victim.getBbHeight()*.6,victim.getZ(),12,.5,.4,.5,.05);
        level.playSound(null,victim.getX(),victim.getY(),victim.getZ(),f.sound(),SoundSource.HOSTILE,1f,1f);
    }

    private static void play(ServerLevel level,LivingEntity entity,Cue cue){
        if(cue==null)return;
        level.playSound(null,entity.getX(),entity.getY()+entity.getBbHeight()*.5,entity.getZ(),cue.sound(),SoundSource.HOSTILE,cue.volume(),cue.pitch());
    }
}
