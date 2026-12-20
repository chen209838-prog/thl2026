package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;
import org.slf4j.Logger;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeFoundationTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeRegistry(GameTestHelper h){
        var r=CombatBootstrap.ROLES;
        h.assertTrue(r.speciesCount()==29&&r.roleCount()==146,"Role registry count");
        var z=r.species("minecraft:zombie").orElseThrow();
        h.assertTrue(z.choose(0,false).orElseThrow().id().equals("captain"),"Captain weighting");
        h.assertTrue(z.choose(0,true).isEmpty()&&z.choose(99,false).isEmpty(),"Baby/ordinary weighting");
        for(String id:List.of("phantom","slime","silverfish","endermite"))h.assertTrue(r.species("minecraft:"+id).isEmpty(),"Excluded "+id);
        h.assertTrue(EquipmentPolicy.replacement("minecraft:netherite_helmet",1).orElseThrow().equals("minecraft:diamond_helmet"),"Stage cap");
        h.assertTrue(EquipmentPolicy.replacement("minecraft:diamond_sword",1).isEmpty(),"Allowed gear");
        h.assertTrue(EquipmentPolicy.quality(1,60)==0&&EquipmentPolicy.quality(5,60)==2,"Region weight");
        // The hostile-side switches used to be bare JVM properties only. They are now a real
        // serverconfig file too, with the property kept as a highest-precedence override. The authored
        // defaults must keep the mod fully on, and a property that is set must still win so a launch
        // script keeps working byte-for-byte. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeConfig.feature("tln.ci.disableHordes",NativeConfig.HORDES)&&NativeConfig.feature("tln.ci.disableEvasion",NativeConfig.EVASION),"a switch with no property set reads its config and stays on");
        h.assertTrue(NativeConfig.option("tln.ci.elderUtility",true,NativeConfig.ELDER_UTILITY)&&!NativeConfig.option("tln.ci.importLegacy",false,NativeConfig.IMPORT_LEGACY),"the elder kit is on and legacy import is off by default");
        String prevHorde=System.getProperty("tln.ci.disableHordes");
        System.setProperty("tln.ci.disableHordes","true");
        h.assertTrue(!NativeConfig.feature("tln.ci.disableHordes",NativeConfig.HORDES),"a JVM property still overrides the config");
        if(prevHorde==null)System.clearProperty("tln.ci.disableHordes");else System.setProperty("tln.ci.disableHordes",prevHorde);
        h.assertTrue(NativeConfig.feature("tln.ci.disableHordes",NativeConfig.HORDES),"clearing the property restores the config value");
        String prevLegacy=System.getProperty("tln.ci.importLegacy");
        System.setProperty("tln.ci.importLegacy","true");
        h.assertTrue(NativeConfig.option("tln.ci.importLegacy",false,NativeConfig.IMPORT_LEGACY),"a set property turns legacy import on");
        if(prevLegacy==null)System.clearProperty("tln.ci.importLegacy");else System.setProperty("tln.ci.importLegacy",prevLegacy);
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeRegistry");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativePersistence(GameTestHelper h){
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        UUID captain=UUID.randomUUID(),member=mob.getUUID();
        var state=new MobState("minecraft:zombie","guard",1,4,Optional.of(captain),true);
        state.write(mob.getPersistentData());
        CompoundTag saved=new CompoundTag();mob.saveWithoutId(saved);mob.getPersistentData().remove(MobState.KEY);mob.load(saved);
        h.assertTrue(MobState.read(mob.getPersistentData()).orElseThrow().equals(state),"Native state roundtrip");
        var ledger=new CombatWorldData();ledger.advance(2);ledger.advance(0);
        h.assertTrue(ledger.stage()==2,"Stage cannot regress");
        h.assertTrue(CombatWorldData.advanceEvery("minecraft:the_end")!=CombatWorldData.advanceEvery("minecraft:the_nether")
            &&CombatWorldData.advanceEvery("minecraft:the_nether")!=CombatWorldData.advanceEvery("minecraft:overworld")
            &&CombatWorldData.advanceEvery("minecraft:overworld")==20,"the End, the Nether and the overworld never share one stage beat");
        h.assertTrue(ledger.open(captain)&&ledger.claim(captain,"guard",member,Set.of("guard","assault")),"Claim failed");
        var restored=CombatWorldData.load(ledger.save(new CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(restored.stage()==2&&!restored.vacant(captain,"guard"),"Ledger roundtrip");
        h.assertTrue(!restored.claim(captain,"guard",UUID.randomUUID(),Set.of("guard")),"Duplicate seat");
        h.assertTrue(!restored.claim(captain,"assault",member,Set.of("assault")),"Duplicate member");
        h.assertTrue(!restored.release(captain,"guard",UUID.randomUUID())&&restored.release(captain,"guard",member),"Owner release");
        h.assertTrue(restored.vacant(captain,"guard"),"Vacancy");
        restored.close(captain);h.assertTrue(!restored.vacant(captain,"guard"),"Closed squad");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativePersistence");
    }
}
