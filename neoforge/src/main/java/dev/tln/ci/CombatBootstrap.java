package dev.tln.ci;

import com.mojang.logging.LogUtils;
import dev.tln.guardian.GuardianCombatAI;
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
        // Surfaces the hostile-side feature toggles as serverconfig/tln_combat_ci-native-server.toml;
        // the guardian half owns the tln_combat_ci-server.toml file, so this one gets its own name.
        container.registerConfig(ModConfig.Type.SERVER,NativeConfig.SPEC,"tln_combat_ci-native-server.toml");
        boolean active=NativeRoleHooks.install(ROLES);
        LOGGER.info("TLN native foundation: {} species, {} roles; lab mode active={}",ROLES.speciesCount(),ROLES.roleCount(),active);
        GuardianCombatAI.install(container);
        LOGGER.info("TLN golem combat module active (iron/snow golem skills, snowball healing, friendly-fire protection)");
    }
}
