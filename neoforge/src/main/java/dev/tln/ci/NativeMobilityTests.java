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
}
