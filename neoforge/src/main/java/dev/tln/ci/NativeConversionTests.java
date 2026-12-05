package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;
import org.slf4j.Logger;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeConversionTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeConversion(GameTestHelper h){
        var registry=CombatBootstrap.ROLES;var data=new CombatWorldData();
        var old=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        var next=h.spawnWithNoFreeWill(EntityType.DROWNED,new BlockPos(3,1,3));
        var captain=UUID.randomUUID();var s=new MobState("minecraft:zombie","guard",0,4,Optional.of(captain),true);
        s.write(old.getPersistentData());h.assertTrue(data.open(captain)&&data.claim(captain,"guard",old.getUUID(),Set.of("guard")),"old slot");
        next.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.DIAMOND_SWORD));
        h.assertTrue(NativeConversion.inherit(old,next,registry,data),"convert");
        var result=MobState.read(next.getPersistentData()).orElseThrow();
        h.assertTrue(result.species().equals("minecraft:drowned")&&result.role().equals("guard")&&result.stage()==0&&result.tier()==4,"role stage tier preserved");
        h.assertTrue(data.owns(captain,"guard",next.getUUID())&&data.memberCount()==1&&!data.release(captain,"guard",old.getUUID()),"transfer survives old discard");
        h.assertTrue(next.getMainHandItem().is(Items.IRON_SWORD)&&next.getPersistentData().getBoolean(NativeSquads.ATTEMPTED),"cap and no new squad");
        h.assertTrue(!NativeEquipment.applyOnce(next,result,registry.species(result.species()).orElseThrow()),"no reroll");
        data.retire(captain);
        h.assertTrue(data.memberCount()==1&&data.release(captain,"guard",next.getUUID())&&data.memberCount()==0,"retired slot release");
        var brute=new MobState("minecraft:piglin_brute","breaker",2,3,Optional.empty(),false);
        h.assertTrue(NativeConversion.mapRole(brute,registry.species("minecraft:zombified_piglin").orElseThrow()).equals("blood"),"piglin mapping");
        var hoglin=new MobState("minecraft:hoglin","brood",1,3,Optional.empty(),false);
        h.assertTrue(NativeConversion.mapRole(hoglin,registry.species("minecraft:zoglin").orElseThrow()).equals("shock"),"hoglin mapping");
        var cured=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(1,1,3));
        h.assertTrue(!NativeConversion.inherit(next,cured,registry,data)&&MobState.read(cured.getPersistentData()).isEmpty(),"non-hostile outcome unmodified");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeConversion");
    }
}
