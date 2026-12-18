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
    private CompoundTag retired=new CompoundTag();
    public static CombatWorldData get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(FACTORY,"tln_ci_native");}
    public int stage(){return stage;}
    public void advance(int next){int n=Math.max(stage,EquipmentPolicy.stage(next));if(n!=stage){stage=n;setDirty();}}
    // The world-stage climb stepped every dimension on one bare `%20` gate, so the End (which climbs by
    // two) and the Nether (by one) advanced the global stage on the exact same beat, and the overworld's
    // players shared that beat while advancing nothing. Each dimension now keeps its own cadence — the
    // End climbs quickest, the Nether slowest — while the overworld and any unknown dimension keep the
    // twenty-tick baseline. Pure mapping so a test can assert the beats never collapse; the monotonic
    // advance and its 0-2 cap stay authoritative and no item is mutated.
    static int advanceEvery(String dimension){
        return switch(dimension){
            case "minecraft:the_end"->16;    // the End climbs quickest
            case "minecraft:the_nether"->24; // the Nether climbs slowest
            default->20;                     // the overworld and any unknown dimension keep the baseline beat
        };
    }
    public boolean hasSquad(UUID captain){return squads.contains(captain.toString())&&!retired.getBoolean(captain.toString());}
    public boolean owns(UUID captain,String role,UUID member){var s=squads.getCompound(captain.toString());return s.hasUUID(role)&&s.getUUID(role).equals(member);}
    // Keep surviving extra members charged against the global budget after captain death.
    public void retire(UUID captain){String k=captain.toString();if(!squads.contains(k))return;if(squads.getCompound(k).isEmpty()){close(captain);return;}retired.putBoolean(k,true);setDirty();}
    public int memberCount(){int total=0;for(String key:squads.getAllKeys())total+=squads.getCompound(key).size();return total;}
    public boolean open(UUID captain){
        String key=captain.toString();if(squads.contains(key))return !retired.getBoolean(key);
        if(squads.size()>=MAX_SQUADS)return false;squads.put(key,new CompoundTag());setDirty();return true;
    }
    private boolean registeredElsewhere(UUID captain,UUID member){
        for(String key:squads.getAllKeys()){
            if(key.equals(captain.toString()))continue;
            var s=squads.getCompound(key);for(String slot:s.getAllKeys())if(s.hasUUID(slot)&&s.getUUID(slot).equals(member))return true;
        }
        return false;
    }
    public boolean claim(UUID captain,String role,UUID member,Set<String> allowed){
        String key=captain.toString();
        if(!hasSquad(captain)||captain.equals(member)||!allowed.contains(role)||registeredElsewhere(captain,member))return false;
        var s=squads.getCompound(key);
        if(s.contains(role))return s.hasUUID(role)&&s.getUUID(role).equals(member);
        for(String r:s.getAllKeys())if(s.hasUUID(r)&&s.getUUID(r).equals(member))return false;
        s.putUUID(role,member);squads.put(key,s);setDirty();return true;
    }
    /** Transfer an existing slot even after captain retirement; never create a new seat. */
    public boolean transfer(UUID captain,String role,UUID from,UUID to){
        if(captain.equals(to)||!owns(captain,role,from)||registeredElsewhere(captain,to))return false;
        String key=captain.toString();var s=squads.getCompound(key);
        for(String other:s.getAllKeys())if(!other.equals(role)&&s.hasUUID(other)&&s.getUUID(other).equals(to))return false;
        s.putUUID(role,to);squads.put(key,s);setDirty();return true;
    }
    public boolean release(UUID captain,String role,UUID member){
        String key=captain.toString();if(!squads.contains(key))return false;
        var s=squads.getCompound(key);if(!s.hasUUID(role)||!s.getUUID(role).equals(member))return false;
        s.remove(role);if(s.isEmpty()&&retired.getBoolean(key)){close(captain);}else{squads.put(key,s);setDirty();}return true;
    }
    public boolean vacant(UUID captain,String role){String k=captain.toString();return hasSquad(captain)&&!squads.getCompound(k).contains(role);}
    public void close(UUID captain){if(squads.contains(captain.toString())){squads.remove(captain.toString());retired.remove(captain.toString());setDirty();}}
    public static CombatWorldData load(CompoundTag n,HolderLookup.Provider ignored){var d=new CombatWorldData();d.stage=EquipmentPolicy.stage(n.getInt("stage"));d.squads=n.getCompound("squads").copy();d.retired=n.getCompound("retired").copy();return d;}
    @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider ignored){n.putInt("stage",stage);n.put("squads",squads.copy());n.put("retired",retired.copy());return n;}
}
