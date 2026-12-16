package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(CombatBootstrap.MOD_ID)
public final class CombatBootstrap {
    public static final String MOD_ID="tln_combat_ci";
    private static final Logger LOGGER=LogUtils.getLogger();
    public static final RoleRegistry ROLES=RoleRegistry.load();
    public CombatBootstrap(ModContainer container){
        container.registerConfig(ModConfig.Type.SERVER, NativeCommandConfig.SPEC);
        container.getEventBus().addListener(NativeProfessionVisuals::registerPayloads);
        boolean active=NativeRoleHooks.install(ROLES);
        LOGGER.info("TLN native foundation: {} species, {} roles; lab mode active={}",ROLES.speciesCount(),ROLES.roleCount(),active);
    }
}
