package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.slf4j.Logger;
import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Bounded experimental utility skill engine. Native attacks and base attributes stay untouched. */
public final class NativeSkills {
    private static final Logger LOGGER=LogUtils.getLogger();
    static final String NEXT="tln_ci_native_skill_next", CONTROL="tln_ci_native_control_until", GUARD="tln_ci_native_guard_until";
    private static final int MAX_CASTS=64,MAX_ZONES=32,MAX_STARTS_PER_TICK=8,MAX_GUARDS=64;
    private static final Set<String> BOSSES=Set.of("minecraft:warden","minecraft:elder_guardian","minecraft:wither","minecraft:ender_dragon","mutantmonsters:mutant_zombie","mutantmonsters:mutant_skeleton");
    private static final Set<String> UNDEAD=Set.of("minecraft:zombie","minecraft:husk","minecraft:zombie_villager","minecraft:skeleton","minecraft:stray","minecraft:bogged","minecraft:spider","minecraft:cave_spider","minecraft:creeper");
    private static final Set<String> RAID=Set.of("minecraft:pillager","minecraft:vindicator","minecraft:evoker","minecraft:vex","minecraft:ravager");
    private static final Set<String> ZONES=Set.of("poison_zone","mist_zone","sand_zone","fire_zone","web_zone","frost_zone","void_zone");
    private static final Set<String> SUPPORT=Set.of("medic","support","ward");
    private record Cast(Mob source,LivingEntity target,String profile,int due,boolean boss){}
    private record Zone(Mob source,LivingEntity target,String profile,Vec3 center,int expires){}
    private final Map<UUID,Cast> casts=new LinkedHashMap<>();
    private final Map<UUID,NativeProfessionGoal> professions=new LinkedHashMap<>();
    private final List<Zone> zones=new ArrayList<>();
    private final Map<UUID,Mob> guards=new LinkedHashMap<>();
    private final BiPredicate<ServerLevel,BlockPos> region;
    private final Predicate<BlockState> barricades;
    final NativeIllusions illusions=new NativeIllusions();
    private int startTick=Integer.MIN_VALUE, starts, skirmishProbes, assaultProbes, drownedAssaultProbes, drownedControlProbes, drownedBreachProbes, breachProbes;

    public NativeSkills(){this(NativeSquads::withinRegion);}

