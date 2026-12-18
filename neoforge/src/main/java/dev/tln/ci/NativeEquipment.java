package dev.tln.ci;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import java.util.*;
import net.minecraft.util.RandomSource;

/** One-time spawn equipment; plan before mutation. No base attribute edits. */
public final class NativeEquipment {
    public static final String DONE="tln_ci_native_equipment_done";
    private static final EquipmentSlot[] ARMOR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final EquipmentSlot[] ALL={EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND,EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final String[] SUFFIX={"helmet","chestplate","leggings","boots"};
    private static final double[][] PROB={{.2,.1,.1,.1},{.4,.3,.25,.25},{.6,.5,.45,.45},{.85,.75,.7,.7},{1,1,1,1}};
    private static final String[][] WEAPON={{"wooden","stone","iron"},{"stone","iron","diamond"},{"iron","diamond","netherite"}};
    private static final String[][] ARMOR_MAT={{"leather","chainmail","iron"},{"chainmail","iron","diamond"},{"iron","diamond","netherite"}};
    private static final Set<String> TOOLS=Set.of("sword","axe","pickaxe","shovel");
    private NativeEquipment(){}
    private static ItemStack item(String id){
        if(id.isEmpty())return ItemStack.EMPTY;
        var result=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.contains(":")?id:"minecraft:"+id)));
        if(result.isEmpty())throw new IllegalArgumentException("Unknown equipment "+id);
        return result;
    }
    // The one-time spawn loadout gave every species the same armour chances: the plating table (PROB)
    // was keyed on the tier and slot and nudged only by the role's armour class, so a zombie guard and
    // a skeleton guard of the same tier rolled the exact same plating. Each species now carries its own
    // plating bias — the nether rank-and-file and the zombies strap on more, the ranged skeleton family
    // wears less — while an unknown species keeps the baseline. Pure mapping so a test can assert the
    // species differ; the bias only nudges the same random roll and no attribute or damage is written.
    record Plating(double bias){}
    static Plating plating(String species){
        return switch(species){
            case "minecraft:piglin","minecraft:piglin_brute"->new Plating(.14);
            case "minecraft:zombie","minecraft:husk","minecraft:drowned","minecraft:zombie_villager"->new Plating(.08);
            case "minecraft:vindicator","minecraft:pillager"->new Plating(.05);
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->new Plating(-.10);
            default->new Plating(0);
        };
    }
    // The one-time spawn loadout nudged the armour roll by the role's armour class with one shared
    // inline pair — a bare `chance+.18` ceiling for the heavy plate and a bare `chance*=.75` with a
    // quality cap for the light kit — so every heavy role rolled the exact same plate bonus and every
    // light role the exact same scale no matter which guard it was. Each armour class now carries its
    // own authored bias and quality ceiling: the heavy guard straps on the most plate, the light
    // skirmisher scales its chance down and caps the rolled quality, and any other class keeps the
    // baseline. Pure mapping so a test can assert the classes differ; the bias only nudges the same
    // random roll and writes no slot, attribute or damage.
    record ArmorClass(double bias,double scale,int qualityCap){}
    static ArmorClass armorClass(String armor){
        return switch(armor){
            case "heavy"->new ArmorClass(.18,1,2); // the heavy guard straps on the most plate
            case "light"->new ArmorClass(0,.75,1); // the light skirmisher scales down and caps its quality
            default->new ArmorClass(0,1,2);        // any other armour class keeps the baseline
        };
    }
    private static String weapon(String name,int stage,int tier,RandomSource random){
        if(TOOLS.contains(name))return WEAPON[stage][EquipmentPolicy.quality(tier,random.nextInt(100))]+"_"+name;
        if(name.equals("trident")&&stage==0)return WEAPON[stage][EquipmentPolicy.quality(tier,random.nextInt(100))]+"_sword";
        if(name.startsWith("golden_")&&stage==0)return "iron_"+name.substring(7);
        return name;
    }
    public static Map<EquipmentSlot,ItemStack> plan(Mob mob,RoleRegistry.Role role,MobState state,RandomSource random){
        Map<EquipmentSlot,ItemStack> p=new EnumMap<>(EquipmentSlot.class);
        if(role.armor().equals("none"))return p;
        int s=state.stage(),t=state.tier();
        String main=role.main();
        // Skeleton crossbow AI has not migrated: preserve a working bow rather than equip an inert weapon.
        if(mob instanceof AbstractSkeleton&&main.equals("crossbow"))main="bow";
        p.put(EquipmentSlot.MAINHAND,item(weapon(main,s,t,random)));
        p.put(EquipmentSlot.OFFHAND,item(weapon(role.off(),s,t,random)));
        for(int i=0;i<ARMOR.length;i++){
            ArmorClass ac=armorClass(role.armor());
            double chance=Math.min(1,(PROB[t-1][i]+plating(NativeBosses.id(mob)).bias()+ac.bias())*ac.scale());
            int q=Math.min(EquipmentPolicy.quality(t,random.nextInt(100)),ac.qualityCap());
            p.put(ARMOR[i],random.nextDouble()<chance?item(ARMOR_MAT[s][q]+"_"+SUFFIX[i]):ItemStack.EMPTY);
        }
        return p;
    }
    public static boolean applyOnce(Mob mob,MobState state,RoleRegistry.Species species){
        if(mob.getPersistentData().getBoolean(DONE))return false;
        var role=species.role(state.role());
        Map<EquipmentSlot,ItemStack> plan=role.map(r->plan(mob,r,state,mob.getRandom())).orElseGet(()->new EnumMap<>(EquipmentSlot.class));
        // Mark before mutation so an interrupted callback cannot hand out a second equipment set.
        mob.getPersistentData().putBoolean(DONE,true);
        for(var e:plan.entrySet()){mob.setItemSlot(e.getKey(),e.getValue());mob.setDropChance(e.getKey(),0);}
        if(!plan.isEmpty())mob.setCanPickUpLoot(false);
        enforceCap(mob,state.stage());
        return true;
    }
    public static void enforceCap(Mob mob,int stage){
        for(var slot:ALL){
            var old=mob.getItemBySlot(slot);if(old.isEmpty())continue;
            String id=BuiltInRegistries.ITEM.getKey(old.getItem()).toString();
            var replacement=EquipmentPolicy.replacement(id,stage);
            if(replacement.isEmpty())continue;
            var next=item(replacement.get());
            if(old.isDamageableItem()&&next.isDamageableItem()){
                double ratio=(double)old.getDamageValue()/Math.max(1,old.getMaxDamage());
                next.setDamageValue(Math.min(next.getMaxDamage()-1,(int)Math.floor(ratio*next.getMaxDamage())));
            }
            mob.setItemSlot(slot,next);mob.setDropChance(slot,0);
        }
    }
    // The periodic re-audit that strips any over-cap loadout (the hook's bare `floorMod(tick+hash,200)`
    // gate) ran on one identical two-hundred-tick poll for every species, so a zombie's over-cap plate
    // and a piglin's were re-capped on the exact same beat. Each species now re-checks its loadout on
    // its own cadence — the ranged skeleton family watches its cap soonest, the heavily plated husk
    // re-checks slowest — while any other species keeps the baseline. Pure mapping so a test can assert
    // the species differ; only the re-audit poll moves and the mapping writes no slot, drop or attribute.
    static int auditEvery(String species){
        return switch(species){
            case "minecraft:skeleton","minecraft:stray","minecraft:bogged"->160; // the ranged family watches its cap soonest
            case "minecraft:piglin","minecraft:piglin_brute"->170;               // the plunderers strip down soon after
            case "minecraft:husk"->240;                                          // the plated husk re-checks slowest
            default->200;                                                        // any other species keeps the baseline
        };
    }
}
