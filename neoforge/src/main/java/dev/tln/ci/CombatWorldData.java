package dev.tln.ci;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** World-global stage and persistent squad slot ownership; no chunk-load inference. */
public final class CombatWorldData extends SavedData {
    private static final int MAX_SQUADS=2048;
    private static final Factory<CombatWorldData> FACTORY=new Factory<>(CombatWorldData::new,CombatWorldData::load,null);
    private int stage;
    private CompoundTag squads=new CompoundTag();
    public static CombatWorldData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(FACTORY,"tln_ci_native");}
    public int stage(){return stage;}
    public void advance(int next){int n=Math.max(stage,EquipmentPolicy.stage(next));if(n!=stage){stage=n;setDirty();}}
    public boolean hasSquad(UUID captain){return squads.contains(captain.toString());}
    public int memberCount(){int total=0;for(String key:squads.getAllKeys())total+=squads.getCompound(key).size();return total;}
    public boolean open(UUID captain){
        String key=captain.toString();if(squads.contains(key))return true;
        if(squads.size()>=MAX_SQUADS)return false;squads.put(key,new CompoundTag());setDirty();return true;
    }
    public boolean claim(UUID captain,String role,UUID member,Set<String> allowed){
        String key=captain.toString();
        if(!squads.contains(key)||captain.equals(member)||!allowed.contains(role))return false;
        var s=squads.getCompound(key);
        if(s.contains(role))return s.hasUUID(role)&&s.getUUID(role).equals(member);
        for(String r:s.getAllKeys())if(s.hasUUID(r)&&s.getUUID(r).equals(member))return false;
        s.putUUID(role,member);squads.put(key,s);setDirty();return true;
    }
    public boolean release(UUID captain,String role,UUID member){
        String key=captain.toString();if(!squads.contains(key))return false;
        var s=squads.getCompound(key);if(!s.hasUUID(role)||!s.getUUID(role).equals(member))return false;
        s.remove(role);squads.put(key,s);setDirty();return true;
    }
    public boolean vacant(UUID captain,String role){String k=captain.toString();return squads.contains(k)&&!squads.getCompound(k).contains(role);}
    public void close(UUID captain){if(squads.contains(captain.toString())){squads.remove(captain.toString());setDirty();}}
    public static CombatWorldData load(CompoundTag n,HolderLookup.Provider ignored){var d=new CombatWorldData();d.stage=EquipmentPolicy.stage(n.getInt("stage"));d.squads=n.getCompound("squads").copy();return d;}
    @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider ignored){n.putInt("stage",stage);n.put("squads",squads.copy());return n;}
}
