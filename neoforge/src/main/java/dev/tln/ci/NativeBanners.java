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
        int every=raiseEvery(NativeBosses.id(mob));
        if(Math.floorMod(tick,every)!=Math.floorMod(mob.getUUID().hashCode(),every)||flags.size()>=64||flags.containsKey(mob.getUUID())||!mob.isAlive()||!captain(mob,registry)||!mob.getPersistentData().getBoolean(NativeEquipment.DONE)||!(mob.level() instanceof ServerLevel level))return;
        var display=EntityType.ITEM_DISPLAY.create(level);if(display==null)return;
        try{
            String species=NativeBosses.id(mob);var d=display(species);
            var n=new CompoundTag();var item=new CompoundTag();item.putString("id","minecraft:"+COLORS.getOrDefault(species,"gray")+"_banner");item.putInt("count",1);
            n.put("item",item);n.putString("item_display","fixed");n.putString("billboard","fixed");n.putInt("teleport_duration",d.glide());n.putFloat("view_range",(float)d.view());
            display.load(n);display.getPersistentData().putUUID(OWNER,mob.getUUID());
            pose(mob,display);creating.add(display.getUUID());
            if(level.addFreshEntity(display))flags.put(mob.getUUID(),new Flag(mob,display));
        }catch(RuntimeException e){display.discard();LOGGER.warn("TLN flag: {}",e.toString());}
        finally{creating.remove(display.getUUID());}
    }
    // Every captain used to fly its standard at the identical stance: one shared back offset and one
    // shared height, so a zombie's flag and a hoglin's hung the same way. Each species now plants its
    // own — the heavy beasts carry a taller standard set further back, the ranged captains a mid
    // standard, the crawlers a low tucked banner. Pure mapping so a test can assert the species
    // differ; only the display entity's pose is moved and no equipment slot, drop or client mod is
    // involved.
    record Stance(double back,double height){}
    static Stance stance(String species){
        return switch(species){
            case "minecraft:hoglin"->new Stance(1.30,.94);
            case "minecraft:zoglin"->new Stance(1.28,.92);
            case "minecraft:guardian"->new Stance(1.20,.86);
            case "minecraft:piglin_brute"->new Stance(1.18,.88);
            case "minecraft:wither_skeleton"->new Stance(1.14,.90);
            case "minecraft:shulker"->new Stance(1.12,.90);
            case "minecraft:blaze"->new Stance(1.10,.92);
            case "minecraft:zombified_piglin"->new Stance(1.08,.84);
            case "minecraft:piglin"->new Stance(1.06,.82);
            case "minecraft:witch"->new Stance(1.05,.78);
            case "minecraft:pillager"->new Stance(1.04,.82);
            case "minecraft:evoker"->new Stance(1.02,.80);
            case "minecraft:zombie"->new Stance(1.00,.78);
            case "minecraft:drowned"->new Stance(1.00,.76);
            case "minecraft:husk"->new Stance(.98,.80);
            case "minecraft:zombie_villager"->new Stance(.96,.78);
            case "minecraft:skeleton"->new Stance(.94,.86);
            case "minecraft:stray"->new Stance(.92,.88);
            case "minecraft:bogged"->new Stance(.90,.84);
            case "minecraft:breeze"->new Stance(.88,.82);
            case "minecraft:spider"->new Stance(.86,.62);
            case "minecraft:cave_spider"->new Stance(.84,.60);
            default->new Stance(1.00,.78);
        };
    }
    // Every captain used to open its standard with the identical item-display settings: one shared
    // teleport glide and one shared view range, so a hoglin's banner and a spider's read the same to
    // nearby players. Each species now flies its own display signature — the heavy beasts let their
    // standard glide into place slowly and stay legible from further off, the crawlers snap theirs in
    // and cull sooner. Pure mapping so a test can assert the species differ; only the display entity's
    // NBT is written and no equipment slot, drop or client mod is involved.
    record DisplaySpec(int glide,double view){}
    static DisplaySpec display(String species){
        return switch(species){
            case "minecraft:hoglin"->new DisplaySpec(10,1.05);
            case "minecraft:zoglin"->new DisplaySpec(10,1.02);
            case "minecraft:guardian"->new DisplaySpec(9,1.00);
            case "minecraft:piglin_brute"->new DisplaySpec(9,.98);
            case "minecraft:wither_skeleton"->new DisplaySpec(8,.96);
            case "minecraft:shulker"->new DisplaySpec(8,.94);
            case "minecraft:blaze"->new DisplaySpec(7,.92);
            case "minecraft:zombified_piglin"->new DisplaySpec(7,.90);
            case "minecraft:piglin"->new DisplaySpec(6,.88);
            case "minecraft:witch"->new DisplaySpec(6,.86);
            case "minecraft:pillager"->new DisplaySpec(6,.84);
            case "minecraft:evoker"->new DisplaySpec(5,.82);
            case "minecraft:husk"->new DisplaySpec(4,.80);
            case "minecraft:zombie_villager"->new DisplaySpec(4,.78);
            case "minecraft:skeleton"->new DisplaySpec(4,.76);
            case "minecraft:zombie"->new DisplaySpec(5,.75);
            case "minecraft:drowned"->new DisplaySpec(5,.74);
            case "minecraft:stray"->new DisplaySpec(3,.72);
            case "minecraft:bogged"->new DisplaySpec(3,.70);
            case "minecraft:breeze"->new DisplaySpec(3,.68);
            case "minecraft:spider"->new DisplaySpec(2,.64);
            case "minecraft:cave_spider"->new DisplaySpec(2,.62);
            default->new DisplaySpec(5,.75);
        };
    }
    // Every captain used to open its standard on one identical twenty-tick poll (a shared
    // `floorMod(tick,20)` gate), so a hoglin's banner and a spider's were first raised on the exact
    // same beat. Each species now opens its own on its own cadence — the heavy beasts raise their
    // standard slowest, the crawlers snap theirs up soonest — while any other captain keeps the
    // baseline. Pure mapping so a test can assert the species differ; only the display entity's
    // creation poll moves and no equipment slot, drop or client mod is involved.
    static int raiseEvery(String species){
        return switch(species){
            case "minecraft:hoglin","minecraft:zoglin"->28;   // the beasts raise their standard slowest
            case "minecraft:guardian"->26;
            case "minecraft:spider","minecraft:cave_spider"->14; // the crawlers snap theirs up soonest
            default->20;                                        // any other captain keeps the baseline
        };
    }
    // Every captain also re-posed its raised standard on one identical five-tick poll (a shared
    // `tick%5` gate), so a hoglin's banner and a spider's were dragged back onto their bearer's back
    // on the exact same beat and none followed its captain faster than the rest. Each species now
    // re-poses its own on its own cadence — the crawlers snap their standard to their back soonest,
    // the ranged family next, the beasts drag their heavy standard along slowest — while any other
    // captain keeps the five-tick baseline. Pure mapping so a test can assert the species differ; only
    // the display entity's follow poll moves and no equipment slot, drop or client mod is involved.
    static int followEvery(String species){
        return switch(species){
            case "minecraft:spider","minecraft:cave_spider"->3;                   // the crawlers follow their standard soonest
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->4;    // the ranged family next
            case "minecraft:piglin","minecraft:piglin_brute","minecraft:wither_skeleton","minecraft:zombified_piglin","minecraft:blaze"->6;
            case "minecraft:guardian"->7;
            case "minecraft:hoglin","minecraft:zoglin"->8;                        // the beasts drag their heavy standard along slowest
            default->5;                                                          // any other captain keeps the baseline
        };
    }
    // Every captain also footed its standard on the identical base: one shared minimum standoff
    // (`.34`) and one shared share of its own width (`.48`), so a hoglin's pole and a spider's stood
    // off the same footing regardless of bulk. Each species now plants its own anchor — the broad
    // beasts hold their standard off a wider, taller base, the crawlers tuck theirs in tight and low —
    // while any other captain keeps the baseline. Pure mapping so a test can assert the species
    // differ; only the display entity's pose offset is moved and no equipment slot, drop or client mod
    // is involved.
    record Anchor(double min,double scale){}
    static Anchor anchor(String species){
        return switch(species){
            case "minecraft:hoglin"->new Anchor(.44,.66);           // the broad beast plants the widest base
            case "minecraft:zoglin"->new Anchor(.43,.64);
            case "minecraft:guardian"->new Anchor(.42,.62);
            case "minecraft:piglin_brute"->new Anchor(.41,.60);
            case "minecraft:wither_skeleton"->new Anchor(.40,.58);
            case "minecraft:shulker"->new Anchor(.39,.56);
            case "minecraft:blaze"->new Anchor(.38,.54);
            case "minecraft:zombified_piglin"->new Anchor(.37,.52);
            case "minecraft:piglin"->new Anchor(.365,.50);
            case "minecraft:witch"->new Anchor(.36,.49);
            case "minecraft:pillager"->new Anchor(.355,.47);
            case "minecraft:evoker"->new Anchor(.35,.46);
            case "minecraft:zombie"->new Anchor(.34,.48);           // the baseline anchor
            case "minecraft:drowned"->new Anchor(.335,.45);
            case "minecraft:husk"->new Anchor(.33,.44);
            case "minecraft:zombie_villager"->new Anchor(.325,.43);
            case "minecraft:skeleton"->new Anchor(.32,.42);
            case "minecraft:stray"->new Anchor(.315,.41);
            case "minecraft:bogged"->new Anchor(.31,.40);
            case "minecraft:breeze"->new Anchor(.30,.39);
            case "minecraft:spider"->new Anchor(.28,.36);           // the crawler tucks its standard in tight
            case "minecraft:cave_spider"->new Anchor(.27,.35);
            default->new Anchor(.34,.48);                           // any other captain keeps the baseline
        };
    }
    private static void pose(Mob mob,Display.ItemDisplay display){
        var st=stance(NativeBosses.id(mob));var an=anchor(NativeBosses.id(mob));
        double a=Math.toRadians(mob.getYRot()),back=Math.max(an.min(),mob.getBbWidth()*an.scale())*st.back();
        display.moveTo(mob.getX()+Math.sin(a)*back,mob.getY()+mob.getBbHeight()*st.height(),mob.getZ()-Math.cos(a)*back,mob.getYRot(),0);
    }
    void tick(int tick){
        for(int i=0;i<64&&!stale.isEmpty();i++){var e=stale.removeLast();if(!e.isRemoved())e.discard();}
        var it=flags.values().iterator();
        while(it.hasNext()){
            var f=it.next();var m=f.captain();var d=f.display();
            if(Math.floorMod(tick,followEvery(NativeBosses.id(m)))!=0)continue;
            if(!m.isAlive()||m.isRemoved()||!captain(m,CombatBootstrap.ROLES)||d.isRemoved()||m.level()!=d.level()||!(m.level() instanceof ServerLevel level)||!level.hasChunkAt(m.blockPosition())){
                it.remove();if(!d.isRemoved())d.discard();continue;
            }
            pose(m,d);
        }
    }
    void leave(Mob mob){var f=flags.remove(mob.getUUID());if(f!=null&&!f.display().isRemoved())f.display().discard();}
    void clear(){for(var f:flags.values())if(!f.display().isRemoved())f.display().discard();flags.clear();stale.clear();creating.clear();}
}
