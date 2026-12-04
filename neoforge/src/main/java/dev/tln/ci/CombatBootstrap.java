package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Dependency/loader build probe only. No combat behavior is registered. */
@Mod(CombatBootstrap.MOD_ID)
public final class CombatBootstrap {
    public static final String MOD_ID = "tln_combat_ci";
    private static final Logger LOGGER = LogUtils.getLogger();
    public CombatBootstrap() {
        LOGGER.info("TLN Combat CI bootstrap loaded; combat migration is not enabled.");
    }
}
