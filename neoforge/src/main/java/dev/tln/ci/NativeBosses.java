package dev.tln.ci;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;

/** Monotonic phase overlay; does not replace native attacks, revival or base statistics. */
public final class NativeBosses {
    static final String PHASE="tln_ci_native_boss_phase",LAST="tln_ci_native_boss_last",NEXT="tln_ci_native_boss_next";
    static final String MUTANT_ZOMBIE="mutantmonsters:mutant_zombie",MUTANT_SKELETON="mutantmonsters:mutant_skeleton";
    static final String WARDEN="minecraft:warden",ELDER="minecraft:elder_guardian";
    private final Map<UUID,ServerBossEvent> bars=new HashMap<>();
    private int startTick=Integer.MIN_VALUE,starts;
    static String id(LivingEntity m){return BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString();}
    static boolean recognized(String id){return Set.of(MUTANT_ZOMBIE,MUTANT_SKELETON,WARDEN,ELDER).contains(id);}
    static boolean enabled(){return !Boolean.getBoolean("tln.ci.disableBossSkills");}
    static int phase(float ratio){
        if(!Float.isFinite(ratio))return 1;
        return ratio<=.25f?4:ratio<=.5f?3:ratio<=.75f?2:1;
    }
    static int updatePhase(Mob mob){
        var n=mob.getPersistentData();
        int current=Math.max(Math.clamp(n.getInt(PHASE),1,4),phase(mob.getHealth()/Math.max(1,mob.getMaxHealth())));
        n.putInt(PHASE,current);return current;
    }
    static List<String> options(String id,int phase,double d,boolean elder,boolean shield){
        if(phase<2||!Double.isFinite(d)||d<0||d>256)return List.of();
        List<String> choices=new ArrayList<>();
        switch(id){
            case MUTANT_ZOMBIE->{
                if(phase>=2&&d<=16)choices.add("mutant_grab");
                if(phase>=3&&d<=100)choices.add("mutant_guard_call");
                if(phase>=4&&d<=64)choices.add("mutant_consume");
                if(phase>=4&&d<=64)choices.add("repel");
                choices.add("rally");
            }
            case MUTANT_SKELETON->{
                if(phase>=3&&d<=144)choices.add("mark");
                if(phase>=4&&d<=100)choices.add("frost_zone");
                if(phase>=3&&!shield)choices.add("bone_shield");
                if(phase>=4&&d<=144)choices.add("boss_illusion");
                choices.add("rally");
            }
            case WARDEN->{
                if(phase>=2&&d<=100)choices.add("warden_darkness");
                if(phase>=3&&d<=100)choices.add("warden_roar");
                if(phase>=4&&d<=64)choices.add("repel");
            }
            case ELDER->{
                if(elder){
                    if(phase>=2&&d<=100)choices.add("elder_pressure");
                    if(phase>=3&&d<=100)choices.add("elder_reverse");
                    if(phase>=4&&d<=144)choices.add("boss_illusion");
                    if(phase>=4&&d<=100)choices.add("elder_cage");
                    choices.add("rally");
                }
            }
            default->{}
        }
        return List.copyOf(choices);
    }
    static String rotate(List<String> choices,String last){
        return choices.isEmpty()?"":choices.get((choices.indexOf(last)+1)%choices.size());
    }
    void consider(Mob mob,NativeSkills skills,int tick){
        if(!mob.isAlive()||!(mob.level() instanceof ServerLevel level)||Math.floorMod(tick+mob.getUUID().hashCode(),10)!=0)return;
        String id=id(mob);if(!recognized(id))return;
        int phase=updatePhase(mob);
        // Elder retains the existing Boss AI Tweaks health bar; do not create a competing one.
        if(!id.equals(ELDER))updateBar(mob,level,phase);
        if(!enabled()||phase<2)return;
        if(startTick!=tick){startTick=tick;starts=0;}
        if(starts>=2||level.getGameTime()<mob.getPersistentData().getLong(NEXT))return;
        var target=mob.getTarget();if(target==null||!NativeSkills.enemy(mob,target))return;
        boolean elder=Boolean.getBoolean("tln.ci.elderUtility");
        var choices=options(id,phase,mob.distanceToSqr(target),elder,NativeProjectileDefense.charges(mob)>0);
        String skill=mob.getPersistentData().getString(LAST);
        for(int i=0;i<choices.size();i++){
            skill=rotate(choices,skill);
            if(skills.beginBoss(mob,target,skill,tick)){
                mob.getPersistentData().putString(LAST,skill);starts++;break;
            }
        }
    }
    private void updateBar(Mob mob,ServerLevel level,int phase){
        var bar=bars.get(mob.getUUID());
        if(bar==null){
            if(bars.size()>=32)return;
            bar=new ServerBossEvent(mob.getDisplayName().copy(),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.PROGRESS);
            bars.put(mob.getUUID(),bar);
        }
        bar.setName(mob.getDisplayName().copy().append(Component.literal(" · "+phase+"/4")));
        bar.setProgress(Math.clamp(mob.getHealth()/Math.max(1,mob.getMaxHealth()),0,1));
        bar.setColor(phase>=4?BossEvent.BossBarColor.RED:phase==3?BossEvent.BossBarColor.YELLOW:BossEvent.BossBarColor.PURPLE);
        Set<ServerPlayer> nearby=new HashSet<>();
        for(var player:level.players())if(player.isAlive()&&!player.isSpectator()&&player.distanceToSqr(mob)<=48*48)nearby.add(player);
        for(var player:List.copyOf(bar.getPlayers()))if(!nearby.contains(player))bar.removePlayer(player);
        for(var player:nearby)if(!bar.getPlayers().contains(player))bar.addPlayer(player);
    }
    void leave(Mob mob){var bar=bars.remove(mob.getUUID());if(bar!=null)bar.removeAllPlayers();}
    void clear(){bars.values().forEach(ServerBossEvent::removeAllPlayers);bars.clear();starts=0;startTick=Integer.MIN_VALUE;}
}
