package dev.tln.ci;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Drowned;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Sends role and phase changes only to clients tracking the entity with the visual channel. */
public final class NativeProfessionVisuals {
    public enum Phase { IDLE, RAISE, BLOCK, BASH_WINDUP, BASH, RECOVER }

    public record State(boolean guard, Phase phase, long since) {
        public static final State NONE = new State(false, Phase.IDLE, 0);
    }

    record Snapshot(int id, UUID uuid, boolean guard, int phase, int elapsed) implements CustomPacketPayload {
        static final Type<Snapshot> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CombatBootstrap.MOD_ID, "drowned_visual"));
        static final StreamCodec<FriendlyByteBuf, Snapshot> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Snapshot::id, UUIDUtil.STREAM_CODEC, Snapshot::uuid,
                ByteBufCodecs.BOOL, Snapshot::guard, ByteBufCodecs.VAR_INT, Snapshot::phase,
                ByteBufCodecs.VAR_INT, Snapshot::elapsed, Snapshot::new);

        @Override public Type<Snapshot> type() { return TYPE; }

        boolean apply(Entity entity, long time) {
            if (!(entity instanceof Drowned drowned) || id != drowned.getId() || !uuid.equals(drowned.getUUID())
                    || phase < 0 || phase >= PHASES.length || elapsed < 0 || elapsed > MAX_AGE) return false;
            access(drowned).tln$setProfessionVisual(guard ? new State(true, PHASES[phase], time - elapsed) : State.NONE);
            return true;
        }
    }

    private static final int MAX_AGE = 80;
    private static final Phase[] PHASES = Phase.values();
    private static final Map<Drowned, Set<ServerPlayer>> TRACKERS = new HashMap<>();

    private NativeProfessionVisuals() {}

    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Snapshot.TYPE, Snapshot.CODEC, (message, context) -> {
            var level = context.player().level();
            if (level.isClientSide()) message.apply(level.getEntity(message.id()), level.getGameTime());
        });
    }

    public static State state(Drowned drowned) { return access(drowned).tln$professionVisual(); }

    static void startTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof Drowned drowned) || !(event.getEntity() instanceof ServerPlayer player)
                || !player.connection.hasChannel(Snapshot.TYPE)) return;
        var watchers = TRACKERS.computeIfAbsent(drowned, ignored -> new HashSet<>());
        if (!watchers.add(player)) return;
        // StartTracking follows the entity spawn packet. A committed role change also refreshes current viewers.
        if (!refresh(drowned) && state(drowned).guard()) player.connection.send(snapshot(drowned));
    }

    static void stopTracking(PlayerEvent.StopTracking event) {
        if (!(event.getTarget() instanceof Drowned drowned)) return;
        var watchers = TRACKERS.get(drowned);
        if (watchers != null && watchers.remove(event.getEntity()) && watchers.isEmpty()) TRACKERS.remove(drowned);
    }

    static boolean refresh(Drowned drowned) {
        boolean guard = !drowned.isBaby() && drowned.getPersistentData().getBoolean(NativeEquipment.DONE)
                && MobState.read(drowned.getPersistentData()).filter(role ->
                        role.species().equals("minecraft:drowned") && role.role().equals("guard")).isPresent();
        if (state(drowned).guard() == guard) return false;
        publish(drowned, guard ? new State(true, Phase.IDLE, drowned.level().getGameTime()) : State.NONE);
        return true;
    }

    static void phase(Drowned drowned, Phase phase) {
        refresh(drowned);
        if (state(drowned).guard() && state(drowned).phase() != phase)
            publish(drowned, new State(true, phase, drowned.level().getGameTime()));
    }

    static void leave(Entity entity) {
        if (entity instanceof Drowned drowned) TRACKERS.remove(drowned);
        else if (entity instanceof ServerPlayer player)
            TRACKERS.values().removeIf(watchers -> watchers.remove(player) && watchers.isEmpty());
    }

    static void clear() { TRACKERS.clear(); }

    static Snapshot snapshot(Drowned drowned) {
        State state = state(drowned);
        int age = (int) Math.clamp(drowned.level().getGameTime() - state.since(), 0, MAX_AGE);
        return new Snapshot(drowned.getId(), drowned.getUUID(), state.guard(), state.phase().ordinal(), age);
    }

    private static DrownedVisualAccess access(Drowned drowned) { return (DrownedVisualAccess) drowned; }

    private static void publish(Drowned drowned, State state) {
        access(drowned).tln$setProfessionVisual(state);
        var watchers = TRACKERS.get(drowned);
        if (watchers == null) return;
        var message = snapshot(drowned);
        for (var player : watchers)
            if (player.level() == drowned.level() && player.connection.hasChannel(Snapshot.TYPE))
                player.connection.send(message);
    }
}
