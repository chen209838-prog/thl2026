package dev.tln.ci;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Sends role and phase changes only to clients tracking the entity with the visual channel. */
public final class NativeProfessionVisuals {
    public enum Outfit { NONE, GUARD, ASSAULT, CONTROL, BREACH, CAPTAIN, ZOMBIE_CAPTAIN, ZOMBIE_ASSAULT, ZOMBIE_GUARD, ZOMBIE_CONTROL, ZOMBIE_BREACH,
        HUSK_CAPTAIN, HUSK_ASSAULT, HUSK_GUARD, HUSK_CONTROL, HUSK_BREACH,
        SKELETON_CAPTAIN, SKELETON_SNIPER, SKELETON_SUPPRESS, SKELETON_SKIRMISH, SKELETON_TACTICAL,
        SPIDER_CHIEF, SPIDER_HUNTER, SPIDER_WEB, SPIDER_VENOM, SPIDER_MOUNT,
        STRAY_CAPTAIN, STRAY_SNIPER, STRAY_SUPPRESS, STRAY_SKIRMISH, STRAY_TACTICAL,
        BOGGED_CAPTAIN, BOGGED_SNIPER, BOGGED_SUPPRESS, BOGGED_SKIRMISH, BOGGED_TACTICAL,
        WITHER_SKELETON_CAPTAIN, WITHER_SKELETON_KNIGHT, WITHER_SKELETON_LANCER, WITHER_SKELETON_SOUL, WITHER_SKELETON_CURSE,
        ZOMBIE_VILLAGER_CAPTAIN, ZOMBIE_VILLAGER_ASSAULT, ZOMBIE_VILLAGER_CONTROL, ZOMBIE_VILLAGER_GUARD, ZOMBIE_VILLAGER_BREACH,
        ZOMBIFIED_PIGLIN_CAPTAIN, ZOMBIFIED_PIGLIN_REVENGE, ZOMBIFIED_PIGLIN_BLOOD, ZOMBIFIED_PIGLIN_GUARD, ZOMBIFIED_PIGLIN_HUNTER,
        PIGLIN_CAPTAIN, PIGLIN_ASSAULT, PIGLIN_CROSSBOW, PIGLIN_HEAVY, PIGLIN_HUNTER,
        PIGLIN_BRUTE_CAPTAIN, PIGLIN_BRUTE_BERSERKER, PIGLIN_BRUTE_GUARD, PIGLIN_BRUTE_BREAKER, PIGLIN_BRUTE_EXECUTIONER,
        PILLAGER_CAPTAIN, PILLAGER_MARKSMAN, PILLAGER_GUNNER, PILLAGER_DEMOLITION, PILLAGER_SCOUT,
        VINDICATOR_BERSERKER, VINDICATOR_HEAVY, VINDICATOR_EXECUTIONER, VINDICATOR_ENGINEER, VINDICATOR_GUARD,
        EVOKER_SUMMONER, EVOKER_EARTH, EVOKER_ILLUSION, EVOKER_SEAL, EVOKER_WARD;

