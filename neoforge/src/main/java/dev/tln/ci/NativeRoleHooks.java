package dev.tln.ci;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.Optional;
import java.util.Set;

/** Lab-only role assignment. No equipment writes, squad spawning or goal replacement. */
public final class NativeRoleHooks {
    private static final Set<String> SPAWNS=Set.of("NATURAL","CHUNK_GENERATION","PATROL","STRUCTURE","SPAWNER","TRIAL_SPAWNER","EVENT");
    private final RoleRegistry registry;
    private NativeRoleHooks(RoleRegistry registry){this.registry=registry;}
    public static boolean install(RoleRegistry registry){
        if(!Boolean.getBoolean("tln.ci.nativeLab")||ModList.get().isLoaded("kubejs"))return false;
        var hooks=new NativeRoleHooks(registry);
        NeoForge.EVENT_BUS.addListener(hooks::join);
        NeoForge.EVENT_BUS.addListener(hooks::tick);
        return true;
    }
    private void join(EntityJoinLevelEvent event){
        if(event.isCanceled()||event.loadedFromDisk()||!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof Mob mob))return;
        if(mob.getSpawnType()==null||!SPAWNS.contains(mob.getSpawnType().name()))return;
        var n=mob.getPersistentData();if(n.contains(MobState.KEY)||n.contains("tln_ci1_role")||n.getBoolean("tln_ci1_ordinary"))return;
        String id=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        var species=registry.species(id);if(species.isEmpty())return;
        var data=CombatWorldData.get(level.getServer());
        // Coordinate-based Overworld tiers await migration of the actual TLN region definition.
        // Lab mode deliberately uses tier 1 there. Nether/End use the existing biome table.
        int tier=1;
        if(level.dimension().equals(Level.NETHER)||level.dimension().equals(Level.END))
            tier=level.getBiome(mob.blockPosition()).unwrapKey().map(k->registry.biomeTier(k.location().toString())).orElse(1);
        String role=species.get().choose(mob.getRandom().nextInt(100),mob.isBaby()).map(RoleRegistry.Role::id).orElse("");
        new MobState(id,role,data.stage(),tier,Optional.empty(),false).write(n);
    }
    private void tick(ServerTickEvent.Post event){
        var server=event.getServer();if(server.getTickCount()%20!=0)return;
        var data=CombatWorldData.get(server);
        for(var p:server.getPlayerList().getPlayers()){
            var d=p.level().dimension();if(d.equals(Level.END))data.advance(2);else if(d.equals(Level.NETHER))data.advance(1);
        }
    }
}
