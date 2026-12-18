package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeSpecialTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeChargeAndMount(GameTestHelper h){
        // The creeper's 充能 (charged) role is no longer a bare powered-flag flip. It primes a genuine
        // charge: it powers itself AND, once the empowered blast can land, arms its own native fuse
        // (the swell direction vanilla SwellGoal drives) — the opposite of the siege/ambush hold. The
        // pure shape is checked first, then the commit; no damage or attribute is written.
        h.assertTrue(NativeSpecialSkills.charge("charge_power").powered()&&NativeSpecialSkills.charge("charge_power").armRange()>3.0,"charged role arms wider than the native swell gate");
        // The charged role's own signature is now authored per skill: the 充能 commit primes a live charge
        // while a skill that primes nothing reads an idle, un-powered signature. Pure mapping.
        h.assertTrue(!NativeSpecialSkills.charge("teleport_flank").powered()&&NativeSpecialSkills.charge("teleport_flank").armRange()==0&&!NativeSpecialSkills.charge("nonexistent").powered(),"a skill that primes no charge reads an idle signature");
        // The charged creeper's 充能 commit and the enderman's 传送 flank used to open over the identical
        // 144 (twelve-block) provision envelope, so neither read as its own action. Each now carries its
        // own. Pure mapping, so these assertions need no world.
        h.assertTrue(NativeSpecialSkills.range("charge_power")!=NativeSpecialSkills.range("teleport_flank"),"the charged commit and the blink engage over different envelopes, not one shared reach");
        h.assertTrue(NativeSpecialSkills.range("charge_power")>0&&NativeSpecialSkills.range("teleport_flank")>0,"both armed roles still carry an envelope");
        h.assertTrue(NativeSpecialSkills.range("nonexistent")<0,"an unknown profile is not a special action at all");
        var unit=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(1,1,1));
        var spare=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,3));
        h.assertTrue(!unit.isPowered()&&NativeSpecialSkills.power(unit,"charge_power")&&unit.isPowered(),"native charge");
        h.assertTrue(!NativeSpecialSkills.power(unit,"charge_power"),"no duplicate charge");
        unit.discard();spare.discard();
        // The commit primitive: out of reach it holds the native fuse untouched, in reach it powers and
        // arms its own native fuse. Pure distance math, so no sensing is involved.
        var charge=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(1,1,1));
        var mark=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,3));
        charge.setSwellDir(0);
        mark.setPos(mark.getX()+6,mark.getY(),mark.getZ());
        h.assertTrue(!NativeSpecialSkills.commit(charge,mark,"charge_power"),"charged role holds until the empowered blast can land");
        h.assertTrue(charge.getSwellDir()==0,"an out-of-reach charge leaves the native fuse untouched");
        mark.setPos(charge.getX()+3,charge.getY(),charge.getZ());
        h.assertTrue(NativeSpecialSkills.commit(charge,mark,"charge_power")&&charge.isPowered()&&charge.getSwellDir()>0,"charged role commits once in reach");
        charge.discard();mark.discard();
        // Dispatcher: a charged creeper with its prey in reach powers and arms its own native fuse.
        var routed=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(1,1,1));
        var meal=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,1));
        routed.setTarget(meal);routed.setSwellDir(0);
        h.assertTrue(NativeSpecialSkills.execute(routed,meal,"charge_power"),"charged dispatcher commits in reach [enemy="+NativeSkills.enemy(routed,meal)+"]");
        h.assertTrue(routed.isPowered()&&routed.getSwellDir()>0,"execute powers and arms the charged creeper");
        routed.discard();meal.discard();
        // Use interior, explicitly cleared ground and wait one tick for the entity section index.
        NativeTestSupport.dig(h,5,5,2);
        var spider=h.spawnWithNoFreeWill(EntityType.SPIDER,new BlockPos(1,1,3));
        var rider=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(2,1,3));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,3));
        h.runAfterDelay(2,()->{
            spider.setTarget(target);rider.setTarget(null);
            h.assertTrue(!NativeSpecialSkills.mount(spider,target),"no unrelated rider");
            rider.setTarget(target);
            h.assertTrue(NativeSkills.enemy(spider,target),"spider hostile target/LOS");
            h.assertTrue(NativeSkills.enemy(rider,target),"rider hostile target/LOS");
            h.assertTrue(NativeSkills.allied(spider,rider),"same faction");
            h.assertTrue(spider.getSensing().hasLineOfSight(rider),"rider LOS");
            h.assertTrue(NativeSpecialSkills.riderEligible(spider,rider,target),"rider eligibility: distance="+rider.distanceToSqr(spider)+" target="+(rider.getTarget()==target)+" alive="+rider.isAlive()+" baby="+rider.isBaby()+" water="+rider.isInWater()+" passenger="+rider.isPassenger());
            h.assertTrue(NativeSpecialSkills.rider(spider,target)==rider,"candidate in entity index");
            h.assertTrue(NativeSpecialSkills.mount(spider,target)&&rider.getVehicle()==spider,"native riding rejected");
            h.assertTrue(!NativeSpecialSkills.mount(spider,target),"no second mount");
            h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeChargeAndMount");
        });
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeFangsAndArrow(GameTestHelper h){
        var evoker=h.spawnWithNoFreeWill(EntityType.EVOKER,new BlockPos(1,1,2));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,2));
        NativeTestSupport.floor(h,5,5);
        evoker.setTarget(target);
        h.assertTrue(!NativeSpecialSkills.fangs(evoker,target,p->false),"region denied");
        // The evoker's earth role used to fire only a checked three-fang line; it now wards the whole
        // cell with a full ring, so more than the old line spawns and the count is bounded by the ring.
        h.assertTrue(NativeSpecialSkills.fangRing("fang_zone").count()>3&&NativeSpecialSkills.fangRing("fang_zone").radius()>0,"evoker fangs form a full ring beyond the old line");
        // The ring shape used to be a bare factory — one fixed eight-point ring on one inline eight-tick
        // warmup — while the elder's own ring (its pressure cage) already read an authored record. The
        // fang ring now reads its own authored signature, so it is its own shape and not the cage's, and
        // a skill that wards nothing lays no ring. Pure mapping, so the assertions need no world.
        var fangRing=NativeSpecialSkills.fangRing("fang_zone");
        var cage=NativeBossActions.cage("elder_cage");
        h.assertTrue(fangRing.warmup()>0,"the fang ring arms its points on its own authored beat");
        h.assertTrue(fangRing.count()!=cage.points()&&fangRing.radius()!=cage.radius(),"the fang ring is its own shape, not the elder's cage");
        h.assertTrue(NativeSpecialSkills.fangRing("web_zone").count()==0&&NativeSpecialSkills.fangRing("web_zone").radius()==0&&NativeSpecialSkills.fangRing("unknown").count()==0,"a skill that wards nothing lays no ring");
        h.assertTrue(NativeSpecialSkills.fangs(evoker,target,p->true),"native fangs spawned");
        var fangs=h.getLevel().getEntitiesOfClass(EvokerFangs.class,evoker.getBoundingBox().inflate(6));
        // The ring fills every sector that lands on safe ground; a corner cell of the small template
        // floor need not, so the claim is that it warded more than the old three-fang line, bounded
        // by the ring size.
        h.assertTrue(fangs.size()>3&&fangs.size()<=NativeSpecialSkills.fangRing("fang_zone").count(),"the evoker wards a full ring, not a three-fang line: got "+fangs.size());
        fangs.forEach(EvokerFangs::discard);
        var skeleton=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(1,1,1));
        skeleton.setTarget(target);
        new MobState("minecraft:skeleton","tactical",0,1,Optional.empty(),false).write(skeleton.getPersistentData());
        skeleton.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        var arrow=EntityType.ARROW.create(h.getLevel());arrow.setOwner(skeleton);
        h.assertTrue(NativeArrowEffects.hit(arrow,target,CombatBootstrap.ROLES)&&target.hasEffect(MobEffects.WEAKNESS),"tactical arrow");
        h.assertTrue(!NativeArrowEffects.hit(arrow,target,CombatBootstrap.ROLES),"arrow cooldown");
        // The three ranged_control species used to apply their arrow effect for one identical window
        // and cooldown; each now carries its own signature. Pure mapping, so the assertions need no world.
        var hex=NativeArrowEffects.arrowHit("minecraft:skeleton");
        var frost=NativeArrowEffects.arrowHit("minecraft:stray");
        var venom=NativeArrowEffects.arrowHit("minecraft:bogged");
        h.assertTrue(hex!=null&&frost!=null&&venom!=null,"all three ranged species carry an arrow signature");
        h.assertTrue(hex.ticks()!=frost.ticks()&&frost.ticks()!=venom.ticks()&&hex.ticks()!=venom.ticks(),"arrow windows differ per species");
        h.assertTrue(hex.cooldown()!=frost.cooldown()&&frost.cooldown()!=venom.cooldown()&&hex.cooldown()!=venom.cooldown(),"arrow cooldowns differ per species");
        h.assertTrue(hex.effect()!=venom.effect(),"the hex and the venom stay different effects");
        arrow.discard();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeFangsAndArrow");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCreeperRoles(GameTestHelper h){
        // Routing: the three creeper roles must be independent, not one shared movement primitive.
        h.assertTrue(NativeDistinctActions.handles("minecraft:creeper","native_charge"),"charge routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:creeper","native_siege"),"siege routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:creeper","native_ambush"),"ambush routed");
        double chargeRange=NativeDistinctActions.range("native_charge"),siegeRange=NativeDistinctActions.range("native_siege"),ambushRange=NativeDistinctActions.range("native_ambush");
        h.assertTrue(siegeRange>ambushRange&&ambushRange>chargeRange,"each creeper role engages over its own envelope");
        String charge=NativeDistinctActions.creeperMove("native_charge"),siege=NativeDistinctActions.creeperMove("native_siege"),ambush=NativeDistinctActions.creeperMove("native_ambush");
        h.assertTrue(!charge.equals(siege)&&!siege.equals(ambush)&&!charge.equals(ambush),"distinct primitives: "+charge+"/"+siege+"/"+ambush);
        h.assertTrue(!NativeDistinctActions.creeperHoldsFuse("native_charge")&&NativeDistinctActions.creeperHoldsFuse("native_siege")&&NativeDistinctActions.creeperHoldsFuse("native_ambush"),"fuse policy");
        double siegeStandoff=NativeDistinctActions.detonateStandoffSqr("native_siege"),ambushStandoff=NativeDistinctActions.detonateStandoffSqr("native_ambush"),baseStandoff=NativeDistinctActions.detonateStandoffSqr("native_charge");
        h.assertTrue(siegeStandoff!=ambushStandoff,"siege and ambush commit from different standoffs");
        h.assertTrue(siegeStandoff>baseStandoff&&ambushStandoff<baseStandoff,"each holding role leans its own way off the baseline");
        h.assertTrue(NativeDistinctActions.detonateStandoffSqr("unknown")==baseStandoff,"an unknown species keeps the baseline standoff");
        // The three creeper roles all gated their engage on one shared inline squared three-block
        // standoff (`distance>=9`), so each opened from the exact same near gate even though its fuse
        // standoff was already its own. Each role now reads its own authored minimum engage distance.
        // Pure geometry, so no world is needed.
        double chargeEngage=NativeDistinctActions.engageSqr("native_charge"),siegeEngage=NativeDistinctActions.engageSqr("native_siege"),ambushEngage=NativeDistinctActions.engageSqr("native_ambush");
        h.assertTrue(chargeEngage!=siegeEngage&&ambushEngage!=siegeEngage&&chargeEngage!=ambushEngage,"each creeper role opens from its own near gate");
        h.assertTrue(siegeEngage>ambushEngage&&ambushEngage>chargeEngage,"the siege needs the most room and the charge the least");
        h.assertTrue(NativeDistinctActions.engageSqr("unknown")==9.0,"an unknown profile keeps the baseline near gate");
        NativeTestSupport.floor(h,10,7);
        // Geometry: the same creeper/target must yield three different approach destinations.
        var scout=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(6,1,1));
        var mark=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,5));
        var chargeAt=NativeDistinctActions.creeperDestination(scout,mark,"native_charge");
        var siegeAt=NativeDistinctActions.creeperDestination(scout,mark,"native_siege");
        var ambushAt=NativeDistinctActions.creeperDestination(scout,mark,"native_ambush");
        h.assertTrue(chargeAt!=null&&siegeAt!=null&&ambushAt!=null,"role destinations");
        h.assertTrue(chargeAt.distanceToSqr(siegeAt)>1&&siegeAt.distanceToSqr(ambushAt)>1&&chargeAt.distanceToSqr(ambushAt)>1,"approach geometries differ");
        // The creeper's charge and siege used to write their straight run as bare inline `fx*3`/`fx*5` —
        // the exact generic melee baseline (`straightReach` default) — so a creeper charged and breached
        // to the same destination as any generic undead. They now read their own authored lunge. Pure
        // geometry, so no world is needed.
        var lunge=NativeDistinctActions.creeperLunge();
        h.assertTrue(lunge.charge()!=NativeDistinctActions.straightReach("minecraft:zombie","advance"),"the creeper charge leaves the melee baseline");
        h.assertTrue(lunge.siege()!=NativeDistinctActions.straightReach("minecraft:zombie","breach"),"the creeper siege leaves the melee baseline");
        h.assertTrue(lunge.siege()>lunge.charge(),"the siege breaches on a longer run than the charge");
        h.assertTrue(NativeDistinctActions.straightReach("unknown","advance")==NativeDistinctActions.straightReach("minecraft:zombie","advance"),"an unlisted melee species keeps the baseline advance");
        scout.discard();mark.discard();
        // The creeper's ambush flank, the pillager's scout circle and the spider's web-spinner all used
        // to cut in on the identical 2-forward by 3-lateral cell, so three species flanked to the same
        // place. Each now cuts its own wide line. Pure geometry, so no world is needed; it stays a MOVE
        // request and writes no damage or attribute.
        var creeperFlank=NativeDistinctActions.flankLine("minecraft:creeper");
        var pillagerFlank=NativeDistinctActions.flankLine("minecraft:pillager");
        var spiderFlank=NativeDistinctActions.flankLine("minecraft:spider");
        h.assertTrue(creeperFlank.forward()!=pillagerFlank.forward()&&pillagerFlank.forward()!=spiderFlank.forward()&&creeperFlank.forward()!=spiderFlank.forward(),"each flanking species cuts in on its own forward line");
        h.assertTrue(creeperFlank.lateral()!=pillagerFlank.lateral()&&pillagerFlank.lateral()!=spiderFlank.lateral()&&creeperFlank.lateral()!=spiderFlank.lateral(),"each flanking species cuts in on its own lateral line");
        h.assertTrue(NativeDistinctActions.flankLine("unknown").forward()==creeperFlank.forward()&&NativeDistinctActions.flankLine("unknown").lateral()==creeperFlank.lateral(),"an unknown species keeps the baseline flank");
        var flankDelta=new Vec3(0,0,6);
        var scoutLine=NativeDistinctActions.pillagerApproach("flank",flankDelta,1);
        var spinnerLine=NativeDistinctActions.spiderApproach("minecraft:spider","flank",flankDelta,1);
        h.assertTrue(scoutLine!=null&&spinnerLine!=null,"flanking species lines");
        h.assertTrue(scoutLine.distanceToSqr(spinnerLine)>1&&scoutLine.x!=spinnerLine.x&&scoutLine.z!=spinnerLine.z,"the scout and the web-spinner no longer share one flank cell");
        // Behaviour: charge leaves the native fuse untouched; siege and ambush actively hold it. Each
        // fuse starts from an explicit 0 so the policy is verified, not inherited from spawn state.
        var chargeMob=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(1,1,1));
        var chargeTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(1,1,5));
        chargeMob.setTarget(chargeTarget);chargeMob.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(chargeMob,chargeTarget,"native_charge"),"charge executes");
        h.assertTrue(chargeMob.getSwellDir()==0,"charge leaves the native fuse untouched");
        var siegeMob=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(3,1,1));
        var siegeTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,5));
        siegeMob.setTarget(siegeTarget);siegeMob.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(siegeMob,siegeTarget,"native_siege"),"siege executes");
        h.assertTrue(siegeMob.getSwellDir()<0,"siege holds the fuse on approach");
        var ambushMob=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(6,1,1));
        var ambushTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,5));
        ambushMob.setTarget(ambushTarget);ambushMob.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(ambushMob,ambushTarget,"native_ambush"),"ambush executes");
        h.assertTrue(ambushMob.getSwellDir()<0,"ambush holds the fuse on approach");
        // A creeper caught between the two standoffs splits the roles: at three blocks the siege has
        // already released its wider hold, while the ambush still keeps the native fuse down. Each
        // role gets its own creeper so the MOVE route gate is not shared between the two probes.
        var splitSiege=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(8,1,1));
        var splitTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(8,1,4));
        splitSiege.setTarget(splitTarget);splitSiege.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(splitSiege,splitTarget,"native_siege"),"siege executes at the split range");
        h.assertTrue(splitSiege.getSwellDir()==0,"siege has released its wider hold at the split range");
        // Kept off x=8: the ambush flank steps +/-3 chosen by the random UUID hash, and x+3=11 would
        // leave the 10-wide cleared floor, so the probe is placed where both outcomes stay on it.
        var splitAmbush=h.spawnWithNoFreeWill(EntityType.CREEPER,new BlockPos(5,1,3));
        var ambushMark=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(5,1,6));
        splitAmbush.setTarget(ambushMark);splitAmbush.setSwellDir(0);
        h.assertTrue(NativeDistinctActions.execute(splitAmbush,ambushMark,"native_ambush"),"ambush executes at the split range");
        h.assertTrue(splitAmbush.getSwellDir()<0,"ambush still keeps the fuse down at the split range");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCreeperRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeIllusionRoles(GameTestHelper h){
        // The three decoy species must manifest and escape differently, not share one prototype.
        h.assertTrue(NativeDistinctActions.handles("minecraft:enderman","decoy"),"enderman phantom routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:evoker","decoy"),"evoker illusion routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:vex","decoy"),"vex decoy routed");
        String em=NativeDistinctActions.decoyMove("minecraft:enderman"),ev=NativeDistinctActions.decoyMove("minecraft:evoker"),vx=NativeDistinctActions.decoyMove("minecraft:vex");
        h.assertTrue(!em.equals(ev)&&!ev.equals(vx)&&!em.equals(vx),"distinct decoy escapes: "+em+"/"+ev+"/"+vx);
        // The three decoy species all left behind one identical 32-mote POOF; each now leaves its own
        // burst. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeDistinctActions.decoyBurst("minecraft:enderman")>NativeDistinctActions.decoyBurst("minecraft:evoker")&&NativeDistinctActions.decoyBurst("minecraft:evoker")>NativeDistinctActions.decoyBurst("minecraft:vex"),"the enderman vanishes widest and the vex faintest");
        h.assertTrue(NativeDistinctActions.decoyBurst("minecraft:zombie")==32,"an unlisted species keeps the baseline decoy burst");
        // The three decoy species also scattered that POOF over one identical .6 x .5 x .6 envelope at
        // speed .02; each now scatters its own. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeDistinctActions.decoySpread("minecraft:enderman").x()>NativeDistinctActions.decoySpread("minecraft:evoker").x()&&NativeDistinctActions.decoySpread("minecraft:evoker").x()>NativeDistinctActions.decoySpread("minecraft:vex").x(),"the enderman scatters widest and the vex tightest");
        h.assertTrue(NativeDistinctActions.decoySpread("minecraft:enderman").speed()>NativeDistinctActions.decoySpread("minecraft:vex").speed(),"the enderman flings its decoy puff faster than the vex");
        h.assertTrue(NativeDistinctActions.decoySpread("minecraft:zombie").x()==.6&&NativeDistinctActions.decoySpread("minecraft:zombie").speed()==.02&&NativeDistinctActions.decoySpread("minecraft:unknown").x()==.6&&NativeDistinctActions.decoySpread("minecraft:unknown").speed()==.02,"an unlisted species keeps the baseline decoy spread");
        // The three decoy species each leave their own count and envelope, but they all still popped that
        // POOF from the identical .5-of-body band. Each now emits from its own. Pure mapping, so the
        // assertions need no world.
        h.assertTrue(NativeDistinctActions.decoyEmit("minecraft:vex")>NativeDistinctActions.decoyEmit("minecraft:enderman")&&NativeDistinctActions.decoyEmit("minecraft:enderman")>NativeDistinctActions.decoyEmit("minecraft:evoker"),"the small vex pops highest on its frame and the evoker withdraws from mid-chest");
        h.assertTrue(NativeDistinctActions.decoyEmit("minecraft:enderman")!=NativeDistinctActions.decoyEmit("minecraft:vex"),"the enderman and the vex erupt from their own bands");
        h.assertTrue(NativeDistinctActions.decoyEmit("minecraft:zombie")==.5&&NativeDistinctActions.decoyEmit("minecraft:unknown")==.5,"an unlisted species keeps the baseline decoy emit band");
        var eo=NativeIllusions.illusionOffset("minecraft:enderman");var vo=NativeIllusions.illusionOffset("minecraft:evoker");var xo=NativeIllusions.illusionOffset("minecraft:vex");
        h.assertTrue(eo.distanceToSqr(vo)>1&&vo.distanceToSqr(xo)>1&&eo.distanceToSqr(xo)>1,"illusion geometries differ");
        h.assertTrue(NativeIllusions.illusionLifetime("minecraft:enderman")<NativeIllusions.illusionLifetime("minecraft:evoker")&&NativeIllusions.illusionLifetime("minecraft:vex")<NativeIllusions.illusionLifetime("minecraft:evoker"),"illusion lifetimes differ");
        // The two boss illusions (the mutant skeleton's bone phantom and the elder guardian's doubles)
        // used to fall through to the same default silhouette and lifetime as each other. Each now
        // carries its own. Pure mapping, so the assertions need no world.
        h.assertTrue(!NativeIllusions.illusionOffset(NativeBosses.MUTANT_SKELETON).equals(NativeIllusions.illusionOffset(NativeBosses.ELDER)),"the two boss illusions stand apart");
        h.assertTrue(NativeIllusions.illusionLifetime(NativeBosses.ELDER)>NativeIllusions.illusionLifetime(NativeBosses.MUTANT_SKELETON),"the elder sustains its doubles longest");
        // The dissipate burst used to be one fixed 16-mote POOF for every species; it is now a
        // per-species mote count. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeIllusions.poofBurst(NativeBosses.ELDER)>NativeIllusions.poofBurst(NativeBosses.MUTANT_SKELETON)&&NativeIllusions.poofBurst(NativeBosses.MUTANT_SKELETON)>NativeIllusions.poofBurst("minecraft:evoker"),"the elder bursts brightest and the bone phantom next");
        h.assertTrue(NativeIllusions.poofBurst("minecraft:vex")<NativeIllusions.poofBurst("minecraft:enderman"),"the vex fades faintest");
        h.assertTrue(NativeIllusions.poofBurst("minecraft:zombie")==NativeIllusions.poofBurst("minecraft:enderman"),"an unlisted caster keeps the baseline burst");
        // That dissipate burst also threw every species' motes over one identical .4 x .5 x .4 spread
        // at speed .02 from the same chest-high band; each caster now scatters its own envelope. Pure
        // mapping, so the assertions need no world.
        h.assertTrue(NativeIllusions.poofSpread(NativeBosses.ELDER).x()>NativeIllusions.poofSpread(NativeBosses.MUTANT_SKELETON).x()&&NativeIllusions.poofSpread(NativeBosses.MUTANT_SKELETON).x()>NativeIllusions.poofSpread("minecraft:evoker").x()&&NativeIllusions.poofSpread("minecraft:evoker").x()>NativeIllusions.poofSpread("minecraft:enderman").x()&&NativeIllusions.poofSpread("minecraft:enderman").x()>NativeIllusions.poofSpread("minecraft:vex").x(),"each caster scatters its own dissipate envelope");
        h.assertTrue(NativeIllusions.poofSpread(NativeBosses.ELDER).speed()>NativeIllusions.poofSpread("minecraft:vex").speed(),"the elder flings its dissipate motes fastest");
        h.assertTrue(NativeIllusions.poofSpread(NativeBosses.ELDER).height()!=NativeIllusions.poofSpread(NativeBosses.MUTANT_SKELETON).height()&&NativeIllusions.poofSpread(NativeBosses.MUTANT_SKELETON).height()!=NativeIllusions.poofSpread("minecraft:vex").height(),"each caster pops its dissipate motes from its own band");
        h.assertTrue(NativeIllusions.poofSpread("minecraft:zombie").x()==.4&&NativeIllusions.poofSpread("minecraft:zombie").y()==.5&&NativeIllusions.poofSpread("minecraft:zombie").z()==.4&&NativeIllusions.poofSpread("minecraft:zombie").speed()==.02&&NativeIllusions.poofSpread("minecraft:zombie").height()==.5&&NativeIllusions.poofSpread("minecraft:unknown").x()==.4&&NativeIllusions.poofSpread("minecraft:unknown").height()==.5,"an unlisted caster keeps the baseline dissipate envelope");
        // Every caster used to blink exactly one double per flank — `for(int side:new int[]{-1,1})` —
        // so the evoker's fan, the elder's wide throw and the vex's swarm all matched the enderman's
        // lone pair. Each now reads its own authored volley. Pure mapping, so the assertions need no
        // world.
        h.assertTrue(NativeIllusions.volley(NativeBosses.ELDER).perSide()>NativeIllusions.volley("minecraft:evoker").perSide()&&NativeIllusions.volley("minecraft:evoker").perSide()>NativeIllusions.volley("minecraft:enderman").perSide(),"the elder throws the widest volley and the evoker fans past the enderman's lone pair");
        h.assertTrue(NativeIllusions.volley("minecraft:vex").perSide()>NativeIllusions.volley(NativeBosses.MUTANT_SKELETON).perSide(),"the vex swarms wider than the bone phantom's lone double");
        h.assertTrue(NativeIllusions.volley("minecraft:zombie").perSide()==1&&NativeIllusions.volley("minecraft:unknown").perSide()==1,"an unlisted caster keeps the baseline lone double per flank");
        // The enderman's two blink roles used to resolve to one identical prey-relative flank: the
        // 追猎 hunter's teleport_flank and the 幻影 phantom's decoy both blinked 3 blocks straight out.
        // Each now bolts along its own line. Pure mapping, so the assertion needs no world.
        var hunterBlink=NativeSpecialSkills.blink("minecraft:enderman","hunter");
        var phantomBlink=NativeSpecialSkills.blink("minecraft:enderman","phantom");
        h.assertTrue(!hunterBlink.equals(phantomBlink)&&hunterBlink.flank()>phantomBlink.flank(),"the enderman's hunter cuts in wider than the phantom slips out");
        h.assertTrue(NativeSpecialSkills.blink("minecraft:zombie","hunter").equals(NativeSpecialSkills.blink("minecraft:zombie","phantom")),"a non-blinking species keeps the baseline");
        NativeTestSupport.dig(h,7,7,3);NativeTestSupport.floor(h,7,7);
        // Enderman blinks a lone double in on each flank of the prey — still a bounded pair, now read
        // from its own authored volley.
        var ender=h.spawnWithNoFreeWill(EntityType.ENDERMAN,new BlockPos(3,1,3));
        var victim=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,5));
        ender.setTarget(victim);ender.setYRot(0);
        var engine=new NativeIllusions();
        h.assertTrue(engine.createChecked(ender,victim,p->true),"enderman doubles manifest");
        var doubles=h.getLevel().getEntitiesOfClass(Mob.class,ender.getBoundingBox().inflate(6),NativeIllusions::illusion);
        h.assertTrue(!doubles.isEmpty()&&doubles.size()<=2,"bounded enderman doubles");
        engine.clear();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeIllusionRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeAnchorRoles(GameTestHelper h){
        h.assertTrue(NativeDistinctActions.handles("minecraft:shulker","native_anchor"),"shulker anchor routed");
        h.assertTrue(NativeDistinctActions.range("native_anchor")!=NativeDistinctActions.range("native_siege")&&NativeDistinctActions.range("native_anchor")!=NativeDistinctActions.range("native_charge"),"the anchor engages over its own envelope, not a shared one");
        NativeTestSupport.floor(h,9,9);
        var shulker=h.spawnWithNoFreeWill(EntityType.SHULKER,new BlockPos(4,1,2));
        var victim=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(4,1,6));
        shulker.setTarget(victim);
        var cells=NativeDistinctActions.anchorCandidates(shulker,victim);
        h.assertTrue(!cells.isEmpty()&&cells.size()<=32,"bounded anchor candidates");
        // The anchor grid is the shulker's own shape, not a bare inline ring; a species that fields
        // no anchor lays nothing.
        h.assertTrue(NativeDistinctActions.anchor("minecraft:shulker").distances().length==4&&NativeDistinctActions.anchor("minecraft:shulker").rise().length==4,"the shulker carries its own anchor ring and spread");
        h.assertTrue(NativeDistinctActions.anchor("minecraft:shulker").distances().length*NativeDistinctActions.anchor("minecraft:shulker").rise().length*2==cells.size(),"two flanks ringed by the shulker's own shape");
        h.assertTrue(NativeDistinctActions.anchor("minecraft:zombie").distances().length==0&&NativeDistinctActions.anchor("minecraft:skeleton").rise().length==0,"a species that fields no anchor lays nothing");
        h.assertTrue(cells.stream().noneMatch(c->c.equals(victim.blockPosition())),"never anchors onto the prey");
        var before=shulker.blockPosition();
        h.assertTrue(NativeDistinctActions.execute(shulker,victim,"native_anchor"),"anchor relocates");
        h.assertTrue(!shulker.blockPosition().equals(before),"deliberate relocation moved the shulker");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeAnchorRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeMagmaRoles(GameTestHelper h){
        // The cube's two roles must leap differently, not share one prototype.
        h.assertTrue(NativeDistinctActions.handles("minecraft:magma_cube","advance"),"jump routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:magma_cube","flank"),"lava routed");
        var delta=new Vec3(0,0,6);
        var jump=NativeDistinctActions.magmaLeap("advance",delta,1);
        var lava=NativeDistinctActions.magmaLeap("flank",delta,1);
        h.assertTrue(jump!=null&&lava!=null,"leap geometry");
        h.assertTrue(jump.distanceToSqr(lava)>1,"leap geometries differ");
        h.assertTrue(NativeDistinctActions.magmaLeap("advance",Vec3.ZERO,1)==null,"no leap when coincident");
        // The pounce and the lateral lava hop were both bare inline cells; each now reads its own
        // authored line. Pure mapping, so the assertions need no world.
        var line=NativeDistinctActions.magmaLine();
        h.assertTrue(line.pounce()!=line.forward()&&line.forward()!=line.lateral(),"the cube reads its own authored leap cells");
        h.assertTrue(line.pounce()==4&&line.forward()==2&&line.lateral()==4,"the cube keeps its authored leap cells");
        h.assertTrue(NativeDistinctActions.magmaLeap("unknown",delta,1).distanceToSqr(jump)<1E-9,"an unlisted profile falls back to the straight pounce");
        // The pounce and the lateral lava hop also drove their native move request at the identical bare
        // speed, so the straight pounce and the wide flanking hop read the same pace. Each role now reads
        // its own authored hop speed and the fallback keeps the baseline. Pure mapping, no world needed.
        h.assertTrue(NativeDistinctActions.magmaSpeed("advance")>NativeDistinctActions.magmaSpeed("flank"),"the jump pounces faster than the lava hops");
        h.assertTrue(NativeDistinctActions.magmaSpeed("flank")<NativeDistinctActions.magmaSpeed("unknown"),"the lava hop is the calmest");
        h.assertTrue(NativeDistinctActions.magmaSpeed("unknown")==1.0,"an unlisted profile keeps the baseline hop speed");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        var cube=h.spawnWithNoFreeWill(EntityType.MAGMA_CUBE,new BlockPos(7,1,3));
        var mark=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(7,1,12));
        cube.setNoAi(true);cube.setTarget(mark);
        h.runAfterDelay(2,()->{
            var level=h.getLevel();
            // The pounce is gated on the native ground contact; the flag is driven directly so the gate
            // is exercised deterministically rather than relying on headless physics to settle the cube.
            cube.setOnGround(false);
            h.assertTrue(!NativeDistinctActions.eligible(cube,mark,"advance"),"airborne cube is not eligible");
            cube.setOnGround(true);
            h.assertTrue(NativeDistinctActions.eligible(cube,mark,"advance"),"grounded cube is eligible");
            // jump pounces straight at the prey, lava hops to a flanking cell; both are checked hops.
            h.assertTrue(NativeDistinctActions.magmaHop(cube,mark,"advance",level,p->true),"jump pounces");
            h.assertTrue(NativeDistinctActions.magmaHop(cube,mark,"flank",level,p->true),"lava flanks");
            h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeMagmaRoles");
        });
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeRavagerRoles(GameTestHelper h){
        // The ravager's five roles must be independent, not one shared advance.
        h.assertTrue(NativeDistinctActions.handles("minecraft:ravager","advance"),"ram routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:ravager","breach"),"siege routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:ravager","cover"),"war routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:ravager","repel"),"shock routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:ravager","protect"),"guard routed");
        var delta=new Vec3(0,0,6);
        var ram=NativeDistinctActions.ravagerApproach("advance",delta,1);
        var siege=NativeDistinctActions.ravagerApproach("breach",delta,1);
        var war=NativeDistinctActions.ravagerApproach("cover",delta,1);
        var guard=NativeDistinctActions.ravagerApproach("protect",delta,1);
        h.assertTrue(ram!=null&&siege!=null&&war!=null&&guard!=null,"role approaches");
        h.assertTrue(ram.distanceToSqr(siege)>1&&siege.distanceToSqr(war)>1&&war.distanceToSqr(guard)>1&&ram.distanceToSqr(guard)>1,"approach geometries differ");
        h.assertTrue(NativeDistinctActions.ravagerApproach("repel",delta,1)==null,"shock does not advance");
        // The war (cover) and guard (protect) roles used to write bare inline cells while the ram and
        // siege already read the authored straightReach; each now reads its own authored line.
        var cell=NativeDistinctActions.ravagerLine();
        h.assertTrue(cell.lope()!=cell.braceLateral(),"the war lope is not the guard brace");
        h.assertTrue(cell.lope()==1&&cell.brace()==1&&cell.braceLateral()==2,"the ravager keeps its authored war/guard cells");
        var unit=new Vec3(0,0,1);
        h.assertTrue(NativeDistinctActions.ravagerApproach("cover",unit,1).distanceToSqr(new Vec3(0,0,cell.lope()))<1E-9,"the war lope reads its authored cell");
        h.assertTrue(NativeDistinctActions.ravagerApproach("protect",unit,1).distanceToSqr(new Vec3(-cell.braceLateral(),0,cell.brace()))<1E-9,"the guard brace reads its authored cell");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // The ravager is a wide mob; every spawn stays inside the small proven footprint (x<=7) so the
        // large bounding box never lands in a neighbouring structure slot.
        var shock=h.spawnWithNoFreeWill(EntityType.RAVAGER,new BlockPos(2,1,3));
        var prey=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(2,1,7));
        shock.setTarget(prey);
        var ramMob=h.spawnWithNoFreeWill(EntityType.RAVAGER,new BlockPos(4,1,3));
        var ramTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(4,1,8));
        ramMob.setTarget(ramTarget);
        var siegeMob=h.spawnWithNoFreeWill(EntityType.RAVAGER,new BlockPos(6,1,3));
        var siegeTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,9));
        siegeMob.setTarget(siegeTarget);
        // Everything runs in the test's own tick, like the creeper test: batching other structures can
        // rewrite the shared floor during a runAfterDelay window, which made the collision-checked
        // approach flap. Same-tick execution keeps the dig/floor and the request consistent.
        // shock raises the native stunned event; vanilla aiStep then owns the private roar and its
        // native strong knockback. The module writes no damage, knockback or attribute itself.
        h.assertTrue(NativeDistinctActions.execute(shock,prey,"repel"),"shock unleashes the roar");
        h.assertTrue(shock.getStunnedTick()==40,"native roar windup raised");
        h.assertTrue(!NativeDistinctActions.eligible(shock,prey,"repel"),"no second roar while roaring");
        // ram/siege each issue their own approach; each needs a fresh ravager since one offer busies the MOVE goal.
        h.assertTrue(NativeDistinctActions.execute(ramMob,ramTarget,"advance"),"ram charges");
        h.assertTrue(NativeDistinctActions.execute(siegeMob,siegeTarget,"breach"),"siege breaches");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeRavagerRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativePillagerRoles(GameTestHelper h){
        // The pillagers' three mobile roles must be independent, not one shared withdrawal.
        h.assertTrue(NativeDistinctActions.handles("minecraft:pillager","retreat"),"marksman routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:pillager","cover"),"gunner routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:pillager","flank"),"scout routed");
        var delta=new Vec3(0,0,6);
        var marksman=NativeDistinctActions.pillagerApproach("retreat",delta,1);
        var gunner=NativeDistinctActions.pillagerApproach("cover",delta,1);
        var scout=NativeDistinctActions.pillagerApproach("flank",delta,1);
        h.assertTrue(marksman!=null&&gunner!=null&&scout!=null,"role approaches");
        h.assertTrue(marksman.distanceToSqr(gunner)>1&&gunner.distanceToSqr(scout)>1&&marksman.distanceToSqr(scout)>1,"approach geometries differ");
        h.assertTrue(NativeDistinctActions.pillagerApproach("retreat",Vec3.ZERO,1)==null,"no approach when coincident");
        // The crossbowman's withdrawal and cover used to sit on the exact bow baseline cells (4 back /
        // 3 wide), so a pillager and a skeleton broke contact identically even though their flanks were
        // already split. It now reads its own authored line and the bow family keeps its baseline
        // untouched. Pure geometry, so these assertions need no world.
        h.assertTrue(NativeDistinctActions.pillagerLine().back()!=NativeDistinctActions.ranging("minecraft:skeleton").back()&&NativeDistinctActions.pillagerLine().cover()!=NativeDistinctActions.ranging("minecraft:skeleton").cover(),"the crossbowman no longer breaks contact on the bow baseline");
        h.assertTrue(NativeDistinctActions.pillagerLine().back()==5&&NativeDistinctActions.pillagerLine().cover()==4,"the crossbowman keeps its authored retreat cell");
        h.assertTrue(NativeDistinctActions.ranging("unknown").back()==NativeDistinctActions.ranging("minecraft:skeleton").back()&&NativeDistinctActions.ranging("unknown").cover()==NativeDistinctActions.ranging("minecraft:skeleton").cover(),"the bow family keeps its baseline retreat cell");
        h.assertTrue(NativeDistinctActions.pillagerHoldsCharge("retreat")&&NativeDistinctActions.pillagerHoldsCharge("flank"),"marksman/scout hold the charge");
        h.assertTrue(!NativeDistinctActions.pillagerHoldsCharge("cover"),"gunner leaves the charge to vanilla");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // Every spawn stays inside the proven x<=7 footprint so no entity lands in a neighbouring slot.
        var marksmanMob=h.spawnWithNoFreeWill(EntityType.PILLAGER,new BlockPos(3,1,5));
        var marksmanTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,2));
        marksmanMob.setTarget(marksmanTarget);
        var scoutMob=h.spawnWithNoFreeWill(EntityType.PILLAGER,new BlockPos(6,1,5));
        var scoutTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,2));
        scoutMob.setTarget(scoutTarget);
        // Each role issues its own relocation and keeps the native crossbow charge held while it moves;
        // vanilla RangedCrossbowAttackGoal still owns the actual bolt. No projectile is spawned and no
        // damage or attribute is written by this module. Runs in the test's own tick, like the creeper
        // test, so a neighbouring structure cannot rewrite the shared floor mid-check.
        h.assertTrue(NativeDistinctActions.execute(marksmanMob,marksmanTarget,"retreat"),"marksman withdraws");
        h.assertTrue(marksmanMob.isChargingCrossbow(),"native crossbow charge held on the marksman");
        h.assertTrue(NativeDistinctActions.execute(scoutMob,scoutTarget,"flank"),"scout flanks");
        h.assertTrue(scoutMob.isChargingCrossbow(),"native crossbow charge held on the scout");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativePillagerRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeVindicatorRoles(GameTestHelper h){
        // The vindicator's three melee roles must be independent, not one shared advance.
        h.assertTrue(NativeDistinctActions.handles("minecraft:vindicator","advance"),"berserker routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:vindicator","flank"),"executioner routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:vindicator","breach"),"engineer routed");
        var delta=new Vec3(0,0,6);
        var berserker=NativeDistinctActions.vindicatorApproach("advance",delta,1);
        var executioner=NativeDistinctActions.vindicatorApproach("flank",delta,1);
        var engineer=NativeDistinctActions.vindicatorApproach("breach",delta,1);
        h.assertTrue(berserker!=null&&executioner!=null&&engineer!=null,"role approaches");
        h.assertTrue(berserker.distanceToSqr(executioner)>1&&executioner.distanceToSqr(engineer)>1&&berserker.distanceToSqr(engineer)>1,"approach geometries differ");
        h.assertTrue(NativeDistinctActions.vindicatorApproach("advance",Vec3.ZERO,1)==null,"no approach when coincident");
        // The executioner's flank and the zombified piglin's revenge flank used to collapse onto one
        // identical 1-forward by 4-lateral cell, so two different melee species cut to the same place
        // even though each already ran its own MOVE primitive. Each now reads its own authored flank
        // line from the shared table. Pure mapping, so the assertions need no world.
        var executionerCell=NativeDistinctActions.flankLine("minecraft:vindicator");
        var revengeCell=NativeDistinctActions.flankLine("minecraft:zombified_piglin");
        h.assertTrue(executionerCell.forward()!=revengeCell.forward()&&executionerCell.lateral()!=revengeCell.lateral(),"the executioner and the revenge hunter cut in on their own flank cells");
        h.assertTrue(executioner.distanceToSqr(NativeDistinctActions.zombifiedPiglinApproach("flank",delta,1))>1,"the two melee flankers no longer share one flank destination");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // Every spawn stays inside the proven x<=7 footprint so no entity lands in a neighbouring slot.
        var berserkerMob=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(1,1,5));
        var berserkerTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(1,1,2));
        berserkerMob.setTarget(berserkerTarget);
        var engineerMob=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(3,1,5));
        var engineerTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,2));
        engineerMob.setTarget(engineerTarget);
        var executionerMob=h.spawnWithNoFreeWill(EntityType.VINDICATOR,new BlockPos(6,1,5));
        var executionerTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,2));
        executionerMob.setTarget(executionerTarget);
        // Each role issues its own charge along a distinct MOVE primitive; native melee, equipment and
        // attributes stay authoritative and no damage is written by this module. Same-tick execution,
        // like the creeper and pillager tests, keeps the shared floor stable.
        h.assertTrue(NativeDistinctActions.execute(berserkerMob,berserkerTarget,"advance"),"berserker charges");
        h.assertTrue(NativeDistinctActions.execute(engineerMob,engineerTarget,"breach"),"engineer breaches");
        h.assertTrue(NativeDistinctActions.execute(executionerMob,executionerTarget,"flank"),"executioner flanks");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeVindicatorRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeRangedRoles(GameTestHelper h){
        // The skeleton family's ranged roles must break contact independently, not via one shared retreat.
        h.assertTrue(NativeDistinctActions.handles("minecraft:skeleton","retreat"),"skeleton sniper routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:skeleton","cover"),"skeleton suppressor routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:skeleton","flank"),"skeleton skirmisher routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:stray","flank"),"frost skirmisher routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:bogged","retreat"),"bogged sniper routed");
        var delta=new Vec3(0,0,6);
        var sniper=NativeDistinctActions.rangedApproach("minecraft:skeleton","retreat",delta,1);
        var suppressor=NativeDistinctActions.rangedApproach("minecraft:skeleton","cover",delta,1);
        var skirmisher=NativeDistinctActions.rangedApproach("minecraft:skeleton","flank",delta,1);
        var frost=NativeDistinctActions.rangedApproach("minecraft:stray","retreat",delta,1);
        var bogged=NativeDistinctActions.rangedApproach("minecraft:bogged","retreat",delta,1);
        h.assertTrue(sniper!=null&&suppressor!=null&&skirmisher!=null&&frost!=null&&bogged!=null,"role approaches");
        h.assertTrue(sniper.distanceToSqr(suppressor)>1&&suppressor.distanceToSqr(skirmisher)>1&&sniper.distanceToSqr(skirmisher)>1,"role geometries differ");
        h.assertTrue(sniper.distanceToSqr(frost)>1&&frost.distanceToSqr(bogged)>1,"species ranging differs");
        // The cover (suppress) line used to be one identical sidestep for all three species; each now
        // reads its own species bias. Pure mapping, so the assertions need no world.
        var frostCover=NativeDistinctActions.rangedApproach("minecraft:stray","cover",delta,1);
        var boggedCover=NativeDistinctActions.rangedApproach("minecraft:bogged","cover",delta,1);
        h.assertTrue(suppressor.distanceToSqr(frostCover)>1&&frostCover.distanceToSqr(boggedCover)>1&&suppressor.distanceToSqr(boggedCover)>1,"species cover lines differ");
        h.assertTrue(NativeDistinctActions.ranging("minecraft:stray").cover()!=NativeDistinctActions.ranging("minecraft:bogged").cover(),"cover bias is per species");
        h.assertTrue(NativeDistinctActions.rangedApproach("minecraft:skeleton","retreat",Vec3.ZERO,1)==null,"no approach when coincident");
        // The skirmisher's flank lead used to be one identical `fx*2` for all three species while its
        // back/wide/cover already read the per-species signature; it now reads its own authored lead.
        var lead=NativeDistinctActions.ranging("minecraft:stray");
        h.assertTrue(lead.forward()!=NativeDistinctActions.ranging("minecraft:bogged").forward(),"the flank lead is per species");
        h.assertTrue(lead.forward()==2.5&&NativeDistinctActions.ranging("minecraft:bogged").forward()==1.5,"the frost kiter leads further than the bogged");
        var unit=new Vec3(0,0,1);
        h.assertTrue(NativeDistinctActions.rangedApproach("minecraft:stray","flank",unit,1).distanceToSqr(new Vec3(-lead.wide(),0,lead.forward()))<1E-9,"the skirmisher flank reads its authored lead");
        h.assertTrue(NativeDistinctActions.ranging("unknown").forward()==2,"an unlisted species keeps the baseline flank lead");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // Every spawn stays inside the proven x<=7 footprint so no entity lands in a neighbouring slot.
        var sniperMob=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(1,1,5));
        var sniperTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(1,1,8));
        sniperMob.setTarget(sniperTarget);
        var boggedMob=h.spawnWithNoFreeWill(EntityType.BOGGED,new BlockPos(3,1,5));
        var boggedTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,8));
        boggedMob.setTarget(boggedTarget);
        var skirmisherMob=h.spawnWithNoFreeWill(EntityType.STRAY,new BlockPos(6,1,5));
        var skirmisherTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,8));
        skirmisherMob.setTarget(skirmisherTarget);
        // Each role issues its own relocation along a distinct MOVE primitive; the native bow's draw,
        // arrow and damage stay authoritative. Same-tick execution, like the creeper and pillager tests,
        // keeps the shared floor stable.
        h.assertTrue(NativeDistinctActions.execute(sniperMob,sniperTarget,"retreat"),"sniper backpedals");
        h.assertTrue(NativeDistinctActions.execute(boggedMob,boggedTarget,"retreat"),"bogged sniper backpedals");
        h.assertTrue(NativeDistinctActions.execute(skirmisherMob,skirmisherTarget,"flank"),"skirmisher circles wide");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeRangedRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeZombifiedPiglinRoles(GameTestHelper h){
        // The zombified piglin's roles must split its aggression, not share one generic advance.
        h.assertTrue(NativeDistinctActions.handles("minecraft:zombified_piglin","advance"),"blood charge routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:zombified_piglin","flank"),"revenge flank routed");
        var delta=new Vec3(0,0,6);
        var blood=NativeDistinctActions.zombifiedPiglinApproach("advance",delta,1);
        var revenge=NativeDistinctActions.zombifiedPiglinApproach("flank",delta,1);
        h.assertTrue(blood!=null&&revenge!=null,"role approaches");
        h.assertTrue(blood.distanceToSqr(revenge)>1,"approach geometries differ");
        h.assertTrue(NativeDistinctActions.zombifiedPiglinApproach("advance",Vec3.ZERO,1)==null,"no approach when coincident");
        // The revenge hunter's flank now reads its own authored cell rather than the executioner's, and a
        // species outside the melee-flanker family keeps the baseline. Pure mapping, so the assertions
        // need no world.
        h.assertTrue(NativeDistinctActions.flankLine("minecraft:zombified_piglin").forward()!=NativeDistinctActions.flankLine("minecraft:vindicator").forward(),"the revenge hunter owns its own flank cell");
        h.assertTrue(NativeDistinctActions.flankLine("unknown").forward()==NativeDistinctActions.flankLine("minecraft:creeper").forward()&&NativeDistinctActions.flankLine("unknown").lateral()==NativeDistinctActions.flankLine("minecraft:creeper").lateral(),"an unknown species keeps the baseline flank cell");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // Every spawn stays inside the proven x<=7 footprint so no entity lands in a neighbouring slot.
        var bloodMob=h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN,new BlockPos(2,1,5));
        var bloodTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(2,1,2));
        bloodMob.setTarget(bloodTarget);
        var revengeMob=h.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN,new BlockPos(6,1,5));
        var revengeTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,2));
        revengeMob.setTarget(revengeTarget);
        // Each role issues its own charge along a distinct MOVE primitive; native melee, fire immunity
        // and anger stay authoritative and no damage/attribute/anger is written by this module. Same-tick
        // execution, like the creeper and pillager tests, keeps the shared floor stable.
        h.assertTrue(NativeDistinctActions.execute(bloodMob,bloodTarget,"advance"),"blood charges");
        h.assertTrue(NativeDistinctActions.execute(revengeMob,revengeTarget,"flank"),"revenge flanks");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeZombifiedPiglinRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeInfantryRoles(GameTestHelper h){
        // The infantry assault/dust/breach roles must not collapse onto one shared forward step.
        h.assertTrue(NativeDistinctActions.handles("minecraft:zombie","advance"),"assault routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:zombie","breach"),"breach routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:husk","dust_advance"),"dust assault routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:zombie_villager","breach"),"zombie villager breach routed");
        var delta=new Vec3(0,0,6);
        var assault=NativeDistinctActions.infantryApproach("minecraft:zombie","advance",delta,1);
        var villagerPush=NativeDistinctActions.infantryApproach("minecraft:zombie_villager","advance",delta,1);
        var dust=NativeDistinctActions.infantryApproach("minecraft:husk","dust_advance",delta,1);
        var breach=NativeDistinctActions.infantryApproach("minecraft:zombie","breach",delta,1);
        h.assertTrue(assault!=null&&dust!=null&&breach!=null,"role approaches");
        h.assertTrue(assault.distanceToSqr(dust)>1&&dust.distanceToSqr(breach)>1&&assault.distanceToSqr(breach)>1,"role geometries differ");
        // The straight assaults are keyed on species too, so a zombie's and a zombie villager's no
        // longer collapse onto one step, and the melee families each commit their own straight reach
        // rather than one generic `advance`/`breach`. Pure reach math, asserted across the families.
        h.assertTrue(villagerPush!=null&&assault.distanceToSqr(villagerPush)>0.1,"zombie and zombie villager assaults differ");
        var piglin=NativeDistinctActions.zombifiedPiglinApproach("advance",delta,1);
        var berserker=NativeDistinctActions.vindicatorApproach("advance",delta,1);
        var ram=NativeDistinctActions.ravagerApproach("advance",delta,1);
        h.assertTrue(assault!=null&&piglin!=null&&berserker!=null&&ram!=null,"family assault lines");
        h.assertTrue(assault.distanceToSqr(piglin)>0.1&&assault.distanceToSqr(berserker)>0.1&&assault.distanceToSqr(ram)>0.1&&piglin.distanceToSqr(berserker)>0.1&&piglin.distanceToSqr(ram)>0.1&&berserker.distanceToSqr(ram)>0.1,"each melee family charges its own reach");
        h.assertTrue(NativeDistinctActions.straightReach("minecraft:ravager","breach")>NativeDistinctActions.straightReach("minecraft:zombie","breach"),"the ravager siege outruns the infantry breach");
        var huskBreach=NativeDistinctActions.infantryApproach("minecraft:husk","breach",delta,1);
        h.assertTrue(huskBreach!=null&&breach.distanceToSqr(huskBreach)>0.1,"husk and zombie breaches differ");
        h.assertTrue(NativeDistinctActions.infantryApproach("minecraft:zombie","advance",Vec3.ZERO,1)==null,"no approach when coincident");
        // The husk's dust assault and the zombified piglin's soul-hunter used to cut in on the exact
        // same 3-forward by 2-lateral diagonal, so two different species' wide cuts drove to
        // byte-identical destinations even though each already ran its own MOVE primitive. Each now
        // reads its own authored diagonal from one pure mapping. Pure geometry, so the assertions need
        // no world.
        h.assertTrue(NativeDistinctActions.diagonalCut("minecraft:husk").forward()!=NativeDistinctActions.diagonalCut("minecraft:zombified_piglin").forward()&&NativeDistinctActions.diagonalCut("minecraft:husk").lateral()!=NativeDistinctActions.diagonalCut("minecraft:zombified_piglin").lateral(),"the husk's dust assault and the soul-hunter cut their own diagonals");
        h.assertTrue(dust.distanceToSqr(NativeDistinctActions.zombifiedPiglinApproach("hunter_flank",delta,1))>1,"the two wide cuts no longer share one diagonal");
        h.assertTrue(NativeDistinctActions.diagonalCut("minecraft:zombie").forward()==NativeDistinctActions.diagonalCut("minecraft:husk").forward()&&NativeDistinctActions.diagonalCut("unknown").lateral()==NativeDistinctActions.diagonalCut("minecraft:husk").lateral(),"an unlisted species keeps the baseline diagonal");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // Every spawn stays inside the proven x<=7 footprint so no entity lands in a neighbouring slot.
        var assaultMob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,5));
        var assaultTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(2,1,2));
        assaultMob.setTarget(assaultTarget);
        var dustMob=h.spawnWithNoFreeWill(EntityType.HUSK,new BlockPos(6,1,5));
        var dustTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,2));
        dustMob.setTarget(dustTarget);
        // Each role issues its own charge along a distinct MOVE primitive; native melee, equipment and
        // attributes stay authoritative and no damage is written by this module. Same-tick execution,
        // like the creeper and pillager tests, keeps the shared floor stable.
        h.assertTrue(NativeDistinctActions.execute(assaultMob,assaultTarget,"advance"),"assault charges");
        h.assertTrue(NativeDistinctActions.execute(dustMob,dustTarget,"dust_advance"),"husk dust-charges");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeInfantryRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeSpiderRoles(GameTestHelper h){
        // The spider family's hunter flank must not collapse onto one shared lateral step.
        h.assertTrue(NativeDistinctActions.handles("minecraft:spider","flank"),"spider hunter routed");
        h.assertTrue(NativeDistinctActions.handles("minecraft:cave_spider","flank"),"cave spider hunter routed");
        var delta=new Vec3(0,0,6);
        var wide=NativeDistinctActions.spiderApproach("minecraft:spider","flank",delta,1);
        var tight=NativeDistinctActions.spiderApproach("minecraft:cave_spider","flank",delta,1);
        h.assertTrue(wide!=null&&tight!=null,"family approaches");
        h.assertTrue(wide.distanceToSqr(tight)>1,"family geometries differ");
        h.assertTrue(NativeDistinctActions.spiderApproach("minecraft:spider","flank",Vec3.ZERO,1)==null,"no approach when coincident");
        // The cave spider's tight flank used to be a bare inline literal while its sibling read the
        // shared flankLine table; both now read their own authored cell from that one pure mapping.
        h.assertTrue(NativeDistinctActions.flankLine("minecraft:cave_spider").forward()!=NativeDistinctActions.flankLine("minecraft:spider").forward()&&NativeDistinctActions.flankLine("minecraft:cave_spider").lateral()!=NativeDistinctActions.flankLine("minecraft:spider").lateral(),"the cave dweller and the web-spinner own their own flank cells");
        h.assertTrue(NativeDistinctActions.flankLine("minecraft:cave_spider").forward()==3&&NativeDistinctActions.flankLine("minecraft:cave_spider").lateral()==1,"the cave dweller keeps its tight authored cell");
        h.assertTrue(NativeDistinctActions.flankLine("minecraft:zombie").forward()==NativeDistinctActions.flankLine("minecraft:creeper").forward()&&NativeDistinctActions.flankLine("unknown").lateral()==NativeDistinctActions.flankLine("minecraft:creeper").lateral(),"an unlisted species keeps the baseline flank cell");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // Every spawn stays inside the proven x<=7 footprint and the flank stays inside the dug span.
        var spider=h.spawnWithNoFreeWill(EntityType.SPIDER,new BlockPos(6,1,5));
        var spiderTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,2));
        spider.setTarget(spiderTarget);
        var cave=h.spawnWithNoFreeWill(EntityType.CAVE_SPIDER,new BlockPos(3,1,5));
        var caveTarget=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,2));
        cave.setTarget(caveTarget);
        // Each hunter flanks along its own line through the shared flank MOVE primitive; native melee,
        // venom and climbing stay authoritative and no damage is written by this module. Same-tick
        // execution, like the other role tests, keeps the shared floor stable.
        h.assertTrue(NativeDistinctActions.execute(spider,spiderTarget,"flank"),"spider hunter flanks");
        h.assertTrue(NativeDistinctActions.execute(cave,caveTarget,"flank"),"cave spider hunter flanks");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSpiderRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeWitherSkeletonRoles(GameTestHelper h){
        // The soul swordsman's flank must not collapse onto the generic flank step.
        h.assertTrue(NativeDistinctActions.handles("minecraft:wither_skeleton","flank"),"soul swordsman routed");
        h.assertTrue(!NativeDistinctActions.handles("minecraft:wither_skeleton","advance"),"only the flank role is family-owned");
        var delta=new Vec3(0,0,6);
        var soul=NativeDistinctActions.witherSkeletonApproach("flank",delta,1);
        var generic=NativeTactics.vector("flank",delta,1);
        h.assertTrue(soul!=null&&generic!=null,"approach lines");
        h.assertTrue(soul.distanceToSqr(generic)>1,"role line differs from the generic flank");
        h.assertTrue(NativeDistinctActions.witherSkeletonApproach("flank",Vec3.ZERO,1)==null,"no approach when coincident");
        // The soul swordsman now reads its own authored flank cell from the shared table every other
        // melee flanker reads, instead of a bare inline cut.
        var cell=NativeDistinctActions.flankLine("minecraft:wither_skeleton");
        h.assertTrue(cell.forward()!=NativeDistinctActions.flankLine("unknown").forward()||cell.lateral()!=NativeDistinctActions.flankLine("unknown").lateral(),"the soul swordsman no longer cuts on the generic flank baseline");
        h.assertTrue(cell.forward()==3&&cell.lateral()==4,"the soul swordsman keeps its authored flank cell");
        h.assertTrue(NativeDistinctActions.flankLine("unknown").forward()==2&&NativeDistinctActions.flankLine("unknown").lateral()==3,"an unlisted species keeps the baseline flank cell");
        NativeTestSupport.dig(h,15,15,6);NativeTestSupport.floor(h,15,15);
        // The spawn stays inside the proven x<=7 footprint so no entity lands in a neighbouring slot.
        var mob=h.spawnWithNoFreeWill(EntityType.WITHER_SKELETON,new BlockPos(6,1,5));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,2));
        mob.setTarget(target);
        // The soul swordsman cuts in on its own line through the shared flank MOVE primitive; native
        // melee, equipment and attributes stay authoritative and no damage is written by this module.
        h.assertTrue(NativeDistinctActions.execute(mob,target,"flank"),"soul swordsman flanks");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeWitherSkeletonRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeMountRoles(GameTestHelper h){
        // The spider and cave_spider 寄生 roles shared one identical mount grab. Each spider now snares a
        // passenger over its own reach. Pure mapping, so the assertions need no world and no entities.
        var spider=NativeSpecialSkills.mountReach("minecraft:spider");
        var cave=NativeSpecialSkills.mountReach("minecraft:cave_spider");
        h.assertTrue(spider!=null&&cave!=null,"mount reaches");
        h.assertTrue(!spider.equals(cave),"the two spiders mount differently");
        h.assertTrue(spider.radius()>cave.radius()&&spider.reachSqr()>cave.reachSqr(),"the big spider reaches wider than the cave spider");
        h.assertTrue(NativeSpecialSkills.mountReach("minecraft:zombie").radius()>0,"an unknown species still gets a baseline reach");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeMountRoles");
    }
}