    // GameTest structures sit outside the pack's playable overworld regions.
    NativeSkills(BiPredicate<ServerLevel,BlockPos> region){this(region,state->state.is(NativeZombieBreach.BARRICADES));}
    NativeSkills(BiPredicate<ServerLevel,BlockPos> region,Predicate<BlockState> barricades){
        this.region=region;
        this.barricades=barricades;
    }
    private static String id(LivingEntity e){return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();}
    public static boolean supports(String profile){return range(profile)>=0;}
    static double range(String profile){
        if(profile.equals("boss_illusion"))return 144;
        if(NativeBossActions.range(profile)>=0)return NativeBossActions.range(profile);
        if(NativeDistinctActions.range(profile)>=0)return NativeDistinctActions.range(profile);
        if(NativeSpecialSkills.range(profile)>=0)return NativeSpecialSkills.range(profile);
        if(profile.equals("bone_shield"))return 256;
        if(NativeMobility.special(profile))return 256;
        if(ZONES.contains(profile))return 100;
        if(SUPPORT.contains(profile))return 64;
        return switch(profile){case "pull"->16;case "shield"->100;case "weakness","repel","protect"->64;case "shock"->36;case "advance","dust_advance","breach"->100;case "retreat"->64;case "flank","decoy"->144;case "cover","rally","mark","chain_signal"->256;default->-1;};
    }
    private static String faction(LivingEntity e){
        String id=id(e);
        if(UNDEAD.contains(id)||id.equals(NativeBosses.MUTANT_ZOMBIE)||id.equals(NativeBosses.MUTANT_SKELETON))return "overworld_hostile";
        if(RAID.contains(id))return "raid";
        if(id.equals("minecraft:witch")){
            // Raid witches must not heal the opposing undead faction.
            if(e instanceof net.minecraft.world.entity.raid.Raider r&&r.hasActiveRaid())return "raid";
            return "overworld_hostile";
        }
        if(id.equals("minecraft:piglin")||id.equals("minecraft:piglin_brute"))return "piglin";
        if(id.equals("minecraft:wither_skeleton")||id.equals("minecraft:blaze"))return "nether_undead";
        if(id.equals("minecraft:guardian")||id.equals("minecraft:elder_guardian"))return "temple";
        return id;
    }
    static boolean allied(LivingEntity a,LivingEntity b){
        if(a==b||a.isAlliedTo(b)||b.isAlliedTo(a))return true;
        if(id(a).equals("minecraft:zoglin")||id(b).equals("minecraft:zoglin")){
            var x=MobState.read(a.getPersistentData()).flatMap(MobState::leader);
            var y=MobState.read(b.getPersistentData()).flatMap(MobState::leader);
            return id(a).equals(id(b))&&x.isPresent()&&x.equals(y);
        }
        return faction(a).equals(faction(b));
    }
    private static boolean valid(Mob source,LivingEntity target){
        return !NativeIllusions.illusion(source)&&source.isAlive()&&!source.isRemoved()&&source.level() instanceof ServerLevel&&target!=null&&target.isAlive()&&!target.isRemoved()&&target.level()==source.level()&&source!=target;
    }
    static boolean hostile(Mob source,LivingEntity target){
        return valid(source,target)&&!allied(source,target)&&source.canAttack(target)&&!(target instanceof Player p&&(p.isCreative()||p.isSpectator()));
    }
    static boolean enemy(Mob source,LivingEntity target){
        return hostile(source,target)&&source.getSensing().hasLineOfSight(target);
    }
    static boolean controlled(LivingEntity target){return BOSSES.contains(id(target))||target.level().getGameTime()<target.getPersistentData().getLong(CONTROL);}
    private static void protectControl(LivingEntity target){target.getPersistentData().putLong(CONTROL,target.level().getGameTime()+100);}
    static boolean effect(Mob source,LivingEntity target,Holder<MobEffect> effect,int ticks){
        if(!enemy(source,target)||controlled(target)||NativeIllusions.illusion(target))return false;
        boolean ok=target.addEffect(new MobEffectInstance(effect,ticks,0,false,true,true),source);
        if(ok)protectControl(target);return ok;
    }
    private static boolean supportTarget(Mob source,LivingEntity target,String profile){
        if(!valid(source,target)||NativeIllusions.illusion(target)||!(target instanceof Mob)||!allied(source,target)||BOSSES.contains(id(target))||!source.getSensing().hasLineOfSight(target))return false;
        return switch(profile){
            case "medic"->target.getHealth()<target.getMaxHealth()*.75;
            case "support"->!target.hasEffect(MobEffects.FIRE_RESISTANCE);
            case "ward"->!target.hasEffect(MobEffects.ABSORPTION);
            default->false;
        };
    }
    private boolean eligible(Mob source,LivingEntity target,String profile){
        if(!valid(source,target)||range(profile)<0||source.distanceToSqr(target)>range(profile))return false;
        if(NativeNeutralGuard.holdsPosition(source))return false;
        if(SUPPORT.contains(profile))return supportTarget(source,target,profile);
        if(NativeZombieCaptain.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return NativeZombieCaptain.eligible(source,target,CombatWorldData.get(level.getServer()),region);
        if(NativeHuskCaptain.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return NativeHuskCaptain.eligible(source,target,CombatWorldData.get(level.getServer()),region);
        if(NativeDrownedCaptain.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return NativeDrownedCaptain.eligible(source,target,CombatWorldData.get(level.getServer()),region);
        if(NativeBrainTactics.target(source)!=target||!enemy(source,target))return false;
        if(profile.equals("boss_illusion"))return NativeBosses.id(source).equals(NativeBosses.MUTANT_SKELETON)||NativeBosses.id(source).equals(NativeBosses.ELDER)&&Boolean.getBoolean("tln.ci.elderUtility");
        if(NativeBossActions.range(profile)>=0)return NativeBossActions.eligible(source,target,profile);
        if(profile.equals("shield"))return source.getOffhandItem().is(Items.SHIELD)&&!source.isUsingItem();
        if(profile.equals("bone_shield"))return id(source).equals(NativeBosses.MUTANT_SKELETON)&&NativeProjectileDefense.charges(source)==0;
        if(NativeTactics.command(profile))return true;
        if(NativeDistinctActions.handles(id(source),profile))return NativeDistinctActions.eligible(source,target,profile);
        if(NativeBrainTactics.supports(id(source))&&NativeTactics.movement(profile))return NativeBrainTactics.eligible(source,target,profile);
        if(NativeTactics.movement(profile))return NativeTactics.eligible(source,target,profile);
        if(NativeMobility.special(profile))return NativeMobility.eligible(source,target,profile);
        if(NativeSpecialSkills.range(profile)>=0)return NativeSpecialSkills.eligible(source,target,profile);
        return !controlled(target);
    }
    private LivingEntity select(Mob mob,String profile){
        if(!SUPPORT.contains(profile))return NativeBrainTactics.target(mob);
        var level=(ServerLevel)mob.level();
        return level.getEntitiesOfClass(Mob.class,mob.getBoundingBox().inflate(8),x->mob.distanceToSqr(x)<=64&&supportTarget(mob,x,profile)).stream()
            .min(Comparator.comparingDouble(x->profile.equals("medic")?x.getHealth()/x.getMaxHealth():mob.distanceToSqr(x))).orElse(null);
    }
    public void consider(Mob mob,RoleRegistry registry,int tick){
        if(!mob.isAlive()||!(mob.level() instanceof ServerLevel)||Math.floorMod(tick+mob.getUUID().hashCode(),20)!=0)return;
        if(mob instanceof net.minecraft.world.entity.monster.ZombieVillager&&NativeVillagerCaptain.withdrawing(mob))return;
        if(startTick!=tick){startTick=tick;starts=0;skirmishProbes=0;assaultProbes=0;drownedAssaultProbes=0;drownedControlProbes=0;drownedBreachProbes=0;breachProbes=0;}
        if(starts>=MAX_STARTS_PER_TICK||atCapacity())return;
        var n=mob.getPersistentData();
        if(!n.getBoolean(NativeEquipment.DONE)||n.getBoolean(NativeConversion.PENDING)||NativeLegacyImport.blocked(n)||mob.level().getGameTime()<n.getLong(NEXT))return;
        var state=MobState.read(n).orElse(null);if(state==null||!state.species().equals(id(mob)))return;
        var role=registry.species(state.species()).flatMap(s->s.role(state.role())).orElse(null);
        if(role==null||!supports(role.profile())||NativeTactics.movement(role.profile())&&!NativeTactics.supports(state.species(),role.profile())&&!NativeBrainTactics.supports(state.species())&&!NativeDistinctActions.handles(state.species(),role.profile()))return;
        if(mob instanceof net.minecraft.world.entity.monster.Skeleton skeleton && role.profile().equals("flank")
                && NativeSkeletonBowSkill.handles(skeleton,role.profile()) && skirmishProbes++>=MAX_STARTS_PER_TICK)return;
        if(NativeZombieAssault.handles(mob,role.profile())&&assaultProbes++>=MAX_STARTS_PER_TICK)return;
        if(NativeDrownedAssault.handles(mob,role.profile())&&drownedAssaultProbes++>=MAX_STARTS_PER_TICK)return;
        if(NativeDrownedControl.handles(mob,role.profile())&&drownedControlProbes++>=MAX_STARTS_PER_TICK)return;
        if(NativeDrownedBreach.handles(mob,role.profile())&&drownedBreachProbes++>=MAX_STARTS_PER_TICK)return;
        if(begin(mob,select(mob,role.profile()),role.profile(),tick))starts++;
    }
    // The clock argument is server tick, injectable for deterministic GameTest.
    boolean begin(Mob source,LivingEntity target,String profile,int tick){
        var id=source.getUUID();
        if(atCapacity()||casts.containsKey(id)||professions.containsKey(id)
                ||source.level().getGameTime()<source.getPersistentData().getLong(NEXT))return false;
        if(NativeVillagerCaptain.handles(source,profile)&&source instanceof net.minecraft.world.entity.monster.ZombieVillager captain
                &&source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeVillagerCaptain.class,
                    ()->new NativeVillagerCaptain(captain,CombatWorldData.get(level.getServer()),pos->region.test(level,pos)));
        if(NativeZombieCaptain.handles(source,profile)&&source.level() instanceof ServerLevel level){
            var squads=CombatWorldData.get(level.getServer());
            if(!NativeZombieCaptain.eligible(source,target,squads,region))return false;
            source.getPersistentData().putLong(NEXT,source.level().getGameTime()+NativeZombieCaptain.COOLDOWN);
            casts.put(id,new Cast(source,target,profile,tick+NativeZombieCaptain.WINDUP,false));
            if(source instanceof net.minecraft.world.entity.monster.Zombie zombie)
                NativeProfessionVisuals.phase(zombie, NativeProfessionVisuals.Phase.ZOMBIE_RALLY);
            source.swing(InteractionHand.MAIN_HAND,true);
            particles(source,source.position().add(0,source.getBbHeight()*.65,0),true);
            return true;
        }
        if(NativeHuskCaptain.handles(source,profile)&&source.level() instanceof ServerLevel level){
            var squads=CombatWorldData.get(level.getServer());
            if(!NativeHuskCaptain.eligible(source,target,squads,region))return false;
            source.getPersistentData().putLong(NEXT,source.level().getGameTime()+NativeHuskCaptain.COOLDOWN);
            casts.put(id,new Cast(source,target,profile,tick+NativeHuskCaptain.WINDUP,false));
            source.swing(InteractionHand.MAIN_HAND,true);
            particles(source,source.position().add(0,source.getBbHeight()*.65,0),true);
            return true;
        }
        if(NativeDrownedCaptain.handles(source,profile)&&source.level() instanceof ServerLevel level){
            var squads=CombatWorldData.get(level.getServer());
            if(!NativeDrownedCaptain.canSignal(source,target,squads,region))return false;
            source.getPersistentData().putLong(NEXT,source.level().getGameTime()+NativeDrownedCaptain.COOLDOWN);
            casts.put(id,new Cast(source,target,profile,tick+NativeDrownedCaptain.WINDUP,false));
            if(source instanceof net.minecraft.world.entity.monster.Drowned drowned)
                NativeProfessionVisuals.phase(drowned, NativeProfessionVisuals.Phase.CAPTAIN_SIGNAL);
            source.swing(InteractionHand.MAIN_HAND,true);
            particles(source,source.position().add(0,source.getBbHeight()*.65,0),true);
            return true;
        }
        if(source instanceof net.minecraft.world.entity.monster.Skeleton skeleton && NativeSkeletonBowSkill.handles(skeleton,profile)
                && source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeSkeletonBowSkill.class,
                    ()->new NativeSkeletonBowSkill(skeleton,pos->region.test(level,pos)));
        if(NativeHuskAssault.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeHuskAssault.class,
                    ()->new NativeHuskAssault(source,pos->region.test(level,pos)));
        if(NativeDrownedAssault.handles(source,profile)&&source instanceof net.minecraft.world.entity.monster.Drowned drowned
                &&source.level() instanceof ServerLevel level&&drownedAssaultProbes<MAX_STARTS_PER_TICK){
            drownedAssaultProbes++;
            return beginProfession(source,target,NativeDrownedAssault.class,
                    ()->new NativeDrownedAssault(drowned,pos->region.test(level,pos)));
        }
        if(NativeDrownedControl.handles(source,profile)&&source instanceof net.minecraft.world.entity.monster.Drowned drowned
                &&source.level() instanceof ServerLevel level&&drownedControlProbes<MAX_STARTS_PER_TICK){
            drownedControlProbes++;
            return beginProfession(source,target,NativeDrownedControl.class,
                    ()->new NativeDrownedControl(drowned,pos->region.test(level,pos)));
        }
        if(NativeDrownedBreach.handles(source,profile)&&source instanceof net.minecraft.world.entity.monster.Drowned drowned
                &&source.level() instanceof ServerLevel level&&drownedBreachProbes<MAX_STARTS_PER_TICK){
            drownedBreachProbes++;
            return beginProfession(source,target,NativeDrownedBreach.class,
                    ()->new NativeDrownedBreach(drowned,level,(world,pos)->region.test(world,pos),barricades));
        }
        if(NativeHuskControl.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeHuskControl.class,
                    ()->new NativeHuskControl(source,pos->region.test(level,pos)));
        if(NativeHuskGuard.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeHuskGuard.class,
                    ()->new NativeHuskGuard(source,pos->region.test(level,pos)));
        if(NativeDrownedShield.handles(source,profile)&&source instanceof net.minecraft.world.entity.monster.Drowned drowned
                &&source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeDrownedShield.class,
                    ()->new NativeDrownedShield(drowned,pos->region.test(level,pos)));
        if(NativeZombieAssault.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeZombieAssault.class,
                    ()->new NativeZombieAssault(source,pos->region.test(level,pos)));
        if(NativeZombieControl.handles(source,profile))
            return beginProfession(source,target,NativeZombieControl.class,()->new NativeZombieControl(source));
        if(NativeZombieGuard.handles(source,profile)&&source.level() instanceof ServerLevel level)
            return beginProfession(source,target,NativeZombieGuard.class,
                    ()->new NativeZombieGuard(source,(world,pos)->region.test(world,pos)));
        if(NativeHuskBreach.handles(source,profile)&&source.level() instanceof ServerLevel level&&breachProbes<MAX_STARTS_PER_TICK){
            breachProbes++;
            if(beginProfession(source,target,NativeHuskBreach.class,()->new NativeHuskBreach(source,level,region,barricades)))return true;
        }
        if(NativeZombieBreach.handles(source,profile)&&source.level() instanceof ServerLevel level&&breachProbes<MAX_STARTS_PER_TICK){
            breachProbes++;
            if(beginProfession(source,target,NativeZombieBreach.class,()->new NativeZombieBreach(source,level,region,barricades)))return true;
        }
        if(!eligible(source,target,profile))return false;
        source.getPersistentData().putLong(NEXT,source.level().getGameTime()+200);
        casts.put(source.getUUID(),new Cast(source,target,profile,tick+20,false));
        particles(source,source.position().add(0,source.getBbHeight()*.65,0),true);
        return true;
    }
    private boolean atCapacity(){return casts.size()+professions.size()>=MAX_CASTS;}
    private <G extends NativeProfessionGoal> boolean beginProfession(Mob source,LivingEntity target,Class<G> type,Supplier<G> create){
        var goal=source.goalSelector.getAvailableGoals().stream().map(g->g.getGoal())
                .filter(type::isInstance).map(type::cast).findFirst().orElse(null);
        boolean install=goal==null;
        if(install)goal=create.get();
        if(!goal.offer(target))return false;
        if(install)source.goalSelector.addGoal(1,goal);
        source.getPersistentData().putLong(NEXT,source.level().getGameTime()+goal.cooldown());
        professions.put(source.getUUID(),goal);
        return true;
    }
    boolean beginBoss(Mob source,LivingEntity target,String profile,int tick){
        if(!NativeBosses.enabled()||!NativeBosses.recognized(id(source))||atCapacity()||casts.containsKey(source.getUUID())||professions.containsKey(source.getUUID())||
            source.level().getGameTime()<source.getPersistentData().getLong(NativeBosses.NEXT)||!eligible(source,target,profile))return false;
        source.getPersistentData().putLong(NativeBosses.NEXT,source.level().getGameTime()+300);
        casts.put(source.getUUID(),new Cast(source,target,profile,tick+30,true));
        particles(source,source.position().add(0,source.getBbHeight()*.65,0),true);return true;
    }
    public void interrupt(LivingEntity e){
        clearSignalPose(casts.remove(e.getUUID()));
        var profession=professions.get(e.getUUID());
        if(profession!=null)profession.interrupt();
    }
    private static void clearSignalPose(Cast cast){
        if(cast!=null && cast.source() instanceof net.minecraft.world.entity.monster.Zombie drowned
                                && (NativeProfessionVisuals.state(drowned).phase()==NativeProfessionVisuals.Phase.CAPTAIN_SIGNAL
                || NativeProfessionVisuals.state(drowned).phase()==NativeProfessionVisuals.Phase.ZOMBIE_RALLY))
            NativeProfessionVisuals.phase(drowned, NativeProfessionVisuals.Phase.IDLE);
    }
    void shieldBlock(LivingShieldBlockEvent event){
        var profession=professions.get(event.getEntity().getUUID());
        if(profession instanceof NativeHuskGuard guard)guard.onShieldBlock(event);
        if(profession instanceof NativeDrownedShield guard)guard.onShieldBlock(event);
    }
    public void leave(LivingEntity e){
        interrupt(e);zones.removeIf(z->z.source()==e||z.target()==e);
        var profession=professions.remove(e.getUUID());if(profession!=null)profession.stop();
        Mob guard=guards.remove(e.getUUID());if(guard!=null)releaseGuard(guard);
    }
    public void clear(){
        professions.values().forEach(NativeProfessionGoal::stop);
        professions.clear();
        guards.values().forEach(NativeSkills::releaseGuard);
        guards.clear();casts.values().forEach(NativeSkills::clearSignalPose);casts.clear();zones.clear();illusions.clear();starts=0;skirmishProbes=0;assaultProbes=0;drownedAssaultProbes=0;drownedControlProbes=0;drownedBreachProbes=0;breachProbes=0;startTick=Integer.MIN_VALUE;
    }
    private static void releaseGuard(Mob mob){
        if(mob.getPersistentData().getLong(GUARD)>0&&mob.isUsingItem()&&mob.getUsedItemHand()==InteractionHand.OFF_HAND&&mob.getOffhandItem().is(Items.SHIELD))mob.stopUsingItem();
        mob.getPersistentData().remove(GUARD);
    }
    public void recoverGuard(Mob mob){if(mob.getPersistentData().getLong(GUARD)>0)releaseGuard(mob);}
    public void tick(int tick){
        illusions.tick();
        professions.values().removeIf(profession->!profession.active());
        var it=casts.values().iterator();
        while(it.hasNext()){
            var c=it.next();
            if(c.boss()&&!NativeBosses.enabled()||!eligible(c.source(),c.target(),c.profile())||tick>c.due()+10){it.remove();clearSignalPose(c);continue;}
            if(NativeZombieCaptain.handles(c.source(),c.profile())&&tick<c.due()
                    &&Math.floorMod(tick-(c.due()-NativeZombieCaptain.WINDUP),6)==0)
                c.source().swing(InteractionHand.MAIN_HAND,true);
            if(NativeHuskCaptain.handles(c.source(),c.profile())&&tick<c.due()
                    &&Math.floorMod(tick-(c.due()-NativeHuskCaptain.WINDUP),5)==0)
                c.source().swing(InteractionHand.MAIN_HAND,true);
            if(NativeDrownedCaptain.handles(c.source(),c.profile())&&tick<c.due()
                    &&Math.floorMod(tick-(c.due()-NativeDrownedCaptain.WINDUP),6)==0)
                c.source().swing(InteractionHand.MAIN_HAND,true);
            if(tick<c.due())continue;
            it.remove();
            clearSignalPose(c);try{execute(c,tick);}catch(RuntimeException e){LOGGER.warn("TLN skill {} failed: {}",c.profile(),e.toString());}
        }
        var g=guards.values().iterator();
        while(g.hasNext()){
            var m=g.next();
            if(!m.isAlive()||m.isRemoved()||m.level().getGameTime()>=m.getPersistentData().getLong(GUARD)||!m.getOffhandItem().is(Items.SHIELD)){
                releaseGuard(m);g.remove();
            }
        }
        if(tick%10!=0)return;
        var zi=zones.iterator();
        while(zi.hasNext()){
            var z=zi.next();
            if(tick>=z.expires()||!valid(z.source(),z.target())||NativeBrainTactics.target(z.source())!=z.target()){zi.remove();continue;}
            var level=(ServerLevel)z.source().level();
            if(!level.hasChunkAt(BlockPos.containing(z.center()))){zi.remove();continue;}
            particles(z.source(),z.center().add(0,.2,0),false);
            Set<LivingEntity> targets=new LinkedHashSet<>();targets.add(z.target());
            for(var ally:level.getEntitiesOfClass(Mob.class,z.source().getBoundingBox().inflate(14),m->m.isAlive()&&NativeSkills.allied(z.source(),m))){
                if(targets.size()>=4)break;
                var enemy=NativeBrainTactics.target(ally);
                if(enemy!=null&&enemy.position().distanceToSqr(z.center())<=9&&NativeSkills.enemy(ally,enemy))targets.add(enemy);
            }
            for(var target:targets){
                if(target.position().distanceToSqr(z.center())>9||!enemy(z.source(),target)||controlled(target)||NativeIllusions.illusion(target))continue;
                if(z.profile().equals("fire_zone")){
                    if(!target.fireImmune()&&!target.isOnFire()){target.setRemainingFireTicks(30);protectControl(target);}
                }else{
                    Holder<MobEffect> fx=switch(z.profile()){
                        case "poison_zone"->MobEffects.POISON;case "sand_zone"->MobEffects.BLINDNESS;case "mist_zone"->MobEffects.WEAKNESS;default->MobEffects.MOVEMENT_SLOWDOWN;
                    };
                    effect(z.source(),target,fx,30);
                }
            }
        }
    }
    private void execute(Cast c,int tick){
        var m=c.source();var t=c.target();String profile=c.profile();
        particles(m,m.position().add(0,m.getBbHeight()*.65,0),false);
        if(ZONES.contains(profile)){
            if(zones.size()<MAX_ZONES)zones.add(new Zone(m,t,profile,t.position(),tick+80));
            return;
        }
        if(profile.equals("boss_illusion")){illusions.create(m,t);return;}
        if(NativeBossActions.range(profile)>=0){NativeBossActions.execute(m,t,profile);return;}
        if(NativeZombieCaptain.handles(m,profile)&&m.level() instanceof ServerLevel level){
            NativeZombieCaptain.execute(m,t,CombatWorldData.get(level.getServer()),region);
            return;
        }
        if(NativeHuskCaptain.handles(m,profile)&&m.level() instanceof ServerLevel level){
            NativeHuskCaptain.execute(m,t,CombatWorldData.get(level.getServer()),region);
            return;
        }
        if(NativeDrownedCaptain.handles(m,profile)&&m.level() instanceof ServerLevel level){
            NativeDrownedCaptain.execute(m,t,CombatWorldData.get(level.getServer()),region);
            return;
        }
        if(NativeTactics.command(profile)){NativeTactics.issue(m,t,profile);return;}
        if(profile.equals("decoy"))illusions.create(m,t);
        if(NativeDistinctActions.handles(id(m),profile)){NativeDistinctActions.execute(m,t,profile);return;}
        if(NativeBrainTactics.supports(id(m))&&NativeTactics.movement(profile)){NativeBrainTactics.request(m,t,profile);return;}
        if(NativeTactics.movement(profile)){NativeTactics.request(m,t,profile);return;}
        if(NativeMobility.special(profile)){NativeMobility.request(m,t,profile);return;}
        if(NativeSpecialSkills.range(profile)>=0){NativeSpecialSkills.execute(m,t,profile);return;}
        switch(profile){
            case "bone_shield"->NativeProjectileDefense.raise(m);
            case "medic"->t.heal(2);
            case "support"->t.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,100,0),m);
            case "ward"->t.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,100,0),m);
            case "weakness"->effect(m,t,MobEffects.WEAKNESS,40);
            case "pull","repel","protect","shock"->{
                boolean pull=profile.equals("pull");
                if(effect(m,t,MobEffects.MOVEMENT_SLOWDOWN,pull?40:30)&&!t.isPassenger()){
                    double dx=t.getX()-m.getX(),dz=t.getZ()-m.getZ();
                    if(dx*dx+dz*dz>.01)t.knockback(pull?.35:.45,pull?dx:-dx,pull?dz:-dz);
                }
            }
            case "shield"->{
                if(guards.size()>=MAX_GUARDS)return;
                m.getLookControl().setLookAt(t);
                m.startUsingItem(InteractionHand.OFF_HAND);
                m.getPersistentData().putLong(GUARD,m.level().getGameTime()+20);
                guards.put(m.getUUID(),m);
            }
            default->{}
        }
    }
    private static void particles(Mob source,Vec3 pos,boolean cast){
        if(source.level() instanceof ServerLevel level)level.sendParticles(cast?ParticleTypes.ENCHANT:ParticleTypes.POOF,pos.x,pos.y,pos.z,12,.5,.35,.5,.02);
    }
}