        public boolean supports(EntityType<?> type) {
            return switch (this) {
                case NONE -> true;
                case EVOKER_SUMMONER, EVOKER_EARTH, EVOKER_ILLUSION, EVOKER_SEAL, EVOKER_WARD -> type == EntityType.EVOKER;
                case VINDICATOR_BERSERKER, VINDICATOR_HEAVY, VINDICATOR_EXECUTIONER, VINDICATOR_ENGINEER, VINDICATOR_GUARD -> type == EntityType.VINDICATOR;
                case PILLAGER_CAPTAIN, PILLAGER_MARKSMAN, PILLAGER_GUNNER, PILLAGER_DEMOLITION, PILLAGER_SCOUT -> type == EntityType.PILLAGER;
                case PIGLIN_BRUTE_CAPTAIN, PIGLIN_BRUTE_BERSERKER, PIGLIN_BRUTE_GUARD, PIGLIN_BRUTE_BREAKER, PIGLIN_BRUTE_EXECUTIONER -> type == EntityType.PIGLIN_BRUTE;
                case PIGLIN_CAPTAIN, PIGLIN_ASSAULT, PIGLIN_CROSSBOW, PIGLIN_HEAVY, PIGLIN_HUNTER -> type == EntityType.PIGLIN;
                case ZOMBIFIED_PIGLIN_CAPTAIN, ZOMBIFIED_PIGLIN_REVENGE, ZOMBIFIED_PIGLIN_BLOOD, ZOMBIFIED_PIGLIN_GUARD, ZOMBIFIED_PIGLIN_HUNTER -> type == EntityType.ZOMBIFIED_PIGLIN;
                case ZOMBIE_VILLAGER_CAPTAIN, ZOMBIE_VILLAGER_ASSAULT, ZOMBIE_VILLAGER_CONTROL, ZOMBIE_VILLAGER_GUARD, ZOMBIE_VILLAGER_BREACH -> type == EntityType.ZOMBIE_VILLAGER;
                case WITHER_SKELETON_CAPTAIN, WITHER_SKELETON_KNIGHT, WITHER_SKELETON_LANCER, WITHER_SKELETON_SOUL, WITHER_SKELETON_CURSE -> type == EntityType.WITHER_SKELETON;
                case BOGGED_CAPTAIN, BOGGED_SNIPER, BOGGED_SUPPRESS, BOGGED_SKIRMISH, BOGGED_TACTICAL -> type == EntityType.BOGGED;
                case STRAY_CAPTAIN, STRAY_SNIPER, STRAY_SUPPRESS, STRAY_SKIRMISH, STRAY_TACTICAL -> type == EntityType.STRAY;
                case SPIDER_CHIEF, SPIDER_HUNTER, SPIDER_WEB, SPIDER_VENOM, SPIDER_MOUNT ->
                        type == EntityType.SPIDER || type == EntityType.CAVE_SPIDER;
                case ZOMBIE_CAPTAIN, ZOMBIE_ASSAULT, ZOMBIE_GUARD, ZOMBIE_CONTROL, ZOMBIE_BREACH -> type == EntityType.ZOMBIE;
                case HUSK_CAPTAIN, HUSK_ASSAULT, HUSK_GUARD, HUSK_CONTROL, HUSK_BREACH -> type == EntityType.HUSK;
                case SKELETON_CAPTAIN, SKELETON_SNIPER, SKELETON_SUPPRESS, SKELETON_SKIRMISH, SKELETON_TACTICAL -> type == EntityType.SKELETON;
                case GUARD, ASSAULT, CONTROL, BREACH, CAPTAIN -> type == EntityType.DROWNED;
            }; }
    }
    public enum Phase {
        IDLE(Outfit.NONE),
        RAISE(Outfit.GUARD), BLOCK(Outfit.GUARD), BASH_WINDUP(Outfit.GUARD), BASH(Outfit.GUARD), RECOVER(Outfit.GUARD),
        CHARGE_READY(Outfit.ASSAULT), CHARGING(Outfit.ASSAULT), CHARGE_HIT(Outfit.ASSAULT), CHARGE_RECOVER(Outfit.ASSAULT),
        CHAIN_READY(Outfit.CONTROL), CHAIN_RELEASE(Outfit.CONTROL),
        BREACH_AXE(Outfit.BREACH), BREACH_PICK(Outfit.BREACH), BREACH_RECOVER(Outfit.BREACH), CAPTAIN_SIGNAL(Outfit.CAPTAIN), ZOMBIE_RALLY(Outfit.ZOMBIE_CAPTAIN),
        ZOMBIE_AXE_READY(Outfit.ZOMBIE_ASSAULT), ZOMBIE_AXE_RUN(Outfit.ZOMBIE_ASSAULT),
        ZOMBIE_AXE_RECOVER(Outfit.ZOMBIE_ASSAULT);

        private final Outfit outfit;

        Phase(Outfit outfit) { this.outfit = outfit; }

        boolean appliesTo(Outfit candidate) {
            return this == IDLE || outfit == candidate;
        }
    }

    public record State(Outfit outfit, Phase phase, long since) {
        public static final State NONE = new State(Outfit.NONE, Phase.IDLE, 0);
    }

