package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeMobilityTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeWaterVolume(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.GUARDIAN,new BlockPos(1,1,1));
        var p=h.absolutePos(new BlockPos(3,1,3));
        for(int y=0;y<2;y++)h.getLevel().setBlockAndUpdate(p.above(y),Blocks.WATER.defaultBlockState());
        var at=Vec3.atBottomCenterOf(p);
        h.assertTrue(NativeMobility.volume(mob,at,true),"water volume accepted");
        h.assertTrue(!NativeMobility.volume(mob,at,false),"water cannot be flight cell");
        h.getLevel().setBlockAndUpdate(p,Blocks.STONE.defaultBlockState());
        h.assertTrue(!NativeMobility.volume(mob,at,true),"solid block refused");
        h.assertTrue(NativeSquads.supports("minecraft:guardian")&&NativeSquads.supports("minecraft:drowned"),"water squad registry");
        h.assertTrue(NativeMobility.supports("minecraft:guardian","water_flank")&&!NativeMobility.supports("minecraft:guardian","air_flank"),"medium-specific profile");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeWaterVolume");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeAirVolume(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.VEX,new BlockPos(1,1,1));
        var p=h.absolutePos(new BlockPos(3,1,3));
        h.getLevel().setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
        h.getLevel().setBlockAndUpdate(p.above(),Blocks.AIR.defaultBlockState());
        var at=Vec3.atBottomCenterOf(p);
        h.assertTrue(NativeMobility.volume(mob,at,false),"air volume accepted");
        h.getLevel().setBlockAndUpdate(p,Blocks.STONE.defaultBlockState());
        h.assertTrue(!NativeMobility.volume(mob,at,false),"solid wall refused");
        var retreat=NativeMobility.vector("air_retreat",new Vec3(4,2,0),1);
        var flank=NativeMobility.vector("water_flank",new Vec3(4,0,0),1);
        h.assertTrue(retreat.x<0&&retreat.y<0&&flank.z>0,"3D tactical vectors");
        h.assertTrue(!NativeSquads.supports("minecraft:shulker")&&!NativeSquads.supports("minecraft:breeze"),"no attachment or trial spawn expansion");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeAirVolume");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeMobilityFamilies(GameTestHelper h){
        // The water and flight families must no longer share one generic vector: each species swims or
        // flies its own line. Pure geometry, so the assertions need no world and no entities.
        var delta=new Vec3(0,0,6);
        var drownedAdvance=NativeMobility.vector("minecraft:drowned","water_advance",delta,1);
        var drownedCover=NativeMobility.vector("minecraft:drowned","water_cover",delta,1);
        var guardianRetreat=NativeMobility.vector("minecraft:guardian","water_retreat",delta,1);
        var guardianCover=NativeMobility.vector("minecraft:guardian","water_cover",delta,1);
        var guardianFlank=NativeMobility.vector("minecraft:guardian","water_flank",delta,1);
        h.assertTrue(drownedAdvance!=null&&drownedCover!=null&&guardianRetreat!=null&&guardianCover!=null&&guardianFlank!=null,"water lines");
        h.assertTrue(drownedAdvance.distanceToSqr(drownedCover)>1,"drowned roles split");
        h.assertTrue(guardianRetreat.distanceToSqr(guardianCover)>1&&guardianCover.distanceToSqr(guardianFlank)>1&&guardianRetreat.distanceToSqr(guardianFlank)>1,"guardian roles split");
        h.assertTrue(drownedCover.distanceToSqr(guardianCover)>1,"water cover differs by species");
        var blazeRetreat=NativeMobility.vector("minecraft:blaze","air_retreat",delta,1);
        var blazeCover=NativeMobility.vector("minecraft:blaze","air_cover",delta,1);
        var ghastCover=NativeMobility.vector("minecraft:ghast","air_cover",delta,1);
        var ghastFlank=NativeMobility.vector("minecraft:ghast","air_flank",delta,1);
        var vexCover=NativeMobility.vector("minecraft:vex","air_cover",delta,1);
        var vexFlank=NativeMobility.vector("minecraft:vex","air_flank",delta,1);
        h.assertTrue(blazeRetreat!=null&&blazeCover!=null&&ghastCover!=null&&ghastFlank!=null&&vexCover!=null&&vexFlank!=null,"air lines");
        h.assertTrue(blazeRetreat.distanceToSqr(blazeCover)>1,"blaze roles split");
        h.assertTrue(ghastCover.distanceToSqr(ghastFlank)>1,"ghast roles split");
        h.assertTrue(vexCover.distanceToSqr(vexFlank)>1,"vex roles split");
        h.assertTrue(blazeCover.distanceToSqr(ghastCover)>1&&ghastCover.distanceToSqr(vexCover)>1&&blazeCover.distanceToSqr(vexCover)>1,"air cover differs by species");
        var ghastSniper=NativeMobility.vector("minecraft:ghast","sniper","air_retreat",delta,1);
        var ghastCounter=NativeMobility.vector("minecraft:ghast","counter","air_retreat",delta,1);
        h.assertTrue(ghastSniper!=null&&ghastCounter!=null,"ghast twin retreats");
        h.assertTrue(ghastSniper.distanceToSqr(ghastCounter)>1,"the ghast's sniper and counter retreat on different lines");
        h.assertTrue(NativeMobility.vector("minecraft:guardian","water_retreat",Vec3.ZERO,1)==null,"no line when coincident");
        // Every water and flight profile used to share the identical hard-coded base geometry. Each
        // profile now reads its own. Pure geometry, so the assertions need no world.
        h.assertTrue(NativeMobility.base("water_retreat").forward()<0&&NativeMobility.base("water_advance").forward()>0,"the retreat backs off while the advance steps in");
        h.assertTrue(NativeMobility.base("water_cover").lateral()>NativeMobility.base("water_advance").lateral(),"the cover flares while the advance drives straight");
        h.assertTrue(NativeMobility.base("water_flank").forward()>NativeMobility.base("water_cover").forward(),"the flank steps in past the cover");
        h.assertTrue(NativeMobility.base("air_retreat").forward()==NativeMobility.base("water_retreat").forward(),"the flight and the swim retreat share their authored base");
        h.assertTrue(NativeMobility.base("water_advance").forward()==2&&NativeMobility.base("water_advance").lateral()==0,"the advance keeps the forward baseline");
        h.assertTrue(NativeMobility.base("air_unknown").forward()==2&&NativeMobility.base("air_unknown").lateral()==0,"an unlisted profile keeps the baseline");
        h.assertTrue(NativeMobility.leash("minecraft:ghast")>NativeMobility.leash("minecraft:blaze")&&NativeMobility.leash("minecraft:blaze")>NativeMobility.leash("minecraft:drowned"),"the flyers hold a longer leash than the melee swimmer");
        h.assertTrue(NativeMobility.leash("minecraft:guardian")>NativeMobility.leash("minecraft:drowned"),"the guardian holds further than the drowned");
        h.assertTrue(NativeMobility.leash("minecraft:vex")<NativeMobility.leash("minecraft:drowned"),"the vex breaks off closest of the families");
        h.assertTrue(NativeMobility.leash("minecraft:zombie")==16.0,"a species outside the families keeps the baseline leash");
        // The swim/fly order's offer window used to be one fixed 20 ticks for every species; it is now
        // a per-species hold. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMobility.hold("minecraft:ghast")>NativeMobility.hold("minecraft:guardian")&&NativeMobility.hold("minecraft:guardian")>NativeMobility.hold("minecraft:drowned"),"the drifters hold their order longer than the melee swimmer");
        h.assertTrue(NativeMobility.hold("minecraft:vex")<NativeMobility.hold("minecraft:drowned"),"the harasser re-thinks soonest");
        h.assertTrue(NativeMobility.hold("minecraft:zombie")==20,"a species outside the families keeps the baseline hold");
        // The swim/fly order used to consider itself arrived only within one shared half squared block
        // of its destination for every species; it is now a per-species arrival. Pure mapping, so the
        // assertions need no world.
        h.assertTrue(NativeMobility.arrive("minecraft:ghast")>NativeMobility.arrive("minecraft:guardian")&&NativeMobility.arrive("minecraft:guardian")>NativeMobility.arrive("minecraft:drowned"),"the drifters settle from wider out than the melee swimmer");
        h.assertTrue(NativeMobility.arrive("minecraft:vex")<NativeMobility.arrive("minecraft:drowned"),"the harasser presses right onto the point");
        h.assertTrue(NativeMobility.arrive("minecraft:drowned")==.5&&NativeMobility.arrive("minecraft:blaze")==.5,"the melee swimmer and the blaze keep the baseline arrival");
        h.assertTrue(NativeMobility.arrive("minecraft:zombie")==.5,"a species outside the families keeps the baseline arrival");
        // The vertical clamp used to be one shared [-1,1] band for every species; each now rides its own
        // authored column. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMobility.column("minecraft:ghast").up()>NativeMobility.column("minecraft:guardian").up()
            &&NativeMobility.column("minecraft:guardian").up()>NativeMobility.column("minecraft:vex").up(),"the drifters climb a taller column than the harasser");
        h.assertTrue(NativeMobility.column("minecraft:blaze").down()<NativeMobility.column("minecraft:drowned").down()
            &&NativeMobility.column("minecraft:drowned").down()<NativeMobility.column("minecraft:vex").down(),"the blaze dives deepest and the harasser shallowest");
        h.assertTrue(NativeMobility.column("minecraft:ghast").down()==-1.35&&NativeMobility.column("minecraft:guardian").down()==-1.15,"the drifters keep their authored columns");
        h.assertTrue(NativeMobility.column("minecraft:zombie").down()==-1&&NativeMobility.column("minecraft:zombie").up()==1,"a species outside the families keeps the baseline column");
        // The native navigation used to run over one shared bare speed factor for every species; it is
        // now a per-species pace. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeMobility.speed("minecraft:vex")>NativeMobility.speed("minecraft:guardian")
            &&NativeMobility.speed("minecraft:guardian")>NativeMobility.speed("minecraft:blaze")
            &&NativeMobility.speed("minecraft:blaze")>NativeMobility.speed("minecraft:ghast"),"the harasser flits fastest and the drifting artillery glides slowest of the flyers");
        h.assertTrue(NativeMobility.speed("minecraft:ghast")>NativeMobility.speed("minecraft:drowned"),"every flyer travels quicker than the melee swimmer");
        h.assertTrue(NativeMobility.speed("minecraft:drowned")==1.0,"the melee swimmer keeps the baseline pace");
        h.assertTrue(NativeMobility.speed("minecraft:zombie")==1.0,"a species outside the families keeps the baseline pace");
        // The vertical component actually rides that column: on a steep tack the ghast climbs higher than
        // the vex.
        var steep=new Vec3(0,6,1);
        var ghastClimb=NativeMobility.vector("minecraft:ghast","air_flank",steep,1);
        var vexClimb=NativeMobility.vector("minecraft:vex","air_flank",steep,1);
        h.assertTrue(ghastClimb!=null&&vexClimb!=null&&ghastClimb.y>vexClimb.y,"the ghast climbs a taller column than the vex on the same tack");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeMobilityFamilies");
    }
}
