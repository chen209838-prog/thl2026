package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.*;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeAuditTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeLegacyImport(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        var n=mob.getPersistentData();n.putString("tln_ci1_role","guard");n.putInt("tln_ci1_stage",1);n.putInt("tln_ci1_tier",4);
        n.putBoolean("tln_ci1_extra",true);n.putString("tln_ci1_leader",UUID.randomUUID().toString());
        mob.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_AXE));
        var data=new CombatWorldData();
        h.assertTrue(NativeLegacyImport.blocked(n)&&NativeLegacyImport.apply(mob,CombatBootstrap.ROLES,data),"explicit legacy import");
        var state=MobState.read(n).orElseThrow();
        h.assertTrue(state.role().equals("guard")&&state.stage()==1&&state.tier()==4&&state.extra()&&state.leader().isEmpty(),"role and birth cap, no false seat");
        h.assertTrue(data.stage()==1&&data.memberCount()==0&&mob.getMainHandItem().is(Items.IRON_AXE),"no reroll or squad");
        h.assertTrue(!NativeLegacyImport.blocked(n)&&!NativeLegacyImport.apply(mob,CombatBootstrap.ROLES,data)&&n.getString("tln_ci1_role").equals("guard"),"idempotent and preserves legacy");
        var invalid=new CompoundTag();invalid.putString("tln_ci1_role","unknown");invalid.putInt("tln_ci1_stage",1);invalid.putInt("tln_ci1_tier",4);
        h.assertTrue(NativeLegacyImport.parse("minecraft:zombie",invalid,CombatBootstrap.ROLES,false).isEmpty(),"invalid old role");
        var c1=UUID.randomUUID();var c2=UUID.randomUUID();var member=UUID.randomUUID();
        h.assertTrue(data.open(c1)&&data.open(c2)&&data.claim(c1,"guard",member,Set.of("guard")),"first reservation");
        h.assertTrue(!data.claim(c2,"guard",member,Set.of("guard")),"cross-squad duplicate rejected");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeLegacyImport");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeIllusionLifecycle(GameTestHelper h){
        for(int x=0;x<5;x++)for(int z=0;z<5;z++){
            var pos=h.absolutePos(new BlockPos(x,1,z));h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());h.getLevel().setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
        }
        var source=h.spawnWithNoFreeWill(EntityType.EVOKER,new BlockPos(2,1,2));
        var victim=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(2,1,4));source.setTarget(victim);source.setYRot(0);
        var engine=new NativeIllusions();
        h.assertTrue(!engine.createChecked(source,victim,p->false),"region denial");
        h.assertTrue(engine.createChecked(source,victim,p->true),"create visible double");
        var doubles=h.getLevel().getEntitiesOfClass(Mob.class,source.getBoundingBox().inflate(6),NativeIllusions::illusion);
        h.assertTrue(!doubles.isEmpty()&&doubles.size()<=2,"bounded doubles");
        h.assertTrue(!engine.createChecked(source,victim,p->true),"no duplicate doubles");
        for(var m:doubles){
            h.assertTrue(m.isNoAi()&&NativeMutantCompat.noReward(m)&&m.getMainHandItem().isEmpty(),"noncombat reward-free double");
            engine.hit(m);h.assertTrue(m.isRemoved(),"hit cleanup");
        }
        engine.clear();h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeIllusionLifecycle");
    }
}
