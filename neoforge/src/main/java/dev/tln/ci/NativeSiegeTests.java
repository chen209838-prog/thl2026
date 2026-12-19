package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeSiegeTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeSiegeLeapStack(GameTestHelper h){
        // Every siege threshold is a pure mapping, so the species split is asserted with no world.
        h.assertTrue(NativeSiege.humanoid("minecraft:zombie")&&NativeSiege.humanoid("minecraft:skeleton")&&NativeSiege.humanoid("minecraft:piglin_brute"),"hostile job humanoids are siege-capable");
        h.assertTrue(!NativeSiege.humanoid("minecraft:cow")&&!NativeSiege.humanoid("minecraft:unknown"),"other species await adapters");
        h.assertTrue(NativeSiege.leapGap("minecraft:skeleton")>NativeSiege.leapGap("minecraft:piglin_brute"),"the light skirmisher bounds the wider gap than the heavy brute");
        h.assertTrue(NativeSiege.leapGap("minecraft:zombie")==2&&NativeSiege.leapGap("minecraft:vindicator")==1,"the baseline bounds two cells, the bulky rank clears one");
        h.assertTrue(NativeSiege.leapEvery("minecraft:skeleton")<NativeSiege.leapEvery("minecraft:piglin_brute"),"the marksman leaps on a quicker beat");
        h.assertTrue(NativeSiege.leapSpeed("minecraft:drowned")>NativeSiege.leapSpeed("minecraft:piglin_brute"),"the light rank pushes off furthest");
        h.assertTrue(NativeSiege.leapLift("minecraft:drowned")>NativeSiege.leapLift("minecraft:piglin_brute"),"the light rank clears the tallest lip");
        h.assertTrue(NativeSiege.stackLift("minecraft:zombie")>NativeSiege.stackLift("minecraft:piglin_brute"),"the siege undead haul the best");
        h.assertTrue(NativeSiege.stackMax("minecraft:zombie")>NativeSiege.stackMax("minecraft:vindicator"),"the siege undead pile the highest");
        h.assertTrue(NativeSiege.stackReach("minecraft:piglin_brute")>NativeSiege.stackReach("minecraft:skeleton"),"the broad rank watches its berth widest");
        h.assertTrue(NativeSiege.stackEvery("minecraft:zombie")<NativeSiege.stackEvery("minecraft:piglin_brute"),"the siege undead re-haul soonest");
        h.assertTrue(NativeSiege.climbPush("minecraft:zombie")>NativeSiege.climbPush("minecraft:skeleton"),"the siege undead press hardest against the wall");
        // A ditch is plain world geometry: drill it and assert the width the adapter reads back.
        NativeTestSupport.floor(h,8,8);
        var level=h.getLevel();
        level.setBlockAndUpdate(h.absolutePos(new BlockPos(1,0,0)),Blocks.AIR.defaultBlockState());
        var lip=h.absolutePos(new BlockPos(0,1,0));
        h.assertTrue(NativeSiege.gapAhead(level,lip,1,0,2)==1,"a one-block ditch reads as a single-cell gap");
        level.setBlockAndUpdate(h.absolutePos(new BlockPos(2,0,0)),Blocks.AIR.defaultBlockState());
        h.assertTrue(NativeSiege.gapAhead(level,lip,1,0,2)==2,"a two-block ditch reads as a two-cell gap");
        h.assertTrue(NativeSiege.gapAhead(level,lip,1,0,1)==-1,"a two-cell ditch is beyond a one-block bound");
        h.assertTrue(NativeSiege.gapAhead(level,h.absolutePos(new BlockPos(5,1,0)),1,0,2)==0,"solid ground ahead is no gap");
        var state=new MobState("minecraft:zombie","",0,1,Optional.empty(),false);
        // Drive one real leap: a chase with a one-cell ditch must push off with the species' own lift.
        var leaper=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(0,1,2));
        var quarry=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(4,1,2));
        leaper.setTarget(quarry);leaper.setOnGround(true);
        level.setBlockAndUpdate(h.absolutePos(new BlockPos(1,0,2)),Blocks.AIR.defaultBlockState());
        int leapBeat=Math.floorMod(-leaper.getUUID().hashCode(),NativeSiege.leapEvery("minecraft:zombie"));
        new NativeSiege().tick(level,leaper,state,leapBeat);
        h.assertTrue(Math.abs(leaper.getDeltaMovement().y-NativeSiege.leapLift("minecraft:zombie"))<1e-6,"the leap pushes off with the species' own lift");
        // Drive one real human-ladder climb: a wall, a shoulder and a target above haul the climber up.
        var climber=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,5));
        var shoulder=h.spawnWithNoFreeWill(EntityType.HUSK,new BlockPos(1,1,6));
        var perch=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(5,1,5));
        // The perch must be lifted in structure-relative space, not raw absolute coordinates: the test
        // structure sits far out in the world, so only h.absolutePos keeps it over the ladder.
        var perchAt=h.absolutePos(new BlockPos(5,1,5));
        perch.setPos(perchAt.getX()+0.5,perchAt.getY()+3.0,perchAt.getZ()+0.5);
        climber.setTarget(perch);climber.setOnGround(true);shoulder.setOnGround(true);
        level.setBlockAndUpdate(h.absolutePos(new BlockPos(2,1,5)),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(h.absolutePos(new BlockPos(2,2,5)),Blocks.STONE.defaultBlockState());
        int stackBeat=Math.floorMod(-climber.getUUID().hashCode(),NativeSiege.stackEvery("minecraft:zombie"));
        new NativeSiege().tick(level,climber,state,stackBeat);
        h.assertTrue(climber.getDeltaMovement().y>0,"a same-faction shoulder lets the climber haul up the wall");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSiegeLeapStack");
    }
}
