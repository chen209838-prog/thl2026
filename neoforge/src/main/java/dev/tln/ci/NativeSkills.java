package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import java.util.*;

/** Bounded experimental utility skill engine. Native attacks and base attributes stay untouched. */
public final class NativeSkills {
    private static final Logger LOGGER=LogUtils.getLogger();
    static final String NEXT="tln_ci_native_skill_next", CONTROL="tln_ci_native_control_until", GUARD="tln_ci_native_guard_until";
    private static final int MAX_CASTS=64,MAX_ZONES=32,MAX_STARTS_PER_TICK=8,MAX_GUARDS=64;
    private static final Set<String> BOSSES=Set.of("minecraft:warden","minecraft:elder_guardian","minecraft:wither","minecraft:ender_dragon","mutantmonsters:mutant_zombie","mutantmonsters:mutant_skeleton");
    private static final Set<String> UNDEAD=Set.of("minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:spider","minecraft:cave_spider","minecraft:creeper");
    private static final Set<String> RAID=Set.of("minecraft:pillager","minecraft:vindicator","minecraft:evoker","minecraft:vex","minecraft:ravager");
    private static final Set<String> ZONES=Set.of("poison_zone","mist_zone","sand_zone","fire_zone","web_zone","frost_zone","void_zone");
    private static final Set<String> SUPPORT=Set.of("medic","support","ward");
    private record Cast(Mob source,LivingEntity target,String profile,int due,boolean boss){}
    private record Zone(Mob source,LivingEntity target,String profile,String role,Vec3 center,int expires,double radius){}
    /** A braced shield: the wielder and the quarry it must keep facing while the brace holds. */
    private record Brace(Mob mob,LivingEntity target){}
    private final Map<UUID,Cast> casts=new LinkedHashMap<>();
    private final List<Zone> zones=new ArrayList<>();
    private final Map<UUID,Brace> guards=new LinkedHashMap<>();
    final NativeIllusions illusions=new NativeIllusions();
    private int startTick=Integer.MIN_VALUE, starts;
    private static String id(LivingEntity e){return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();}
    // The role id is persisted on the mob's own state, so a species that fields two roles on one
    // profile (e.g. stray/bogged suppress vs tactical) can be told apart without threading the id
    // through the cast path.
    static String roleOf(LivingEntity e){return MobState.read(e.getPersistentData()).map(MobState::role).orElse("");}
    public static boolean supports(String profile){return range(profile)>=0;}
    // The engine's own base reach table — the distance a plain skill's caster must be within — was still
    // one anonymous bare switch of inline literals folded straight into `range`, so the pull, the shield,
    // the control family and the flanking family all read magic numbers even after every other skill
    // property (cooldown, windup, protect, flourish, spread, height, cadence, grace and the zone / shove /
    // guard / support signatures) had been authored. The table now reads a new pure `profileReach(profile)`
    // mapping (the pull reaches shortest, the shield and the driving skills next, the control family at
    // mid reach, the shock pin close in, the flanking family wider and the support signals widest; any
    // profile that is not a plain skill returns -1), so each plain skill's own reach is a data property
    // rather than a magic number. `range` now reads `profileReach` where it folded the bare switch; no
    // other primitive, gate or native authority is touched.
    static double profileReach(String profile){
        return switch(profile){
            case "pull"->16;                                          // the drag reaches shortest
            case "shield"->100;                                       // the brace opens at arm's length
            case "weakness","repel","protect"->64;                    // the control family holds the mind at mid reach
            case "shock"->36;                                         // the burst pins the prey close in
            case "advance","dust_advance","breach"->100;              // the driving skills open wide
            case "retreat"->64;                                       // the fallback reads mid reach
            case "flank","decoy","ambush_flank","hunter_flank"->144; // the flanking family reaches furthest out
            case "cover","rally","mark","chain_signal"->256;         // the support signals blanket the field
            default->-1;                                              // any other profile is not a plain skill at all
        };
    }
    // The seven lingering-zone professions used to open their field from one identical 100-block cast
    // reach, so the blaze's fire, the witch's fog and the spider's venom all had to catch sight of their
    // prey from the exact same distance before the ground could be claimed — even after each zone had
    // already authored its own footprint, gather and pulse. Each zone now casts from its own reach: the
    // blaze opens furthest out, the void cell and the sand wall next, the web snare and the venom tuck
    // in and the witch's fog folds closest, while the frost and any unlisted zone keep the baseline. Pure
    // mapping so a test can assert the zones differ; `range` reads it where it folded the bare 100 and no
    // damage or attribute is written.
    static double zoneReach(String profile){
        return switch(profile){
            case "fire_zone"->144;    // the blaze opens its field furthest out
            case "void_zone"->121;    // the void cell folds in wide
            case "sand_zone"->110;    // the husk's wall settles just short of the void
            case "web_zone"->90;      // the evoker's snare tucks in
            case "poison_zone"->81;   // the spider's venom pools closer still
            case "mist_zone"->72;     // the witch's fog folds closest
            default->100;             // the frost and any unlisted zone keep the baseline reach
        };
    }
    static double range(String profile){
        if(profile.equals("boss_illusion"))return 144;
        if(NativeBossActions.range(profile)>=0)return NativeBossActions.range(profile);
        if(NativeDistinctActions.range(profile)>=0)return NativeDistinctActions.range(profile);
        if(NativeSpecialSkills.range(profile)>=0)return NativeSpecialSkills.range(profile);
        if(profile.equals("bone_shield"))return 256;
        if(NativeMobility.special(profile))return 256;
        if(ZONES.contains(profile))return zoneReach(profile);
        if(SUPPORT.contains(profile))return 64;
        return profileReach(profile);
    }
    private static String faction(LivingEntity e){
        String id=id(e);
        if(UNDEAD.contains(id)||id.equals(NativeBosses.MUTANT_ZOMBIE)||id.equals(NativeBosses.MUTANT_SKELETON))return "overworld_hostile";
        if(RAID.contains(id))return "raid";
        if(id.equals("minecraft:witch")){
            // Raid witches must not heal the opposing undead faction.
            if(e instanceof net.minecraft.world.entity.raid.Raider r&&r.hasActiveRaid())return "raid";
            return "overworld_hostile";
        }
        if(id.equals("minecraft:piglin")||id.equals("minecraft:piglin_brute"))return "piglin";
        if(id.equals("minecraft:wither_skeleton")||id.equals("minecraft:blaze"))return "nether_undead";
        if(id.equals("minecraft:guardian")||id.equals("minecraft:elder_guardian"))return "temple";
        return id;
    }
    static boolean allied(LivingEntity a,LivingEntity b){
        if(a==b||a.isAlliedTo(b)||b.isAlliedTo(a))return true;
        if(id(a).equals("minecraft:zoglin")||id(b).equals("minecraft:zoglin")){
            var x=MobState.read(a.getPersistentData()).flatMap(MobState::leader);
            var y=MobState.read(b.getPersistentData()).flatMap(MobState::leader);
            return id(a).equals(id(b))&&x.isPresent()&&x.equals(y);
        }
        return faction(a).equals(faction(b));
    }
    private static boolean valid(Mob source,LivingEntity target){
        return !NativeIllusions.illusion(source)&&source.isAlive()&&!source.isRemoved()&&source.level() instanceof ServerLevel&&target!=null&&target.isAlive()&&!target.isRemoved()&&target.level()==source.level()&&source!=target;
    }
    static boolean enemy(Mob source,LivingEntity target){
        return valid(source,target)&&!allied(source,target)&&source.canAttack(target)&&!(target instanceof Player p&&(p.isCreative()||p.isSpectator()))&&source.getSensing().hasLineOfSight(target);
    }
    private static boolean controlled(LivingEntity target){return BOSSES.contains(id(target))||target.level().getGameTime()<target.getPersistentData().getLong(CONTROL);}
    private static void protectControl(LivingEntity source,LivingEntity target){target.getPersistentData().putLong(CONTROL,target.level().getGameTime()+protect(id(source)));}
    static boolean effect(Mob source,LivingEntity target,Holder<MobEffect> effect,int ticks){
        if(!enemy(source,target)||controlled(target)||NativeIllusions.illusion(target))return false;
        boolean ok=target.addEffect(new MobEffectInstance(effect,ticks,0,false,true,true),source);
        if(ok)protectControl(source,target);return ok;
    }
    // Each lingering zone prototype now applies its own native effect instead of collapsing three
    // prototypes onto one slow: frost chills the movement, web snags the mining arms, void lifts the
    // target off the ground. fire_zone is handled by fire ticks, not a holder, so it maps to null. Pure
    // mapping so a test can assert the six are distinct; the same timed MobEffectInstance is applied.
    static Holder<MobEffect> zoneEffect(String profile){
        return switch(profile){
            case "poison_zone"->MobEffects.POISON;
            case "sand_zone"->MobEffects.BLINDNESS;
            case "mist_zone"->MobEffects.WEAKNESS;
            case "frost_zone"->MobEffects.MOVEMENT_SLOWDOWN;
            case "web_zone"->MobEffects.DIG_SLOWDOWN;
            case "void_zone"->MobEffects.LEVITATION;
            default->null;
        };
    }
    // The species-shared lingering zones used to pulse for one identical 30 ticks no matter who cast
    // them, even though their role names differ by species (the enderman's 虚空 vs the shulker's 封锁
    // vs the breeze's 震荡). Each species now carries its own pulse window while the effect holder
    // stays the profile's own native effect. The stray and bogged field two roles on one zone profile
    // — a suppress twin and a ranged_control twin — so the window is also keyed on the role for those
    // species. The husk's sand wall and the witch's fog, the last two named zones with no window of
    // their own, now pulse for their own spell too. Pure mapping so a test can assert they differ;
    // only the same timed MobEffectInstance (or fire ticks) is applied and no damage is written.
    record ZonePulse(Holder<MobEffect> effect,int ticks){}
    static ZonePulse zonePulse(String species,String role,String profile){
        int ticks=switch(profile){
            case "poison_zone"->switch(species){case "minecraft:spider"->36;case "minecraft:cave_spider"->24;case "minecraft:bogged"->switch(role){case "suppress"->36;case "tactical"->24;default->30;};default->30;};
            case "web_zone"->switch(species){case "minecraft:spider"->30;case "minecraft:cave_spider"->22;case "minecraft:evoker"->40;default->30;};
            case "void_zone"->switch(species){case "minecraft:enderman"->34;case "minecraft:shulker"->44;case "minecraft:breeze"->26;default->30;};
            case "fire_zone"->switch(species){case "minecraft:blaze"->36;case "minecraft:ghast"->44;case "minecraft:magma_cube"->24;default->30;};
            case "frost_zone"->switch(species){case "minecraft:stray"->switch(role){case "suppress"->30;case "tactical"->44;default->30;};default->30;};
            case "sand_zone"->switch(species){case "minecraft:husk"->34;default->30;};
            case "mist_zone"->switch(species){case "minecraft:witch"->44;default->30;};
            default->30;
        };
        return new ZonePulse(zoneEffect(profile),ticks);
    }
    // Every lingering zone used one identical battlefield footprint — a 3-block field for one 80-tick
    // lifetime no matter which profession cast it — so the spider's venom, the enderman's void and the
    // blaze's fire all covered the exact same area for the same spell. Each zone now claims its own
    // footprint and lifetime: the blaze scorches the widest field but burns out soonest, the void folds
    // in a wider, longer cell, the web snare reaches a touch tighter yet lingers longest, and the venom
    // pools the tightest; the husk's sand wall settles wide and briefly while the witch's fog folds in
    // the tightest and lingers long. Pure mapping so a test can assert the profiles differ; only the
    // same timed effect (or fire ticks) is applied and no damage is written.
    record ZoneField(double radius,int lifetime){}
    static ZoneField zoneField(String profile){
        return switch(profile){
            case "fire_zone"->new ZoneField(4.0,60);    // the widest field, burnt out soonest
            case "void_zone"->new ZoneField(3.5,100);   // folds in wide and holds
            case "web_zone"->new ZoneField(2.5,120);    // the snare lingers longest
            case "poison_zone"->new ZoneField(2.5,90);  // the venom pools tightest of the named zones
            case "sand_zone"->new ZoneField(3.7,75);    // the sand wall settles wide and briefly
            case "mist_zone"->new ZoneField(2.8,110);   // the fog folds in tight and lingers
            default->new ZoneField(3.0,80);             // the baseline field (frost and unknown)
        };
    }
    // The spillover gather that drags nearby allies' enemies into a lingering field used one identical
    // 14-block net and one identical four-target cap for every zone, so the spider's venom, the evoker's
    // web and the blaze's fire all reached for extra prey over the exact same area and took the same
    // number. Each zone now gathers its own way: the blaze's fire spills widest and takes the most, the
    // husk's sand storm sweeps up nearly as many, the void folds a wide net, the web and the venom tuck
    // in tighter, and the witch's fog catches the fewest. Pure mapping so a test can assert the profiles
    // differ; the same field membership, ally check, effect holder and pulse window still apply and no
    // damage is written.
    record ZoneGather(double reach,int max){}
    static ZoneGather zoneGather(String profile){
        return switch(profile){
            case "fire_zone"->new ZoneGather(16,5);    // the fire spills to the most nearby prey
            case "void_zone"->new ZoneGather(15,4);
            case "web_zone"->new ZoneGather(13,3);     // the snare tucks in and takes few
            case "poison_zone"->new ZoneGather(12,3);  // the venom pools tightest of the named zones
            case "sand_zone"->new ZoneGather(15,5);    // the sand storm sweeps up nearly as many as the fire
            case "mist_zone"->new ZoneGather(11,3);    // the fog catches the fewest
            default->new ZoneGather(14,4);             // the baseline gather (frost and unknown)
        };
    }
    // Every lingering zone re-pulsed its effect and ran its housekeeping on one identical ten-tick
    // poll (the shared `tick%10` gate), so the spider's venom, the husk's sand wall and the watcher's
    // flood all woke on the exact same beat and no field pulsed faster than the rest. Each species now
    // carries its own zone cadence: the skitterers re-pulse soonest, the quick flankers and ranged
    // twins pulse a shade tight, the heavy spells pulse slower and the watcher's flood beats slowest,
    // while the basic undead keep the ten-tick baseline. Pure mapping so a test can assert the species
    // differ; the same effect holder, footprint, gather and pulse window still apply and no damage or
    // attribute is written.
    static int zoneEvery(String species){
        return switch(species){
            case "minecraft:spider","minecraft:cave_spider"->8;              // the skitterers re-pulse soonest
            case "minecraft:breeze","minecraft:bogged","minecraft:stray"->9; // the quick flankers and ranged twins
            case "minecraft:magma_cube"->11;
            case "minecraft:blaze","minecraft:enderman"->12;
            case "minecraft:ghast","minecraft:shulker"->13;
            case "minecraft:evoker","minecraft:husk"->14;
            case "minecraft:witch"->15;                                      // the fog lingers on its own slow beat
            case NativeBosses.ELDER->16;
            case NativeBosses.WARDEN->18;                                    // the watcher's flood beats slowest
            default->10;                                                     // the basic undead keep the baseline
        };
    }
    // The four shove roles used to share one identical push. Each now carries its own native control:
    // pull drags the target toward the caster, repel is the baseline push, protect pins the enemy with
    // the longest slow as the guard braces, and shock is a brief heavy stagger. Effects and knockback
    // only — the module never writes damage. Pure mapping so a test can assert the four are distinct.
    record Shove(int effectTicks,double knock,boolean toward){}
    static Shove shove(String profile){
        return switch(profile){
            case "pull"->new Shove(40,.35,true);
            case "repel"->new Shove(30,.45,false);
            case "protect"->new Shove(60,.30,false);
            case "shock"->new Shove(20,.85,false);
            default->null;
        };
    }
    // The seven species that carry the `protect` (钉身) role used to pin the enemy with one identical
    // shove — a 60-tick slow and 0.30 knockback for every one of them — even though the ravager's own
    // protect already runs a separate approach. Each now braces its own window and weight: the vex
    // snaps a short, light hold, the shulker cradles the longest and lightest, the hoglin leans in
    // hardest. Pure mapping so a test can assert the seven differ; only the native slow and knockback
    // are applied and no damage is written.
    static Shove pin(String species){
        return switch(species){
            case "minecraft:enderman"->new Shove(64,.28,false);
            case "minecraft:vex"->new Shove(58,.26,false);
            case "minecraft:blaze"->new Shove(62,.30,false);
            case "minecraft:hoglin"->new Shove(70,.34,false);
            case "minecraft:guardian"->new Shove(56,.32,false);
            case "minecraft:shulker"->new Shove(72,.24,false);
            case "minecraft:breeze"->new Shove(60,.36,false);
            default->shove("protect");
        };
    }
    // The four species that carry the `repel` (推离) role used to drive the enemy back with one
    // identical shove — a 30-tick slow and 0.45 knockback for every one of them — even though the
    // ravager's own repel already runs the native roar. Each now pushes its own way: the enderman's
    // exile hurls hardest, the magma cube buffets quick and heavy, the zoglin staggers heaviest, the
    // breeze drifts lightest and longest. The magma cube fields a second repel role too (围堵 vs 震荡),
    // so its push is keyed on the role: the 围堵 corrals longer and lighter while the 震荡 snaps
    // shorter and harder, the species default kept for any other magma-cube role. Pure mapping so a
    // test can assert the species/roles differ; only the native slow and knockback are applied and no
    // damage is written. The ravager is not reached here because NativeDistinctActions already handles
    // its repel. The two bosses that field this same `repel` skill — the 深渊守望者 (watcher) and the
    // 尸骸暴君 (tyrant) — used to fall through to that same base push as the fodder, so the watcher's
    // scatter and the tyrant's buffet read exactly alike even though their offer reaches already
    // differ; each boss now pushes its own way.
    static Shove repel(String species,String role){
        return switch(species){
            case NativeBosses.WARDEN->new Shove(46,.62,false);          // the watcher's roar-scatter hurls furthest
            case NativeBosses.MUTANT_ZOMBIE->new Shove(26,.68,false);   // the tyrant's shove is a quick, heavy buffet
            case "minecraft:enderman"->new Shove(34,.52,false);
            case "minecraft:magma_cube"->switch(role){
                case "surround"->new Shove(30,.48,false);
                case "shock"->new Shove(24,.66,false);
                default->new Shove(26,.60,false);
            };
            case "minecraft:zoglin"->new Shove(30,.72,false);
            case "minecraft:breeze"->new Shove(38,.40,false);
            default->shove("repel");
        };
    }
    // The four species that carry the `pull` (牵制) role used to drag the enemy in with one identical
    // shove — a 40-tick slow and 0.35 knockback toward the caster for every one of them. Each now
    // drags its own way: the drowned hauls longest and hardest out of the water, the death lancer
    // yanks a medium drag, the plain zombie holds a shorter pull and the zombie villager the
    // shortest, weakest tug. Pure mapping so a test can assert the four differ; only the native slow
    // and knockback are applied and no damage is written.
    static Shove pull(String species){
        return switch(species){
            case "minecraft:zombie"->new Shove(40,.34,true);
            case "minecraft:drowned"->new Shove(46,.42,true);
            case "minecraft:zombie_villager"->new Shove(34,.30,true);
            case "minecraft:wither_skeleton"->new Shove(44,.38,true);
            default->shove("pull");
        };
    }
    // The shove role's species-flavoured dispatch: protect pins, repel pushes and pull drags by a
    // per-species signature, while shock keeps its base stagger. The role is threaded in so a species
    // that fields two roles on one profile (the magma cube's 围堵/震荡 repel) can be told apart. Pulled
    // out of the tick switch so the execute path stays a single read.
    static Shove shoveFor(String species,String role,String profile){
        return switch(profile){
            case "protect"->pin(species);
            case "repel"->repel(species,role);
            case "pull"->pull(species);
            default->shove(profile);
        };
    }
    // The curse roles shared one native Weakness. Each now carries its own: the witch's hex lingers
    // (long Weakness), the withered swordsman brands with the native Wither effect, and the vex's
    // interference is a short Weakness. Pure mapping so a test can assert the three are distinct;
    // the same timed MobEffectInstance is applied and no damage is written directly.
    record Curse(Holder<MobEffect> effect,int ticks){}
    static Curse curse(String species){
        return switch(species){
            case "minecraft:witch"->new Curse(MobEffects.WEAKNESS,60);
            case "minecraft:wither_skeleton"->new Curse(MobEffects.WITHER,60);
            case "minecraft:vex"->new Curse(MobEffects.WEAKNESS,30);
            default->new Curse(MobEffects.WEAKNESS,40);
        };
    }
    // The nine guard roles all raised the off-hand shield for one identical window. Each species now
    // braces for its own duration: the basic undead guard briefly, the drowned holds longer in the
    // water, and the elite swordsmen/brutes brace longest. The vindicator fields two guard roles on the
    // one profile, so its window is also keyed on the role (the 重装兵 braces longer than the 禁卫兵).
    // Pure mapping so a test can assert the species are distinct; only the native off-hand use is
    // driven and no damage or attribute is written.
    record Guard(int hold){}
    static Guard guard(String species,String role){
        return switch(species){
            case "minecraft:zombie"->new Guard(20);
            case "minecraft:husk"->new Guard(24);
            case "minecraft:drowned"->new Guard(28);
            case "minecraft:zombie_villager"->new Guard(22);
            case "minecraft:vindicator"->switch(role){case "heavy"->new Guard(30);case "guard"->new Guard(22);default->new Guard(26);};
            case "minecraft:piglin"->new Guard(18);
            case "minecraft:piglin_brute"->new Guard(30);
            case "minecraft:wither_skeleton"->new Guard(32);
            case "minecraft:zombified_piglin"->new Guard(34);
            default->new Guard(20);
        };
    }
    // Every profession re-armed its next skill on one identical 200-tick cooldown, so the skittering
    // spider, the hovering artillery and the heavy ram all became ready again in lockstep and no
    // species' casting rhythm differed. Each now carries its own re-arm window: the fast flankers come
    // back soonest (the vex 165, the spiders 170, the breeze 175, the piglin/enderman 180) while the
    // heavy hitters wind up longest (the ram 260, the ghast 245, the evoker 240, the shulker 235) and
    // the basic undead keep the 200 baseline. Pure mapping so a test can assert the species differ;
    // only the same NEXT key written before the same cast is queued and no damage or attribute is
    // written.
    static int cooldown(String species){
        return switch(species){
            case "minecraft:vex"->165;
            case "minecraft:spider","minecraft:cave_spider"->170;
            case "minecraft:breeze"->175;
            case "minecraft:piglin","minecraft:enderman"->180;
            case "minecraft:stray"->185;
            case "minecraft:blaze"->187;
            case "minecraft:skeleton"->190;
            case "minecraft:bogged"->195;
            case "minecraft:zombie","minecraft:husk"->200;
            case "minecraft:drowned","minecraft:zombified_piglin"->205;
            case "minecraft:vindicator"->210;
            case "minecraft:wither_skeleton"->215;
            case "minecraft:witch"->220;
            case "minecraft:guardian"->225;
            case "minecraft:piglin_brute"->230;
            case "minecraft:shulker"->235;
            case "minecraft:hoglin","minecraft:zoglin"->237;
            case "minecraft:evoker"->240;
            case "minecraft:ghast"->245;
            case "minecraft:ravager"->260;
            default->200;
        };
    }
    // Every profession struck its skill after one identical 20-tick windup, and every boss after one
    // identical 30-tick windup, so no species' cast landed on its own beat — the windup before the
    // queued effect resolves was an anonymous constant shared by all of them. Each species now commits
    // its own windup: the elder's flood builds furthest and the watcher braces longest, the heavy
    // beasts plant before they hit, the ranged family draws fast and the skittering flankers snap
    // soonest, while the basic undead keep the 20 baseline. Pure mapping so a test can assert the
    // species differ; only the queued cast's due tick changes and no damage or attribute is written.
    static int windup(String species){
        return switch(species){
            case NativeBosses.ELDER->36;                                          // the elder's flood builds furthest
            case NativeBosses.WARDEN->34;                                         // the watcher braces longest
            case NativeBosses.MUTANT_ZOMBIE->32;
            case NativeBosses.MUTANT_SKELETON->30;
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin"->26;   // the heavy beasts plant before they hit
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->18;   // the ranged family draws quick
            case "minecraft:spider","minecraft:cave_spider","minecraft:vex"->14;  // the skitterers snap soonest
            default->20;                                                          // the baseline cast
        };
    }
    // Every control effect used to hand its victim one identical 100-tick control-immunity window, so
    // a skittering flanker's brief snare protected its prey exactly as long as a deep power's crushing
    // grip. Each caster now sets its own grace before the same prey can be controlled again: the deep
    // powers lock the mind longest, the heavy beasts hold it, the ranged family snags briefly and the
    // skitterers release the prey soonest, while the basic undead keep the 100 baseline. Pure mapping
    // so a test can assert the species differ; only the victim's immunity timestamp changes and no
    // damage or attribute is written.
    static int protect(String species){
        return switch(species){
            case NativeBosses.ELDER->150;                                          // the deep power's grip holds the mind longest
            case NativeBosses.WARDEN->135;                                         // the watcher braces past it
            case NativeBosses.MUTANT_ZOMBIE->130;
            case NativeBosses.MUTANT_SKELETON->125;
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin"->118;   // the heavy beasts lock the mind
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->88;    // the ranged family snags briefly
            case "minecraft:spider","minecraft:cave_spider","minecraft:vex"->72;   // the skitterers free the prey soonest
            default->100;                                                          // the baseline grace
        };
    }
    // Every profession considered its next cast on one identical twenty-tick poll (the shared
    // `floorMod(tick+hash,20)` gate), so a lumbering beast, a ranged skirmisher and a skittering
    // flanker all woke to scan for a skill on the exact same beat and none reacted to the battlefield
    // faster than the rest. Each species now carries its own consideration cadence: the heavy beasts
    // poll slowest, the ranged family draws quicker and the skitterers scan soonest, while the basic
    // undead keep the 20-tick baseline. Pure mapping so a test can assert the species differ; the same
    // NEXT re-arm gate, `eligible`/faction/range recheck and same cast are unchanged and no damage or
    // attribute is written.
    static int considerEvery(String species){
        return switch(species){
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin"->26;                          // the heavy beasts poll slowest
            case "minecraft:guardian"->24;
            case "minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:zombified_piglin"->22;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->16;                          // the ranged family draws quicker
            case "minecraft:spider","minecraft:cave_spider","minecraft:vex"->12;                         // the skitterers scan soonest
            default->20;                                                                                 // the basic undead keep the baseline
        };
    }
    // Every queued cast used to linger for one identical ten-tick grace past its due tick before the
    // engine gave up and dropped it (the shared `tick>due+10` gate), so a skitterer's snapped cast and
    // a heavy beast's planted one abandoned the battlefield on the exact same beat even though the
    // same engine already gave each species its own windup (`windup`), re-arm window (`cooldown`) and
    // consideration cadence (`considerEvery`) — the abandonment grace alone kept an anonymous number.
    // Each species now holds a queued cast for its own window: the heavy beasts let their heavy spell
    // linger longest, the ranged family and skitterers give up soonest, while the basic undead keep
    // the original ten-tick grace. Pure mapping so a test can assert the species differ; the same
    // eligibility/retarget recheck, the due-tick resolution and the same `execute` are unchanged and
    // no damage or attribute is ever written.
    static int castGrace(String species){
        return switch(species){
            case NativeBosses.ELDER->18;                                          // the elder's flood lingers longest
            case NativeBosses.WARDEN->16;
            case NativeBosses.MUTANT_ZOMBIE->15;
            case NativeBosses.MUTANT_SKELETON->14;
            case "minecraft:ravager","minecraft:hoglin","minecraft:zoglin"->14;   // the heavy beasts hold their spell
            case "minecraft:guardian","minecraft:piglin_brute"->12;
            case "minecraft:piglin","minecraft:wither_skeleton","minecraft:zombified_piglin","minecraft:evoker","minecraft:shulker"->11;
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->8;    // the ranged family gives up quick
            case "minecraft:spider","minecraft:cave_spider","minecraft:vex"->6;   // the skitterers drop a lost cast soonest
            default->10;                                                          // the basic undead keep the baseline
        };
    }
    // The three support roles shared one flat recipe: the medic's brew always healed exactly 2 and both
    // the witch's support flask and the guardian mage's ward ran for one identical 100 ticks at
    // amplifier 0. Each now carries its own signature — the medic heals, the support flask grants fire
    // resistance, and the ward grants a stronger, longer absorption. Pure mapping so a test can assert
    // the three differ; only the native heal and timed MobEffectInstance are applied and no damage or
    // attribute is written.
    record Support(Holder<MobEffect> effect,int ticks,int amplifier,float heal){}
    static Support support(String profile){
        return switch(profile){
            case "medic"->new Support(null,0,0,2);
            case "support"->new Support(MobEffects.FIRE_RESISTANCE,100,0,0);
            case "ward"->new Support(MobEffects.ABSORPTION,120,1,0);
            default->null;
        };
    }
    // The three support roles also looked for their ally over one identical 8-block net, so the
    // medic's dash to the wounded, the witch's flask and the guardian mage's ward were
    // interchangeable in reach and none of the professions searched its own area. Each now reads its
    // own support reach: the ward blankets the widest net, the flask keeps the baseline and the medic
    // dashes only to the ally right by it. Pure mapping so a test can assert the three differ; the
    // same ally filter, line-of-sight and `supportTarget` gate still apply and no heal or effect is
    // written here.
    record Aid(double radius){}
    static Aid aid(String profile){
        return switch(profile){
            case "ward"->new Aid(10);     // the guardian mage wards the widest net
            case "medic"->new Aid(6);     // the medic dashes only to a nearby ally
            default->new Aid(8);          // the flask and any other role keep the baseline
        };
    }
    // The medic's wounded gate held one anonymous magic number: it dashed only to an ally below a bare
    // 75% of its maximum, while the flask and the ward gated on a missing effect instead of on health.
    // The cut is now its own authored value from this pure mapping — the medic treats three quarters as
    // its wounded line and any role that gates on something else reports none — so the threshold is a
    // data property rather than a magic number. The same ally filter, line-of-sight and the rest of
    // `supportTarget` still apply and no heal or effect is written here.
    static double wounded(String profile){
        return switch(profile){
            case "medic"->.75;  // the medic dashes only to an ally below three quarters of its health
            default->0;         // the flask and the ward gate on effect absence, not on health
        };
    }
    private static boolean supportTarget(Mob source,LivingEntity target,String profile){
        if(!valid(source,target)||NativeIllusions.illusion(target)||!(target instanceof Mob)||!allied(source,target)||BOSSES.contains(id(target))||!source.getSensing().hasLineOfSight(target))return false;
        return switch(profile){
            case "medic"->target.getHealth()<target.getMaxHealth()*wounded(profile);
            case "support"->!target.hasEffect(MobEffects.FIRE_RESISTANCE);
            case "ward"->!target.hasEffect(MobEffects.ABSORPTION);
            default->false;
        };
    }
    private static boolean eligible(Mob source,LivingEntity target,String profile){
        // A recognised boss engages a skill over its authored offer reach (see NativeBosses.reach),
        // so the offer gate in NativeBosses.options and this execute gate agree; every other mob keeps
        // the generic range(profile).
        double reach=NativeBosses.recognized(id(source))?NativeBosses.reach(id(source),profile):range(profile);
        if(!valid(source,target)||reach<0||source.distanceToSqr(target)>reach)return false;
        if(SUPPORT.contains(profile))return supportTarget(source,target,profile);
        if(NativeBrainTactics.target(source)!=target||!enemy(source,target))return false;
        if(profile.equals("boss_illusion"))return NativeBosses.id(source).equals(NativeBosses.MUTANT_SKELETON)||NativeBosses.id(source).equals(NativeBosses.ELDER)&&NativeConfig.option("tln.ci.elderUtility",true,NativeConfig.ELDER_UTILITY);
        if(NativeBossActions.range(profile)>=0)return NativeBossActions.eligible(source,target,profile);
        if(profile.equals("shield"))return source.getOffhandItem().is(Items.SHIELD)&&!source.isUsingItem();
        if(profile.equals("bone_shield"))return id(source).equals(NativeBosses.MUTANT_SKELETON)&&NativeProjectileDefense.charges(source)==0;
        if(NativeTactics.command(profile))return true;
        if(NativeDistinctActions.handles(id(source),profile))return NativeDistinctActions.eligible(source,target,profile);
        if(NativeBrainTactics.supports(id(source))&&NativeTactics.movement(profile))return NativeBrainTactics.eligible(source,target,profile);
        if(NativeTactics.movement(profile))return NativeTactics.eligible(source,target,profile);
        if(NativeMobility.special(profile))return NativeMobility.eligible(source,target,profile);
        if(NativeSpecialSkills.range(profile)>=0)return NativeSpecialSkills.eligible(source,target,profile);
        return !controlled(target);
    }
    private LivingEntity select(Mob mob,String profile){
        if(!SUPPORT.contains(profile))return NativeBrainTactics.target(mob);
        var level=(ServerLevel)mob.level();
        double reach=aid(profile).radius();
        return level.getEntitiesOfClass(Mob.class,mob.getBoundingBox().inflate(reach),x->mob.distanceToSqr(x)<=reach*reach&&supportTarget(mob,x,profile)).stream()
            .min(Comparator.comparingDouble(x->profile.equals("medic")?x.getHealth()/x.getMaxHealth():mob.distanceToSqr(x))).orElse(null);
    }
    public void consider(Mob mob,RoleRegistry registry,int tick){
        if(!mob.isAlive()||!(mob.level() instanceof ServerLevel)||Math.floorMod(tick+mob.getUUID().hashCode(),considerEvery(id(mob)))!=0)return;
        if(startTick!=tick){startTick=tick;starts=0;}
        if(starts>=MAX_STARTS_PER_TICK||casts.size()>=MAX_CASTS)return;
        var n=mob.getPersistentData();
        if(!n.getBoolean(NativeEquipment.DONE)||n.getBoolean(NativeConversion.PENDING)||NativeLegacyImport.blocked(n)||mob.level().getGameTime()<n.getLong(NEXT))return;
        var state=MobState.read(n).orElse(null);if(state==null||!state.species().equals(id(mob)))return;
        var role=registry.species(state.species()).flatMap(s->s.role(state.role())).orElse(null);
        if(role==null||!supports(role.profile())||NativeTactics.movement(role.profile())&&!NativeTactics.supports(state.species(),role.profile())&&!NativeBrainTactics.supports(state.species())&&!NativeDistinctActions.handles(state.species(),role.profile()))return;
        if(begin(mob,select(mob,role.profile()),role.profile(),tick))starts++;
    }
    // The clock argument is server tick, injectable for deterministic GameTest.
    boolean begin(Mob source,LivingEntity target,String profile,int tick){
        if(casts.size()>=MAX_CASTS||casts.containsKey(source.getUUID())||source.level().getGameTime()<source.getPersistentData().getLong(NEXT)||!eligible(source,target,profile))return false;
        source.getPersistentData().putLong(NEXT,source.level().getGameTime()+cooldown(id(source)));
        casts.put(source.getUUID(),new Cast(source,target,profile,tick+windup(id(source)),false));
        particles(source,source.position().add(0,source.getBbHeight()*castHeight(id(source)),0),true);
        NativeCombatFx.cast(source,profile);
        return true;
    }
    boolean beginBoss(Mob source,LivingEntity target,String profile,int tick){
        if(!NativeBosses.enabled()||!NativeBosses.recognized(id(source))||casts.size()>=MAX_CASTS||casts.containsKey(source.getUUID())||
            source.level().getGameTime()<source.getPersistentData().getLong(NativeBosses.NEXT)||!eligible(source,target,profile))return false;
        source.getPersistentData().putLong(NativeBosses.NEXT,source.level().getGameTime()+NativeBosses.bossCooldown(id(source)));
        casts.put(source.getUUID(),new Cast(source,target,profile,tick+windup(id(source)),true));
        particles(source,source.position().add(0,source.getBbHeight()*castHeight(id(source)),0),true);
        NativeCombatFx.cast(source,profile);return true;
    }
    public void interrupt(LivingEntity e){casts.remove(e.getUUID());}
    public void leave(LivingEntity e){
        interrupt(e);zones.removeIf(z->z.source()==e||z.target()==e);
        Brace guard=guards.remove(e.getUUID());if(guard!=null)releaseGuard(guard.mob());
    }
    public void clear(){
        guards.values().forEach(b->releaseGuard(b.mob()));
        guards.clear();casts.clear();zones.clear();illusions.clear();starts=0;startTick=Integer.MIN_VALUE;
    }
    /** True while the mob has a queued skill winding up; evasion yields to it so job traits outrank a dodge. */
    public boolean casting(LivingEntity e){return casts.containsKey(e.getUUID());}
    /** True while the mob is bracing a shield; the brace owns the frame, so evasion stays clear. */
    public boolean guarding(LivingEntity e){return guards.containsKey(e.getUUID());}
    private static void releaseGuard(Mob mob){
        if(mob.getPersistentData().getLong(GUARD)>0&&mob.isUsingItem()&&mob.getUsedItemHand()==InteractionHand.OFF_HAND&&mob.getOffhandItem().is(Items.SHIELD))mob.stopUsingItem();
        mob.getPersistentData().remove(GUARD);
    }
    public void recoverGuard(Mob mob){if(mob.getPersistentData().getLong(GUARD)>0)releaseGuard(mob);}
    public void tick(int tick){
        illusions.tick();
        var it=casts.values().iterator();
        while(it.hasNext()){
            var c=it.next();
            if(c.boss()&&!NativeBosses.enabled()||!eligible(c.source(),c.target(),c.profile())||tick>c.due()+castGrace(id(c.source()))){it.remove();continue;}
            if(tick<c.due())continue;
            it.remove();
            try{execute(c,tick);}catch(RuntimeException e){LOGGER.warn("TLN skill {} failed: {}",c.profile(),e.toString());}
        }
        var g=guards.values().iterator();
        while(g.hasNext()){
            var b=g.next();var m=b.mob();
            if(!m.isAlive()||m.isRemoved()||m.level().getGameTime()>=m.getPersistentData().getLong(GUARD)||!m.getOffhandItem().is(Items.SHIELD)||
                b.target()==null||!b.target().isAlive()||b.target().level()!=m.level()){
                releaseGuard(m);g.remove();continue;
            }
            // Keep the brace facing the quarry every tick so the native block arc stays over it, and
            // re-assert the off-hand use in case the native AI dropped it. Only the same native off-hand
            // use is driven — the shield's own block is the vanilla one.
            m.getLookControl().setLookAt(b.target());
            if(!m.isUsingItem())m.startUsingItem(InteractionHand.OFF_HAND);
        }
        var zi=zones.iterator();
        while(zi.hasNext()){
            var z=zi.next();
            if(Math.floorMod(tick,zoneEvery(id(z.source())))!=0)continue;
            if(tick>=z.expires()||!valid(z.source(),z.target())||NativeBrainTactics.target(z.source())!=z.target()){zi.remove();continue;}
            var level=(ServerLevel)z.source().level();
            if(!level.hasChunkAt(BlockPos.containing(z.center()))){zi.remove();continue;}
            particles(z.source(),z.center().add(0,.2,0),false);
            Set<LivingEntity> targets=new LinkedHashSet<>();targets.add(z.target());
            double reachSqr=z.radius()*z.radius();
            var gather=zoneGather(z.profile());
            for(var ally:level.getEntitiesOfClass(Mob.class,z.source().getBoundingBox().inflate(gather.reach()),m->m.isAlive()&&NativeSkills.allied(z.source(),m))){
                if(targets.size()>=gather.max())break;
                var enemy=NativeBrainTactics.target(ally);
                if(enemy!=null&&enemy.position().distanceToSqr(z.center())<=reachSqr&&NativeSkills.enemy(ally,enemy))targets.add(enemy);
            }
            var pulse=zonePulse(id(z.source()),z.role(),z.profile());
            for(var target:targets){
                if(target.position().distanceToSqr(z.center())>reachSqr||!enemy(z.source(),target)||controlled(target)||NativeIllusions.illusion(target))continue;
                if(pulse.effect()==null){
                    if(!target.fireImmune()&&!target.isOnFire()){target.setRemainingFireTicks(pulse.ticks());protectControl(z.source(),target);}
                }else{
                    effect(z.source(),target,pulse.effect(),pulse.ticks());
                }
            }
        }
    }
    private void execute(Cast c,int tick){
        var m=c.source();var t=c.target();String profile=c.profile();
        particles(m,m.position().add(0,m.getBbHeight()*castHeight(id(m)),0),false);
        NativeCombatFx.release(m,profile);
        NativeCombatFx.impactOn(t,profile);
        if(ZONES.contains(profile)){
            var field=zoneField(profile);
            if(zones.size()<MAX_ZONES)zones.add(new Zone(m,t,profile,roleOf(m),t.position(),tick+field.lifetime(),field.radius()));
            return;
        }
        if(profile.equals("boss_illusion")){illusions.create(m,t);return;}
        if(NativeBossActions.range(profile)>=0){NativeBossActions.execute(m,t,profile);return;}
        if(NativeTactics.command(profile)){NativeTactics.issue(m,t,profile);return;}
        if(profile.equals("decoy"))illusions.create(m,t);
        if(NativeDistinctActions.handles(id(m),profile)){NativeDistinctActions.execute(m,t,profile);return;}
        if(NativeBrainTactics.supports(id(m))&&NativeTactics.movement(profile)){NativeBrainTactics.request(m,t,profile);return;}
        if(NativeTactics.movement(profile)){NativeTactics.request(m,t,profile);return;}
        if(NativeMobility.special(profile)){NativeMobility.request(m,t,profile);return;}
        if(NativeSpecialSkills.range(profile)>=0){NativeSpecialSkills.execute(m,t,profile);return;}
        switch(profile){
            case "bone_shield"->NativeProjectileDefense.raise(m);
            case "medic","support","ward"->{
                var support=support(profile);
                if(support==null)return;
                if(support.heal()>0)t.heal(support.heal());
                if(support.effect()!=null)t.addEffect(new MobEffectInstance(support.effect(),support.ticks(),support.amplifier(),false,true,true),m);
            }
            case "weakness"->{
                var curse=curse(id(m));
                if(curse!=null)effect(m,t,curse.effect(),curse.ticks());
            }
            case "pull","repel","protect","shock"->{
                // The pin, repel and pull roles are species-flavoured; shock keeps its base signature.
                var shove=shoveFor(id(m),roleOf(m),profile);
                if(shove!=null&&effect(m,t,MobEffects.MOVEMENT_SLOWDOWN,shove.effectTicks())&&!t.isPassenger()){
                    double dx=t.getX()-m.getX(),dz=t.getZ()-m.getZ();
                    if(dx*dx+dz*dz>.01)t.knockback(shove.knock(),shove.toward()?dx:-dx,shove.toward()?dz:-dz);
                }
            }
            case "shield"->{
                if(guards.size()>=MAX_GUARDS)return;
                var guard=guard(id(m),roleOf(m));
                if(guard==null)return;
                m.getLookControl().setLookAt(t);
                m.startUsingItem(InteractionHand.OFF_HAND);
                m.getPersistentData().putLong(GUARD,m.level().getGameTime()+guard.hold());
                guards.put(m.getUUID(),new Brace(m,t));
            }
            default->{}
        }
    }
    // Every profession struck its skill with one identical 12-mote flourish — the medic's flask, the
    // spider's venom and the watcher's roar all burst the exact same way — so no caster's arrival read
    // any differently from another's. Each species now casts its own flourish: the bosses and heavy
    // artillery throw the widest, the skittering flankers the faintest, everyone else keeps the
    // baseline. Pure mapping so a test can assert the species differ; only the same ENCHANT/POOF mote
    // type is ever sent and no damage or attribute is written.
    static int flourish(String species){
        return switch(species){
            case "minecraft:warden"->20;
            case "minecraft:elder_guardian"->18;
            case "minecraft:ravager","minecraft:wither"->16;
            case "minecraft:ghast"->15;
            case "minecraft:evoker"->14;
            case "minecraft:shulker","minecraft:guardian"->13;
            case "minecraft:spider","minecraft:cave_spider"->9;
            case "minecraft:vex"->8;
            default->12;
        };
    }
    // Every profession scattered its motes over one identical .5 x .35 x .5 envelope at speed .02, so a
    // hulking ravager and a skittering spider threw their flourish across the exact same spread even
    // though flourish() had already given each its own count. Each species now scatters its own. Pure
    // mapping (no world access) so a test can assert the envelopes never collapse; the particle type,
    // the count from flourish and the execution path stay unchanged.
    record Spread(double x,double y,double z,double speed){}
    static Spread castSpread(String species){
        return switch(species){
            case "minecraft:warden"->new Spread(1.2,.9,1.2,.032);        // the watcher throws widest
            case "minecraft:elder_guardian"->new Spread(1.05,.8,1.05,.03); // the elder's flood spreads next
            case "minecraft:ravager","minecraft:wither"->new Spread(.95,.7,.95,.027);
            case "minecraft:ghast"->new Spread(.85,.62,.85,.025);
            case "minecraft:evoker"->new Spread(.78,.56,.78,.023);
            case "minecraft:shulker","minecraft:guardian"->new Spread(.7,.5,.7,.021);
            case "minecraft:spider","minecraft:cave_spider"->new Spread(.42,.3,.42,.017);
            case "minecraft:vex"->new Spread(.32,.24,.32,.015);          // the skittering flankers scatter tightest
            default->new Spread(.5,.35,.5,.02);                          // the baseline and any unknown species
        };
    }
    private static void particles(Mob source,Vec3 pos,boolean cast){
        if(source.level() instanceof ServerLevel level){
            var s=castSpread(id(source));
            level.sendParticles(cast?ParticleTypes.ENCHANT:ParticleTypes.POOF,pos.x,pos.y,pos.z,flourish(id(source)),s.x(),s.y(),s.z(),s.speed());
        }
    }
    // The cast and begin flourish was emitted from one identical chest-high band — every species threw
    // its motes from its own height times the exact same .65 fraction — so a towering watcher and a
    // squat spider cast from the identical relative height even though castSpread had already given
    // each its own envelope. Each species now emits from its own band. Pure mapping (no world access)
    // so a test can assert the species differ; only the same particle type, count and spread are used
    // and no damage or attribute is written.
    static double castHeight(String species){
        return switch(species){
            case "minecraft:ghast"->.8;                                        // the drifting artillery casts from highest
            case "minecraft:warden"->.78;
            case "minecraft:vex"->.74;                                         // the small harasser floats its flourish high
            case "minecraft:ravager","minecraft:wither"->.7;
            case "minecraft:elder_guardian"->.68;
            case "minecraft:evoker"->.66;
            case "minecraft:guardian"->.62;
            case "minecraft:shulker"->.58;
            case "minecraft:spider","minecraft:cave_spider"->.55;             // the low skitterers cast from their bellies
            default->.65;                                                      // the baseline band and any unknown species
        };
    }
}
