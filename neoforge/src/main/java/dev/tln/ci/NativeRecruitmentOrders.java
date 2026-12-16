package dev.tln.ci;

import net.minecraft.world.entity.Mob;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** The raised flag previews an offer. Only the completed signal can claim a seat. */
final class NativeRecruitmentOrders {
    static final String READY_AT = "tln_ci_native_recruit_ready_at";
    private static final int MAX_SIGNALS = 64;

    private record Order(Mob captain, RoleRegistry.Species species, CombatWorldData data,
                         List<NativeRecruitment.Offer> offers, int range, long due) {}

    private final Map<UUID, Order> orders = new LinkedHashMap<>();
    private final NativeBanners banners;
    private final Consumer<Mob> recruited;

    NativeRecruitmentOrders(NativeBanners banners, Consumer<Mob> recruited) {
        this.banners = banners;
        this.recruited = recruited;
    }

    boolean consider(Mob captain, RoleRegistry.Species species, CombatWorldData data,
                     NativeCommandConfig.Settings settings, long now) {
        var id = captain.getUUID();
        var tag = captain.getPersistentData();
        if (orders.size() >= MAX_SIGNALS || orders.containsKey(id) || now < tag.getLong(READY_AT)) return false;
        var offers = NativeRecruitment.plan(captain,species,data,settings);
        if (offers.isEmpty()) return false;
        long due = now + settings.windupTicks();
        if (!banners.beginSignal(captain,now,due)) return false;
        tag.putLong(READY_AT,due + settings.cooldownTicks());
        orders.put(id,new Order(captain,species,data,offers,settings.recruitRange(),due));
        return true;
    }

    boolean signalling(Mob captain) {
        var order = orders.get(captain.getUUID());
        return order != null && order.captain() == captain;
    }

    void tick(long now) {
        var it = orders.values().iterator();
        while (it.hasNext()) {
            var order = it.next();
            var captain = order.captain();
            boolean valid = banners.signalPresent(captain) && NativeRecruitment.commander(captain,order.species(),order.data());
            if (valid && now < order.due()) continue;
            it.remove();
            banners.endSignal(captain);
            if (!valid) continue;
            for (var offer : order.offers()) {
                if (NativeRecruitment.enlist(captain,order.species(),order.data(),offer,order.range()))
                    recruited.accept(offer.mob());
            }
        }
    }

    void cancel(Mob captain) {
        if (!signalling(captain)) return;
        orders.remove(captain.getUUID());
        banners.endSignal(captain);
    }

    void clear() { orders.clear(); }
}
