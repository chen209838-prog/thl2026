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
public final class NativeEvasionTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeEvasionDodge(GameTestHelper h){
        NativeTestSupport.floor(h,8,6);
        var level=h.getLevel();
        var dodger=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(0,1,0));
        var attacker=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(4,1,0));
        var shot=EntityType.ARROW.create(level);
        h.assertTrue(shot!=null,"arrow create");
        // The non-melee split is a pure predicate: a body blow is melee, everything arriving through
        // something that is not a living hand — an arrow, a thrown flask, a blast — is not, and an
        // environmental wound carries no attacker to dodge at all.
        h.assertTrue(!NativeEvasion.nonMelee(level.damageSources().mobAttack(attacker)),"a direct body blow is melee");
        h.assertTrue(!NativeEvasion.nonMelee(level.damageSources().generic()),"environmental damage has nothing to dodge");
        h.assertTrue(!NativeEvasion.nonMelee(level.damageSources().fall()),"a fall has nothing to dodge");
        h.assertTrue(NativeEvasion.nonMelee(level.damageSources().arrow(shot,attacker)),"an arrow is a non-melee blow");
        h.assertTrue(NativeEvasion.nonMelee(level.damageSources().thrown(shot,attacker)),"a thrown projectile is a non-melee blow");
        h.assertTrue(NativeEvasion.nonMelee(level.damageSources().explosion(attacker,attacker)),"a blast is a non-melee blow");
        // Every threshold is a pure mapping, so the species split is asserted with no world.
        h.assertTrue(NativeEvasion.dodger("minecraft:zombie")&&NativeEvasion.dodger("minecraft:evoker"),"hostile job ground-dwellers dodge");
        h.assertTrue(!NativeEvasion.dodger("minecraft:cow")&&!NativeEvasion.dodger("minecraft:unknown"),"other species await adapters");
        h.assertTrue(NativeEvasion.window("minecraft:skeleton")>NativeEvasion.window("minecraft:piglin_brute"),"the marksman jinks longest");
        h.assertTrue(NativeEvasion.speed("minecraft:skeleton")>NativeEvasion.speed("minecraft:piglin_brute"),"the light rank throws itself furthest");
        h.assertTrue(NativeEvasion.strafeEvery("minecraft:skeleton")<NativeEvasion.strafeEvery("minecraft:piglin_brute"),"the marksman jinks soonest");
        h.assertTrue(NativeEvasion.streakWindow("minecraft:skeleton")>NativeEvasion.streakWindow("minecraft:piglin_brute"),"the marksman remembers the volley longest");
        h.assertTrue(NativeEvasion.streakThreshold("minecraft:skeleton")<NativeEvasion.streakThreshold("minecraft:piglin_brute"),"the marksman bolts for cover soonest");
        h.assertTrue(NativeEvasion.coverReach("minecraft:piglin_brute")>NativeEvasion.coverReach("minecraft:skeleton"),"the broad rank covers the widest ground");
        // A non-melee blow opens a sidestep window and picks a side, and the side flips on the next blow.
        new MobState("minecraft:zombie","",0,1,Optional.empty(),false).write(dodger.getPersistentData());
        var engine=new NativeEvasion();
        engine.hit(dodger,level.damageSources().arrow(shot,attacker));
        var n=dodger.getPersistentData();
        h.assertTrue(n.contains(NativeEvasion.UNTIL)&&n.getLong(NativeEvasion.UNTIL)>0,"the blow opened a sidestep window");
        int first=n.getInt(NativeEvasion.SIDE);
        h.assertTrue(first==1||first==-1,"a dodge side was chosen");
        engine.hit(dodger,level.damageSources().arrow(shot,attacker));
        h.assertTrue(n.getInt(NativeEvasion.SIDE)==-first,"the side flips on the next blow");
        // A melee blow leaves the dodger alone: no window is opened.
        n.remove(NativeEvasion.UNTIL);
        engine.hit(dodger,level.damageSources().mobAttack(attacker));
        h.assertTrue(!n.contains(NativeEvasion.UNTIL),"a melee blow does not start a dodge");
        // Cover only counts when a block breaks the shooter's own line.
        var sniper=h.spawnWithNoFreeWill(EntityType.SKELETON,new BlockPos(0,1,3));
        var hidden=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(4,1,3));
        level.setBlockAndUpdate(h.absolutePos(new BlockPos(2,1,3)),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(h.absolutePos(new BlockPos(2,2,3)),Blocks.STONE.defaultBlockState());
        h.assertTrue(NativeEvasion.brokeLine(level,sniper,h.absolutePos(new BlockPos(4,1,3)),hidden),"a wall breaks the shooter's line");
        h.assertTrue(!NativeEvasion.brokeLine(level,sniper,h.absolutePos(new BlockPos(4,1,5)),hidden),"a clear cell stays exposed");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeEvasionDodge");
    }
}
