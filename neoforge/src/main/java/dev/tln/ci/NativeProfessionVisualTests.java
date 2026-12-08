package dev.tln.ci;

import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeProfessionVisualTests {
    @GameTest(template = "smoke")
    public static void nativeDrownedGuardVisualSnapshot(GameTestHelper h) {
        var drowned = h.spawnWithNoFreeWill(EntityType.DROWNED, new BlockPos(2, 1, 2));
        drowned.setBaby(false);
        var nbt = drowned.getPersistentData();
        long time = h.getLevel().getGameTime();
        new MobState("minecraft:drowned", "guard", 1, 2, Optional.empty(), false).write(nbt);
        nbt.putBoolean(NativeEquipment.DONE, true);
        NativeProfessionVisuals.phase(drowned, NativeProfessionVisuals.Phase.BASH_WINDUP);
        var source = NativeProfessionVisuals.snapshot(drowned);
        var packet = new FriendlyByteBuf(Unpooled.buffer());
        try {
            NativeProfessionVisuals.Snapshot.CODEC.encode(packet, source);
            var decoded = NativeProfessionVisuals.Snapshot.CODEC.decode(packet);
            h.assertTrue(decoded.equals(source) && !packet.isReadable(),
                    "role, render phase, identity and elapsed time survive the exact network codec");
            var other = EntityType.DROWNED.create(h.getLevel());
            other.setId(drowned.getId());
            h.assertTrue(!decoded.apply(other, time), "a reused entity id with a different UUID rejects old visual data");
            h.assertTrue(decoded.apply(drowned, time + 20)
                            && NativeProfessionVisuals.state(drowned).since() == time + 20,
                    "snapshot reconstruction uses the receiver's current clock");
        } finally {
            packet.release();
        }
        new MobState("minecraft:drowned", "assault", 1, 2, Optional.empty(), false).write(nbt);
        h.assertTrue(NativeProfessionVisuals.refresh(drowned) && !NativeProfessionVisuals.state(drowned).guard(),
                "a role change removes both the outfit and any pending shield pose");
        h.assertTrue(!NativeProfessionVisuals.snapshot(drowned).guard(), "new trackers get the current role");
        LogUtils.getLogger().info("TLN_GAMETEST_PASS nativeDrownedGuardVisualSnapshot");
        h.succeed();
    }
}
