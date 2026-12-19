package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.HashSet;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeTacticalTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeOrders(GameTestHelper h){
        var leader=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        var ally=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(1,1,3));
        var outsider=h.spawnWithNoFreeWill(EntityType.PILLAGER,new BlockPos(3,1,3));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,1));
        new MobState("minecraft:skeleton","suppress",0,2,Optional.empty(),false).write(ally.getPersistentData());
        new MobState("minecraft:pillager","gunner",0,2,Optional.empty(),false).write(outsider.getPersistentData());
        ally.getPersistentData().putBoolean(NativeEquipment.DONE,true);outsider.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        leader.setTarget(target);ally.setTarget(target);outsider.setTarget(target);
        var engine=new NativeSkills();
        h.assertTrue(engine.begin(leader,target,"rally",0),"rally cast");engine.tick(20);
        h.assertTrue(NativeTactics.ordered(ally,target)&&!NativeTactics.ordered(outsider,target),"same faction only");
        h.assertTrue(NativeTactics.hasAssaultPartner(ally,target),"order permits cover");
        // The `cover` role used to search one fixed 12-block net for its assault partner for every
        // species. Each now reads its own reach: the ravager watches furthest, the crawlers tuck in
        // closest. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeTactics.partnerReach("minecraft:ravager")>NativeTactics.partnerReach("minecraft:spider"),"the beast watches furthest for its cover partner, the crawler closest");
        h.assertTrue(NativeTactics.partnerReach("minecraft:hoglin")>NativeTactics.partnerReach("minecraft:vindicator"),"the hulking hoglin scans wider than the vindicator");
        h.assertTrue(NativeTactics.partnerReach("minecraft:husk")<NativeTactics.partnerReach("minecraft:pillager"),"the husk keeps a tighter cover search than the pillager");
        h.assertTrue(NativeTactics.partnerReach("minecraft:zombie")==12&&NativeTactics.partnerReach("minecraft:unknown")==12,"an unlisted species keeps the baseline cover reach");
        ally.setTarget(null);ally.getPersistentData().remove(NativeTactics.ORDER_UNTIL);
        leader.getPersistentData().remove(NativeSkills.NEXT);
        h.assertTrue(engine.begin(leader,target,"mark",30),"mark cast");engine.tick(50);
        h.assertTrue(ally.getTarget()==null&&!NativeTactics.ordered(ally,target),"orders do not create aggro");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeOrders");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeManeuver(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(0,1,2));
        var target=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(4,1,2));
        NativeTestSupport.floor(h,5,5);
        h.assertTrue(NativeTactics.vector("advance",new Vec3(4,0,0),1).x>0&&NativeTactics.vector("retreat",new Vec3(4,0,0),1).x<0,"opposite movement");
        h.assertTrue(NativeTactics.vector("flank",new Vec3(4,0,0),1).z>0,"flank vector");
        // The land maneuver used to hand every moving species the identical line. Each now shapes its
        // own: the charging ravager steps furthest forward and narrowest, the skeleton kiter holds back
        // and flares widest. Pure geometry, so the assertions need no world and no entities.
        var delta=new Vec3(0,0,6);
        var ravager=NativeTactics.vector("minecraft:ravager","advance",delta,1);
        var skeleton=NativeTactics.vector("minecraft:skeleton","advance",delta,1);
        var spiderFlank=NativeTactics.vector("minecraft:spider","flank",delta,1);
        var ravagerFlank=NativeTactics.vector("minecraft:ravager","flank",delta,1);
        h.assertTrue(ravager!=null&&skeleton!=null&&spiderFlank!=null&&ravagerFlank!=null,"species lines");
        h.assertTrue(ravager.distanceToSqr(skeleton)>1,"the ravager advances further than the skeleton kiter");
        h.assertTrue(spiderFlank.z-spiderFlank.x>ravagerFlank.z-ravagerFlank.x,"the spider flanks wider than the ravager");
        h.assertTrue(NativeTactics.line("minecraft:skeleton","flank").lateral()!=NativeTactics.line("minecraft:ravager","flank").lateral(),"the flank flare is per species");
        // Every moving profile used to share the identical hard-coded base geometry. Each profile now
        // reads its own. Pure geometry, so the assertions need no world and no entities.
        h.assertTrue(NativeTactics.base("retreat").forward()<0&&NativeTactics.base("advance").forward()>0,"the retreat backs straight off while the advance steps in");
        h.assertTrue(NativeTactics.base("flank").lateral()>NativeTactics.base("hunter_flank").lateral(),"the flank flares wider than the hunter's drive");
        h.assertTrue(NativeTactics.base("ambush_flank").forward()!=NativeTactics.base("hunter_flank").forward(),"the ambush and the hunter keep their own forward base");
        h.assertTrue(NativeTactics.base("ambush_flank").lateral()>NativeTactics.base("flank").lateral(),"the ambush circles widest");
        h.assertTrue(NativeTactics.base("advance").forward()==3&&NativeTactics.base("advance").lateral()==0,"the advance keeps the forward baseline");
        h.assertTrue(NativeTactics.base("unknown").forward()==3&&NativeTactics.base("unknown").lateral()==0,"an unlisted profile keeps the baseline");
        h.assertTrue(NativeTactics.vector("advance",delta,1).equals(NativeTactics.vector("minecraft:zombie","advance",delta,1)),"a species without its own line keeps the base seat");
        h.assertTrue(NativeTactics.vector("minecraft:ravager","advance",Vec3.ZERO,1)==null,"no line when coincident");
        // Every moving species used to offer its maneuver over one identical 30-tick window. Each now
        // commits its own. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeTactics.hold("minecraft:ravager")>NativeTactics.hold("minecraft:spider"),"the heavy ram commits to its maneuver longer than the skitter");
        h.assertTrue(NativeTactics.hold("minecraft:creeper")>NativeTactics.hold("minecraft:vindicator"),"the creeper holds its run longer than the swordsman");
        h.assertTrue(NativeTactics.hold("minecraft:spider")<NativeTactics.hold("minecraft:zombie"),"the crawler's maneuver flickers in briefer than the baseline");
        h.assertTrue(NativeTactics.hold("minecraft:zombie")==30&&NativeTactics.hold("minecraft:unknown")==30,"the basic undead and an unknown species keep the baseline window");
        // The land maneuver used to consider itself arrived only within one shared squared block of its
        // destination for every species. Each now releases over its own arrival. Pure mapping, so the
        // assertions need no world and no entities.
        h.assertTrue(NativeTactics.arrive("minecraft:ravager")>NativeTactics.arrive("minecraft:zombie"),"the broad beast settles from wider out than the baseline");
        h.assertTrue(NativeTactics.arrive("minecraft:spider")<NativeTactics.arrive("minecraft:zombie"),"the skitterer presses right onto the point, ahead of the baseline");
        h.assertTrue(NativeTactics.arrive("minecraft:ravager")>NativeTactics.arrive("minecraft:creeper"),"the broad beast releases its ram wider out than the creeper's charge");
        h.assertTrue(NativeTactics.arrive("minecraft:zombie")==1.0&&NativeTactics.arrive("minecraft:unknown")==1.0,"a species without its own arrival keeps the baseline");
        // Every moving species used to drive its maneuver at one identical navigation-speed factor — a
        // bare inline `1` at the MOVE Goal's `moveTo` — even though each already carries its own line,
        // hold and arrival. Each now drives its own. Pure mapping, so the assertions need no world and
        // no entities.
        h.assertTrue(NativeTactics.moveSpeed("minecraft:ravager")>NativeTactics.moveSpeed("minecraft:skeleton"),"the heavy ram drives its charge harder than the measured kiter");
        h.assertTrue(NativeTactics.moveSpeed("minecraft:spider")>NativeTactics.moveSpeed("minecraft:zombie"),"the skittering flanker flickers faster than the baseline");
        h.assertTrue(NativeTactics.moveSpeed("minecraft:skeleton")<NativeTactics.moveSpeed("minecraft:zombie"),"the ranged family holds a slower measured pace than the baseline");
        h.assertTrue(NativeTactics.moveSpeed("minecraft:spider")!=NativeTactics.moveSpeed("minecraft:ravager"),"the skitter and the ram drive their own speeds");
        h.assertTrue(NativeTactics.moveSpeed("minecraft:zombie")==1.0&&NativeTactics.moveSpeed("minecraft:unknown")==1.0,"the plain zombie and an unknown species keep the baseline drive");
        mob.setTarget(target);
        h.assertTrue(!NativeTactics.requestChecked(mob,target,"advance",p->false),"region denial");
        h.assertTrue(NativeTactics.requestChecked(mob,target,"advance",p->true),"safe move request");
        h.assertTrue(!NativeTactics.requestChecked(mob,target,"advance",p->true),"no duplicate active request");
        var goal=mob.goalSelector.getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof NativeTactics.Maneuver).map(g->(NativeTactics.Maneuver)g).findFirst().orElseThrow();
        h.assertTrue(goal.canUse(),"MOVE goal can execute");
        mob.setTarget(null);h.assertTrue(!goal.canUse(),"target loss cancels");
        goal.stop();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeManeuver");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCommandRoles(GameTestHelper h){
        // rally/mark/chain_signal used to share one order shape (mark and chain_signal were byte-
        // identical). Each now carries its own order signature. Pure mapping, so the assertions need
        // no world and no entities.
        var rally=NativeTactics.commandOrder("rally");
        var mark=NativeTactics.commandOrder("mark");
        var chain=NativeTactics.commandOrder("chain_signal");
        h.assertTrue(rally!=null&&mark!=null&&chain!=null,"order signatures");
        h.assertTrue(!rally.equals(mark)&&!mark.equals(chain)&&!rally.equals(chain),"pairwise distinct orders");
        h.assertTrue(rally.radius()>mark.radius()&&mark.radius()>chain.radius(),"rally gathers widest, chain_signal tightest");
        h.assertTrue(chain.ticks()>mark.ticks()&&mark.ticks()>rally.ticks(),"chain_signal holds longest, rally shortest");
        h.assertTrue(NativeTactics.commandOrder("flank")==null,"a movement profile is not a command");
        // The three command profiles also ordered one identical eight-ally muster cap. Each now caps
        // its own. Pure mapping, so the assertions need no world and no entities.
        h.assertTrue(NativeTactics.commandMax("rally")>NativeTactics.commandMax("mark"),"rally musters more squadmates than the focused mark");
        h.assertTrue(NativeTactics.commandMax("chain_signal")<NativeTactics.commandMax("mark"),"the tight chain signal calls fewer than the focused mark");
        h.assertTrue(NativeTactics.commandMax("mark")==8&&NativeTactics.commandMax("advance")==8,"the focused mark and any unknown command keep the baseline muster cap");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCommandRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeCaptainRoles(GameTestHelper h){
        // Every captain species used to issue the identical rally order. Each now gathers its squad
        // over its own radius and window. Pure mapping, so the assertions need no world and no
        // entities.
        String[] captains={"minecraft:zombie","minecraft:husk","minecraft:drowned","minecraft:zombie_villager","minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:spider","minecraft:cave_spider","minecraft:witch","minecraft:pillager","minecraft:evoker","minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:blaze","minecraft:hoglin","minecraft:zoglin","minecraft:zombified_piglin","minecraft:guardian","minecraft:shulker","minecraft:breeze"};
        var orders=new HashSet<NativeTactics.Order>();
        for(String s:captains){
            var o=NativeTactics.order(s,"rally");
            h.assertTrue(o!=null,"rally order "+s);
            orders.add(o);
        }
        h.assertTrue(orders.size()==captains.length,"every captain rallies with its own order");
        h.assertTrue(NativeTactics.order("minecraft:zombie","mark").equals(NativeTactics.commandOrder("mark")),"mark keeps its base order");
        h.assertTrue(NativeTactics.order("minecraft:unknown","rally")!=null,"unknown captain falls back to the base rally");
        // Every captain used to fly its banner standard at the identical stance — one shared back
        // offset and one shared height. Each species now plants its own. Pure mapping, so the
        // assertions need no world and no entities; only the display entity's pose is moved.
        var stances=new HashSet<NativeBanners.Stance>();
        for(String s:captains)stances.add(NativeBanners.stance(s));
        h.assertTrue(stances.size()==captains.length,"every captain flies its own standard stance");
        h.assertTrue(NativeBanners.stance("minecraft:hoglin").height()>NativeBanners.stance("minecraft:spider").height(),"the beast sets a taller standard than the crawler");
        h.assertTrue(NativeBanners.stance("minecraft:hoglin").back()>NativeBanners.stance("minecraft:zombie").back(),"the beast sets its standard further back");
        h.assertTrue(NativeBanners.stance("minecraft:unknown").equals(NativeBanners.stance("minecraft:zombie")),"an unknown species keeps the baseline stance");
        // Every captain used to open its standard with the identical item-display settings — one
        // shared teleport glide and one shared view range — so a hoglin's banner and a spider's read
        // the same to nearby players. Each species now flies its own display signature. Pure mapping,
        // so the assertions need no world and no entities; only the display entity's NBT is written.
        var displays=new HashSet<NativeBanners.DisplaySpec>();
        for(String s:captains)displays.add(NativeBanners.display(s));
        h.assertTrue(displays.size()==captains.length,"every captain flies its own standard display");
        h.assertTrue(NativeBanners.display("minecraft:hoglin").glide()>NativeBanners.display("minecraft:spider").glide(),"the beast glides its standard in slower than the crawler");
        h.assertTrue(NativeBanners.display("minecraft:hoglin").view()>NativeBanners.display("minecraft:zombie").view(),"the beast keeps its standard in view further than the baseline");
        h.assertTrue(NativeBanners.display("minecraft:spider").view()<NativeBanners.display("minecraft:zombie").view(),"the crawler culls its standard sooner than the baseline");
        h.assertTrue(NativeBanners.display("minecraft:unknown").equals(NativeBanners.display("minecraft:zombie")),"an unknown species keeps the baseline display");
        // Every captain used to open its standard on one identical twenty-tick poll (a shared
        // `floorMod(tick,20)` gate), so a hoglin's banner and a spider's were first raised on the
        // exact same beat. Each species now opens its own on its own cadence. Pure mapping, so the
        // assertions need no world and no entities; only the display entity's creation poll moves.
        h.assertTrue(NativeBanners.raiseEvery("minecraft:hoglin")>NativeBanners.raiseEvery("minecraft:zombie"),"the beast raises its standard slower than the baseline");
        h.assertTrue(NativeBanners.raiseEvery("minecraft:spider")<NativeBanners.raiseEvery("minecraft:zombie"),"the crawler snaps its standard up sooner than the baseline");
        h.assertTrue(NativeBanners.raiseEvery("minecraft:hoglin")!=NativeBanners.raiseEvery("minecraft:guardian")&&NativeBanners.raiseEvery("minecraft:guardian")!=NativeBanners.raiseEvery("minecraft:zombie"),"the raise beat is per species");
        h.assertTrue(NativeBanners.raiseEvery("minecraft:zombie")==20&&NativeBanners.raiseEvery("minecraft:unknown")==20,"a captain without its own beat keeps the baseline");
        // Every captain also re-posed its raised standard on one identical five-tick poll (a shared
        // `tick%5` gate). Each species now follows its own beat. Pure mapping, so the assertions need
        // no world and no entities; only the display entity's pose poll moves.
        h.assertTrue(NativeBanners.followEvery("minecraft:hoglin")>NativeBanners.followEvery("minecraft:zombie"),"the beast re-poses its standard slower than the baseline");
        h.assertTrue(NativeBanners.followEvery("minecraft:spider")<NativeBanners.followEvery("minecraft:zombie"),"the crawler re-poses its standard sooner than the baseline");
        h.assertTrue(NativeBanners.followEvery("minecraft:hoglin")!=NativeBanners.followEvery("minecraft:guardian")&&NativeBanners.followEvery("minecraft:guardian")!=NativeBanners.followEvery("minecraft:zombie"),"the follow beat is per species");
        h.assertTrue(NativeBanners.followEvery("minecraft:zombie")==5&&NativeBanners.followEvery("minecraft:unknown")==5,"a captain without its own beat keeps the baseline follow");
        // Every captain used to foot its standard on the identical base — one shared minimum standoff
        // and one shared share of its own width. Each species now plants its own anchor. Pure mapping,
        // so the assertions need no world and no entities; only the display entity's pose offset moves.
        var anchors=new HashSet<NativeBanners.Anchor>();
        for(String s:captains)anchors.add(NativeBanners.anchor(s));
        h.assertTrue(anchors.size()==captains.length,"every captain plants its own standard anchor");
        h.assertTrue(NativeBanners.anchor("minecraft:hoglin").min()>NativeBanners.anchor("minecraft:zombie").min(),"the beast foots its standard off a wider base than the baseline");
        h.assertTrue(NativeBanners.anchor("minecraft:spider").min()<NativeBanners.anchor("minecraft:zombie").min(),"the crawler tucks its standard in tighter than the baseline");
        h.assertTrue(NativeBanners.anchor("minecraft:hoglin").scale()>NativeBanners.anchor("minecraft:spider").scale(),"the beast scales its standoff with its bulk more than the crawler");
        h.assertTrue(NativeBanners.anchor("minecraft:unknown").equals(NativeBanners.anchor("minecraft:zombie")),"an unknown species keeps the baseline anchor");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeCaptainRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeMarkRoles(GameTestHelper h){
        // The three `mark` (聚焦标记) bearers (skeleton/pillager/shulker) used to issue one identical
        // focus order (12 blocks / 100t). Each now pins its own. Pure mapping, so the assertions need
        // no world and no entities.
        String[] markers={"minecraft:skeleton","minecraft:pillager","minecraft:shulker"};
        var orders=new HashSet<NativeTactics.Order>();
        for(String s:markers){
            var o=NativeTactics.order(s,"mark");
            h.assertTrue(o!=null,"mark order "+s);
            orders.add(o);
        }
        h.assertTrue(orders.size()==markers.length,"every marker pins its own order");
        h.assertTrue(NativeTactics.order("minecraft:zombie","mark").equals(NativeTactics.commandOrder("mark")),"a non-marker keeps the base mark");
        h.assertTrue(NativeTactics.order("minecraft:skeleton","chain_signal").equals(NativeTactics.commandOrder("chain_signal")),"mark handling leaves chain_signal alone");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeMarkRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeBrainFamilies(GameTestHelper h){
        // The brain-driven nether species (piglin, piglin_brute, hoglin, zoglin, breeze) must no longer
        // share one generic vector: each charges, flanks and covers along its own line. Pure geometry,
        // so the assertions need no world and no entities; the WALK_TARGET memory, native melee and
        // anger stay authoritative.
        var delta=new Vec3(0,0,6);
        var piglinAdvance=NativeBrainTactics.brainApproach("minecraft:piglin","advance",delta,1);
        var bruteAdvance=NativeBrainTactics.brainApproach("minecraft:piglin_brute","advance",delta,1);
        var hoglinAdvance=NativeBrainTactics.brainApproach("minecraft:hoglin","advance",delta,1);
        var zoglinAdvance=NativeBrainTactics.brainApproach("minecraft:zoglin","advance",delta,1);
        var breezeAdvance=NativeBrainTactics.brainApproach("minecraft:breeze","advance",delta,1);
        h.assertTrue(piglinAdvance!=null&&bruteAdvance!=null&&hoglinAdvance!=null&&zoglinAdvance!=null&&breezeAdvance!=null,"advance lines");
        h.assertTrue(piglinAdvance.distanceToSqr(bruteAdvance)>1&&bruteAdvance.distanceToSqr(hoglinAdvance)>1&&hoglinAdvance.distanceToSqr(zoglinAdvance)>1&&zoglinAdvance.distanceToSqr(breezeAdvance)>1,"advance differs by species");
        var bruteBreach=NativeBrainTactics.brainApproach("minecraft:piglin_brute","breach",delta,1);
        h.assertTrue(bruteBreach!=null&&bruteAdvance.distanceToSqr(bruteBreach)>1,"brute breach outpacing its advance");
        var piglinFlank=NativeBrainTactics.brainApproach("minecraft:piglin","flank",delta,1);
        var hoglinFlank=NativeBrainTactics.brainApproach("minecraft:hoglin","flank",delta,1);
        var zoglinFlank=NativeBrainTactics.brainApproach("minecraft:zoglin","flank",delta,1);
        h.assertTrue(piglinFlank!=null&&hoglinFlank!=null&&zoglinFlank!=null,"flank lines");
        h.assertTrue(piglinFlank.distanceToSqr(hoglinFlank)>1&&hoglinFlank.distanceToSqr(zoglinFlank)>1&&piglinFlank.distanceToSqr(zoglinFlank)>1,"flank differs by species");
        h.assertTrue(piglinAdvance.distanceToSqr(piglinFlank)>1&&hoglinAdvance.distanceToSqr(hoglinFlank)>1,"advance and flank split");
        var piglinCover=NativeBrainTactics.brainApproach("minecraft:piglin","cover",delta,1);
        var zoglinCover=NativeBrainTactics.brainApproach("minecraft:zoglin","cover",delta,1);
        h.assertTrue(piglinCover!=null&&zoglinCover!=null&&piglinCover.distanceToSqr(zoglinCover)>1,"cover differs by species");
        h.assertTrue(NativeBrainTactics.brainApproach("minecraft:hoglin","advance",Vec3.ZERO,1)==null,"no line when coincident");
        // The three flanking brain profiles used to lead onto their cell by bare inline literals — the
        // rage `flank`, the ambush and the hunter — so every brain-driven species drove forward by the
        // identical anonymous amount even though each already carried its own `brainReach` for the
        // lateral. Each profile now reads its own authored lead from one pure mapping. Pure, so the
        // assertions need no world.
        h.assertTrue(NativeBrainTactics.lead("ambush_flank").forward()!=NativeBrainTactics.lead("hunter_flank").forward(),"the flank leads differ by profile");
        h.assertTrue(NativeBrainTactics.lead("flank").forward()==2&&NativeBrainTactics.lead("hunter_flank").forward()==3,"each flank keeps its authored lead");
        h.assertTrue(NativeBrainTactics.brainApproach("minecraft:piglin","ambush_flank",delta,1).distanceToSqr(new Vec3(-(NativeBrainTactics.brainReach("minecraft:piglin")+NativeBrainTactics.margin("ambush_flank").push()),0,NativeBrainTactics.lead("ambush_flank").forward()))<1E-9,"the ambush peels off on its own lead");
        h.assertTrue(NativeBrainTactics.brainApproach("minecraft:zoglin","hunter_flank",delta,1).distanceToSqr(new Vec3(-Math.max(1,NativeBrainTactics.brainReach("minecraft:zoglin")-NativeBrainTactics.margin("hunter_flank").pull()),0,NativeBrainTactics.lead("hunter_flank").forward()))<1E-9,"the hunter drives forward on its own lead");
        h.assertTrue(NativeBrainTactics.lead("unknown").forward()==2,"an unlisted profile keeps the baseline lead");
        // The decoy and the hunter both pulled their line in by one anonymous step, and the ambush and
        // the breach both widened by another. Each now reads its own authored margin. Pure, so the
        // assertions need no world.
        h.assertTrue(NativeBrainTactics.margin("decoy").pull()>NativeBrainTactics.margin("hunter_flank").pull(),"the decoy withdraws farther than the hunter");
        h.assertTrue(NativeBrainTactics.margin("ambush_flank").push()>NativeBrainTactics.margin("breach").push(),"the ambush circles wider than the breach drives");
        h.assertTrue(NativeBrainTactics.margin("decoy").pull()!=NativeBrainTactics.margin("hunter_flank").pull()&&NativeBrainTactics.margin("ambush_flank").push()!=NativeBrainTactics.margin("breach").push(),"the peeling margins are per profile");
        h.assertTrue(NativeBrainTactics.margin("unknown").pull()==1.0&&NativeBrainTactics.margin("unknown").push()==0,"an unlisted profile keeps the baseline pull-in");
        // The brain adapter issues a native WALK_TARGET two ways — a formation fallback that parks a
        // squad member on the captain's slot, and a taught maneuver that repositions it toward the prey
        // — and both wrote the order's expiry window as a bare literal. Each now reads its own window
        // from one pure mapping. Pure, so the assertions need no world.
        h.assertTrue(NativeBrainTactics.order("formation").expiry()!=NativeBrainTactics.order("maneuver").expiry(),"the two walk orders live for different windows");
        h.assertTrue(NativeBrainTactics.order("formation").expiry()>NativeBrainTactics.order("maneuver").expiry(),"a steady formation holds its slot longer than a quick maneuver");
        h.assertTrue(NativeBrainTactics.order("formation").expiry()==40&&NativeBrainTactics.order("maneuver").expiry()==20,"each walk order keeps its authored window");
        h.assertTrue(NativeBrainTactics.order("unknown").expiry()==NativeBrainTactics.order("maneuver").expiry(),"an unknown walk order falls back to the brief baseline");
        // The two walk orders also wrote their close-enough arrival band — the third walk-target
        // argument — as a bare literal. Each now reads its own band. Pure, so the assertions need no
        // world.
        h.assertTrue(NativeBrainTactics.order("formation").closeEnough()!=NativeBrainTactics.order("maneuver").closeEnough(),"the two walk orders arrive on different bands");
        h.assertTrue(NativeBrainTactics.order("formation").closeEnough()>NativeBrainTactics.order("maneuver").closeEnough(),"a steady formation counts a wider arrival band than a quick maneuver");
        h.assertTrue(NativeBrainTactics.order("formation").closeEnough()==2&&NativeBrainTactics.order("maneuver").closeEnough()==1,"each walk order keeps its authored arrival band");
        h.assertTrue(NativeBrainTactics.order("unknown").closeEnough()==NativeBrainTactics.order("maneuver").closeEnough(),"an unknown walk order falls back to the brief baseline band");
        // The formation fallback used to consider a member parked on its captain's slot within one
        // shared bare nine squared blocks for every species; it is now a per-species park band. Pure,
        // so the assertions need no world.
        h.assertTrue(NativeBrainTactics.park("minecraft:zoglin")>NativeBrainTactics.park("minecraft:hoglin")&&NativeBrainTactics.park("minecraft:hoglin")>NativeBrainTactics.park("minecraft:piglin"),"the bulkier beasts park from wider out than the baseline");
        h.assertTrue(NativeBrainTactics.park("minecraft:breeze")<NativeBrainTactics.park("minecraft:piglin"),"the breeze tucks in tightest");
        h.assertTrue(NativeBrainTactics.park("minecraft:piglin")==9.0,"the baseline species keeps the baseline park band");
        h.assertTrue(NativeBrainTactics.park("minecraft:zombie")==9.0,"a species outside the families keeps the baseline park band");
        // The formation fallback used to be re-checked for every brain-driven species on one shared
        // bare forty-tick beat; it is now a per-species cadence. Pure, so the assertions need no world.
        h.assertTrue(NativeBrainTactics.formationEvery("minecraft:zoglin")>NativeBrainTactics.formationEvery("minecraft:hoglin")&&NativeBrainTactics.formationEvery("minecraft:hoglin")>NativeBrainTactics.formationEvery("minecraft:piglin"),"the bulkier beasts re-form their escort slower than the baseline");
        h.assertTrue(NativeBrainTactics.formationEvery("minecraft:breeze")<NativeBrainTactics.formationEvery("minecraft:piglin"),"the breeze snaps its escort back soonest");
        h.assertTrue(NativeBrainTactics.formationEvery("minecraft:piglin_brute")!=NativeBrainTactics.formationEvery("minecraft:hoglin")&&NativeBrainTactics.formationEvery("minecraft:hoglin")!=NativeBrainTactics.formationEvery("minecraft:zoglin"),"the formation beat is per species");
        h.assertTrue(NativeBrainTactics.formationEvery("minecraft:piglin")==40&&NativeBrainTactics.formationEvery("minecraft:zombie")==40,"the baseline species and one outside the families keep the baseline beat");
        // Both native WALK_TARGET writes used one shared bare `1.0f` speed for every species; each now
        // walks at its own authored pace. Pure, so the assertions need no world.
        h.assertTrue(NativeBrainTactics.brainSpeed("minecraft:zoglin")>NativeBrainTactics.brainSpeed("minecraft:hoglin")&&NativeBrainTactics.brainSpeed("minecraft:hoglin")>NativeBrainTactics.brainSpeed("minecraft:piglin"),"the bulkier beasts stride quicker than the baseline");
        h.assertTrue(NativeBrainTactics.brainSpeed("minecraft:breeze")>NativeBrainTactics.brainSpeed("minecraft:piglin"),"the quick gust dashes fastest");
        h.assertTrue(NativeBrainTactics.brainSpeed("minecraft:piglin_brute")<NativeBrainTactics.brainSpeed("minecraft:piglin"),"the heavy brute strides slower than the baseline");
        h.assertTrue(NativeBrainTactics.brainSpeed("minecraft:piglin")==1.0f&&NativeBrainTactics.brainSpeed("minecraft:zombie")==1.0f,"the baseline species and one outside the families keep the baseline pace");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeBrainFamilies");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeDuplicateFlankRoles(GameTestHelper h){
        // hoglin (rage/ambush), zoglin (rage/hunter) and zombified_piglin (revenge/hunter) each field
        // two flank roles that used to share one identical line because both carried the bare `flank`
        // profile. The ambush/hunter role now carries its own profile and peels off on its own geometry
        // while the other flank keeps the base line. Pure, so no world or entity is needed; the
        // WALK_TARGET memory/MOVE goal and the native melee/anger stay authoritative.
        var delta=new Vec3(0,0,6);
        var hoglinRage=NativeBrainTactics.brainApproach("minecraft:hoglin","flank",delta,1);
        var hoglinAmbush=NativeBrainTactics.brainApproach("minecraft:hoglin","ambush_flank",delta,1);
        h.assertTrue(hoglinRage!=null&&hoglinAmbush!=null&&hoglinRage.distanceToSqr(hoglinAmbush)>1,"hoglin rage and ambush split");
        var zoglinRage=NativeBrainTactics.brainApproach("minecraft:zoglin","flank",delta,1);
        var zoglinHunter=NativeBrainTactics.brainApproach("minecraft:zoglin","hunter_flank",delta,1);
        h.assertTrue(zoglinRage!=null&&zoglinHunter!=null&&zoglinRage.distanceToSqr(zoglinHunter)>1,"zoglin rage and hunter split");
        var revenge=NativeDistinctActions.zombifiedPiglinApproach("flank",delta,1);
        var hunter=NativeDistinctActions.zombifiedPiglinApproach("hunter_flank",delta,1);
        h.assertTrue(revenge!=null&&hunter!=null&&revenge.distanceToSqr(hunter)>1,"zombified piglin revenge and hunter split");
        h.assertTrue(NativeTactics.movement("ambush_flank")&&NativeTactics.movement("hunter_flank"),"both stay movement profiles");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeDuplicateFlankRoles");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeFactionTargets(GameTestHelper h){
        var zombie=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(0,1,0));
        var skeleton=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(0,1,2));
        var villager=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(2,1,0));
        new MobState("minecraft:zombie","gunner",0,2,Optional.empty(),false).write(zombie.getPersistentData());
        // A same-faction body is never taken as quarry, so a skeleton's stray arrow into a zombie
        // never draws the zombie's hate; a true enemy and an unmanaged mob both pass untouched.
        var friendly=new LivingChangeTargetEvent(zombie,skeleton,LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        NativeRoleHooks.changeTarget(friendly);
        h.assertTrue(friendly.isCanceled(),"a same-faction body never becomes the quarry");
        var enemy=new LivingChangeTargetEvent(zombie,villager,LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        NativeRoleHooks.changeTarget(enemy);
        h.assertTrue(!enemy.isCanceled(),"a true enemy passes untouched");
        var unmanaged=new LivingChangeTargetEvent(skeleton,zombie,LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        NativeRoleHooks.changeTarget(unmanaged);
        h.assertTrue(!unmanaged.isCanceled(),"a mob with no native state is left to the vanilla AI");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeFactionTargets");
    }
}
