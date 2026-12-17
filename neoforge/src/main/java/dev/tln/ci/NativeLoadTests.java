package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.*;

/** Headless 100+ hostile crowd probe. A repeatable micro-baseline, not a live-server MSPT/TPS run. */
@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeLoadTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    private static final int COLS=12,ROWS=10,CROWD=COLS*ROWS; // 120 hostile entities
    private NativeLoadTests(){}
    @GameTest(template="smoke",timeoutTicks=200)
    public static void nativeHostileLoad(GameTestHelper h){
        var origin=h.absolutePos(new BlockPos(0,2,0));
        List<BlockPos> slots=new ArrayList<>(CROWD);
        for(int i=0;i<CROWD;i++)slots.add(origin.offset(i%COLS,0,i/COLS));
        // Solid ground under the whole crowd so no one suffocates while the server ticks them.
        NativeTestSupport.platform(h,slots);
        List<Mob> crowd=new ArrayList<>(CROWD);
        for(var slot:slots){
            var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,slot);
            mob.setPersistenceRequired();
            crowd.add(mob);
        }
        h.assertTrue(crowd.size()==CROWD,"spawned "+crowd.size()+"/"+CROWD+" hostiles");
        var species=CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        for(var mob:crowd){
            String role=species.choose(mob.getRandom().nextInt(100),false).map(RoleRegistry.Role::id).orElse("");
            new MobState("minecraft:zombie",role,0,1,Optional.empty(),false).write(mob.getPersistentData());
            mob.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        }
        // Baseline for the per-tick hot predicate: registry-key comparison, no string or set allocation.
        long start=System.nanoTime();
        int misclassified=0;
        for(int pass=0;pass<1000;pass++)for(var mob:crowd)if(NativeBosses.recognized(mob))misclassified++;
        long micros=(System.nanoTime()-start)/1000;
        h.assertTrue(misclassified==0,"vanilla hostiles must not register as world Bosses");
        LOGGER.info("TLN_LOAD_BASELINE entities={} recognized_1000passes_us={} per_pass_us={}",crowd.size(),micros,micros/1000.0);
        h.runAfterDelay(40,()->{
            long alive=crowd.stream().filter(Mob::isAlive).count();
            h.assertTrue(alive==CROWD,"crowd survives 40 ticks: "+alive+"/"+CROWD);
            h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeHostileLoad");
        });
    }
}
