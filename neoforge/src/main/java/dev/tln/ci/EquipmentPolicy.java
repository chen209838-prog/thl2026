package dev.tln.ci;

import java.util.Optional;
import java.util.regex.Pattern;

/** Same provisional stage cap and region weighting as alpha.6. No item mutation. */
public final class EquipmentPolicy {
    private static final int[][] QUALITY={{80,18,2},{65,30,5},{45,40,15},{25,45,30},{10,40,50}};
    private static final Pattern GEAR=Pattern.compile("^minecraft:(netherite|diamond|golden)_(sword|axe|pickaxe|shovel|hoe|helmet|chestplate|leggings|boots)$");
    private EquipmentPolicy() {}
    public static int stage(int value){return Math.clamp(value,0,2);}
    public static int tier(int value){return Math.clamp(value,1,5);}
    public static int quality(int tier,int roll){
        if(roll<0||roll>=100)throw new IllegalArgumentException("roll");
        int[] w=QUALITY[tier(tier)-1];
        return roll<w[0]?0:roll<w[0]+w[1]?1:2;
    }
    public static Optional<String> replacement(String item,int stage){
        stage=stage(stage);
        if(item.equals("minecraft:trident")&&stage==0)return Optional.of("minecraft:iron_sword");
        var m=GEAR.matcher(item);
        if(!m.matches())return Optional.empty();
        int required=m.group(1).equals("netherite")?2:1;
        return required<=stage?Optional.empty():Optional.of("minecraft:"+(stage==0?"iron":"diamond")+"_"+m.group(2));
    }
}
