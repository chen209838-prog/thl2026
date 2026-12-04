package dev.tln.ci;

import net.minecraft.nbt.CompoundTag;
import java.util.Optional;
import java.util.UUID;

/** Separate native data namespace; does not overwrite KubeJS state. */
public record MobState(String species, String role, int stage, int tier, Optional<UUID> leader, boolean extra) {
    public static final String KEY="tln_ci_native_v1";
    public MobState {
        if(species==null||species.isBlank()||role==null||leader==null)throw new IllegalArgumentException("state");
        stage=EquipmentPolicy.stage(stage); tier=EquipmentPolicy.tier(tier);
    }
    public void write(CompoundTag parent){
        var n=new CompoundTag(); n.putString("species",species); n.putString("role",role);
        n.putInt("stage",stage);n.putInt("tier",tier);n.putBoolean("extra",extra);
        leader.ifPresent(id->n.putUUID("leader",id));parent.put(KEY,n);
    }
    public static Optional<MobState> read(CompoundTag parent){
        if(!parent.contains(KEY,10))return Optional.empty();
        var n=parent.getCompound(KEY); if(n.getString("species").isBlank())return Optional.empty();
        return Optional.of(new MobState(n.getString("species"),n.getString("role"),n.getInt("stage"),n.getInt("tier"),n.hasUUID("leader")?Optional.of(n.getUUID("leader")):Optional.empty(),n.getBoolean("extra")));
    }
}
