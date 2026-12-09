package dev.tln.ci;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.bus.api.EventPriority;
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
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.minecraft.server.MinecraftServer;
import java.util.*;

/** Opt-in lab only, disabled when KubeJS is present. All writes run on server thread. */
public final class NativeRoleHooks {
    private static final Set<String> SPAWNS=Set.of("NATURAL","CHUNK_GENERATION","PATROL","STRUCTURE","SPAWNER","TRIAL_SPAWNER","EVENT");
    private static final Set<String> SQUAD_SPAWNS=Set.of("NATURAL","CHUNK_GENERATION","PATROL","STRUCTURE");
    private final RoleRegistry registry;
    private final Map<UUID,Mob> pending=new LinkedHashMap<>();
    private record Removal(MinecraftServer server,UUID member,UUID captain,String slot){}
    private final Map<UUID,Removal> removals=new LinkedHashMap<>();
    private int auditTick=-1,audits;
    private final NativeSkills skills=new NativeSkills();
    private final NativeBosses bosses=new NativeBosses();
    private final NativeBanners banners=new NativeBanners();
    private final NativeRecruitmentOrders recruitment=new NativeRecruitmentOrders(banners,this::professionChanged);
    private final NativeMutantArrows mutantArrows=new NativeMutantArrows();
    private final NativeBrainGuards brainGuards=new NativeBrainGuards();
    private NativeRoleHooks(RoleRegistry registry){this.registry=registry;}
    public static boolean install(RoleRegistry registry){
        if(!Boolean.getBoolean("tln.ci.nativeLab")||ModList.get().isLoaded("kubejs"))return false;
        var hooks=new NativeRoleHooks(registry);
        NeoForge.EVENT_BUS.addListener(hooks::join);
        NeoForge.EVENT_BUS.addListener(hooks::leave);
        NeoForge.EVENT_BUS.addListener(NativeProfessionVisuals::startTracking);
        NeoForge.EVENT_BUS.addListener(NativeProfessionVisuals::stopTracking);
        NeoForge.EVENT_BUS.addListener(hooks::tick);
        NeoForge.EVENT_BUS.addListener(hooks::convert);
        NeoForge.EVENT_BUS.addListener(hooks::audit);
        NeoForge.EVENT_BUS.addListener(hooks::stopped);
        NeoForge.EVENT_BUS.addListener(hooks::stopping);
        NeoForge.EVENT_BUS.addListener(hooks::damage);
        NeoForge.EVENT_BUS.addListener(hooks::shieldBlock);
        NeoForge.EVENT_BUS.addListener(hooks::skillCandidate);
        NeoForge.EVENT_BUS.addListener(hooks::guardBrain);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,hooks::guardBrainTarget);
        NeoForge.EVENT_BUS.addListener(hooks::projectile);
        NeoForge.EVENT_BUS.addListener(hooks::explosion);
        NeoForge.EVENT_BUS.addListener(hooks::incoming);
        NeoForge.EVENT_BUS.addListener(hooks::drops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,true,LivingDropsEvent.class,hooks::deathDrops);
        NeoForge.EVENT_BUS.addListener(hooks::experience);
        return true;
    }
    private void enqueue(Mob mob){if(pending.size()<512)pending.putIfAbsent(mob.getUUID(),mob);}
    private void join(EntityJoinLevelEvent event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel level))return;
        banners.join(event.getEntity());
        skills.illusions.join(event.getEntity(),event.loadedFromDisk());
        mutantArrows.join(event.getEntity());
        if(!(event.getEntity() instanceof Mob mob))return;
        if(NativeIllusions.illusion(mob))return;
        NativeMutantCompat.identify(mob);
        if(NativeMutantCompat.noReward(mob))return;
        var n=mob.getPersistentData();
        if(NativeLegacyImport.blocked(n)){
            if(!Boolean.getBoolean("tln.ci.importLegacy")||!NativeLegacyImport.apply(mob,registry,CombatWorldData.get(level.getServer())))return;
        }
        NativeRecruitment.reconcile(mob,CombatWorldData.get(level.getServer()));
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
        n.putBoolean(NativeSquads.ELIGIBLE,SQUAD_SPAWNS.contains(reason));
        n.putBoolean("tln_ci_native_pending",true);enqueue(mob);
    }
    private void leave(EntityLeaveLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel level))return;
        NativeProfessionVisuals.leave(event.getEntity());
        skills.illusions.leave(event.getEntity());mutantArrows.leave(event.getEntity());
        if(!(event.getEntity() instanceof Mob mob))return;
        pending.remove(mob.getUUID());skills.leave(mob);bosses.leave(mob);recruitment.cancel(mob);banners.leave(mob);brainGuards.clearPost(mob);
        var reason=mob.getRemovalReason();
        if((mob.getPersistentData().getBoolean(NativeSquads.LIVE)||reason==Entity.RemovalReason.KILLED||reason==Entity.RemovalReason.DISCARDED)
                &&NativeRecruitment.settleRemoval(mob,CombatWorldData.get(level.getServer())))return;
        if(reason!=Entity.RemovalReason.KILLED&&reason!=Entity.RemovalReason.DISCARDED)return;
        // Conversion Post can occur after DISCARDED. Defer release until the server tick
        // so a replacement for a spawned member can atomically take the old seat.
        MobState.read(mob.getPersistentData()).filter(MobState::extra).ifPresent(s->s.leader().ifPresent(captain->
                removals.put(mob.getUUID(),new Removal(level.getServer(),mob.getUUID(),captain,NativeConversion.budgetRole(mob,s)))));
    }
    private void convert(LivingConversionEvent.Post event){
        if(!(event.getEntity() instanceof Mob old)||!(event.getOutcome() instanceof Mob next)||!(old.level() instanceof ServerLevel level))return;
        skills.leave(old);recruitment.cancel(old);banners.leave(old);brainGuards.clearPost(old);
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
        if(Math.floorMod(tick+mob.getUUID().hashCode(),200)!=0)return;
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
    private void deathDrops(LivingDropsEvent event){
        // Drop cancellation does not cancel the death. This listener only observes the entity state.
        if(event.getEntity() instanceof Mob mob&&mob.level() instanceof ServerLevel level)observeCommanderDeath(mob,level);
    }
    private void observeCommanderDeath(Mob mob,ServerLevel level){
        if(NativeRecruitment.confirmedCommanderDeath(mob)){
            NativeRecruitment.recordCommanderDeath(mob,CombatWorldData.get(level.getServer()));
            recruitment.cancel(mob);
        }
    }
    private void experience(LivingExperienceDropEvent event){if(NativeMutantCompat.noReward(event.getEntity()))event.setDroppedExperience(0);}
    private void damage(LivingDamageEvent.Post event){
        if(event.getNewDamage()<=0||!(event.getEntity().level() instanceof ServerLevel))return;
        skills.interrupt(event.getEntity());
        if(event.getEntity() instanceof Mob mob)recruitment.cancel(mob);
        if(event.getSource().getDirectEntity() instanceof Projectile arrow)NativeArrowEffects.hit(arrow,event.getEntity(),registry);
    }
    private void shieldBlock(LivingShieldBlockEvent event){skills.shieldBlock(event);}
    private void explosion(ExplosionEvent.Detonate event){NativeSpecialSkills.explosion(event);}
    private void projectile(ProjectileImpactEvent event){NativeProjectileDefense.impact(event);}
    private void guardBrain(EntityTickEvent.Pre event){
        if(!(event.getEntity() instanceof AbstractPiglin mob)||!(mob.level() instanceof ServerLevel level))return;
        var species=registry.species(NativeMobility.id(mob)).orElse(null);
        if(species==null||!NativeBrainGuards.equipped(mob,species)){
            brainGuards.clearPost(mob);
            return;
        }
        boolean refresh=Math.floorMod(level.getServer().getTickCount()+mob.getUUID().hashCode(),20)==0;
        brainGuards.tick(mob,species,CombatWorldData.get(level.getServer()),refresh,pos->NativeSquads.withinRegion(level,pos));
    }
    private void guardBrainTarget(LivingChangeTargetEvent event){
        if(event.getTargetType()!=LivingChangeTargetEvent.LivingTargetType.BEHAVIOR_TARGET
                ||event.getNewAboutToBeSetTarget()==null||!(event.getEntity() instanceof AbstractPiglin mob)
                ||!(mob.level() instanceof ServerLevel level))return;
        var species=registry.species(NativeMobility.id(mob)).orElse(null);
        if(species!=null&&NativeBrainGuards.equipped(mob,species)
                &&!NativeBrainGuards.permitsNewTarget(mob,species,CombatWorldData.get(level.getServer()),event.getNewAboutToBeSetTarget()))
            event.setCanceled(true);
    }
    private void skillCandidate(EntityTickEvent.Post event){
        if(!(event.getEntity() instanceof Mob mob)||!(mob.level() instanceof ServerLevel level))return;
        int tick=level.getServer().getTickCount();
        if(NativeIllusions.illusion(mob))return;
        if(!mob.isAlive())observeCommanderDeath(mob,level);
        var tag=mob.getPersistentData();
        if(mob.isAlive()&&Math.floorMod(tick+mob.getUUID().hashCode(),20)==0
                &&(tag.getBoolean(NativeSquads.LIVE)||tag.contains(NativeRecruitment.ORIGINAL_ROLE))){
            var data=CombatWorldData.get(level.getServer());
            if(NativeRecruitment.reconcile(mob,data))professionChanged(mob);
            if(tag.getBoolean(NativeSquads.LIVE)&&!Boolean.getBoolean("tln.ci.importLegacy"))
                MobState.read(tag).flatMap(s->registry.species(s.species())).ifPresent(species->{
                    if(recruitment.consider(mob,species,data,NativeCommandConfig.current(),level.getGameTime()))
                        professionChanged(mob);
                });
        }
        if(Math.floorMod(tick+mob.getUUID().hashCode(),20)==0){NativeMutantCompat.identify(mob);NativeMutantCompat.lifecycle(mob);}
        if(mob.getPersistentData().contains(MobState.KEY)){
            if(!recruitment.signalling(mob))skills.consider(mob,registry,tick);
            banners.consider(mob,registry,tick);
            if(Math.floorMod(tick+mob.getUUID().hashCode(),40)==0&&NativeBrainTactics.supports(NativeBosses.id(mob)))
                MobState.read(mob.getPersistentData()).filter(MobState::extra).flatMap(s->registry.species(s.species())).ifPresent(s->NativeBrainTactics.formation(mob,s,CombatWorldData.get(level.getServer())));
        }
        if(mob instanceof net.minecraft.world.entity.monster.Zombie drowned && NativeProfessionVisuals.supports(drowned)
                &&Math.floorMod(tick+mob.getUUID().hashCode(),20)==0)NativeProfessionVisuals.refresh(drowned);
        if(NativeBosses.recognized(NativeBosses.id(mob)))bosses.consider(mob,skills,tick);
    }
    private void professionChanged(Mob mob){
        brainGuards.clearPost(mob);
        skills.interrupt(mob);
        skills.recoverGuard(mob);
        if(mob instanceof net.minecraft.world.entity.monster.Zombie drowned && NativeProfessionVisuals.supports(drowned))NativeProfessionVisuals.refresh(drowned);
    }
    private void stopped(ServerStoppedEvent event){
        NativeProfessionVisuals.clear();
        skills.clear();bosses.clear();recruitment.clear();banners.clear();mutantArrows.clear();brainGuards.clear();pending.clear();removals.clear();auditTick=-1;audits=0;
    }
    private void stopping(ServerStoppingEvent event){
        var server=event.getServer();
        var data=CombatWorldData.get(server);
        // Observe loaded commanders before the shutdown save, even if no drops event ran.
        for(var level:server.getAllLevels())for(var entity:level.getAllEntities())
            if(entity instanceof Mob mob)NativeRecruitment.recordCommanderDeath(mob,data);
    }
    private void tick(ServerTickEvent.Post event){
        var server=event.getServer();var data=CombatWorldData.get(server);
        recruitment.tick(server.overworld().getGameTime());
        skills.tick(server.getTickCount());banners.tick(server.getTickCount());mutantArrows.tick();
        var removed=removals.values().iterator();while(removed.hasNext()){
            var r=removed.next();if(r.server()!=server)continue;removed.remove();
            data.release(r.captain(),r.slot(),r.member());
        }
        if(server.getTickCount()%20==0)for(var p:server.getPlayerList().getPlayers()){
            var d=p.level().dimension();if(d.equals(Level.END))data.advance(2);else if(d.equals(Level.NETHER))data.advance(1);
        }
        // One squad attempt per tick; process only joined, alive mobs, no chunk loads.
        var it=pending.entrySet().iterator();if(!it.hasNext())return;
        Mob mob=it.next().getValue();it.remove();
        if(!mob.isAlive()||!(mob.level() instanceof ServerLevel level)||level.getServer()!=server||!mob.isAddedToLevel())return;
        var n=mob.getPersistentData();n.putBoolean("tln_ci_native_pending",false);
        MobState.read(n).ifPresent(s->registry.species(s.species()).ifPresent(species->{
            NativeEquipment.applyOnce(mob,s,species);
            if(!Boolean.getBoolean("tln.ci.importLegacy"))NativeSquads.attempt(mob,s,species,data);
        }));
    }
}
