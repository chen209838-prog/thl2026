package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeRecruitmentSignalTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final NativeCommandConfig.Settings SETTINGS = new NativeCommandConfig.Settings(6,20,5,2,8,12,4,3);

    @GameTest(template = "smoke")
    public static void nativeRecruitmentSignal(GameTestHelper h) {
        var species = CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var captain = commander(h,species);
        var first = candidate(h,species,new BlockPos(1,1,1));
        var second = candidate(h,species,new BlockPos(3,1,3));
        var third = candidate(h,species,new BlockPos(3,1,1));
        var original = MobState.read(first.getPersistentData()).orElseThrow();
        var id = captain.getUUID();
        var data = new CombatWorldData();
        h.assertTrue(data.open(id),"command opened");
        h.assertTrue(NativeCommandConfig.SPEC.isLoaded(),"NeoForge loaded the registered server config");
        var bounded = new NativeCommandConfig.Settings(500,0,0,20,24,4,8,99);
        h.assertTrue(bounded.recruitRange()==48&&bounded.cooldownTicks()==20&&bounded.windupTicks()==5
                &&bounded.batchSize()==4&&bounded.interceptRange()==4&&bounded.returnRadius()==4
                &&bounded.verticalRange()==8,"runtime limits and guard distance ordering");
        var banners = new NativeBanners();
        var recruited = new ArrayList<Mob>();
        var orders = new NativeRecruitmentOrders(banners,recruited::add);
        long now = h.getLevel().getGameTime();
        try {
            h.assertTrue(orders.consider(captain,species,data,SETTINGS,now),"starts flag windup");
            var flag = flag(h,captain);
            var item = flag.saveWithoutId(new CompoundTag()).getCompound("item");
            var patterns = item.getCompound("components").getList("minecraft:banner_patterns", 10);
            h.assertTrue(item.getString("id").equals("minecraft:red_banner")
                    && flag.getY()>captain.getBoundingBox().maxY && patterns.size()==3
                    && patterns.getCompound(2).getString("pattern").equals("minecraft:triangle_bottom"),
                    "the raised banner carries the captain's actual woven pattern");
            orders.tick(now+4);
            h.assertTrue(data.memberCount()==0&&MobState.read(first.getPersistentData()).orElseThrow().equals(original)
                    &&recruited.isEmpty()&&orders.signalling(captain),"no role or seat change before due tick");
            h.assertTrue(!orders.consider(captain,species,data,SETTINGS,now+4),"cannot queue overlapping signals");
            orders.tick(now+5);
            var selected = new ArrayList<>(List.of(first,second,third));
            selected.removeAll(recruited);
            h.assertTrue(recruited.size()==2&&selected.size()==1&&data.memberCount()==2
                    &&!data.vacant(id,"guard")&&!data.vacant(id,"guard#2"),"fills only two highest-priority seats on completion");
            h.assertTrue(flag(h,captain)==flag && flag.getY()>captain.getBoundingBox().maxY
                    && flag.getY()<captain.getBoundingBox().maxY+.2 && !orders.signalling(captain)
                    && item.equals(flag.saveWithoutId(new CompoundTag()).getCompound("item")),
                    "the same patterned banner returns to its overhead mount");
            orders.tick(now+6);
            h.assertTrue(recruited.size()==2&&data.memberCount()==2,"completion cannot repeat");
            h.assertTrue(!orders.consider(captain,species,data,SETTINGS,now+24),"post-signal cooldown applies");
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeRecruitmentSignal");
        } finally { banners.clear(); }
    }

    @GameTest(template = "smoke")
    public static void nativeRecruitmentSignalCancellation(GameTestHelper h) {
        var species = CombatBootstrap.ROLES.species("minecraft:zombie").orElseThrow();
        var captain = commander(h,species);
        var recruit = candidate(h,species,new BlockPos(1,1,1));
        var id = captain.getUUID();
        var data = new CombatWorldData();
        h.assertTrue(data.open(id),"command opened");
        var banners = new NativeBanners();
        var orders = new NativeRecruitmentOrders(banners,mob->{throw new AssertionError("invalid offer completed");});
        var pos = recruit.position();
        long now = h.getLevel().getGameTime();
        Consumer<LivingDamageEvent.Post> damage = event -> {
            if (event.getEntity()==captain && event.getNewDamage()>0) orders.cancel(captain);
        };
        try {
            h.assertTrue(orders.consider(captain,species,data,SETTINGS,now),"first signal starts");
            recruit.setPos(captain.getX()+7, pos.y, pos.z);
            orders.tick(now+5);
            h.assertTrue(data.memberCount()==0&&!orders.signalling(captain),"out-of-range offer revalidated");
            recruit.setPos(pos.x,pos.y,pos.z);
            var saved = captain.saveWithoutId(new CompoundTag());
            captain.load(saved.copy());
            h.assertTrue(!orders.consider(captain,species,data,SETTINGS,now+24),"cooldown survives entity NBT");

            long second = now+25;
            h.assertTrue(orders.consider(captain,species,data,SETTINGS,second),"eligible again at cooldown boundary");
            NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class,damage);
            try {
                h.assertTrue(captain.hurt(h.getLevel().damageSources().generic(),1),"genuine incoming damage");
                h.assertTrue(!orders.signalling(captain)&&flag(h,captain).getY()<captain.getBoundingBox().maxY+.2,
                        "damage interruption lowers the flag");
            } finally { NeoForge.EVENT_BUS.unregister(damage); }
            orders.tick(second+5);
            h.assertTrue(data.memberCount()==0&&!orders.consider(captain,species,data,SETTINGS,second+24),
                    "interrupted signal neither claims a seat nor bypasses cooldown");

            long third = second+25;
            h.assertTrue(orders.consider(captain,species,data,SETTINGS,third),"third signal starts");
            UUID competing = UUID.randomUUID();
            h.assertTrue(data.claim(id,"guard",competing,species.seats().keySet()),"seat taken during windup");
            orders.tick(third+5);
            h.assertTrue(data.owns(id,"guard",competing)&&data.recruitment(recruit.getUUID())==null,
                    "completion cannot overwrite the seat or silently select a different vacancy");

            long fourth = third+25;
            h.assertTrue(orders.consider(captain,species,data,SETTINGS,fourth),"next vacant guard seat starts");
            captain.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            orders.tick(fourth+5);
            h.assertTrue(data.hasSquad(id)&&data.vacant(id,"guard#2")&&!orders.signalling(captain),
                    "unloading cancels windup and preserves the squad");
            h.succeed();
            LOGGER.info("TLN_GAMETEST_PASS nativeRecruitmentSignalCancellation");
        } finally { banners.clear(); }
    }

    private static Mob commander(GameTestHelper h,RoleRegistry.Species species) {
        var captain = h.spawnWithNoFreeWill(EntityType.ZOMBIE,new BlockPos(2,1,2));
        captain.setBaby(false);
        new MobState(species.id(),species.leader(),1,3,Optional.of(captain.getUUID()),false)
                .write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        captain.getPersistentData().putBoolean(NativeSquads.LIVE,true);
        return captain;
    }

    private static Mob candidate(GameTestHelper h,RoleRegistry.Species species,BlockPos pos) {
        var recruit = h.spawnWithNoFreeWill(EntityType.ZOMBIE,pos);
        recruit.setBaby(false);
        new MobState(species.id(),"",0,2,Optional.empty(),false).write(recruit.getPersistentData());
        recruit.getPersistentData().putBoolean(NativeEquipment.DONE,true);
        return recruit;
    }

    private static Display.ItemDisplay flag(GameTestHelper h,Mob captain) {
        var flags = h.getLevel().getEntitiesOfClass(Display.ItemDisplay.class,captain.getBoundingBox().inflate(4),
                display -> display.getPersistentData().hasUUID(NativeBanners.OWNER)
                        &&display.getPersistentData().getUUID(NativeBanners.OWNER).equals(captain.getUUID()));
        h.assertTrue(flags.size()==1,"exactly one command banner");
        return flags.getFirst();
    }
}
