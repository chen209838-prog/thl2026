package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import java.util.*;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeExecutionTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeEquipment(GameTestHelper h){
        h.assertTrue(RegionPolicy.region(899,0)==1&&RegionPolicy.region(900,0)==2,"900 boundary");
        h.assertTrue(RegionPolicy.region(1800,0)==3&&RegionPolicy.region(3000,0)==4&&RegionPolicy.region(4100,0)==5,"outer boundaries");
        h.assertTrue(RegionPolicy.region(-5000,0)==5&&RegionPolicy.region(5001,0)==-1&&RegionPolicy.equipmentTier(5001,0)==1,"border/fallback");
        var mob=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        var species=CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var state=new MobState("minecraft:zombie","guard",0,5,Optional.empty(),false);
        h.assertTrue(NativeEquipment.applyOnce(mob,state,species),"first equip");
        h.assertTrue(mob.getOffhandItem().is(Items.SHIELD),"guard shield");
        for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET))h.assertTrue(!mob.getItemBySlot(slot).isEmpty(),"tier 5 heavy armor");
        mob.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        h.assertTrue(!NativeEquipment.applyOnce(mob,state,species)&&mob.getMainHandItem().isEmpty(),"no reissue");
        mob.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_SWORD));
        NativeEquipment.enforceCap(mob,0);h.assertTrue(mob.getMainHandItem().is(Items.IRON_SWORD),"cap");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeEquipment");
    }
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeSquad(GameTestHelper h){
        var captain=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        captain.setBaby(false);
        var species=CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var state=new MobState("minecraft:zombie","captain",0,5,Optional.empty(),false);
        state.write(captain.getPersistentData());
        var ledger=new CombatWorldData();
        var positions=List.of(h.absolutePos(new BlockPos(1,1,1)),h.absolutePos(new BlockPos(3,1,1)),h.absolutePos(new BlockPos(1,1,3)),h.absolutePos(new BlockPos(3,1,3)),h.absolutePos(new BlockPos(1,1,2)));
        // Explicit deterministic ground independent of the original structure palette and edges.
        for(var pos:positions){
            h.getLevel().setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            h.getLevel().setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
            String failure=NativeSquads.groundFailure(h.getLevel(),pos);
            h.assertTrue(failure.isEmpty(),"physical placement "+pos+": "+failure);
        }
        var blocked=positions.getFirst();
        h.getLevel().setBlockAndUpdate(blocked,Blocks.STONE.defaultBlockState());
        h.assertTrue(!NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->true)&&ledger.memberCount()==0,"blocked cell rejected");
        h.getLevel().setBlockAndUpdate(blocked,Blocks.AIR.defaultBlockState());
        h.assertTrue(!NativeSquads.assembleAt(captain,state,species,ledger,positions.subList(0,3))&&ledger.memberCount()==0,"incomplete plan rejected");
        h.assertTrue(!NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->false)&&ledger.memberCount()==0,"region denial");
        // GameTest places structures millions of blocks from origin. Only the TLN region predicate is substituted.
        h.assertTrue(NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->true),"complete squad");
        var members=h.getLevel().getEntitiesOfClass(Mob.class,captain.getBoundingBox().inflate(6),m->MobState.read(m.getPersistentData()).filter(s->s.extra()&&s.leader().filter(captain.getUUID()::equals).isPresent()).isPresent());
        h.assertTrue(members.size()==5&&ledger.memberCount()==5,"five members with two guards");
        h.assertTrue(members.stream().filter(m->MobState.read(m.getPersistentData()).orElseThrow().role().equals("guard")).count()==2,"two guards");
        Set<String> roles=new HashSet<>();for(var m:members){var s=MobState.read(m.getPersistentData()).orElseThrow();roles.add(s.role());h.assertTrue(s.stage()==0&&s.tier()==5&&!m.isBaby(),"inherited state");}
        h.assertTrue(roles.equals(Set.copyOf(species.slots())),"one of each role");
        h.assertTrue(!NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->true)&&ledger.memberCount()==5,"no duplicate assembly");
        ledger.retire(captain.getUUID());
        h.assertTrue(!ledger.hasSquad(captain.getUUID())&&ledger.memberCount()==5&&!ledger.open(captain.getUUID()),"retired seats remain reserved");
        var restored=CombatWorldData.load(ledger.save(new net.minecraft.nbt.CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(!restored.hasSquad(captain.getUUID())&&restored.memberCount()==5,"retired ledger persists");
        for(var m:members){var s=MobState.read(m.getPersistentData()).orElseThrow();h.assertTrue(restored.release(captain.getUUID(),NativeConversion.budgetRole(m,s),m.getUUID()),"retired member release");m.discard();}
        h.assertTrue(restored.memberCount()==0,"orphan budget cleared only on death");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSquad");
    }
}
