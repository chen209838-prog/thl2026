package dev.tln.ci;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import java.util.*;

/** Explicit opt-in legacy state reader. Preserve role and birth cap, never reroll or spawn on import. */
public final class NativeLegacyImport {
    private static final String P="tln_ci1_";
    static final String IMPORTED="tln_ci_native_imported";
    private NativeLegacyImport(){}
    static Optional<UUID> uuid(String value){try{return Optional.of(UUID.fromString(value));}catch(IllegalArgumentException e){return Optional.empty();}}
    static boolean legacy(CompoundTag n){return n.contains(P+"role")||n.getBoolean(P+"ordinary");}
    static Optional<MobState> parse(String species,CompoundTag n,RoleRegistry registry,boolean baby){
        if(!legacy(n)||!n.contains(P+"stage")||!n.contains(P+"tier"))return Optional.empty();
        var d=registry.species(species).orElse(null);if(d==null)return Optional.empty();
        String role=n.getBoolean(P+"ordinary")?"":n.getString(P+"role");
        if(!role.isEmpty()&&!d.role(role).isPresent())return Optional.empty();
        if(baby&&role.equals(d.leader()))role="";
        return Optional.of(new MobState(species,role,n.getInt(P+"stage"),n.getInt(P+"tier"),Optional.empty(),n.getBoolean(P+"extra")));
    }
    static boolean apply(Mob mob,RoleRegistry registry,CombatWorldData data){
        var n=mob.getPersistentData();if(MobState.read(n).isPresent())return false;
        var state=parse(NativeBosses.id(mob),n,registry,mob.isBaby()).orElse(null);if(state==null)return false;
        // Original tags remain as rollback evidence. No recreation of old squad or old equipment.
        state.write(n);n.putBoolean(IMPORTED,true);n.putBoolean(NativeEquipment.DONE,true);
        n.putBoolean(NativeSquads.ATTEMPTED,true);n.putBoolean(NativeSquads.ELIGIBLE,false);
        n.putBoolean(NativeConversion.PENDING,false);
        data.advance(state.stage());
        return true;
    }
    static boolean blocked(CompoundTag n){return legacy(n)&&!n.getBoolean(IMPORTED);}
}
