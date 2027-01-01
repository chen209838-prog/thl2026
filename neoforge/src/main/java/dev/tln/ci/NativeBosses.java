package dev.tln.ci;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
import java.lang.reflect.Field;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.neoforged.fml.ModList;

/** Monotonic phase overlay; does not replace native attacks, revival or base statistics. */
public final class NativeBosses {
    static final String PHASE="tln_ci_native_boss_phase",LAST="tln_ci_native_boss_last",NEXT="tln_ci_native_boss_next";
    static final String MUTANT_ZOMBIE="mutantmonsters:mutant_zombie",MUTANT_SKELETON="mutantmonsters:mutant_skeleton";
    static final String WARDEN="minecraft:warden",ELDER="minecraft:elder_guardian";
    private static final Logger LOGGER=LogUtils.getLogger();
    private static final int TOTAL_PHASES=4;
    private static final Map<String,String> TITLES=Map.of(MUTANT_ZOMBIE,"尸骸暴君",MUTANT_SKELETON,"白骨君王",WARDEN,"深渊守望者",ELDER,"深海君主");
    private final Map<UUID,ServerBossEvent> bars=new HashMap<>();
    private static boolean elderLookupWarned;
    // Boss AI Tweaks 1.0.3 injects this precise field into ElderGuardian.
    // Mixin may prefix the field name; match only this suffix and ServerBossEvent type.
    private static final ClassValue<Optional<Field>> ELDER_FIELD=new ClassValue<>(){
        @Override protected Optional<Field> computeValue(Class<?> type){
            for(Class<?> cls=type;cls!=null;cls=cls.getSuperclass())for(var f:cls.getDeclaredFields()){
                if(f.getName().endsWith("boss_ai_tweaks$bossBar")&&ServerBossEvent.class.isAssignableFrom(f.getType())){
                    try{if(f.trySetAccessible())return Optional.of(f);}catch(RuntimeException ignored){}
                }
            }
            return Optional.empty();
        }
    };
    /** Optional bridge usable by the existing KubeJS script without activating native combat. */
    public static ServerBossEvent existingElderBar(Mob mob){
        if(!ELDER.equals(id(mob)))return null;
        try{
            var field=ELDER_FIELD.get(mob.getClass()).orElse(null);
            if(field!=null&&field.get(mob) instanceof ServerBossEvent bar)return bar;
        }catch(ReflectiveOperationException|RuntimeException e){
            if(!elderLookupWarned){elderLookupWarned=true;LOGGER.warn("TLN could not reuse Boss AI Tweaks elder bar: {}",e.toString());}
        }
        return null;
    }
    static Component phaseTitle(String species,Component fallback,int phase){
        var name=TITLES.containsKey(species)?Component.literal(TITLES.get(species)):fallback.copy();
        return name.append(Component.literal(" · 阶段 "+Math.clamp(phase,1,TOTAL_PHASES)+"/"+TOTAL_PHASES));
    }
    static float progress(float health,float max){
        return Float.isFinite(health)&&Float.isFinite(max)&&max>0?Math.clamp(health/max,0,1):0;
    }
    // The bar carried a bare PROGRESS for every stage, so apart from the label nothing about the bar
    // said which phase the boss was in. The colour stays the fixed Dragon magenta, but the notch pattern
    // now frays as the boss escalates — its tick count climbing 6→10→12→20 across the four phases — so
    // the stripped bar reads the escalation at a glance. Pure mapping of the phase, clamped to 1..4.
    static BossEvent.BossBarOverlay overlay(int phase){
        return switch(Math.clamp(phase,1,TOTAL_PHASES)){
            case 1->BossEvent.BossBarOverlay.NOTCHED_6;
            case 2->BossEvent.BossBarOverlay.NOTCHED_10;
            case 3->BossEvent.BossBarOverlay.NOTCHED_12;
            default->BossEvent.BossBarOverlay.NOTCHED_20;
        };
    }
    static void style(ServerBossEvent bar,Mob mob,int phase){
        bar.setName(phaseTitle(id(mob),mob.getDisplayName(),phase));
        bar.setProgress(progress(mob.getHealth(),mob.getMaxHealth()));
        // Dragon-style constant magenta bar (vanilla enum PINK), fixed for every phase; only the notch
        // pattern moves with the phase.
        bar.setColor(BossEvent.BossBarColor.PINK);
        bar.setOverlay(overlay(phase));
    }
    private int startTick=Integer.MIN_VALUE,starts;
    // Hoisted out of the per-tick hook: building these sets on every call allocated needlessly.
    private static final Set<String> RECOGNIZED=Set.of(MUTANT_ZOMBIE,MUTANT_SKELETON,WARDEN,ELDER);
    private static final Set<ResourceLocation> RECOGNIZED_KEYS=Set.of(
        ResourceLocation.parse(MUTANT_ZOMBIE),ResourceLocation.parse(MUTANT_SKELETON),
        ResourceLocation.parse(WARDEN),ResourceLocation.parse(ELDER));
    static String id(LivingEntity m){return BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).toString();}
    static boolean recognized(String id){return RECOGNIZED.contains(id);}
    /** Allocation-free variant for the hot entity tick: compares registry keys without a string. */
    static boolean recognized(LivingEntity m){return RECOGNIZED_KEYS.contains(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()));}
    static boolean enabled(){return NativeConfig.feature("tln.ci.disableBossSkills",NativeConfig.BOSS_SKILLS);}
    // Every boss used to cross into its next phase at the same 75/50/25 percent health, so the tyrant,
    // the bonelord, the watcher and the elder all escalated in lockstep and the four phase overlays
    // were interchangeable. Each boss now sets its own boundaries: the 深海君主 escalates earliest
    // (its pressure builds while still healthy), the 尸骸暴君 a touch early, the 白骨君王 latest (it
    // holds its phase longest) and the 深渊守望者 keeps the 75/50/25 baseline. Pure mapping so a test
    // can assert the bosses differ; the phase overlay is still monotonic and no base stat is touched.
    record Thresholds(float second,float third,float fourth){}
    static Thresholds threshold(String species){
        return switch(species){
            case ELDER->new Thresholds(.85f,.6f,.35f);
            case MUTANT_ZOMBIE->new Thresholds(.8f,.55f,.3f);
            case MUTANT_SKELETON->new Thresholds(.7f,.45f,.2f);
            default->new Thresholds(.75f,.5f,.25f);
        };
    }
    static int phase(float ratio){return phase("",ratio);}
    static int phase(String species,float ratio){
        if(!Float.isFinite(ratio))return 1;
        var t=threshold(species);
        return ratio<=t.fourth()?4:ratio<=t.third()?3:ratio<=t.second()?2:1;
    }
    static int updatePhase(Mob mob){
        var n=mob.getPersistentData();
        int current=Math.max(Math.max(Math.clamp(n.getInt(PHASE),1,4),Math.clamp(n.getInt("tln_ci1_phase"),1,4)),phase(id(mob),progress(mob.getHealth(),mob.getMaxHealth())));
        n.putInt(PHASE,current);return current;
    }
    // The boss offer gate used raw inline literals for four of its skills — repel (64), mark (144),
    // frost_zone (100) and boss_illusion (144) — while every other skill already offered over its own
    // authored reach. So the two illusionists (the 白骨君王's skeleton and the 深海君主) both offered
    // boss_illusion over one identical 144, and the two shockers (the 尸骸暴君 and the 深渊守望者) both
    // offered repel over one identical 64. Each now offers over its own reach. Pure mapping so a test
    // can assert the bosses differ; the offer only chooses which skill the boss attempts and no damage
    // or attribute is written.
    record Offer(double reach){}
    static Offer offer(String species,String profile){
        return switch(profile){
            case "repel"->switch(species){
                case WARDEN->new Offer(100);        // the watcher scatters its prey across a wider ring
                case MUTANT_ZOMBIE->new Offer(49);
                default->new Offer(64);
            };
            case "boss_illusion"->switch(species){
                case ELDER->new Offer(196);          // the elder floods the whole hall with doubles
                case MUTANT_SKELETON->new Offer(100);
                default->new Offer(144);
            };
            case "mark"->new Offer(144);
            case "frost_zone"->new Offer(100);
            default->new Offer(NativeBossActions.range(profile));
        };
    }
    // The offer gate lists a boss skill within its authored per-species reach, but the execute gate
    // (NativeSkills.eligible) measured every profile against the generic range(profile). For the two
    // skills that do not live in the NativeBossActions table — repel (the watcher offers 100 over the
    // generic 64) and boss_illusion (the elder offers 196 over the generic 144) — the offer therefore
    // listed a band the boss could never actually fire in. This pure read returns the reach a
    // recognised boss engages a skill over: its authored offer, never below the generic reach, so the
    // offer gate and the execute gate agree. Pure mapping; no damage or attribute is written.
    static double reach(String species,String profile){
        return Math.max(NativeSkills.range(profile),offer(species,profile).reach());
    }
    // Every boss used to re-arm its next skill on one identical 300-tick cooldown, so the tyrant, the
    // bonelord, the watcher and the elder all cycled their kits in lockstep and no boss' casting rhythm
    // differed. Each now re-arms on its own window: the boneshard skeleton cycles fastest, the tyrant
    // sustains its pressure next, the watcher winds up longest, and the elder keeps the 300 baseline for
    // itself and any unrecognised boss. Pure mapping so a test can assert the bosses differ; only the
    // same NEXT key written before the same cast is queued and no damage or attribute is written.
    static int bossCooldown(String species){
        return switch(species){
            case MUTANT_SKELETON->260;   // the boneshard skeleton cycles its kit fastest
            case MUTANT_ZOMBIE->280;     // the tyrant keeps the pressure up
            case WARDEN->320;            // the watcher winds up the longest
            default->300;                // the elder and any unrecognised boss keep the baseline
        };
    }
    // Every boss also woke on one identical ten-tick poll (the shared `floorMod(tick+hash,10)` gate),
    // so the tyrant, the bonelord, the watcher and the elder all re-read their phase and scanned for
    // a skill on the exact same beat and none reacted to the battlefield faster than the rest. Each
    // boss now carries its own consideration cadence: the watcher reads the field soonest, the
    // bonelord a beat later, the tyrant slower and the elder lumbers slowest, while any unrecognised
    // boss keeps the 10-tick baseline. Pure mapping so a test can assert the bosses differ; only the
    // same per-tick `due` gate that feeds the existing phase/bar/skill logic is read and no damage or
    // attribute is written.
    static int considerEvery(String species){
        return switch(species){
            case WARDEN->8;            // the watcher reads the field soonest
            case MUTANT_SKELETON->9;   // the boneshard skeleton a beat later
            case MUTANT_ZOMBIE->11;    // the tyrant lumbers behind that
            case ELDER->12;            // the elder lumbers slowest
            default->10;               // any unrecognised boss keeps the baseline
        };
    }
    // Every boss flooded its health bar to players within one identical 48 blocks, so the tyrant's bar,
    // the bonelord's, the watcher's and the elder's all reached exactly the same audience and no boss
    // announced itself over a wider or narrower ring. Each now broadcasts over its own radius — the
    // elder fills the widest hall, the watcher calls across a tighter ring, the tyrant closer and the
    // boneshard skeleton closest — while the bar lifecycle, the 32-bar cap and the alive/non-spectator
    // filters are unchanged. Pure mapping so a test can assert the bosses differ; only the same
    // ServerBossEvent player set is updated and no damage or attribute is written.
    static double barRange(String species){
        return switch(species){
            case ELDER->64;            // the elder fills the widest hall
            case WARDEN->56;           // the watcher calls across a tighter ring
            case MUTANT_ZOMBIE->52;    // the tyrant announces itself nearer
            case MUTANT_SKELETON->44;  // the boneshard skeleton reaches the fewest
            default->48;               // any unrecognised boss keeps the baseline
        };
    }
    // A boss bar must never double up on the one Boss AI Tweaks already injects into the elder guardian.
    // Whether NativeBosses should own a fresh bar, reuse the injected one, or step aside entirely used to
    // be inferred from three inline checks inside updateBar, so the de-duplication rule was control flow.
    // It is now one pure mapping a test can read: every non-elder owns its bar; the elder reuses the
    // injected bar when it is there, steps aside (SKIP) when Boss AI Tweaks owns it but the field was not
    // found, and otherwise owns one.
    enum BarSource{OWN,REUSE,SKIP}
    static BarSource barSource(String species,boolean tweaksLoaded,boolean injectedFound){
        if(!ELDER.equals(species))return BarSource.OWN;
        if(injectedFound)return BarSource.REUSE;
        return tweaksLoaded?BarSource.SKIP:BarSource.OWN;
    }
    // Each boss's escalation used to live as inline `phase>=2 / >=3 / >=4` conditionals scattered
    // through the offer gate, so the skill group a phase unlocked existed only as control flow and no
    // test could read it. Each boss now declares its group as an ordered stage table — (min phase,
    // skill, engagement gate) rows — and the offer gate is just that table trimmed to the phases
    // reached and the gates met. Pure data mapping, so a test can assert the ladder directly.
    //   RANGE      — offered only within the skill's authored engagement reach
    //   UNSHIELDED — offered only while the shield it raises is not already up (no distance gate)
    //   ALWAYS     — offered whenever the phase is reached (the captain rally)
    enum Gate{RANGE,UNSHIELDED,ALWAYS}
    record Stage(int phase,String skill,Gate gate){}
    static List<Stage> stages(String species){
        return switch(species){
            case MUTANT_ZOMBIE->List.of(
                new Stage(2,"mutant_grab",Gate.RANGE),new Stage(3,"mutant_guard_call",Gate.RANGE),
                new Stage(3,"mutant_horde",Gate.RANGE),new Stage(4,"mutant_consume",Gate.RANGE),
                new Stage(4,"repel",Gate.RANGE),new Stage(2,"rally",Gate.ALWAYS));
            case MUTANT_SKELETON->List.of(
                new Stage(3,"mark",Gate.RANGE),new Stage(4,"frost_zone",Gate.RANGE),
                new Stage(3,"bone_shield",Gate.UNSHIELDED),new Stage(4,"boss_illusion",Gate.RANGE),
                new Stage(2,"rally",Gate.ALWAYS));
            case WARDEN->List.of(
                new Stage(2,"warden_darkness",Gate.RANGE),new Stage(2,"warden_sniff",Gate.RANGE),
                new Stage(3,"warden_roar",Gate.RANGE),new Stage(3,"warden_dig",Gate.RANGE),
                new Stage(4,"repel",Gate.RANGE));
            case ELDER->List.of(
                new Stage(2,"elder_pressure",Gate.RANGE),new Stage(2,"elder_ray",Gate.RANGE),
                new Stage(3,"elder_reverse",Gate.RANGE),new Stage(4,"boss_illusion",Gate.RANGE),
                new Stage(4,"elder_cage",Gate.RANGE),new Stage(2,"rally",Gate.ALWAYS));
            default->List.of();
        };
    }
    /** The whole skill group a phase unlocks: every stage whose minimum phase has been reached. */
    static List<String> skillSet(String species,int phase){
        List<String> group=new ArrayList<>();
        for(var stage:stages(species))if(stage.phase()<=phase)group.add(stage.skill());
        return List.copyOf(group);
    }
    /** The phase's skill group trimmed to the stages whose engagement gate passes at distance d. */
    static List<String> options(String id,int phase,double d,boolean elder,boolean shield){
        if(phase<2||!Double.isFinite(d)||d<0||d>256)return List.of();
        if(ELDER.equals(id)&&!elder)return List.of();
        List<String> choices=new ArrayList<>();
        for(var stage:stages(id))if(stage.phase()<=phase&&passes(id,stage,d,shield))choices.add(stage.skill());
        return List.copyOf(choices);
    }
    private static boolean passes(String species,Stage stage,double d,boolean shield){
        return switch(stage.gate()){
            case RANGE->d<=offer(species,stage.skill()).reach();
            case UNSHIELDED->!shield;
            case ALWAYS->true;
        };
    }
    static String rotate(List<String> choices,String last){
        return choices.isEmpty()?"":choices.get((choices.indexOf(last)+1)%choices.size());
    }
    void consider(Mob mob,NativeSkills skills,int tick){
        if(!(mob.level() instanceof ServerLevel level)||mob.isRemoved())return;
        String id=id(mob);if(!recognized(id))return;
        // Do not permanently unregister temporarily downed mutant zombies.
        if(!mob.isAlive()){leave(mob);return;}
        boolean due=Math.floorMod(tick+mob.getUUID().hashCode(),considerEvery(id))==0;
        if(!due&&!id.equals(ELDER))return;
        int phase=updatePhase(mob);
        updateBar(mob,level,phase);
        if(id.equals(MUTANT_SKELETON))NativeProjectileDefense.visual(mob);
        if(!due||!enabled()||phase<2)return;
        if(startTick!=tick){startTick=tick;starts=0;}
        if(starts>=2||level.getGameTime()<mob.getPersistentData().getLong(NEXT))return;
        var target=mob.getTarget();if(target==null||!NativeSkills.enemy(mob,target))return;
        boolean elder=NativeConfig.option("tln.ci.elderUtility",true,NativeConfig.ELDER_UTILITY);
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
            var injected=existingElderBar(mob);
            switch(barSource(id(mob),ModList.get().isLoaded("boss_ai_tweaks"),injected!=null)){
                case REUSE->bar=injected;
                case SKIP->{
                    if(!elderLookupWarned){elderLookupWarned=true;LOGGER.warn("TLN elder boss bar field not found; retaining original mod bar to prevent duplicates");}
                    return;
                }
                default->bar=new ServerBossEvent(phaseTitle(id(mob),mob.getDisplayName(),phase),BossEvent.BossBarColor.PINK,BossEvent.BossBarOverlay.PROGRESS);
            }
            bars.put(mob.getUUID(),bar);
        }
        style(bar,mob,phase);
        bar.setVisible(true);
        Set<ServerPlayer> nearby=new HashSet<>();
        double reach=barRange(id(mob));
        for(var player:level.players())if(player.isAlive()&&!player.isSpectator()&&player.distanceToSqr(mob)<=reach*reach)nearby.add(player);
        for(var player:List.copyOf(bar.getPlayers()))if(!nearby.contains(player))bar.removePlayer(player);
        for(var player:nearby)if(!bar.getPlayers().contains(player))bar.addPlayer(player);
    }
    void leave(Mob mob){var bar=bars.remove(mob.getUUID());if(bar!=null)bar.removeAllPlayers();}
    void clear(){bars.values().forEach(ServerBossEvent::removeAllPlayers);bars.clear();starts=0;startTick=Integer.MIN_VALUE;}
}
