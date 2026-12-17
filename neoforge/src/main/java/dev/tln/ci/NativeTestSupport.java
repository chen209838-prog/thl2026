package dev.tln.ci;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import java.util.List;

/** Shared structure-shaping helpers for headless GameTests. Test-only; no gameplay logic. */
final class NativeTestSupport {
    private NativeTestSupport(){}
    /** Clear an interior grid of air, starting at the structure-relative (0,1,0). */
    static void dig(GameTestHelper h,int xMax,int zMax,int yMax){
        for(int x=0;x<xMax;x++)for(int z=0;z<zMax;z++)for(int y=1;y<=yMax;y++)
            h.getLevel().setBlockAndUpdate(h.absolutePos(new BlockPos(x,y,z)),Blocks.AIR.defaultBlockState());
    }
    /** Flat stone floor under an xMax by zMax grid at y=1, with two air layers above. */
    static void floor(GameTestHelper h,int xMax,int zMax){
        for(int x=0;x<xMax;x++)for(int z=0;z<zMax;z++)platform(h,List.of(h.absolutePos(new BlockPos(x,1,z))));
    }
    /** Flat stone floor under each absolute position, with two air layers above. */
    static void platform(GameTestHelper h,List<BlockPos> positions){
        for(var pos:positions){
            h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
        }
    }
}
