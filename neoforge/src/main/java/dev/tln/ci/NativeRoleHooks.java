package dev.tln.ci;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.*;

/** Opt-in lab only, disabled when KubeJS is present. All writes run on server thread. */
public final class NativeRoleHooks {
    private static final Set<String> SPAWNS=Set.of("NATURAL","CHUNK_GENERATION","PATROL","STRUCTURE","SPAWNER","TRIAL_SPAWNER","EVENT");
    private static final Set<String> SQUAD_SPAWNS=Set.of("NATURAL","CHUNK_GENERATION","PATROL","STRUCTURE");
    private final RoleRegistry registry;
    private final Map<UUID,Mob> pending=new LinkedHashMap<>();
    private NativeRoleHooks(RoleRegistry registry){this.registry=registry;}
    public static boolean install(RoleRegistry registry){
        if(!Boolean.getBoolean("tln.ci.nativeLab")||ModList.get().isLoaded("kubejs"))return false;
        var hooks=new NativeRoleHooks(registry);
        NeoForge.EVENT_BUS.addListener(hooks::join);
        NeoForge.EVENT_BUS.addListener(hooks::leave);
        NeoForge.EVENT_BUS.addListener(hooks::tick);
        return true;
    }
    private void enqueue(Mob mob){if(pending.size()<512)pending.putIfAbsent(mob.getUUID(),mob);}
    private void join(EntityJoinLevelEvent event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof Mob mob))return;
        var n=mob.getPersistentData();
        if(n.contains("tln_ci1_role")||n.getBoolean("tln_ci1_ordinary"))return;
        var existing=MobState.read(n);
        if(existing.isPresent()){
            var s=existing.get();
            // Only explicitly scheduled, unprocessed native spawns may resume after unload.
            if(s.extra())registry.species(s.species()).ifPresent(species->SquadGoals.install(mob,CombatWorldData.get(level.getServer()),species));
            if(n.getBoolean("tln_ci_native_pending")&&!s.extra())enqueue(mob);
            return;
        }
        if(event.loadedFromDisk()||mob.getSpawnType()==null)return;
        String reason=mob.getSpawnType().name(),id=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        if(!SPAWNS.contains(reason)&&!(reason.equals("MOB_SUMMONED")&&id.equals("minecraft:vex")))return;
        var species=registry.species(id);if(species.isEmpty())return;
        int tier=1;
        if(level.dimension().equals(Level.OVERWORLD))tier=RegionPolicy.equipmentTier(mob.getX(),mob.getZ());
        else if(level.dimension().equals(Level.NETHER)||level.dimension().equals(Level.END))
            tier=level.getBiome(mob.blockPosition()).unwrapKey().map(k->registry.biomeTier(k.location().toString())).orElse(1);
        String role=species.get().choose(mob.getRandom().nextInt(100),mob.isBaby()).map(RoleRegistry.Role::id).orElse("");
        new MobState(id,role,CombatWorldData.get(level.getServer()).stage(),tier,Optional.empty(),false).write(n);
        n.putBoolean(NativeSquads.ELIGIBLE,SQUAD_SPAWNS.contains(reason));
        n.putBoolean("tln_ci_native_pending",true);enqueue(mob);
    }
    private void leave(EntityLeaveLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof Mob mob))return;
        pending.remove(mob.getUUID());
        var reason=mob.getRemovalReason();
        if(reason!=Entity.RemovalReason.KILLED&&reason!=Entity.RemovalReason.DISCARDED)return;
        MobState.read(mob.getPersistentData()).ifPresent(s->{
            var data=CombatWorldData.get(level.getServer());
            if(s.extra()&&s.leader().isPresent())data.release(s.leader().get(),s.role(),mob.getUUID());
            else if(mob.getPersistentData().getBoolean(NativeSquads.LIVE))data.retire(mob.getUUID());
        });
    }
    private void tick(ServerTickEvent.Post event){
        var server=event.getServer();var data=CombatWorldData.get(server);
        if(server.getTickCount()%20==0)for(var p:server.getPlayerList().getPlayers()){
            var d=p.level().dimension();if(d.equals(Level.END))data.advance(2);else if(d.equals(Level.NETHER))data.advance(1);
        }
        // One squad attempt per tick; process only joined, alive mobs, no chunk loads.
        var it=pending.entrySet().iterator();if(!it.hasNext())return;
        Mob mob=it.next().getValue();it.remove();
        if(!mob.isAlive()||!(mob.level() instanceof ServerLevel level)||level.getServer()!=server||!mob.isAddedToLevel())return;
        var n=mob.getPersistentData();n.putBoolean("tln_ci_native_pending",false);
        MobState.read(n).ifPresent(s->registry.species(s.species()).ifPresent(species->{
            NativeEquipment.applyOnce(mob,s,species);NativeSquads.attempt(mob,s,species,data);
        }));
    }
}