    record Snapshot(int id, UUID uuid, int outfit, int phase, int elapsed) implements CustomPacketPayload {
        static final Type<Snapshot> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, "drowned_outfit"));
        static final StreamCodec<FriendlyByteBuf, Snapshot> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Snapshot::id, UUIDUtil.STREAM_CODEC, Snapshot::uuid,
                ByteBufCodecs.VAR_INT, Snapshot::outfit, ByteBufCodecs.VAR_INT, Snapshot::phase,
                ByteBufCodecs.VAR_INT, Snapshot::elapsed, Snapshot::new);

        @Override public Type<Snapshot> type() { return TYPE; }

        boolean apply(Entity entity, long time) {
            if (!(entity instanceof Mob mob) || !supports(mob) || id != mob.getId() || !uuid.equals(mob.getUUID())
                    || outfit < 0 || outfit >= OUTFITS.length || phase < 0 || phase >= PHASES.length
                    || elapsed < 0 || elapsed > MAX_AGE || !PHASES[phase].appliesTo(OUTFITS[outfit])
                    || !OUTFITS[outfit].supports(mob.getType())) return false;
            access(mob).tln$setProfessionVisual(outfit == Outfit.NONE.ordinal() ? State.NONE
                    : new State(OUTFITS[outfit], PHASES[phase], time - elapsed));
            return true;
        }
    }

    public static final boolean ENABLED = Boolean.getBoolean("tln.ci.professionVisuals");

    private static final int MAX_AGE = 80;
    private static final Phase[] PHASES = Phase.values();
    private static final Outfit[] OUTFITS = Outfit.values();
    private static final Map<Mob, Set<ServerPlayer>> TRACKERS = new HashMap<>();

    private NativeProfessionVisuals() {}

    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("2").optional().playToClient(Snapshot.TYPE, Snapshot.CODEC, (message, context) -> {
            var level = context.player().level();
            if (ENABLED && level.isClientSide()) message.apply(level.getEntity(message.id()), level.getGameTime());
        });
    }

    public static State state(Mob mob) { return access(mob).tln$professionVisual(); }

    static void startTracking(PlayerEvent.StartTracking event) {
        if (!ENABLED) return;
        if (!(event.getTarget() instanceof Mob mob) || !(event.getEntity() instanceof ServerPlayer player)
                || !supports(mob) || !player.connection.hasChannel(Snapshot.TYPE)) return;
        var watchers = TRACKERS.computeIfAbsent(mob, ignored -> new HashSet<>());
        if (!watchers.add(player)) return;
        // StartTracking follows the entity spawn packet. A committed role change also refreshes current viewers.
        if (!refresh(mob) && state(mob).outfit() != Outfit.NONE) player.connection.send(snapshot(mob));
    }

    static void stopTracking(PlayerEvent.StopTracking event) {
        if (!(event.getTarget() instanceof Mob mob)) return;
        var watchers = TRACKERS.get(mob);
        if (watchers != null && watchers.remove(event.getEntity()) && watchers.isEmpty()) TRACKERS.remove(mob);
    }

    static boolean supports(Entity entity) {
        return entity.getType() == EntityType.ZOMBIE || entity.getType() == EntityType.DROWNED
                || entity.getType() == EntityType.HUSK || entity.getType() == EntityType.SKELETON || entity.getType() == EntityType.STRAY || entity.getType() == EntityType.BOGGED || entity.getType() == EntityType.WITHER_SKELETON || entity.getType() == EntityType.ZOMBIE_VILLAGER
                || entity.getType() == EntityType.ZOMBIFIED_PIGLIN || entity.getType() == EntityType.PIGLIN
                || entity.getType() == EntityType.PIGLIN_BRUTE || entity.getType() == EntityType.PILLAGER || entity.getType() == EntityType.VINDICATOR || entity.getType() == EntityType.EVOKER
                || entity.getType() == EntityType.SPIDER || entity.getType() == EntityType.CAVE_SPIDER;
    }

    static boolean refresh(Mob mob) {
        Outfit outfit = equippedOutfit(mob);
        if (state(mob).outfit() == outfit) return false;
        publish(mob, outfit == Outfit.NONE ? State.NONE : new State(outfit, Phase.IDLE, mob.level().getGameTime()));
        return true;
    }

    private static Outfit equippedOutfit(Mob mob) {
        var nbt = mob.getPersistentData();
        if (mob.isBaby() || !nbt.getBoolean(NativeEquipment.DONE)) return Outfit.NONE;
        if (mob.getType() == EntityType.ZOMBIE)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:zombie")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.ZOMBIE_CAPTAIN;
                case "assault" -> Outfit.ZOMBIE_ASSAULT;
                case "guard" -> Outfit.ZOMBIE_GUARD;
                case "control" -> Outfit.ZOMBIE_CONTROL;
                case "breach" -> Outfit.ZOMBIE_BREACH;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.HUSK)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:husk")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.HUSK_CAPTAIN;
                case "assault" -> Outfit.HUSK_ASSAULT;
                case "guard" -> Outfit.HUSK_GUARD;
                case "control" -> Outfit.HUSK_CONTROL;
                case "breach" -> Outfit.HUSK_BREACH;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.EVOKER)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:evoker")).map(role -> switch (role.role()) {
                case "summoner" -> Outfit.EVOKER_SUMMONER;
                case "earth" -> Outfit.EVOKER_EARTH;
                case "illusion" -> Outfit.EVOKER_ILLUSION;
                case "seal" -> Outfit.EVOKER_SEAL;
                case "ward" -> Outfit.EVOKER_WARD;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.VINDICATOR)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:vindicator")).map(role -> switch (role.role()) {
                case "berserker" -> Outfit.VINDICATOR_BERSERKER;
                case "heavy" -> Outfit.VINDICATOR_HEAVY;
                case "executioner" -> Outfit.VINDICATOR_EXECUTIONER;
                case "engineer" -> Outfit.VINDICATOR_ENGINEER;
                case "guard" -> Outfit.VINDICATOR_GUARD;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.PILLAGER)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:pillager")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.PILLAGER_CAPTAIN;
                case "marksman" -> Outfit.PILLAGER_MARKSMAN;
                case "gunner" -> Outfit.PILLAGER_GUNNER;
                case "demolition" -> Outfit.PILLAGER_DEMOLITION;
                case "scout" -> Outfit.PILLAGER_SCOUT;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.PIGLIN_BRUTE)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:piglin_brute")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.PIGLIN_BRUTE_CAPTAIN;
                case "berserker" -> Outfit.PIGLIN_BRUTE_BERSERKER;
                case "guard" -> Outfit.PIGLIN_BRUTE_GUARD;
                case "breaker" -> Outfit.PIGLIN_BRUTE_BREAKER;
                case "executioner" -> Outfit.PIGLIN_BRUTE_EXECUTIONER;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.PIGLIN)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:piglin")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.PIGLIN_CAPTAIN;
                case "assault" -> Outfit.PIGLIN_ASSAULT;
                case "crossbow" -> Outfit.PIGLIN_CROSSBOW;
                case "heavy" -> Outfit.PIGLIN_HEAVY;
                case "hunter" -> Outfit.PIGLIN_HUNTER;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.ZOMBIFIED_PIGLIN)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:zombified_piglin")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.ZOMBIFIED_PIGLIN_CAPTAIN;
                case "revenge" -> Outfit.ZOMBIFIED_PIGLIN_REVENGE;
                case "blood" -> Outfit.ZOMBIFIED_PIGLIN_BLOOD;
                case "guard" -> Outfit.ZOMBIFIED_PIGLIN_GUARD;
                case "hunter" -> Outfit.ZOMBIFIED_PIGLIN_HUNTER;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob instanceof ZombieVillager villager && mob.getType() == EntityType.ZOMBIE_VILLAGER) {
            if (villager.isConverting()) return Outfit.NONE;
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:zombie_villager")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.ZOMBIE_VILLAGER_CAPTAIN;
                case "assault" -> Outfit.ZOMBIE_VILLAGER_ASSAULT;
                case "control" -> Outfit.ZOMBIE_VILLAGER_CONTROL;
                case "guard" -> Outfit.ZOMBIE_VILLAGER_GUARD;
                case "breach" -> Outfit.ZOMBIE_VILLAGER_BREACH;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        }
        if (mob.getType() == EntityType.WITHER_SKELETON)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:wither_skeleton")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.WITHER_SKELETON_CAPTAIN;
                case "knight" -> Outfit.WITHER_SKELETON_KNIGHT;
                case "lancer" -> Outfit.WITHER_SKELETON_LANCER;
                case "soul" -> Outfit.WITHER_SKELETON_SOUL;
                case "curse" -> Outfit.WITHER_SKELETON_CURSE;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.BOGGED)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:bogged")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.BOGGED_CAPTAIN;
                case "sniper" -> Outfit.BOGGED_SNIPER;
                case "suppress" -> Outfit.BOGGED_SUPPRESS;
                case "skirmish" -> Outfit.BOGGED_SKIRMISH;
                case "tactical" -> Outfit.BOGGED_TACTICAL;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.STRAY)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:stray")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.STRAY_CAPTAIN;
                case "sniper" -> Outfit.STRAY_SNIPER;
                case "suppress" -> Outfit.STRAY_SUPPRESS;
                case "skirmish" -> Outfit.STRAY_SKIRMISH;
                case "tactical" -> Outfit.STRAY_TACTICAL;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.SKELETON)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:skeleton")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.SKELETON_CAPTAIN;
                case "sniper" -> Outfit.SKELETON_SNIPER;
                case "suppress" -> Outfit.SKELETON_SUPPRESS;
                case "skirmish" -> Outfit.SKELETON_SKIRMISH;
                case "tactical" -> Outfit.SKELETON_TACTICAL;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (mob.getType() == EntityType.SPIDER || mob.getType() == EntityType.CAVE_SPIDER) {
            var species = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
            return MobState.read(nbt).filter(role -> role.species().equals(species)).map(role -> switch (role.role()) {
                case "chief" -> Outfit.SPIDER_CHIEF;
                case "hunter" -> Outfit.SPIDER_HUNTER;
                case "web" -> Outfit.SPIDER_WEB;
                case "venom" -> Outfit.SPIDER_VENOM;
                case "mount" -> Outfit.SPIDER_MOUNT;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        }
        if (mob.getType() != EntityType.DROWNED) return Outfit.NONE;
        return MobState.read(nbt).filter(role -> role.species().equals("minecraft:drowned")).map(role ->
                switch (role.role()) {
                    case "guard" -> Outfit.GUARD;
                    case "assault" -> Outfit.ASSAULT;
                    case "control" -> Outfit.CONTROL;
                    case "breach" -> Outfit.BREACH;
                    case "captain" -> Outfit.CAPTAIN;
                    default -> Outfit.NONE;
                }).orElse(Outfit.NONE);
    }

    static void phase(Mob mob, Phase phase) {
        refresh(mob);
        var state = state(mob);
        if (state.outfit() != Outfit.NONE && phase.appliesTo(state.outfit()) && state.phase() != phase)
            publish(mob, new State(state.outfit(), phase, mob.level().getGameTime()));
    }

    static void leave(Entity entity) {
        if (entity instanceof Mob mob) TRACKERS.remove(mob);
        else if (entity instanceof ServerPlayer player)
            TRACKERS.values().removeIf(watchers -> watchers.remove(player) && watchers.isEmpty());
    }

    static void clear() { TRACKERS.clear(); }

    static Snapshot snapshot(Mob mob) {
        State state = state(mob);
        int age = (int) Math.clamp(mob.level().getGameTime() - state.since(), 0, MAX_AGE);
        return new Snapshot(mob.getId(), mob.getUUID(), state.outfit().ordinal(), state.phase().ordinal(), age);
    }

    private static ProfessionVisualAccess access(Mob mob) { return (ProfessionVisualAccess) mob; }

    private static void publish(Mob mob, State state) {
        access(mob).tln$setProfessionVisual(state);
        var watchers = TRACKERS.get(mob);
        if (watchers == null) return;
        var message = snapshot(mob);
        for (var player : watchers)
            if (player.level() == mob.level() && player.connection.hasChannel(Snapshot.TYPE))
                player.connection.send(message);
    }
}
