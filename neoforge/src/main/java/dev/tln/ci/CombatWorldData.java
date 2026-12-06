package dev.tln.ci;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** World-global stage and persistent squad slot ownership; no chunk-load inference. */
public final class CombatWorldData extends SavedData {
    static final int MAX_MEMBERS=64;
    private static final int MAX_SQUADS=2048;
    private static final Factory<CombatWorldData> FACTORY=new Factory<>(CombatWorldData::new,CombatWorldData::load,null);
    private int stage;
    private CompoundTag squads=new CompoundTag();
    private CompoundTag retired=new CompoundTag();
    private final Map<UUID,Recruitment> recruits=new HashMap<>();

    record Recruitment(UUID captain,String seat,String role,MobState original) {
        MobState assigned(){
            return new MobState(original.species(),role,original.stage(),original.tier(),Optional.of(captain),true);
        }
    }
    public static CombatWorldData get(MinecraftServer server){return get(server.overworld().getDataStorage());}
    static CombatWorldData get(DimensionDataStorage storage){return storage.computeIfAbsent(FACTORY,"tln_ci_native");}
    public int stage(){return stage;}
    public void advance(int next){int n=Math.max(stage,EquipmentPolicy.stage(next));if(n!=stage){stage=n;setDirty();}}
    public boolean hasSquad(UUID captain){return squads.contains(captain.toString())&&!retired.contains(captain.toString());}
    public boolean owns(UUID captain,String role,UUID member){var s=squads.getCompound(captain.toString());return s.hasUUID(role)&&s.getUUID(role).equals(member);}
    // Keep surviving extra members charged against the global budget after captain death.
    public void retire(UUID captain){endCommand(captain,false);}
    void captainKilled(UUID captain){endCommand(captain,true);}
    boolean confirmedDeath(UUID captain){return retired.getString(captain.toString()).equals("killed");}
    private void endCommand(UUID captain,boolean killed){
        String k=captain.toString();
        if(!squads.contains(k))return;
        if(squads.getCompound(k).isEmpty()){close(captain);return;}
        if(killed){
            if(!confirmedDeath(captain)){retired.putString(k,"killed");setDirty();}
        }
        else if(!retired.contains(k)){retired.putBoolean(k,true);setDirty();}
    }
    public int memberCount(){int total=0;for(String key:squads.getAllKeys())total+=squads.getCompound(key).size();return total;}
    public boolean open(UUID captain){
        String key=captain.toString();if(squads.contains(key))return !retired.contains(key);
        if(squads.size()>=MAX_SQUADS||registeredElsewhere(captain,captain))return false;
        squads.put(key,new CompoundTag());setDirty();return true;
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
        if(memberCount()>=MAX_MEMBERS||squads.contains(member.toString()))return false;
        for(String r:s.getAllKeys())if(s.hasUUID(r)&&s.getUUID(r).equals(member))return false;
        s.putUUID(role,member);squads.put(key,s);setDirty();return true;
    }
    Recruitment recruitment(UUID member){return recruits.get(member);}
    boolean claimRecruit(UUID member,Recruitment recruit,Set<String> allowed){
        if(recruits.containsKey(member)||!claim(recruit.captain(),recruit.seat(),member,allowed))return false;
        return rememberRecruit(member,recruit);
    }
    boolean rememberRecruit(UUID member,Recruitment recruit){
        if(!hasSquad(recruit.captain())||!owns(recruit.captain(),recruit.seat(),member)
                ||recruits.putIfAbsent(member,recruit)!=null)return false;
        setDirty();
        return true;
    }
    /** Transfer an existing slot even after captain retirement; never create a new seat. */
    public boolean transfer(UUID captain,String role,UUID from,UUID to){
        if(captain.equals(to)||squads.contains(to.toString())||recruits.containsKey(from)
                ||!owns(captain,role,from)||registeredElsewhere(captain,to))return false;
        String key=captain.toString();var s=squads.getCompound(key);
        for(String other:s.getAllKeys())if(!other.equals(role)&&s.hasUUID(other)&&s.getUUID(other).equals(to))return false;
        s.putUUID(role,to);squads.put(key,s);setDirty();return true;
    }
    public boolean release(UUID captain,String role,UUID member){
        String key=captain.toString();if(!squads.contains(key))return false;
        var s=squads.getCompound(key);if(!s.hasUUID(role)||!s.getUUID(role).equals(member))return false;
        s.remove(role);
        recruits.remove(member);
        if(s.isEmpty()&&retired.contains(key)){close(captain);}else{squads.put(key,s);setDirty();}
        return true;
    }
    public boolean vacant(UUID captain,String role){String k=captain.toString();return hasSquad(captain)&&!squads.getCompound(k).contains(role);}
    public void close(UUID captain){
        if(!squads.contains(captain.toString()))return;
        squads.remove(captain.toString());retired.remove(captain.toString());
        recruits.values().removeIf(recruit->recruit.captain().equals(captain));
        setDirty();
    }
    public static CombatWorldData load(CompoundTag n,HolderLookup.Provider ignored){
        var d=new CombatWorldData();
        d.stage=EquipmentPolicy.stage(n.getInt("stage"));
        d.squads=n.getCompound("squads").copy();
        d.retired=n.getCompound("retired").copy();
        var saved=n.getCompound("recruits");
        for(String key:saved.getAllKeys()){
            UUID member;
            try{member=UUID.fromString(key);}catch(IllegalArgumentException ignoredKey){continue;}
            var entry=saved.getCompound(key);
            if(!entry.hasUUID("captain"))continue;
            UUID captain=entry.getUUID("captain");
            String seat=entry.getString("seat"),role=entry.getString("role");
            if(role.isEmpty()||!d.owns(captain,seat,member))continue;
            MobState.read(entry).filter(s->!s.extra()&&s.leader().isEmpty()).ifPresent(original->
                    d.recruits.put(member,new Recruitment(captain,seat,role,original)));
        }
        return d;
    }
    @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider ignored){
        n.putInt("stage",stage);n.put("squads",squads.copy());n.put("retired",retired.copy());
        var saved=new CompoundTag();
        recruits.forEach((member,recruit)->{
            var entry=new CompoundTag();
            entry.putUUID("captain",recruit.captain());
            entry.putString("seat",recruit.seat());
            entry.putString("role",recruit.role());
            recruit.original().write(entry);
            saved.put(member.toString(),entry);
        });
        n.put("recruits",saved);
        return n;
    }
}
