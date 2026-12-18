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
        // Every species used to roll the same armour chances for a given tier and armour class. Each now
        // carries its own plating bias. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeEquipment.plating("minecraft:piglin_brute").bias()>0&&NativeEquipment.plating("minecraft:skeleton").bias()<0,"the nether brute and the frost kiter strap on opposite plating");
        h.assertTrue(NativeEquipment.plating("minecraft:skeleton").bias()<NativeEquipment.plating("minecraft:unknown").bias(),"the skeleton wears lighter than the baseline");
        h.assertTrue(NativeEquipment.plating("minecraft:vindicator").bias()!=NativeEquipment.plating("minecraft:piglin").bias(),"plating is per species");
        h.assertTrue(NativeEquipment.plating("minecraft:unknown").bias()==0,"a species without its own plating keeps the baseline");
        // The periodic over-cap equipment re-audit used to run on one identical two-hundred-tick poll
        // for every species. Each now re-checks its loadout on its own cadence. Pure mapping, so the
        // assertions need no world and no entities.
        h.assertTrue(NativeEquipment.auditEvery("minecraft:skeleton")<NativeEquipment.auditEvery("minecraft:zombie"),"the ranged skeleton family watches its cap sooner than the baseline");
        h.assertTrue(NativeEquipment.auditEvery("minecraft:husk")>NativeEquipment.auditEvery("minecraft:zombie"),"the plated husk re-checks its cap slower than the baseline");
        h.assertTrue(NativeEquipment.auditEvery("minecraft:skeleton")!=NativeEquipment.auditEvery("minecraft:piglin")&&NativeEquipment.auditEvery("minecraft:piglin")!=NativeEquipment.auditEvery("minecraft:husk"),"the audit cadence is per species");
        h.assertTrue(NativeEquipment.auditEvery("minecraft:zombie")==200&&NativeEquipment.auditEvery("minecraft:unknown")==200,"a species without its own audit beat keeps the baseline");
        // The armour roll used to be nudged by the role's armour class with one shared inline pair, so
        // every heavy role rolled the same plate bonus and every light role the same scale. Each class
        // now carries its own bias and quality ceiling. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeEquipment.armorClass("heavy").bias()>0&&NativeEquipment.armorClass("heavy").scale()==1,"the heavy guard straps on plate");
        h.assertTrue(NativeEquipment.armorClass("light").scale()<1&&NativeEquipment.armorClass("light").qualityCap()<NativeEquipment.armorClass("heavy").qualityCap(),"the light skirmisher scales down and caps its quality");
        h.assertTrue(NativeEquipment.armorClass("heavy").bias()!=NativeEquipment.armorClass("light").bias()&&NativeEquipment.armorClass("medium").bias()!=NativeEquipment.armorClass("heavy").bias(),"the armour bias is per class");
        h.assertTrue(NativeEquipment.armorClass("medium").bias()==0&&NativeEquipment.armorClass("medium").scale()==1&&NativeEquipment.armorClass("unknown").bias()==0&&NativeEquipment.armorClass("unknown").scale()==1,"a class without its own bias keeps the baseline");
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
        var positions=List.of(h.absolutePos(new BlockPos(1,1,1)),h.absolutePos(new BlockPos(3,1,1)),h.absolutePos(new BlockPos(1,1,3)),h.absolutePos(new BlockPos(3,1,3)));
        // Explicit deterministic ground independent of the original structure palette and edges.
        NativeTestSupport.platform(h,positions);
        for(var pos:positions)h.assertTrue(NativeSquads.groundFailure(h.getLevel(),pos).isEmpty(),"physical placement "+pos);
        var blocked=positions.getFirst();
        h.getLevel().setBlockAndUpdate(blocked,Blocks.STONE.defaultBlockState());
        h.assertTrue(!NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->true)&&ledger.memberCount()==0,"blocked cell rejected");
        h.getLevel().setBlockAndUpdate(blocked,Blocks.AIR.defaultBlockState());
        h.assertTrue(!NativeSquads.assembleAt(captain,state,species,ledger,positions.subList(0,3))&&ledger.memberCount()==0,"incomplete plan rejected");
        h.assertTrue(!NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->false)&&ledger.memberCount()==0,"region denial");
        // GameTest places structures millions of blocks from origin. Only the TLN region predicate is substituted.
        h.assertTrue(NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->true),"complete squad");
        var members=h.getLevel().getEntitiesOfClass(Mob.class,captain.getBoundingBox().inflate(6),m->MobState.read(m.getPersistentData()).filter(s->s.extra()&&s.leader().filter(captain.getUUID()::equals).isPresent()).isPresent());
        h.assertTrue(members.size()==4&&ledger.memberCount()==4,"four members");
        Set<String> roles=new HashSet<>();for(var m:members){var s=MobState.read(m.getPersistentData()).orElseThrow();roles.add(s.role());h.assertTrue(s.stage()==0&&s.tier()==5&&!m.isBaby(),"inherited state");}
        h.assertTrue(roles.equals(Set.copyOf(species.slots())),"one of each role");
        h.assertTrue(!NativeSquads.assembleChecked(captain,state,species,ledger,positions,p->true)&&ledger.memberCount()==4,"no duplicate assembly");
        ledger.retire(captain.getUUID());
        h.assertTrue(!ledger.hasSquad(captain.getUUID())&&ledger.memberCount()==4&&!ledger.open(captain.getUUID()),"retired seats remain reserved");
        var restored=CombatWorldData.load(ledger.save(new net.minecraft.nbt.CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(!restored.hasSquad(captain.getUUID())&&restored.memberCount()==4,"retired ledger persists");
        for(var m:members){var s=MobState.read(m.getPersistentData()).orElseThrow();h.assertTrue(restored.release(captain.getUUID(),s.role(),m.getUUID()),"retired member release");m.discard();}
        h.assertTrue(restored.memberCount()==0,"orphan budget cleared only on death");
        // The squad muster ring used to be one fixed 2.5..7.5 band for every species. Each species now
        // forms its own ring. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSquads.ring("minecraft:hoglin").min()>NativeSquads.ring("minecraft:zombie").min()&&NativeSquads.ring("minecraft:hoglin").max()>NativeSquads.ring("minecraft:zombie").max(),"the heavy beasts muster wider than the baseline");
        h.assertTrue(NativeSquads.ring("minecraft:skeleton").min()>NativeSquads.ring("minecraft:spider").min(),"the ranged family musters wider than the crawlers");
        h.assertTrue(NativeSquads.ring("minecraft:spider").max()<NativeSquads.ring("minecraft:zombie").max(),"the crawlers muster tightest of the ranks");
        h.assertTrue(NativeSquads.ring("minecraft:unknown").min()==2.5&&NativeSquads.ring("minecraft:unknown").max()==7.5,"a species without its own ring keeps the baseline");
        // Every captain species also announced its muster with one identical 600-tick GLOWING glow.
        // Each species now holds its own reveal window. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSquads.musterGlow("minecraft:ravager")>NativeSquads.musterGlow("minecraft:zombie"),"the heavy ram reveals itself longer than the baseline");
        h.assertTrue(NativeSquads.musterGlow("minecraft:skeleton")>NativeSquads.musterGlow("minecraft:zombie"),"the ranged family reveals itself a touch longer");
        h.assertTrue(NativeSquads.musterGlow("minecraft:spider")<NativeSquads.musterGlow("minecraft:zombie"),"the crawlers reveal themselves for the shortest spell");
        h.assertTrue(NativeSquads.musterGlow("minecraft:unknown")==600&&NativeSquads.musterGlow("minecraft:witch")==600,"a species without its own reveal keeps the baseline");
        // The muster ring also spread every species over one identical vertical band (a fixed -1..1
        // step), so a hoglin's squad and a spider's squad stacked exactly as tall. Each species now
        // reads its own rise band. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSquads.rise("minecraft:hoglin").max()>NativeSquads.rise("minecraft:zombie").max(),"the bulky beasts stack a taller muster than the baseline");
        h.assertTrue(NativeSquads.rise("minecraft:spider").max()<NativeSquads.rise("minecraft:zombie").max(),"the crawlers stack flatter than the baseline");
        h.assertTrue(NativeSquads.rise("minecraft:spider").min()==NativeSquads.rise("minecraft:spider").max(),"the crawlers muster dead flat");
        h.assertTrue(NativeSquads.rise("minecraft:unknown").min()==-1&&NativeSquads.rise("minecraft:unknown").max()==1,"a species without its own rise keeps the baseline band");
        // A captain's muster also gated on one identical territory — two live captains within 48 blocks
        // blocked a third — so a hoglin's muster and a spider's muster were crowded out alike and no
        // captain species owned the ground it claimed. Each species now claims its own. Pure mapping,
        // so the assertions need no world.
        h.assertTrue(NativeSquads.territory("minecraft:hoglin").reach()>NativeSquads.territory("minecraft:zombie").reach()&&NativeSquads.territory("minecraft:hoglin").maxCaptains()<NativeSquads.territory("minecraft:zombie").maxCaptains(),"the heavy beasts hold a wider, sparser territory than the baseline");
        h.assertTrue(NativeSquads.territory("minecraft:spider").reach()<NativeSquads.territory("minecraft:zombie").reach()&&NativeSquads.territory("minecraft:spider").maxCaptains()>NativeSquads.territory("minecraft:zombie").maxCaptains(),"the crawlers pack a tighter, denser territory than the baseline");
        h.assertTrue(NativeSquads.territory("minecraft:unknown").reach()==48&&NativeSquads.territory("minecraft:unknown").maxCaptains()==2,"a species without its own territory keeps the baseline");
        // Every squad muster also searched on one identical budget — the same 96 candidate tries at one
        // identical 2-block minimum spacing — so a hoglin's ranks packed exactly as tight as a spider's.
        // Each species now searches its own way. Pure mapping, so the assertions need no world.
        h.assertTrue(NativeSquads.muster("minecraft:hoglin").spacing()>NativeSquads.muster("minecraft:zombie").spacing()&&NativeSquads.muster("minecraft:hoglin").attempts()>NativeSquads.muster("minecraft:zombie").attempts(),"the bulky beasts need a wider berth and more tries than the baseline");
        h.assertTrue(NativeSquads.muster("minecraft:skeleton").spacing()>NativeSquads.muster("minecraft:husk").spacing(),"the ranged family needs a wider berth than the light undead");
        h.assertTrue(NativeSquads.muster("minecraft:spider").spacing()<NativeSquads.muster("minecraft:zombie").spacing()&&NativeSquads.muster("minecraft:spider").attempts()<NativeSquads.muster("minecraft:zombie").attempts(),"the crawlers pack tightest on the smallest budget");
        h.assertTrue(NativeSquads.muster("minecraft:unknown").attempts()==96&&NativeSquads.muster("minecraft:unknown").spacing()==2.0,"a species without its own muster keeps the baseline");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeSquad");
    }
}
