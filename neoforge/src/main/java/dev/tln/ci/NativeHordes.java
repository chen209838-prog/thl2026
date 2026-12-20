package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import org.slf4j.Logger;

/**
 * The Hordes, reworked onto the native foundation: a midnight invasion every few game days that
 * spawns a growing ring of hostiles around every overworld player, locks beds while it is active
 * and lets a horde undead raise its fallen victims as zombie villagers. It adds no base attribute
 * and writes no damage of its own — the spawned mobs fight with their own vanilla AI, the bed lock
 * only reuses the vanilla NOT_SAFE problem and the infection only spawns a vanilla ZombieVillager —
 * and it is inert unless the opt-in lab is active (see {@link NativeRoleHooks}).
 */
public final class NativeHordes {
    private static final Logger LOGGER=LogUtils.getLogger();
    /** Invasion-spawned mobs carry this so a later kill can be attributed back to the horde. */
    static final String TAG="tln_ci_horde";
    private static final int FIRST_DAY=10,NIGHT=18000,DAWN=23000,INVASION_TICKS=6000;
    private static final String[] EARLY={"minecraft:zombie"};
    private static final String[] MID={"minecraft:zombie","minecraft:husk","minecraft:skeleton"};
    private static final String[] LATE={"minecraft:zombie","minecraft:husk","minecraft:skeleton","minecraft:spider","minecraft:creeper"};
    private long lastFiredDay=-1,invasionUntil=-1;

    /** Lab-only by default; the {@code tln.ci.disableHordes} switch lets it be dropped without removing the lab. */
    static boolean enabled(){return NativeConfig.feature("tln.ci.disableHordes",NativeConfig.HORDES);}
    static int period(){int p=Integer.getInteger("tln.ci.hordePeriod",10);return p<1?1:p;}

    // The whole schedule is pure arithmetic on the raw day time so a GameTest can assert it with no
    // world: day and time-of-day split the 24000-tick clock, a wave lands on a fixed cadence anchored
    // at FIRST_DAY, and the invasion only opens inside the midnight window so a restart at dawn never
    // pours a wave into daylight. Pure mapping; the driver below still owns every world write.
    static long day(long dayTime){return Math.floorDiv(dayTime,24000L);}
    static long timeOfDay(long dayTime){return Math.floorMod(dayTime,24000L);}
    static boolean waveNight(long day){return day>=FIRST_DAY&&(day-FIRST_DAY)%period()==0;}
    static int waveIndex(long day){return day<FIRST_DAY?-1:(int)((day-FIRST_DAY)/period())+1;}
    static boolean windowOpen(long dayTime){long t=timeOfDay(dayTime);return t>=NIGHT&&t<DAWN;}
    /** Waves grow and widen with their index, then cap so a late game never snowballs without bound. */
    static int waveSize(int index){return Math.min(6+Math.max(0,index-1)*2,24);}
    static double ringRadius(int index){return Math.min(14+Math.max(0,index-1)*2,24);}
    static String[] composition(int index){return index<=1?EARLY:index==2?MID:LATE;}
    static boolean invading(long now,long until){return now<until;}
    /** Beds lock exactly while an invasion is live; a pure mapper so the sleep hook stays trivial. */
    static boolean lockBeds(boolean invading){return invading;}
    private static EntityType<?> type(String id){
        return switch(id){
            case "minecraft:zombie"->EntityType.ZOMBIE;
            case "minecraft:husk"->EntityType.HUSK;
            case "minecraft:skeleton"->EntityType.SKELETON;
            case "minecraft:spider"->EntityType.SPIDER;
            case "minecraft:creeper"->EntityType.CREEPER;
            default->null;
        };
    }

    /**
     * Spawn one horde mob at an exact position and brand it with {@link #TAG}. Placement checks stay
     * with the caller; this only reuses the vanilla spawn path so no attribute or AI is replaced.
     */
    static Mob spawnOne(ServerLevel level,BlockPos pos,String id){
        EntityType<?> type=type(id);
        if(type==null)return null;
        var spawned=type.spawn(level,pos,MobSpawnType.EVENT);
        if(spawned instanceof Mob mob)mob.getPersistentData().putBoolean(TAG,true);
        return spawned instanceof Mob mob?mob:null;
    }

    /** Ring a wave around a point, using the loaded surface only and never forcing a chunk load. */
    int spawn(ServerLevel level,Vec3 center,int index){
        int placed=0;String[] ids=composition(index);double base=ringRadius(index);
        for(int i=0, size=waveSize(index);i<size;i++){
            double ang=level.getRandom().nextDouble()*Math.PI*2,r=base*(0.75+level.getRandom().nextDouble()*0.5);
            int x=(int)Math.floor(center.x+Math.cos(ang)*r),z=(int)Math.floor(center.z+Math.sin(ang)*r);
            BlockPos probe=new BlockPos(x,0,z);
            if(!level.hasChunkAt(probe)||!level.getWorldBorder().isWithinBounds(probe))continue;
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            if(y<=level.getMinBuildHeight()+1)continue;
            if(spawnOne(level,new BlockPos(x,y,z),ids[i%ids.length])!=null)placed++;
        }
        return placed;
    }

    /** Once per cadence day, on the midnight tick, pour one wave around every overworld player. */
    void tick(MinecraftServer server){
        if(!enabled())return;
        ServerLevel level=server.overworld();
        long dayTime=level.getDayTime(),day=day(dayTime);
        if(!waveNight(day)||!windowOpen(dayTime)||lastFiredDay==day)return;
        lastFiredDay=day;
        int index=waveIndex(day),placed=0;
        for(ServerPlayer player:server.getPlayerList().getPlayers()){
            if(!player.level().dimension().equals(Level.OVERWORLD))continue;
            placed+=spawn((ServerLevel)player.level(),player.position(),index);
        }
        invasionUntil=server.getTickCount()+INVASION_TICKS;
        if(placed>0)server.getPlayerList().broadcastSystemMessage(Component.literal("尸潮来袭 · 第 "+index+" 波 · "+placed+" 只"),false);
        LOGGER.info("TLN horde wave {} spawned {} at day {}",index,placed,day);
    }

    /** Lock every overworld bed while a wave is live; no problem is set outside the invasion. */
    void sleep(CanPlayerSleepEvent event){
        if(!enabled())return;
        MinecraftServer server=event.getEntity().getServer();
        if(server==null)return;
        if(event.getEntity().level().dimension().equals(Level.OVERWORLD)&&lockBeds(invading(server.getTickCount(),invasionUntil)))
            event.setProblem(Player.BedSleepingProblem.NOT_SAFE);
    }

    /** A horde undead that fells a villager raises a zombie villager that keeps the villager's data. */
    void death(LivingDeathEvent event){
        if(!enabled())return;
        if(!(event.getEntity() instanceof Villager villager)||!(villager.level() instanceof ServerLevel level))return;
        if(!(event.getSource().getEntity() instanceof Mob killer)||!killer.getPersistentData().getBoolean(TAG))return;
        ZombieVillager risen=EntityType.ZOMBIE_VILLAGER.spawn(level,villager.blockPosition(),MobSpawnType.EVENT);
        if(risen!=null){risen.setVillagerData(villager.getVillagerData());risen.getPersistentData().putBoolean(TAG,true);}
    }

    void clear(){lastFiredDay=-1;invasionUntil=-1;}
}
