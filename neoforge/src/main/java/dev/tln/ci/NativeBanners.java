package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.slf4j.Logger;
import java.util.*;

/** Server-side vanilla item displays; no equipment slot, drops or client mod needed. */
public final class NativeBanners {
    private static final Logger LOGGER=LogUtils.getLogger();
    static final String OWNER="tln_ci_native_banner_owner";
    private record Flag(Mob captain,Display.ItemDisplay display){}
    private final Map<UUID,Flag> flags=new LinkedHashMap<>();
    private final Set<UUID> creating=new HashSet<>();
    private final List<Entity> stale=new ArrayList<>();
    private static final Map<String,String> COLORS=Map.ofEntries(
        Map.entry("minecraft:zombie","red"),Map.entry("minecraft:husk","orange"),Map.entry("minecraft:drowned","cyan"),
        Map.entry("minecraft:zombie_villager","red"),Map.entry("minecraft:skeleton","white"),Map.entry("minecraft:stray","light_blue"),
        Map.entry("minecraft:bogged","green"),Map.entry("minecraft:spider","purple"),Map.entry("minecraft:cave_spider","purple"),
        Map.entry("minecraft:pillager","gray"),Map.entry("minecraft:piglin","yellow"),Map.entry("minecraft:piglin_brute","yellow"),
        Map.entry("minecraft:wither_skeleton","black"),Map.entry("minecraft:blaze","orange"),Map.entry("minecraft:hoglin","red"),
        Map.entry("minecraft:zoglin","brown"),Map.entry("minecraft:zombified_piglin","brown"),Map.entry("minecraft:guardian","cyan"),
        Map.entry("minecraft:shulker","magenta"),Map.entry("minecraft:breeze","light_gray"));
    static boolean captain(Mob mob,RoleRegistry registry){
        var s=MobState.read(mob.getPersistentData()).orElse(null);
        return s!=null&&!s.extra()&&!mob.isBaby()&&registry.species(s.species()).filter(x->!x.leader().isEmpty()&&x.leader().equals(s.role())).isPresent();
    }
    void join(Entity entity){
        if(entity instanceof Display.ItemDisplay&&entity.getPersistentData().hasUUID(OWNER)&&!creating.contains(entity.getUUID()))stale.add(entity);
    }
    void consider(Mob mob,RoleRegistry registry,int tick){
        if(Math.floorMod(tick,20)!=Math.floorMod(mob.getUUID().hashCode(),20)||flags.size()>=64||flags.containsKey(mob.getUUID())||!mob.isAlive()||!captain(mob,registry)||!mob.getPersistentData().getBoolean(NativeEquipment.DONE)||!(mob.level() instanceof ServerLevel level))return;
        var display=EntityType.ITEM_DISPLAY.create(level);if(display==null)return;
        try{
            var n=new CompoundTag();var item=new CompoundTag();item.putString("id","minecraft:"+COLORS.getOrDefault(NativeBosses.id(mob),"gray")+"_banner");item.putInt("count",1);
            n.put("item",item);n.putString("item_display","fixed");n.putString("billboard","fixed");n.putInt("teleport_duration",5);n.putFloat("view_range",.75f);
            display.load(n);display.getPersistentData().putUUID(OWNER,mob.getUUID());
            pose(mob,display);creating.add(display.getUUID());
            if(level.addFreshEntity(display))flags.put(mob.getUUID(),new Flag(mob,display));
        }catch(RuntimeException e){display.discard();LOGGER.warn("TLN flag: {}",e.toString());}
        finally{creating.remove(display.getUUID());}
    }
    private static void pose(Mob mob,Display.ItemDisplay display){
        double a=Math.toRadians(mob.getYRot()),back=Math.max(.34,mob.getBbWidth()*.48);
        display.moveTo(mob.getX()+Math.sin(a)*back,mob.getY()+mob.getBbHeight()*.78,mob.getZ()-Math.cos(a)*back,mob.getYRot(),0);
    }
    void tick(int tick){
        for(int i=0;i<64&&!stale.isEmpty();i++){var e=stale.removeLast();if(!e.isRemoved())e.discard();}
        if(tick%5!=0)return;
        var it=flags.values().iterator();
        while(it.hasNext()){
            var f=it.next();var m=f.captain();var d=f.display();
            if(!m.isAlive()||m.isRemoved()||!captain(m,CombatBootstrap.ROLES)||d.isRemoved()||m.level()!=d.level()||!(m.level() instanceof ServerLevel level)||!level.hasChunkAt(m.blockPosition())){
                it.remove();if(!d.isRemoved())d.discard();continue;
            }
            pose(m,d);
        }
    }
    void leave(Mob mob){var f=flags.remove(mob.getUUID());if(f!=null&&!f.display().isRemoved())f.display().discard();}
    void clear(){for(var f:flags.values())if(!f.display().isRemoved())f.display().discard();flags.clear();stale.clear();creating.clear();}
}
