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
import net.minecraft.world.entity.monster.Zombie;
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
        HUSK_CAPTAIN, HUSK_ASSAULT, HUSK_GUARD, HUSK_CONTROL, HUSK_BREACH;

        boolean supports(EntityType<?> type) {
            return switch (this) {
                case NONE -> true;
                case ZOMBIE_CAPTAIN, ZOMBIE_ASSAULT, ZOMBIE_GUARD, ZOMBIE_CONTROL, ZOMBIE_BREACH -> type == EntityType.ZOMBIE;
                case HUSK_CAPTAIN, HUSK_ASSAULT, HUSK_GUARD, HUSK_CONTROL, HUSK_BREACH -> type == EntityType.HUSK;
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
            if (!(entity instanceof Zombie drowned) || !supports(drowned) || id != drowned.getId() || !uuid.equals(drowned.getUUID())
                    || outfit < 0 || outfit >= OUTFITS.length || phase < 0 || phase >= PHASES.length
                    || elapsed < 0 || elapsed > MAX_AGE || !PHASES[phase].appliesTo(OUTFITS[outfit])
                    || !OUTFITS[outfit].supports(drowned.getType())) return false;
            access(drowned).tln$setProfessionVisual(outfit == Outfit.NONE.ordinal() ? State.NONE
                    : new State(OUTFITS[outfit], PHASES[phase], time - elapsed));
            return true;
        }
    }

    private static final int MAX_AGE = 80;
    private static final Phase[] PHASES = Phase.values();
    private static final Outfit[] OUTFITS = Outfit.values();
    private static final Map<Zombie, Set<ServerPlayer>> TRACKERS = new HashMap<>();

    private NativeProfessionVisuals() {}

    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("2").optional().playToClient(Snapshot.TYPE, Snapshot.CODEC, (message, context) -> {
            var level = context.player().level();
            if (level.isClientSide()) message.apply(level.getEntity(message.id()), level.getGameTime());
        });
    }

    public static State state(Zombie drowned) { return access(drowned).tln$professionVisual(); }

    static void startTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof Zombie drowned) || !(event.getEntity() instanceof ServerPlayer player)
                || !supports(drowned) || !player.connection.hasChannel(Snapshot.TYPE)) return;
        var watchers = TRACKERS.computeIfAbsent(drowned, ignored -> new HashSet<>());
        if (!watchers.add(player)) return;
        // StartTracking follows the entity spawn packet. A committed role change also refreshes current viewers.
        if (!refresh(drowned) && state(drowned).outfit() != Outfit.NONE) player.connection.send(snapshot(drowned));
    }

    static void stopTracking(PlayerEvent.StopTracking event) {
        if (!(event.getTarget() instanceof Zombie drowned)) return;
        var watchers = TRACKERS.get(drowned);
        if (watchers != null && watchers.remove(event.getEntity()) && watchers.isEmpty()) TRACKERS.remove(drowned);
    }

    static boolean supports(Entity entity) {
        return entity.getType() == EntityType.ZOMBIE || entity.getType() == EntityType.DROWNED
                || entity.getType() == EntityType.HUSK;
    }

    static boolean refresh(Zombie drowned) {
        Outfit outfit = equippedOutfit(drowned);
        if (state(drowned).outfit() == outfit) return false;
        publish(drowned, outfit == Outfit.NONE ? State.NONE : new State(outfit, Phase.IDLE, drowned.level().getGameTime()));
        return true;
    }

    private static Outfit equippedOutfit(Zombie drowned) {
        var nbt = drowned.getPersistentData();
        if (drowned.isBaby() || !nbt.getBoolean(NativeEquipment.DONE)) return Outfit.NONE;
        if (drowned.getType() == EntityType.ZOMBIE)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:zombie")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.ZOMBIE_CAPTAIN;
                case "assault" -> Outfit.ZOMBIE_ASSAULT;
                case "guard" -> Outfit.ZOMBIE_GUARD;
                case "control" -> Outfit.ZOMBIE_CONTROL;
                case "breach" -> Outfit.ZOMBIE_BREACH;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (drowned.getType() == EntityType.HUSK)
            return MobState.read(nbt).filter(role -> role.species().equals("minecraft:husk")).map(role -> switch (role.role()) {
                case "captain" -> Outfit.HUSK_CAPTAIN;
                case "assault" -> Outfit.HUSK_ASSAULT;
                case "guard" -> Outfit.HUSK_GUARD;
                case "control" -> Outfit.HUSK_CONTROL;
                case "breach" -> Outfit.HUSK_BREACH;
                default -> Outfit.NONE;
            }).orElse(Outfit.NONE);
        if (drowned.getType() != EntityType.DROWNED) return Outfit.NONE;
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

    static void phase(Zombie drowned, Phase phase) {
        refresh(drowned);
        var state = state(drowned);
        if (state.outfit() != Outfit.NONE && phase.appliesTo(state.outfit()) && state.phase() != phase)
            publish(drowned, new State(state.outfit(), phase, drowned.level().getGameTime()));
    }

    static void leave(Entity entity) {
        if (entity instanceof Zombie drowned) TRACKERS.remove(drowned);
        else if (entity instanceof ServerPlayer player)
            TRACKERS.values().removeIf(watchers -> watchers.remove(player) && watchers.isEmpty());
    }

    static void clear() { TRACKERS.clear(); }

    static Snapshot snapshot(Zombie drowned) {
        State state = state(drowned);
        int age = (int) Math.clamp(drowned.level().getGameTime() - state.since(), 0, MAX_AGE);
        return new Snapshot(drowned.getId(), drowned.getUUID(), state.outfit().ordinal(), state.phase().ordinal(), age);
    }

    private static ProfessionVisualAccess access(Zombie drowned) { return (ProfessionVisualAccess) drowned; }

    private static void publish(Zombie drowned, State state) {
        access(drowned).tln$setProfessionVisual(state);
        var watchers = TRACKERS.get(drowned);
        if (watchers == null) return;
        var message = snapshot(drowned);
        for (var player : watchers)
            if (player.level() == drowned.level() && player.connection.hasChannel(Snapshot.TYPE))
                player.connection.send(message);
    }
}
