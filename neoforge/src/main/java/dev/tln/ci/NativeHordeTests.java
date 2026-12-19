package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeHordeTests {
    private static final Logger LOGGER=LogUtils.getLogger();
    @GameTest(template="smoke",timeoutTicks=100)
    public static void nativeHordeInvasion(GameTestHelper h){
        // The whole schedule is pure arithmetic, so it is asserted with no world at all.
        h.assertTrue(NativeHordes.day(47000)==1&&NativeHordes.timeOfDay(47000)==23000,"the raw clock splits into day and time-of-day");
        h.assertTrue(!NativeHordes.waveNight(9)&&NativeHordes.waveNight(10)&&!NativeHordes.waveNight(11)&&NativeHordes.waveNight(20)
            &&NativeHordes.waveIndex(10)==1&&NativeHordes.waveIndex(20)==2,"a wave lands on the fixed cadence and numbers each wave");
        h.assertTrue(NativeHordes.waveSize(2)>NativeHordes.waveSize(1)&&NativeHordes.waveSize(10)==NativeHordes.waveSize(11)
            &&NativeHordes.ringRadius(3)>NativeHordes.ringRadius(1),"later waves grow then cap");
        h.assertTrue(NativeHordes.composition(1).length<NativeHordes.composition(3).length,"later waves widen their roster");
        h.assertTrue(NativeHordes.windowOpen(19000)&&!NativeHordes.windowOpen(1000)&&!NativeHordes.windowOpen(23500),"only the midnight window opens");
        h.assertTrue(NativeHordes.invading(100,200)&&!NativeHordes.invading(200,100)&&NativeHordes.lockBeds(true)&&!NativeHordes.lockBeds(false),"the invasion window locks beds and closes");
        // A wave mob carries the horde brand so a later kill can be attributed back to it.
        var mob=NativeHordes.spawnOne(h.getLevel(),h.absolutePos(new BlockPos(2,2,2)),"minecraft:zombie");
        h.assertTrue(mob!=null&&mob.getType()==EntityType.ZOMBIE&&mob.getPersistentData().getBoolean(NativeHordes.TAG),"a horde spawn is tagged");
        // A villager felled by a horde undead rises as a zombie villager that keeps its profession.
        var villager=h.spawnWithNoFreeWill(EntityType.VILLAGER,new BlockPos(3,1,3));
        var killer=h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(1,1,1));
        killer.getPersistentData().putBoolean(NativeHordes.TAG,true);
        var profession=villager.getVillagerData().getProfession();
        new NativeHordes().death(new LivingDeathEvent(villager,h.getLevel().damageSources().mobAttack(killer)));
        var risen=h.getLevel().getEntitiesOfClass(ZombieVillager.class,villager.getBoundingBox().inflate(4));
        h.assertTrue(!risen.isEmpty()&&risen.get(0).getVillagerData().getProfession()==profession
            &&risen.get(0).getPersistentData().getBoolean(NativeHordes.TAG),"the infected villager rises branded with its profession");
        h.succeed();LOGGER.info("TLN_GAMETEST_PASS nativeHordeInvasion");
    }
}
