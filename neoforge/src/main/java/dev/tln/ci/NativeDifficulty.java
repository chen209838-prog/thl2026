package dev.tln.ci;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Improved Mobs' time/region difficulty curve, reworked onto the native foundation: a mob's health,
 * damage, speed and knockback resistance all climb with the world stage, its region tier and the
 * running game day. It rides the vanilla attribute system rather than overwriting any base value —
 * every step is a named transient modifier on the spawn instance — so nothing here rewrites a
 * species' authored stats and the lab can be dropped without leaving a trace. The whole curve is a
 * pure mapping so a GameTest can assert it with no world; the driver only ever adds modifiers.
 */
public final class NativeDifficulty {
    public static final String DONE="tln_ci_native_difficulty_done";
    private NativeDifficulty(){}
    /** Lab-only by default; {@code tln.ci.disableDifficulty} drops just this slice. */
    static boolean enabled(){return NativeConfig.feature("tln.ci.disableDifficulty",NativeConfig.DIFFICULTY);}

    // Pure curve. Stage (0..2) and region tier (1..5) set the floor a mob spawns at; the game day adds
    // one further step every five days, so a late, deep world fields far tougher mobs than a fresh one
    // near spawn. Each part is monotone and bounded so a test can assert the climb never runs away.
    static int level(int stage,int tier,long day){
        int byStage=EquipmentPolicy.stage(stage)*2;      // 0 / 2 / 4
        int byTier=EquipmentPolicy.tier(tier)-1;         // 0..4
        int byDay=(int)Math.min(4,Math.max(0,day)/5);    // one step every five days, capped
        return byStage+byTier+byDay;                     // 0..12
    }
    static double health(int level){int l=Math.clamp(level,0,12);return 1.0+l*0.15;}
    static double damage(int level){int l=Math.clamp(level,0,12);return 1.0+l*0.10;}
    static double speed(int level){int l=Math.clamp(level,0,12);return 1.0+l*0.02;}
    static double resistance(int level){int l=Math.clamp(level,0,12);return Math.min(0.4,l*0.04);}

    static ResourceLocation id(String part){return ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID,part);}

    private static void ratio(Mob mob,Holder<Attribute> attribute,String part,double factor){
        if(factor<=1.0)return;
        AttributeInstance instance=mob.getAttribute(attribute);
        if(instance==null)return;
        instance.addOrUpdateTransientModifier(new AttributeModifier(id(part),factor-1.0,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
    private static void add(Mob mob,Holder<Attribute> attribute,String part,double amount){
        if(amount<=0)return;
        AttributeInstance instance=mob.getAttribute(attribute);
        if(instance==null)return;
        instance.addOrUpdateTransientModifier(new AttributeModifier(id(part),amount,AttributeModifier.Operation.ADD_VALUE));
    }

    /**
     * Apply the curve once, when a native mob finishes spawning. Every step is a transient modifier
     * named after its slot, so a repeat call on the same mob is idempotent and no base stat moves.
     */
    public static void apply(Mob mob,MobState state){
        if(!enabled())return;
        var n=mob.getPersistentData();
        if(n.getBoolean(DONE))return;
        n.putBoolean(DONE,true);
        long day=Math.floorDiv(mob.level().getDayTime(),24000L);
        int level=level(state.stage(),state.tier(),day);
        ratio(mob,Attributes.MAX_HEALTH,"difficulty_health",health(level));
        ratio(mob,Attributes.ATTACK_DAMAGE,"difficulty_damage",damage(level));
        ratio(mob,Attributes.MOVEMENT_SPEED,"difficulty_speed",speed(level));
        add(mob,Attributes.KNOCKBACK_RESISTANCE,"difficulty_resistance",resistance(level));
        if(health(level)>1.0)mob.setHealth(mob.getMaxHealth()); // a raised ceiling heals up to the new max
    }
}
