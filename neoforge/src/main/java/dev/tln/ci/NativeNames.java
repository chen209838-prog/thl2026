package dev.tln.ci;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;

/**
 * Shows a role mob's trade on its nameplate. When a native spawn rolls a role, the role's authored
 * name — the very one {@code roles.json} already carries, 队长 or 攻坚 and the like — is written onto
 * the mob's own custom name so a commander can read its formation at a glance. It authors no new
 * string and rewrites no AI; it only lifts the role label the registry already holds onto the name.
 */
public final class NativeNames {
    static final String DONE="tln_ci_native_named";
    private NativeNames(){}
    static boolean enabled(){return NativeConfig.feature("tln.ci.disableRoleNames",NativeConfig.ROLE_NAMES);}

    /** Name a freshly rolled role mob after its trade; a mob with no role keeps its vanilla name. */
    public static void apply(Mob mob,RoleRegistry.Species species,String roleId){
        if(!enabled()||roleId==null||roleId.isBlank())return;
        var n=mob.getPersistentData();
        if(n.getBoolean(DONE))return;
        species.role(roleId).ifPresent(role->{
            n.putBoolean(DONE,true);
            mob.setCustomName(Component.literal(role.name()));
            mob.setCustomNameVisible(true);
        });
    }
}
