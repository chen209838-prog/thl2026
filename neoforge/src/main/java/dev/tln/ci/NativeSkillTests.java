package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.HashSet;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeSkillTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeSkillCasting(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,1));
        var ally=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(3,1,3));
        var engine=new NativeSkills();
        mob.setTarget(ally);
        h.assertTrue(!engine.begin(mob,ally,"pull",0),"no friendly attack");
        mob.setTarget(target);
        h.assertTrue(engine.begin(mob,target,"pull",0),"cast queued");
        engine.tick(19);h.assertTrue(!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"no early release");
        engine.interrupt(mob);engine.tick(20);
        h.assertTrue(!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"interrupted cast");
        mob.getPersistentData().remove(NativeSkills.NEXT);
        h.assertTrue(engine.begin(mob,target,"pull",30),"second cast");
        target.setPos(target.getX()+20,target.getY(),target.getZ());
        engine.tick(50);h.assertTrue(!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"range rechecked");
        var pos=h.absolutePos(new BlockPos(3,1,1));
        target.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        mob.getPersistentData().remove(NativeSkills.NEXT);
        h.assertTrue(engine.begin(mob,target,"pull",60),"valid pull");engine.tick(80);
        h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"pull executed");
        mob.getPersistentData().remove(NativeSkills.NEXT);
        h.assertTrue(!engine.begin(mob,target,"repel",81),"shared control cooldown");
        mob.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        h.assertTrue(engine.begin(mob,target,"shield",90),"shield not blocked by target control immunity");
        h.assertTrue(engine.casting(mob),"a winding skill reports casting");
        engine.tick(110);
        h.assertTrue(!engine.casting(mob),"an executed skill stops casting");
        h.assertTrue(mob.isUsingItem(),"shield raised");
        h.assertTrue(engine.guarding(mob),"the brace is tracked so evasion yields to it");
        // The brace must keep the shield up every tick, even if the native AI lets the off-hand use lapse.
        mob.stopUsingItem();engine.tick(111);
        h.assertTrue(mob.isUsingItem(),"the brace re-raises the shield each tick");
        engine.leave(mob);
        h.assertTrue(!mob.isUsingItem(),"shield cleanup");
        h.assertTrue(!engine.guarding(mob),"the brace is dropped on leave");
        // Every profession re-armed its skill on one identical 200-tick cooldown. Each species now
        // carries its own re-arm window. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.cooldown("minecraft:ravager")>NativeSkills.cooldown("minecraft:spider"),"the heavy ram re-arms slower than the skitter");
        h.assertTrue(NativeSkills.cooldown("minecraft:ghast")>NativeSkills.cooldown("minecraft:blaze"),"the hovering artillery re-arms slower than the nether caster");
        h.assertTrue(NativeSkills.cooldown("minecraft:enderman")<NativeSkills.cooldown("minecraft:ravager")&&NativeSkills.cooldown("minecraft:vex")<NativeSkills.cooldown("minecraft:shulker"),"the fast flankers re-arm ahead of the heavy species");
        h.assertTrue(NativeSkills.cooldown("minecraft:zombie")==200&&NativeSkills.cooldown("minecraft:unknown")==200,"the basic undead and an unknown species keep the baseline");
        // Every profession also struck its skill with one identical 12-mote flourish. Each species now
        // casts its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.flourish("minecraft:warden")>NativeSkills.flourish("minecraft:elder_guardian")&&NativeSkills.flourish("minecraft:elder_guardian")>NativeSkills.flourish("minecraft:evoker"),"the watcher bursts brightest, the elder and the evoker next");
        h.assertTrue(NativeSkills.flourish("minecraft:vex")<NativeSkills.flourish("minecraft:spider")&&NativeSkills.flourish("minecraft:spider")<NativeSkills.flourish("minecraft:zombie"),"the skittering flankers flicker faintest");
        h.assertTrue(NativeSkills.flourish("minecraft:zombie")==12&&NativeSkills.flourish("minecraft:unknown")==12,"the basic undead and an unknown species keep the baseline flourish");
        // Every profession also landed its cast after one identical windup. Each species now braces its
        // own before the queued effect resolves. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.windup(NativeBosses.ELDER)>NativeSkills.windup(NativeBosses.WARDEN)&&NativeSkills.windup(NativeBosses.WARDEN)>NativeSkills.windup("minecraft:zombie"),"the elder's flood builds furthest and the watcher braces past the basic undead");
        h.assertTrue(NativeSkills.windup("minecraft:ravager")>NativeSkills.windup("minecraft:skeleton")&&NativeSkills.windup("minecraft:skeleton")>NativeSkills.windup("minecraft:spider"),"the heavy beasts plant, the ranged family draws fast and the skitterers snap");
        h.assertTrue(NativeSkills.windup("minecraft:spider")<NativeSkills.windup("minecraft:zombie"),"the skittering flankers land ahead of the basic undead");
        h.assertTrue(NativeSkills.windup("minecraft:zombie")==20&&NativeSkills.windup("minecraft:unknown")==20,"the basic undead and an unknown species keep the baseline windup");
        // Every control effect also handed its victim one identical 100-tick control-immunity window.
        // Each caster now sets its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.protect(NativeBosses.ELDER)>NativeSkills.protect(NativeBosses.WARDEN)&&NativeSkills.protect(NativeBosses.WARDEN)>NativeSkills.protect("minecraft:zombie"),"the deep power's grip holds the mind longest and the watcher past the basic undead");
        h.assertTrue(NativeSkills.protect("minecraft:ravager")>NativeSkills.protect("minecraft:skeleton")&&NativeSkills.protect("minecraft:skeleton")>NativeSkills.protect("minecraft:spider"),"the heavy beasts lock the mind, the ranged family snags briefly and the skitterers free the prey soonest");
        h.assertTrue(NativeSkills.protect("minecraft:spider")<NativeSkills.protect("minecraft:zombie"),"the skittering flankers release the prey ahead of the basic undead");
        h.assertTrue(NativeSkills.protect("minecraft:zombie")==100&&NativeSkills.protect("minecraft:unknown")==100,"the basic undead and an unknown species keep the baseline grace");
        // Every profession also scanned for its next cast on one identical 20-tick poll. Each species
        // now considers on its own cadence. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.considerEvery("minecraft:ravager")>NativeSkills.considerEvery("minecraft:skeleton")&&NativeSkills.considerEvery("minecraft:skeleton")>NativeSkills.considerEvery("minecraft:spider"),"the heavy beasts poll slowest, the ranged family draws quicker and the skitterers scan soonest");
        h.assertTrue(NativeSkills.considerEvery("minecraft:spider")<NativeSkills.considerEvery("minecraft:zombie"),"the skittering flankers scan ahead of the basic undead");
        h.assertTrue(NativeSkills.considerEvery("minecraft:piglin")!=NativeSkills.considerEvery("minecraft:guardian")&&NativeSkills.considerEvery("minecraft:guardian")!=NativeSkills.considerEvery("minecraft:zombie"),"the nether rank and the deep guardian poll their own way");
        h.assertTrue(NativeSkills.considerEvery("minecraft:zombie")==20&&NativeSkills.considerEvery("minecraft:unknown")==20,"the basic undead and an unknown species keep the baseline cadence");
        // Every queued cast also lingered for one identical ten-tick grace past its due tick before the
        // engine dropped it. Each species now holds a queued cast for its own window.
        h.assertTrue(NativeSkills.castGrace("minecraft:ravager")>NativeSkills.castGrace("minecraft:zombie"),"the heavy beasts let their spell linger longer than the baseline");
        h.assertTrue(NativeSkills.castGrace("minecraft:spider")<NativeSkills.castGrace("minecraft:zombie"),"the skitterers drop a lost cast sooner than the baseline");
        h.assertTrue(NativeSkills.castGrace("minecraft:ravager")!=NativeSkills.castGrace("minecraft:spider"),"the cast abandonment grace is per species");
        h.assertTrue(NativeSkills.castGrace("minecraft:zombie")==10&&NativeSkills.castGrace("minecraft:unknown")==10,"the basic undead and an unknown species keep the baseline grace");
        // Every profession also scattered its motes over one identical .5 x .35 x .5 envelope at speed
        // .02. Each species now scatters its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.castSpread("minecraft:warden").x()>NativeSkills.castSpread("minecraft:elder_guardian").x()&&NativeSkills.castSpread("minecraft:elder_guardian").x()>NativeSkills.castSpread("minecraft:evoker").x(),"the watcher throws its flourish widest, the elder and the evoker next");
        h.assertTrue(NativeSkills.castSpread("minecraft:vex").x()<NativeSkills.castSpread("minecraft:spider").x()&&NativeSkills.castSpread("minecraft:spider").x()<NativeSkills.castSpread("minecraft:zombie").x(),"the skittering flankers scatter tightest");
        h.assertTrue(NativeSkills.castSpread("minecraft:ravager").speed()>NativeSkills.castSpread("minecraft:skeleton").speed(),"the heavy beasts fling their motes faster than the ranged family");
        h.assertTrue(NativeSkills.castSpread("minecraft:zombie").x()==.5&&NativeSkills.castSpread("minecraft:zombie").speed()==.02&&NativeSkills.castSpread("minecraft:unknown").x()==.5&&NativeSkills.castSpread("minecraft:unknown").speed()==.02,"the basic undead and an unknown species keep the baseline spread");
        // The cast and begin flourish was also emitted from one identical chest-high band — every
        // species threw its motes from its own height times the exact same .65 fraction. Each species
        // now emits from its own band. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.castHeight("minecraft:ghast")>NativeSkills.castHeight("minecraft:evoker")&&NativeSkills.castHeight("minecraft:evoker")>NativeSkills.castHeight("minecraft:zombie"),"the drifting artillery casts from higher than the evoker and the baseline");
        h.assertTrue(NativeSkills.castHeight("minecraft:spider")<NativeSkills.castHeight("minecraft:zombie"),"the low skitterers cast below the baseline band");
        h.assertTrue(NativeSkills.castHeight("minecraft:ghast")!=NativeSkills.castHeight("minecraft:spider"),"the cast emit band is per species");
        h.assertTrue(NativeSkills.castHeight("minecraft:zombie")==.65&&NativeSkills.castHeight("minecraft:unknown")==.65,"the basic undead and an unknown species keep the baseline emit band");
        // Every plain skill's caster reach was still one anonymous bare switch of inline literals folded
        // straight into range, so the pull, the shield and the flanking family all read magic numbers.
        // Each plain skill now carries its own reach. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSkills.profileReach("pull")==16&&NativeSkills.profileReach("pull")<NativeSkills.profileReach("shield"),"the drag reaches shortest of the plain skills, ahead of the brace");
        h.assertTrue(NativeSkills.profileReach("shock")<NativeSkills.profileReach("weakness")&&NativeSkills.profileReach("weakness")<NativeSkills.profileReach("flank"),"the burst pins closest, the control family mid and the flanking family furthest");
        h.assertTrue(NativeSkills.profileReach("cover")>NativeSkills.profileReach("flank")&&NativeSkills.profileReach("cover")>NativeSkills.profileReach("shield"),"the support signals blanket the field widest of the plain skills");
        h.assertTrue(NativeSkills.profileReach("advance")==NativeSkills.profileReach("shield")&&NativeSkills.profileReach("advance")==NativeSkills.profileReach("breach"),"the driving skills share their authored reach with the brace");
        h.assertTrue(NativeSkills.profileReach("unknown")==-1&&NativeSkills.range("unknown")==-1,"an unknown profile is not a plain skill at all");
        h.assertTrue(NativeSkills.range("pull")==NativeSkills.profileReach("pull"),"range reads the plain skill reach table");
        engine.clear();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSkillCasting");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeSkillZoneAndSupport(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,1));
        var ally=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,3));
        var witch=h.spawnWithNoFreeWill(EntityType.WITCH,new BlockPos(3,1,3));
        var engine=new NativeSkills();
        mob.setTarget(target);
        h.assertTrue(engine.begin(mob,target,"poison_zone",0),"zone cast");engine.tick(20);
        h.assertTrue(target.hasEffect(MobEffects.POISON)&&!ally.hasEffect(MobEffects.POISON),"target only zone");
        ally.setHealth(5);
        h.assertTrue(engine.begin(witch,ally,"medic",30),"medic cast");engine.tick(50);
        h.assertTrue(ally.getHealth()==7,"heal 2");
        witch.getPersistentData().remove(NativeSkills.NEXT);
        h.assertTrue(engine.begin(witch,ally,"support",60),"support cast");engine.tick(80);
        h.assertTrue(ally.hasEffect(MobEffects.FIRE_RESISTANCE),"fire resistance");
        engine.clear();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSkillZoneAndSupport");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeZonePrototypes(GameTestHelper h){
        // Each lingering zone prototype must apply its own native effect rather than collapsing three
        // onto one slow. Pure mapping, so the assertions need no world and no entities.
        var seen=new HashSet<Holder<MobEffect>>();
        for(var profile:new String[]{"poison_zone","mist_zone","sand_zone","web_zone","frost_zone","void_zone"})
            h.assertTrue(seen.add(NativeSkills.zoneEffect(profile)),"distinct zone effect for "+profile);
        h.assertTrue(seen.size()==6,"six distinct zone effects");
        h.assertTrue(NativeSkills.zoneEffect("fire_zone")==null,"fire zone uses fire ticks, not a holder");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeZonePrototypes");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeZoneRoles(GameTestHelper h){
        // The four species-shared lingering zones (poison/web/void/fire) used to pulse for one identical
        // 30 ticks regardless of the caster, even though the roles are named differently per species.
        // Each species now carries its own window while the effect holder stays the profile's own native
        // effect. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeSkills.zonePulse("minecraft:spider","","poison_zone").ticks()!=NativeSkills.zonePulse("minecraft:cave_spider","","poison_zone").ticks(),"the two spider venoms pulse for their own window");
        h.assertTrue(NativeSkills.zonePulse("minecraft:enderman","","void_zone").ticks()!=NativeSkills.zonePulse("minecraft:shulker","","void_zone").ticks(),"the void roles pulse for their own window");
        h.assertTrue(NativeSkills.zonePulse("minecraft:enderman","","void_zone").ticks()!=NativeSkills.zonePulse("minecraft:breeze","","void_zone").ticks(),"the breeze's void pulse differs too");
        var blaze=NativeSkills.zonePulse("minecraft:blaze","","fire_zone");
        h.assertTrue(blaze.effect()==null&&blaze.ticks()>NativeSkills.zonePulse("minecraft:magma_cube","","fire_zone").ticks(),"the fire zone keeps fire ticks and the blaze burns longest");
        h.assertTrue(NativeSkills.zonePulse("minecraft:spider","","web_zone").effect()==MobEffects.DIG_SLOWDOWN,"the web zone still snags mining arms");
        h.assertTrue(NativeSkills.zonePulse("minecraft:zombie","","poison_zone").ticks()==NativeSkills.zonePulse("minecraft:unknown","","poison_zone").ticks(),"an unknown caster keeps the base window");
        // Every lingering zone also used one identical battlefield footprint (a 3-block field for one
        // 80-tick lifetime) no matter which profession cast it. Each zone now claims its own radius and
        // lifetime. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeSkills.zoneField("fire_zone").radius()>NativeSkills.zoneField("web_zone").radius(),"the fire zone washes a wider field than the web snare");
        h.assertTrue(NativeSkills.zoneField("web_zone").lifetime()>NativeSkills.zoneField("fire_zone").lifetime(),"the web snare lingers longer than the fire");
        h.assertTrue(NativeSkills.zoneField("void_zone").radius()!=NativeSkills.zoneField("web_zone").radius(),"the void cell differs from the web cell");
        h.assertTrue(NativeSkills.zoneField("poison_zone").lifetime()!=NativeSkills.zoneField("web_zone").lifetime(),"the venom pools hold a different spell from the web");
        h.assertTrue(NativeSkills.zoneField("frost_zone").radius()==3.0&&NativeSkills.zoneField("frost_zone").lifetime()==80&&NativeSkills.zoneField("unknown_zone").lifetime()==80,"an unlisted zone keeps the baseline field");
        // The spillover gather that pulled nearby allies' enemies into a field also used one identical
        // 14-block net and four-target cap for every zone. Each zone now gathers its own reach and cap.
        // Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeSkills.zoneGather("fire_zone").reach()>NativeSkills.zoneGather("web_zone").reach(),"the fire spills to prey over a wider net than the web snare");
        h.assertTrue(NativeSkills.zoneGather("fire_zone").max()>NativeSkills.zoneGather("poison_zone").max(),"the fire takes more extra prey than the venom");
        h.assertTrue(NativeSkills.zoneGather("frost_zone").reach()==14&&NativeSkills.zoneGather("frost_zone").max()==4&&NativeSkills.zoneGather("unknown_zone").max()==4,"an unlisted zone keeps the baseline gather");
        // The husk's sand wall and the witch's fog were the last two named zones with no signature of
        // their own — both fell through to the identical baseline field, gather and pulse, so the two
        // read exactly alike. Each now claims its own footprint, gather and pulse too. Pure mapping, so
        // the assertions need no world and no entities.
        h.assertTrue(!NativeSkills.zoneField("sand_zone").equals(NativeSkills.zoneField("mist_zone"))&&!NativeSkills.zoneField("sand_zone").equals(NativeSkills.zoneField("unknown_zone"))&&!NativeSkills.zoneField("mist_zone").equals(NativeSkills.zoneField("unknown_zone")),"the sand wall and the fog claim their own footprints apart from each other and the baseline");
        h.assertTrue(!NativeSkills.zoneGather("sand_zone").equals(NativeSkills.zoneGather("mist_zone"))&&NativeSkills.zoneGather("sand_zone").max()>NativeSkills.zoneGather("mist_zone").max(),"the sand storm sweeps up more prey than the fog");
        h.assertTrue(NativeSkills.zonePulse("minecraft:husk","","sand_zone").ticks()!=NativeSkills.zonePulse("minecraft:witch","","mist_zone").ticks(),"the sand and the fog pulse for their own window");
        h.assertTrue(NativeSkills.zonePulse("minecraft:husk","","sand_zone").effect()==MobEffects.BLINDNESS&&NativeSkills.zonePulse("minecraft:witch","","mist_zone").effect()==MobEffects.WEAKNESS,"the sand and the fog keep their own native holders");
        h.assertTrue(NativeSkills.zonePulse("minecraft:zombie","","sand_zone").ticks()==30&&NativeSkills.zonePulse("minecraft:zombie","","mist_zone").ticks()==30,"an unknown caster keeps the base window for the sand and the fog");
        // Every lingering zone also re-pulsed its effect and housekeeping on one identical ten-tick
        // poll no matter which species cast it. Each species now carries its own zone cadence.
        h.assertTrue(NativeSkills.zoneEvery("minecraft:spider")<NativeSkills.zoneEvery("minecraft:zombie"),"the skitterers re-pulse their field sooner than the baseline");
        h.assertTrue(NativeSkills.zoneEvery("minecraft:witch")>NativeSkills.zoneEvery("minecraft:zombie"),"the fog settles on a slower beat than the baseline");
        h.assertTrue(NativeSkills.zoneEvery("minecraft:spider")!=NativeSkills.zoneEvery("minecraft:witch"),"the zone pulse cadence is per species");
        h.assertTrue(NativeSkills.zoneEvery("minecraft:zombie")==10&&NativeSkills.zoneEvery("minecraft:unknown")==10,"a species without its own zone beat keeps the baseline");
        // Every lingering zone also opened its field from one identical 100-block cast reach, so the
        // blaze's fire, the witch's fog and the spider's venom all had to catch sight of their prey from
        // the same distance. Each zone now casts from its own reach. Pure mapping, so the assertions need
        // no world and no entities.
        h.assertTrue(NativeSkills.zoneReach("fire_zone")>NativeSkills.zoneReach("poison_zone"),"the blaze opens its zone furthest, the venom pools closest");
        h.assertTrue(NativeSkills.zoneReach("poison_zone")!=NativeSkills.zoneReach("mist_zone")&&NativeSkills.zoneReach("sand_zone")!=NativeSkills.zoneReach("web_zone"),"the named zones each cast from their own reach");
        h.assertTrue(NativeSkills.zoneReach("frost_zone")==100&&NativeSkills.zoneReach("unknown_zone")==100,"an unlisted zone keeps the baseline cast reach");
        h.assertTrue(NativeSkills.range("fire_zone")==NativeSkills.zoneReach("fire_zone"),"range reads the zone cast reach");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeZoneRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeZoneTwinRoles(GameTestHelper h){
        // The stray frost and the bogged venom each field two roles on one zone profile — a suppress
        // twin and a ranged_control twin — which used to pulse for the identical species window. The
        // pulse is now also keyed on the role, so each twin chills/venoms for its own window while the
        // effect holder stays the profile's own native effect. Pure mapping, so the assertions need no
        // world and no entities.
        h.assertTrue(NativeSkills.zonePulse("minecraft:stray","suppress","frost_zone").ticks()!=NativeSkills.zonePulse("minecraft:stray","tactical","frost_zone").ticks(),"the two stray frost roles chill for their own window");
        h.assertTrue(NativeSkills.zonePulse("minecraft:bogged","suppress","poison_zone").ticks()!=NativeSkills.zonePulse("minecraft:bogged","tactical","poison_zone").ticks(),"the two bogged venom roles pulse for their own window");
        h.assertTrue(NativeSkills.zonePulse("minecraft:stray","suppress","frost_zone").effect()==MobEffects.MOVEMENT_SLOWDOWN,"the frost twin keeps its slow holder");
        h.assertTrue(NativeSkills.zonePulse("minecraft:bogged","tactical","poison_zone").effect()==MobEffects.POISON,"the venom twin keeps its poison holder");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeZoneTwinRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeControlRoles(GameTestHelper h){
        // pull/repel/protect/shock used to share one identical shove. Each now carries its own native
        // control signature. Pure mapping, so the assertions need no world and no entities.
        var pull=NativeSkills.shove("pull");
        var repel=NativeSkills.shove("repel");
        var protect=NativeSkills.shove("protect");
        var shock=NativeSkills.shove("shock");
        h.assertTrue(pull!=null&&repel!=null&&protect!=null&&shock!=null,"control signatures");
        h.assertTrue(!pull.equals(repel)&&!repel.equals(protect)&&!protect.equals(shock)&&!pull.equals(shock),"pairwise distinct");
        h.assertTrue(pull.toward()&&!repel.toward()&&!protect.toward()&&!shock.toward(),"only pull drags the target in");
        h.assertTrue(NativeSkills.shove("weakness")==null,"weakness is not a shove");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeControlRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCurseRoles(GameTestHelper h){
        // The curse roles shared one native Weakness. Each now carries its own signature. Pure mapping,
        // so the assertions need no world and no entities.
        var witch=NativeSkills.curse("minecraft:witch");
        var swordsman=NativeSkills.curse("minecraft:wither_skeleton");
        var vex=NativeSkills.curse("minecraft:vex");
        h.assertTrue(witch!=null&&swordsman!=null&&vex!=null,"curse signatures");
        h.assertTrue(!witch.equals(swordsman)&&!swordsman.equals(vex)&&!witch.equals(vex),"pairwise distinct curses");
        h.assertTrue(swordsman.effect()==MobEffects.WITHER,"the withered swordsman brands with Wither");
        h.assertTrue(witch.ticks()>vex.ticks(),"the witch's hex outlasts the vex's interference");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCurseRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeGuardRoles(GameTestHelper h){
        // The nine guard roles all raised the off-hand shield for one identical window. Each species
        // now braces for its own duration, and the vindicator fields two guard roles on the one
        // profile (the 重装兵 braces longer than the 禁卫兵). Pure mapping, so the assertions need no
        // world and no entities.
        String[] species={"minecraft:zombie","minecraft:husk","minecraft:drowned","minecraft:zombie_villager","minecraft:vindicator","minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:zombified_piglin"};
        var holds=new HashSet<Integer>();
        for(String s:species){
            var guard=NativeSkills.guard(s,"");
            h.assertTrue(guard!=null,"guard signature "+s);
            holds.add(guard.hold());
        }
        h.assertTrue(holds.size()==species.length,"every guard holds for its own window");
        var heavy=NativeSkills.guard("minecraft:vindicator","heavy");
        var guardRole=NativeSkills.guard("minecraft:vindicator","guard");
        h.assertTrue(heavy!=null&&guardRole!=null,"vindicator twin guards");
        h.assertTrue(heavy.hold()!=guardRole.hold(),"the 重装兵 and 禁卫兵 brace for different windows");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeGuardRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeSupportRoles(GameTestHelper h){
        // The three support roles shared one flat recipe: the medic always healed 2 and both the witch's
        // support flask and the guardian mage's ward ran for the identical 100 ticks. Each now carries
        // its own signature. Pure mapping, so the assertions need no world and no entities.
        var medic=NativeSkills.support("medic");
        var support=NativeSkills.support("support");
        var ward=NativeSkills.support("ward");
        h.assertTrue(medic!=null&&support!=null&&ward!=null,"support signatures");
        h.assertTrue(!medic.equals(support)&&!support.equals(ward)&&!medic.equals(ward),"pairwise distinct support");
        h.assertTrue(medic.effect()==null&&medic.heal()>0,"the medic heals and applies no timed effect");
        h.assertTrue(support.effect()==MobEffects.FIRE_RESISTANCE,"the witch's support flask grants fire resistance");
        h.assertTrue(ward.effect()==MobEffects.ABSORPTION&&ward.amplifier()>support.amplifier(),"the guardian mage's ward grants a stronger absorption");
        h.assertTrue(ward.ticks()>support.ticks(),"the ward outlasts the support flask");
        h.assertTrue(NativeSkills.support("pull")==null,"a shove is not a support");
        // The three support roles also searched for their ally over one identical 8-block net. Each now
        // reads its own support reach. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeSkills.aid("ward").radius()>NativeSkills.aid("medic").radius(),"the ward blankets a wider net than the medic dashes");
        h.assertTrue(NativeSkills.aid("ward").radius()!=NativeSkills.aid("medic").radius(),"the support reach is per role");
        h.assertTrue(NativeSkills.aid("support").radius()==8&&NativeSkills.aid("pull").radius()==8,"the flask and a non-support keep the baseline reach");
        // The medic's wounded gate held one anonymous bare 75% cut. Each role now reads its own wounded
        // line; a role that gates on something else reports none. Pure, so the assertions need no world.
        h.assertTrue(NativeSkills.wounded("medic")==.75,"the medic keeps its authored wounded line");
        h.assertTrue(NativeSkills.wounded("medic")!=NativeSkills.wounded("support")&&NativeSkills.wounded("ward")==NativeSkills.wounded("support"),"the flask and the ward gate on effect absence, not on health");
        h.assertTrue(NativeSkills.wounded("unknown")==0,"an unlisted role has no wounded line");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSupportRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeProtectRoles(GameTestHelper h){
        // The seven species that carry the `protect` (钉身) role used to pin the enemy with one
        // identical shove. Each now braces its own window and weight. Pure mapping, so the assertions
        // need no world and no entities.
        String[] species={"minecraft:enderman","minecraft:vex","minecraft:blaze","minecraft:hoglin","minecraft:guardian","minecraft:shulker","minecraft:breeze"};
        var pins=new HashSet<NativeSkills.Shove>();
        for(String s:species){
            var pin=NativeSkills.pin(s);
            h.assertTrue(pin!=null&&!pin.toward(),"the pin holds the enemy away for "+s);
            pins.add(pin);
        }
        h.assertTrue(pins.size()==species.length,"every species pins for its own window");
        h.assertTrue(NativeSkills.pin("minecraft:zombie").equals(NativeSkills.shove("protect")),"an unknown species keeps the baseline pin");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeProtectRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeRepelRoles(GameTestHelper h){
        // The four species that carry the `repel` (推离) role used to drive the enemy back with one
        // identical shove. Each now pushes for its own window and weight, and the magma cube fields
        // two repel roles (围堵 vs 震荡) on the one profile, so its push is also keyed on the role.
        // The ravager is excluded because NativeDistinctActions already routes its repel to the
        // native roar. The two bosses that field this same `repel` skill (the 深渊守望者 and the
        // 尸骸暴君) used to fall through to that same base push as the fodder, so each now pushes its
        // own way too. Pure mapping, so the assertions need no world and no entities.
        String[] species={"minecraft:enderman","minecraft:magma_cube","minecraft:zoglin","minecraft:breeze",NativeBosses.WARDEN,NativeBosses.MUTANT_ZOMBIE};
        var repels=new HashSet<NativeSkills.Shove>();
        for(String s:species){
            var repel=NativeSkills.repel(s,"");
            h.assertTrue(repel!=null&&!repel.toward(),"the repel drives the enemy away for "+s);
            repels.add(repel);
        }
        h.assertTrue(repels.size()==species.length,"every species repels for its own window");
        h.assertTrue(!NativeSkills.repel(NativeBosses.WARDEN,"").equals(NativeSkills.repel(NativeBosses.MUTANT_ZOMBIE,"")),"the two repel-fielding bosses push their own way");
        var surround=NativeSkills.repel("minecraft:magma_cube","surround");
        var shock=NativeSkills.repel("minecraft:magma_cube","shock");
        h.assertTrue(surround!=null&&shock!=null,"magma cube twin repels");
        h.assertTrue(surround.effectTicks()!=shock.effectTicks()&&surround.knock()!=shock.knock(),"the 围堵 and 震荡 push for different windows and weights");
        h.assertTrue(NativeSkills.repel("minecraft:ravager","").equals(NativeSkills.shove("repel")),"the ravager keeps the baseline here");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeRepelRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativePullRoles(GameTestHelper h){
        // The four species that carry the `pull` (牵制) role used to drag the enemy in with one
        // identical shove. Each now pulls for its own window and weight. Pure mapping, so the
        // assertions need no world and no entities.
        String[] species={"minecraft:zombie","minecraft:drowned","minecraft:zombie_villager","minecraft:wither_skeleton"};
        var pulls=new HashSet<NativeSkills.Shove>();
        for(String s:species){
            var pull=NativeSkills.pull(s);
            h.assertTrue(pull!=null&&pull.toward(),"the pull drags the enemy in for "+s);
            pulls.add(pull);
        }
        h.assertTrue(pulls.size()==species.length,"every species pulls for its own window");
        h.assertTrue(NativeSkills.pull("minecraft:breeze").equals(NativeSkills.shove("pull")),"an unknown species keeps the baseline pull");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativePullRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCombatCastCues(GameTestHelper h){
        // The wind-up before a queued skill landed used to be silent, so the approaching blow was
        // invisible until it hit. Each caster now telegraphs its own vanilla voice, the friendly
        // support roles ring a soft chime instead, and an unknown species keeps the baseline. Pure
        // mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeCombatFx.castCue("minecraft:warden","combat").sound()!=NativeCombatFx.castCue("minecraft:zombie","combat").sound(),"the watcher braces with its own voice apart from the basic undead");
        h.assertTrue(NativeCombatFx.castCue("minecraft:elder_guardian","combat").sound()!=NativeCombatFx.castCue("minecraft:warden","combat").sound(),"the elder and the watcher each read apart");
        h.assertTrue(NativeCombatFx.castCue("minecraft:skeleton","combat").sound()!=NativeCombatFx.castCue("minecraft:zombie","combat").sound(),"the ranged family draws apart from the melee undead");
        var medic=NativeCombatFx.castCue("minecraft:zombie","medic");
        h.assertTrue(medic.equals(NativeCombatFx.castCue("minecraft:zombie","support"))&&medic.equals(NativeCombatFx.castCue("minecraft:zombie","ward")),"the friendly support roles ring the same soft chime");
        h.assertTrue(medic.sound()!=NativeCombatFx.castCue("minecraft:zombie","combat").sound(),"the friendly chime reads apart from the combat voice");
        h.assertTrue(NativeCombatFx.castCue("minecraft:unknown","combat").sound()==NativeCombatFx.castCue("minecraft:zombie","combat").sound(),"an unknown species keeps the baseline wind-up voice");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCombatCastCues");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCombatReleaseCues(GameTestHelper h){
        // The queued skill also resolved in silence. Each profile now lands with its own vanilla clip,
        // the zones wash with their own element's sound, and an unlisted profile keeps the generic
        // strike. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeCombatFx.releaseCue("fire_zone").sound()!=NativeCombatFx.releaseCue("frost_zone").sound(),"the fire and the frost wash land apart");
        h.assertTrue(NativeCombatFx.releaseCue("void_zone").sound()!=NativeCombatFx.releaseCue("fire_zone").sound(),"the void and the fire wash land apart");
        h.assertTrue(NativeCombatFx.releaseCue("medic").sound()!=NativeCombatFx.releaseCue("shield").sound(),"the support heal rings apart from the brace");
        h.assertTrue(NativeCombatFx.releaseCue("unknown_profile").sound()==SoundEvents.PLAYER_ATTACK_STRONG,"an unlisted profile keeps the generic strike");
        h.assertTrue(NativeCombatFx.releaseCue("fire_zone").volume()>0&&NativeCombatFx.releaseCue("frost_zone").pitch()>0,"every release clip carries a real volume and pitch");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCombatReleaseCues");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCombatImpact(GameTestHelper h){
        // A landed skill scattered nothing over the struck body. Each profile now lands its own mote
        // burst, the zones read apart by element and an unlisted profile keeps the baseline poof.
        // Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeCombatFx.impact("fire_zone").mote()!=NativeCombatFx.impact("frost_zone").mote(),"the fire and the frost impact scatter different motes");
        h.assertTrue(NativeCombatFx.impact("poison_zone").mote()!=NativeCombatFx.impact("fire_zone").mote(),"the poison and the fire impact scatter different motes");
        h.assertTrue(NativeCombatFx.impact("support").mote()!=NativeCombatFx.impact("shield").mote(),"the support and the brace impact scatter different motes");
        h.assertTrue(NativeCombatFx.impact("unknown_profile").mote()==ParticleTypes.POOF,"an unlisted profile keeps the baseline poof");
        h.assertTrue(NativeCombatFx.impact("fire_zone").motes()>0&&NativeCombatFx.impact("fire_zone").motes()>NativeCombatFx.impact("shield").motes(),"the zone burst is denser than the tight brace spark");
        h.assertTrue(NativeCombatFx.impact("mist_zone").spread()>=NativeCombatFx.impact("web_zone").spread(),"the mist wash spreads at least as wide as the web tick");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCombatImpact");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCombatArrowFlash(GameTestHelper h){
        // The skill-tactical arrow applied its timed effect on a confirmed hit but flashed nothing, so
        // the archer's hex, the frost kiter's slow and the bogged's venom all landed invisibly. Each now
        // flashes its own element on the victim and an unlisted species keeps the plain arrow hit. Pure
        // mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeCombatFx.arrowFlash("minecraft:skeleton").mote()!=NativeCombatFx.arrowFlash("minecraft:stray").mote(),"the archer's hex and the frost kiter's slow flash apart");
        h.assertTrue(NativeCombatFx.arrowFlash("minecraft:bogged").mote()!=NativeCombatFx.arrowFlash("minecraft:stray").mote(),"the bogged's venom flashes apart from the frost");
        h.assertTrue(NativeCombatFx.arrowFlash("minecraft:unknown").sound()==SoundEvents.ARROW_HIT,"an unlisted species keeps the plain arrow hit");
        h.assertTrue(NativeCombatFx.arrowFlash("minecraft:skeleton").sound()!=SoundEvents.ARROW_HIT,"the archer's hex accents apart from the plain arrow hit");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCombatArrowFlash");
    }
}
