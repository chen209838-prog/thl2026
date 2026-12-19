package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeFireControlTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeFireControl(GameTestHelper h){
        h.assertTrue(NativeFireControl.disciplined("minecraft:skeleton")&&NativeFireControl.disciplined("minecraft:witch"),"native archers and lobbers keep muzzle discipline");
        h.assertTrue(!NativeFireControl.disciplined("minecraft:zombie")&&!NativeFireControl.disciplined("minecraft:unknown"),"melee ranks author no arced discipline");
        h.assertTrue(NativeFireControl.corridor("minecraft:witch")>NativeFireControl.corridor("minecraft:skeleton"),"the lobber sweeps the widest corridor");
        h.assertTrue(NativeFireControl.band("minecraft:witch")>NativeFireControl.band("minecraft:skeleton"),"the lob drops from the widest arc");
        h.assertTrue(NativeFireControl.range("minecraft:skeleton")>NativeFireControl.range("minecraft:witch"),"the bow reads the longest lane");
        // The corridor test is pure geometry, so it is asserted with no world.
        var muzzle=new Vec3(0,1,0);var quarry=new Vec3(10,1,0);
        h.assertTrue(NativeFireControl.blocks(muzzle,quarry,new Vec3(5,1.4,0),.9,1.2),"a body bracketed in the lane counts");
        h.assertTrue(!NativeFireControl.blocks(muzzle,quarry,new Vec3(5,1,3),.9,1.2),"a body well off the lane does not");
        h.assertTrue(!NativeFireControl.blocks(muzzle,quarry,new Vec3(12,1,0),.9,1.2),"a body beyond the victim does not");
        h.assertTrue(!NativeFireControl.blocks(muzzle,quarry,muzzle,.9,1.2),"the muzzle itself is not a blocker");
        // Drive a held shot: an ally in the lane suppresses the arced projectile before it joins.
        NativeTestSupport.floor(h,10,4);
        var level=h.getLevel();
        var shooter=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(0,1,1));
        var victim=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(6,1,1));
        var ally=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(3,1,1));
        new MobState("minecraft:skeleton","",0,1,Optional.empty(),false).write(shooter.getPersistentData());
        shooter.setTarget(victim);
        var engine=new NativeFireControl();
        var shot=EntityType.ARROW.create(level);
        h.assertTrue(shot!=null,"shot create");
        shot.setOwner(shooter);
        h.assertTrue(engine.suppress(shot),"an arced shot across a same-faction ally is held");
        // Step the ally two cells off the lane in structure-relative space so the corridor is clear.
        var offLane=h.absolutePos(new BlockPos(3,1,3));
        ally.setPos(offLane.getX()+0.5,offLane.getY(),offLane.getZ()+0.5);
        h.assertTrue(!engine.suppress(shot),"an arced shot with a clear lane looses");
        shot.setOwner(h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(0,1,3)));
        h.assertTrue(!engine.suppress(shot),"a melee species authors no arced discipline");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeFireControl");
    }
}
