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
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.minecraft.server.MinecraftServer;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import java.util.*;

/** On by default; stands down only when KubeJS is present (single takeover) or when {@code -Dtln.ci.nativeLab=false} opts out. All writes run on server thread. */
public final class NativeRoleHooks {
    private static final Logger LOGGER=LogUtils.getLogger();
    private static final Set<String> SPAWNS=Set.of("NATURAL","CHUNK_GENERATION","PATROL","STRUCTURE","SPAWNER","TRIAL_SPAWNER","EVENT");
    private static final Set<String> SQUAD_SPAWNS=Set.of("NATURAL","CHUNK_GENERATION","PATROL","STRUCTURE");
    private final RoleRegistry registry;
    private final Map<UUID,Mob> pending=new LinkedHashMap<>();
    private record Removal(MinecraftServer server,UUID member,MobState state,String slot,boolean captain){}
    private final Map<UUID,Removal> removals=new LinkedHashMap<>();
    private int auditTick=-1,audits;
    private final NativeSkills skills=new NativeSkills();
    private final NativeBosses bosses=new NativeBosses();
    private final NativeBanners banners=new NativeBanners();
    private final NativeMutantArrows mutantArrows=new NativeMutantArrows();
    private final NativeHordes hordes=new NativeHordes();
    private final NativeTerrain terrain=new NativeTerrain();
    private final NativeGhastVolley volley=new NativeGhastVolley();
    private final NativeSiege siege=new NativeSiege();
    private final NativeEvasion evasion=new NativeEvasion();
    private final NativeFireControl fireControl=new NativeFireControl();
    private NativeRoleHooks(RoleRegistry registry){this.registry=registry;}
    public static boolean install(RoleRegistry registry){
        if(ModList.get().isLoaded("kubejs")){
            LOGGER.warn("TLN Combat CI: KubeJS is installed, so the native combat hooks stay disabled to keep a single takeover. Remove KubeJS from this instance to enable the native module.");
            return false;
        }
        if(!Boolean.parseBoolean(System.getProperty("tln.ci.nativeLab","true")))return false;
        var hooks=new NativeRoleHooks(registry);
        NeoForge.EVENT_BUS.addListener(hooks::join);
        NeoForge.EVENT_BUS.addListener(hooks::leave);
        NeoForge.EVENT_BUS.addListener(hooks::tick);
        NeoForge.EVENT_BUS.addListener(hooks::convert);
        NeoForge.EVENT_BUS.addListener(hooks::audit);
        NeoForge.EVENT_BUS.addListener(hooks::stopped);
        NeoForge.EVENT_BUS.addListener(hooks::damage);
        NeoForge.EVENT_BUS.addListener(NativeRoleHooks::changeTarget);
        NeoForge.EVENT_BUS.addListener(hooks::skillCandidate);
        NeoForge.EVENT_BUS.addListener(hooks::projectile);
        NeoForge.EVENT_BUS.addListener(hooks::explosion);
        NeoForge.EVENT_BUS.addListener(hooks::incoming);
        NeoForge.EVENT_BUS.addListener(hooks::drops);
        NeoForge.EVENT_BUS.addListener(hooks::experience);
        NeoForge.EVENT_BUS.addListener(hooks::sleep);
        NeoForge.EVENT_BUS.addListener(hooks::death);
        return true;
    }
    private void enqueue(Mob mob){if(pending.size()<512)pending.putIfAbsent(mob.getUUID(),mob);}
    private void join(EntityJoinLevelEvent event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel level))return;
        // Hold an arced shot that would cross a same-faction ally before it ever joins the world.
        if(fireControl.suppress(event.getEntity())){event.setCanceled(true);return;}
        banners.join(event.getEntity());
        skills.illusions.join(event.getEntity(),event.loadedFromDisk());
        mutantArrows.join(event.getEntity());
        volley.join(event.getEntity());
        if(!(event.getEntity() instanceof Mob mob))return;
        if(NativeIllusions.illusion(mob))return;
        NativeMutantCompat.identify(mob);
        if(NativeMutantCompat.noReward(mob))return;
        var n=mob.getPersistentData();
        if(NativeLegacyImport.blocked(n)){
            if(!NativeConfig.option("tln.ci.importLegacy",false,NativeConfig.IMPORT_LEGACY)||!NativeLegacyImport.apply(mob,registry,CombatWorldData.get(level.getServer())))return;
        }
        var existing=MobState.read(n);
        if(existing.isPresent()){
            skills.recoverGuard(mob);
            var s=existing.get();
            // Only explicitly scheduled, unprocessed native spawns may resume after unload.
            if(s.extra())registry.species(s.species()).ifPresent(species->SquadGoals.install(mob,CombatWorldData.get(level.getServer()),species));
            if(n.getBoolean("tln_ci_native_pending")&&!s.extra())enqueue(mob);
            return;
        }
        if(event.loadedFromDisk()||mob.getSpawnType()==null||pending.size()>=512)return;
        String reason=mob.getSpawnType().name(),id=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        if(!SPAWNS.contains(reason)&&!(reason.equals("MOB_SUMMONED")&&id.equals("minecraft:vex")))return;
        var species=registry.species(id);if(species.isEmpty())return;
        int tier=1;
        if(level.dimension().equals(Level.OVERWORLD))tier=RegionPolicy.equipmentTier(mob.getX(),mob.getZ());
        else if(level.dimension().equals(Level.NETHER)||level.dimension().equals(Level.END))
            tier=level.getBiome(mob.blockPosition()).unwrapKey().map(k->registry.biomeTier(k.location().toString())).orElse(1);
        String role=species.get().choose(mob.getRandom().nextInt(100),mob.isBaby()).map(RoleRegistry.Role::id).orElse("");
        new MobState(id,role,CombatWorldData.get(level.getServer()).stage(),tier,Optional.empty(),false).write(n);
        NativeNames.apply(mob,species.get(),role);
        n.putBoolean(NativeSquads.ELIGIBLE,SQUAD_SPAWNS.contains(reason));
        n.putBoolean("tln_ci_native_pending",true);enqueue(mob);
    }
    private void leave(EntityLeaveLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel level))return;
        skills.illusions.leave(event.getEntity());mutantArrows.leave(event.getEntity());
        if(!(event.getEntity() instanceof Mob mob))return;
        pending.remove(mob.getUUID());skills.leave(mob);bosses.leave(mob);banners.leave(mob);
        var reason=mob.getRemovalReason();
        if(reason!=Entity.RemovalReason.KILLED&&reason!=Entity.RemovalReason.DISCARDED)return;
        // Conversion Post can occur after DISCARDED. Defer release until the server tick
        // so a replacement can atomically take the old seat. Only counted members/captains queue.
        MobState.read(mob.getPersistentData()).ifPresent(s->{
            boolean captain=mob.getPersistentData().getBoolean(NativeSquads.LIVE);
            if(captain||s.extra()&&s.leader().isPresent())
                removals.put(mob.getUUID(),new Removal(level.getServer(),mob.getUUID(),s,NativeConversion.budgetRole(mob,s),captain));
        });
    }
    private void convert(LivingConversionEvent.Post event){
        if(!(event.getEntity() instanceof Mob old)||!(event.getOutcome() instanceof Mob next)||!(old.level() instanceof ServerLevel level))return;
        skills.leave(old);banners.leave(old);
        if(NativeConversion.inherit(old,next,registry,CombatWorldData.get(level.getServer()))){
            if(old.getPersistentData().getBoolean(NativeLegacyImport.IMPORTED))next.getPersistentData().putBoolean(NativeLegacyImport.IMPORTED,true);
            pending.remove(next.getUUID());
        }
        pending.remove(old.getUUID());
    }
    private void audit(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof Mob mob)||!(mob.level() instanceof ServerLevel level)||!mob.isAlive())return;
        var n=mob.getPersistentData();
        if(!n.contains(MobState.KEY)||NativeLegacyImport.blocked(n))return;
        int tick=level.getServer().getTickCount();
        if(Math.floorMod(tick+mob.getUUID().hashCode(),NativeEquipment.auditEvery(NativeBosses.id(mob)))!=0)return;
        if(auditTick!=tick){auditTick=tick;audits=0;}
        if(n.getBoolean(NativeConversion.PENDING)){enqueue(mob);return;}
        if(!n.getBoolean(NativeEquipment.DONE)||audits>=24)return;
        MobState.read(n).ifPresent(s->{audits++;NativeEquipment.enforceCap(mob,s.stage());});
    }
    private void incoming(LivingIncomingDamageEvent event){
        if(event.getEntity().level() instanceof ServerLevel&&event.getEntity() instanceof Mob mob&&NativeIllusions.illusion(mob)){
            event.setCanceled(true);skills.illusions.hit(mob);
        }
    }
    private void drops(LivingDropsEvent event){if(NativeMutantCompat.noReward(event.getEntity()))event.getDrops().clear();}
    private void experience(LivingExperienceDropEvent event){if(NativeMutantCompat.noReward(event.getEntity()))event.setDroppedExperience(0);}
    private void sleep(CanPlayerSleepEvent event){hordes.sleep(event);}
    private void death(LivingDeathEvent event){hordes.death(event);}
    private void damage(LivingDamageEvent.Post event){
        if(event.getNewDamage()<=0||!(event.getEntity().level() instanceof ServerLevel))return;
        skills.interrupt(event.getEntity());
        // Any non-melee blow (arrow, firearm round, blast) sends a native humanoid dodging.
        if(event.getEntity() instanceof Mob mob)evasion.hit(mob,event.getSource());
        if(event.getSource().getDirectEntity() instanceof Projectile arrow)NativeArrowEffects.hit(arrow,event.getEntity(),registry);
    }
    // A native mob never takes a same-faction body as its quarry, so a skeleton's stray arrow into a
    // zombie never draws the zombie's hate; other targets (players, true enemies) pass untouched.
    static void changeTarget(LivingChangeTargetEvent event){
        if(event.isCanceled()||!(event.getEntity().level() instanceof ServerLevel))return;
        var target=event.getNewAboutToBeSetTarget();
        if(target==null||!event.getEntity().getPersistentData().contains(MobState.KEY))return;
        if(NativeSkills.allied(event.getEntity(),target))event.setCanceled(true);
    }
    private void explosion(ExplosionEvent.Detonate event){NativeSpecialSkills.explosion(event);}
    private void projectile(ProjectileImpactEvent event){NativeProjectileDefense.impact(event);}
    private void skillCandidate(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof Mob mob)||!(mob.level() instanceof ServerLevel level))return;
        int tick=level.getServer().getTickCount();
        if(NativeIllusions.illusion(mob))return;
        if(Math.floorMod(tick+mob.getUUID().hashCode(),NativeMutantCompat.scanEvery(NativeBosses.id(mob)))==0){NativeMutantCompat.identify(mob);NativeMutantCompat.lifecycle(mob);}
        if(mob.getPersistentData().contains(MobState.KEY)){
            skills.consider(mob,registry,tick);banners.consider(mob,registry,tick);
            String bid=NativeBosses.id(mob);
            if(NativeBrainTactics.supports(bid)&&Math.floorMod(tick+mob.getUUID().hashCode(),NativeBrainTactics.formationEvery(bid))==0)
                MobState.read(mob.getPersistentData()).filter(MobState::extra).flatMap(s->registry.species(s.species())).ifPresent(s->NativeBrainTactics.formation(mob,s,CombatWorldData.get(level.getServer())));
            MobState.read(mob.getPersistentData()).ifPresent(s->{
                terrain.tick(level,mob,s,tick);
                siege.tick(level,mob,s,tick);
                evasion.tick(level,mob,s,tick,skills);
            });
        }
        if(NativeBosses.recognized(mob))bosses.consider(mob,skills,tick);
    }
    private void stopped(ServerStoppedEvent event){
        skills.clear();bosses.clear();banners.clear();mutantArrows.clear();hordes.clear();pending.clear();removals.clear();auditTick=-1;audits=0;
    }
    private void tick(ServerTickEvent.Post event){
        var server=event.getServer();var data=CombatWorldData.get(server);
        skills.tick(server.getTickCount());banners.tick(server.getTickCount());mutantArrows.tick();hordes.tick(server);
        var removed=removals.values().iterator();while(removed.hasNext()){
            var r=removed.next();if(r.server()!=server)continue;removed.remove();
            if(r.captain())data.retire(r.member());
            else r.state().leader().ifPresent(id->data.release(id,r.slot(),r.member()));
        }
        for(var p:server.getPlayerList().getPlayers()){
            var d=p.level().dimension();
            if(server.getTickCount()%CombatWorldData.advanceEvery(d.location().toString())!=0)continue;
            if(d.equals(Level.END))data.advance(2);else if(d.equals(Level.NETHER))data.advance(1);
        }
        // One squad attempt per tick; process only joined, alive mobs, no chunk loads.
        var it=pending.entrySet().iterator();if(!it.hasNext())return;
        Mob mob=it.next().getValue();it.remove();
        if(!mob.isAlive()||!(mob.level() instanceof ServerLevel level)||level.getServer()!=server||!mob.isAddedToLevel())return;
        var n=mob.getPersistentData();n.putBoolean("tln_ci_native_pending",false);
        MobState.read(n).ifPresent(s->registry.species(s.species()).ifPresent(species->{
            NativeEquipment.applyOnce(mob,s,species);
            NativeDifficulty.apply(mob,s);
            if(!NativeConfig.option("tln.ci.importLegacy",false,NativeConfig.IMPORT_LEGACY))NativeSquads.attempt(mob,s,species,data);
        }));
    }
}
