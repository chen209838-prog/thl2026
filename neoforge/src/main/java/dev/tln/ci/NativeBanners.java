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
    private record Flag(Mob captain,Display.ItemDisplay display,long raised,long lower){
        boolean signalling(){return lower>raised;}
    }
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
    private static CompoundTag bannerItem(String species) {
        String base = COLORS.getOrDefault(species, "gray");
        boolean light = Set.of("white", "yellow", "light_gray", "light_blue", "orange").contains(base);
        String edge = light ? "gray" : "black";
        String accent = light ? "brown" : "white";
        String crest = switch (species) {
            case "minecraft:drowned", "minecraft:guardian" -> "stripe_downleft";
            case "minecraft:skeleton", "minecraft:stray", "minecraft:bogged", "minecraft:wither_skeleton" -> "rhombus";
            case "minecraft:piglin", "minecraft:piglin_brute", "minecraft:zombified_piglin" -> "half_vertical";
            default -> "triangle_bottom";
        };
        var layers = new ListTag();
        layers.add(pattern("border", edge));
        layers.add(pattern("stripe_center", light ? "orange" : "light_gray"));
        layers.add(pattern(crest, accent));
        var components = new CompoundTag();
        components.put("minecraft:banner_patterns", layers);
        var item = new CompoundTag();
        item.putString("id", "minecraft:" + base + "_banner");
        item.putInt("count", 1);
        item.put("components", components);
        return item;
    }

    private static CompoundTag pattern(String name, String color) {
        var layer = new CompoundTag();
        layer.putString("pattern", "minecraft:" + name);
        layer.putString("color", color);
        return layer;
    }
    static boolean captain(Mob mob,RoleRegistry registry){
        var s=MobState.read(mob.getPersistentData()).orElse(null);
        return s!=null&&!s.extra()&&!mob.isBaby()&&registry.species(s.species()).filter(x->!x.leader().isEmpty()&&x.leader().equals(s.role())).isPresent();
    }
    void join(Entity entity){
        if(entity instanceof Display.ItemDisplay&&entity.getPersistentData().hasUUID(OWNER)&&!creating.contains(entity.getUUID()))stale.add(entity);
    }
    void consider(Mob mob,RoleRegistry registry,int tick){
        if(Math.floorMod(tick,20)==Math.floorMod(mob.getUUID().hashCode(),20))ensure(mob,registry);
    }
    private Flag ensure(Mob mob,RoleRegistry registry){
        if(!mob.isAlive()||!captain(mob,registry)||!mob.getPersistentData().getBoolean(NativeEquipment.DONE)
                ||!(mob.level() instanceof ServerLevel level))return null;
        UUID owner=mob.getUUID();
        var previous=flags.get(owner);
        if(previous!=null){
            if(previous.captain()==mob&&!previous.display().isRemoved()&&previous.display().level()==level)return previous;
            flags.remove(owner);
            if(!previous.display().isRemoved())previous.display().discard();
        }
        if(flags.size()>=64)return null;
        var display=EntityType.ITEM_DISPLAY.create(level);if(display==null)return null;
        try{
            var n=new CompoundTag();
            n.put("item",bannerItem(NativeBosses.id(mob)));n.putString("item_display","fixed");n.putString("billboard","fixed");n.putInt("teleport_duration",5);n.putFloat("view_range",.75f);
            display.load(n);display.getPersistentData().putUUID(OWNER,mob.getUUID());
            var flag=new Flag(mob,display,0,0);
            pose(flag,level.getGameTime());creating.add(display.getUUID());
            if(level.addFreshEntity(display)){flags.put(owner,flag);return flag;}
        }catch(RuntimeException e){display.discard();LOGGER.warn("TLN flag: {}",e.toString());}
        finally{creating.remove(display.getUUID());}
        return null;
    }
    boolean beginSignal(Mob mob,long now,long due){
        var flag=ensure(mob,CombatBootstrap.ROLES);
        if(flag==null)return false;
        var raised=new Flag(mob,flag.display(),now,due);
        flags.put(mob.getUUID(),raised);
        pose(raised,now);
        mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
        return true;
    }
    boolean signalPresent(Mob mob){
        var flag=flags.get(mob.getUUID());
        return flag!=null&&flag.captain()==mob&&flag.signalling()&&!flag.display().isRemoved()
                &&flag.display().level()==mob.level();
    }
    void endSignal(Mob mob){
        var raised=flags.get(mob.getUUID());
        if(raised==null||raised.captain()!=mob||!raised.signalling()||raised.display().isRemoved())return;
        var idle=new Flag(mob,raised.display(),0,0);
        flags.put(mob.getUUID(),idle);
        pose(idle,mob.level().getGameTime());
    }
    private static void pose(Flag flag,long now){
        var mob=flag.captain();
        var display=flag.display();
        double a=Math.toRadians(mob.getYRot()),back=Math.min(.24,mob.getBbWidth()*.33);
        if(flag.signalling()){
            double progress=Math.clamp((double)(now-flag.raised())/(flag.lower()-flag.raised()),0,1);
            double sweep=Math.sin(progress*Math.PI*2);
            double side=Math.max(.45,mob.getBbWidth()*.6)+sweep*.15;
            display.moveTo(mob.getX()+Math.cos(a)*side-Math.sin(a)*.24,
                    mob.getY()+mob.getBbHeight()+.29,mob.getZ()+Math.sin(a)*side+Math.cos(a)*.24,
                    mob.getYRot()+(float)(35*sweep),-25);
            return;
        }
        display.moveTo(mob.getX()+Math.sin(a)*back,mob.getY()+mob.getBbHeight()+.08,mob.getZ()-Math.cos(a)*back,mob.getYRot(),0);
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
            pose(f,level.getGameTime());
        }
    }
    void leave(Mob mob){var f=flags.remove(mob.getUUID());if(f!=null&&!f.display().isRemoved())f.display().discard();}
    void clear(){for(var f:flags.values())if(!f.display().isRemoved())f.display().discard();flags.clear();stale.clear();creating.clear();}
}
