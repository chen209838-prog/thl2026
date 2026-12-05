package dev.tln.ci;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import java.util.*;

/** Conversion policy: existing role/stage persists, gear is not rerolled and no squad is regenerated. */
public final class NativeConversion {
    public static final String BUDGET_ROLE="tln_ci_native_budget_role",PENDING="tln_ci_native_pending";
    private static final Map<String,Map<String,String>> MAPPING=Map.of(
        "minecraft:piglin>minecraft:zombified_piglin",Map.of("captain","captain","assault","blood","crossbow","hunter","heavy","guard","hunter","revenge"),
        "minecraft:piglin_brute>minecraft:zombified_piglin",Map.of("captain","captain","berserker","revenge","guard","guard","breaker","blood","executioner","hunter"),
        "minecraft:hoglin>minecraft:zoglin",Map.of("chief","chief","ram","breaker","rage","rage","brood","shock","ambush","hunter")
    );
    private static final Set<String> SAME_ROLES=Set.of(
        "minecraft:husk>minecraft:zombie","minecraft:zombie>minecraft:drowned",
        "minecraft:skeleton>minecraft:stray","minecraft:zombie_villager>minecraft:zombie"
    );
    private NativeConversion(){}
    static String mapRole(MobState source,RoleRegistry.Species destination){
        String pair=source.species()+">"+destination.id();
        String role=source.species().equals(destination.id())||SAME_ROLES.contains(pair)?source.role():MAPPING.getOrDefault(pair,Map.of()).getOrDefault(source.role(),"");
        return destination.role(role).isPresent()?role:"";
    }
    static String budgetRole(Mob mob,MobState state){
        String saved=mob.getPersistentData().getString(BUDGET_ROLE);return saved.isEmpty()?state.role():saved;
    }
    public static boolean inherit(Mob old,Mob next,RoleRegistry registry,CombatWorldData ledger){
        if(old==next||old.level()!=next.level())return false;
        NativeRecruitment.restore(old,ledger);
        var previous=MobState.read(old.getPersistentData()).orElse(null);if(previous==null)return false;
        String nextId=BuiltInRegistries.ENTITY_TYPE.getKey(next.getType()).toString();
        var dest=registry.species(nextId);var n=next.getPersistentData();
        n.remove(NativeRecruitment.ORIGINAL_ROLE);
        // Explicitly retire any captain's command; surviving member seats remain counted.
        if(old.getPersistentData().getBoolean(NativeSquads.LIVE))ledger.retire(old.getUUID());
        if(dest.isEmpty()){
            if(previous.extra()&&previous.leader().isPresent())ledger.release(previous.leader().get(),budgetRole(old,previous),old.getUUID());
            // Villager curing or unsupported transformations must not inherit hostile native metadata.
            n.remove(MobState.KEY);n.remove(BUDGET_ROLE);n.remove(NativeSquads.LIVE);n.remove(PENDING);
            return false;
        }
        String role=mapRole(previous,dest.get());if(next.isBaby()&&role.equals(dest.get().leader()))role="";
        Optional<UUID> reservation=Optional.empty();
        String slot=budgetRole(old,previous);
        if(previous.extra()&&previous.leader().isPresent()&&ledger.transfer(previous.leader().get(),slot,old.getUUID(),next.getUUID())){
            reservation=previous.leader();n.putString(BUDGET_ROLE,slot);
        }else n.remove(BUDGET_ROLE);
        new MobState(nextId,role,previous.stage(),previous.tier(),reservation,previous.extra()).write(n);
        // Preserve the existing equipment from the actual conversion. Only downgrade forbidden gear.
        n.putBoolean(NativeEquipment.DONE,true);n.putBoolean(NativeSquads.ATTEMPTED,true);
        n.putBoolean(NativeSquads.ELIGIBLE,false);n.remove(NativeSquads.LIVE);n.putBoolean(PENDING,false);
        NativeEquipment.enforceCap(next,previous.stage());
        return true;
    }
}
