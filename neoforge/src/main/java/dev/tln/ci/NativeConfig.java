package dev.tln.ci;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-side config surface for the hostile-mob foundation.
 *
 * <p>Historically every hostile-side switch was a bare JVM property ({@code -Dtln.ci.disableXxx}),
 * so a pack could only tune the mod by editing its launch script and there was nowhere in the
 * {@code serverconfig} folder to see the switches. This spec surfaces the hot-path feature toggles as
 * a real NeoForge SERVER config ({@code serverconfig/tln_combat_ci-native-server.toml}) while keeping
 * the JVM property as a highest-precedence override: a property that is set still wins, so existing
 * launch scripts keep working unchanged.
 *
 * <p>Two switches deliberately stay JVM-only launch gates. {@code tln.ci.nativeLab} decides whether
 * the hooks are installed at mod construction, which runs before any config is loaded, so it cannot
 * read this spec; {@code tln.ci.undeadRig} is a client launch gate on the renderer. Everything read
 * on the hot event path is here.
 *
 * <p>No damage, attribute or AI is authored: the config only chooses whether an already-authored
 * behaviour runs, so it stays a pure mapping like every other native switch.
 */
final class NativeConfig {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue ELDER_UTILITY, BOSS_SKILLS,
        EVASION, HORDES, GHAST_VOLLEY, ROLE_NAMES, FIRE_CONTROL, DIFFICULTY, DEMOLITION, MOBILITY,
        IMPORT_LEGACY;

    static {
        var b=new ModConfigSpec.Builder();
        b.push("bosses");
        BOSS_SKILLS=b.comment("Staged boss skills in general (phases, kits, boss bars).").define("bossSkills",true);
        ELDER_UTILITY=b.comment("The elder guardian's extra kit (pressure, ray, reverse, cage, boss illusion). Disable to keep the stock restraint.").define("elderUtility",true);
        b.pop();
        b.push("features");
        EVASION=b.comment("Non-melee evasion: strafe and cover, keyed off the projectile/explosion damage tags.").define("evasion",true);
        HORDES=b.comment("The midnight horde invasion rhythm.").define("hordes",true);
        GHAST_VOLLEY=b.comment("The ghast's three-shot fireball volley.").define("ghastVolley",true);
        ROLE_NAMES=b.comment("Role names shown above a mob's head.").define("roleNames",true);
        FIRE_CONTROL=b.comment("Fire control: hold a shot that would cross an ally.").define("fireControl",true);
        DIFFICULTY=b.comment("The time-scaled difficulty curve and per-difficulty enchants.").define("difficulty",true);
        DEMOLITION=b.comment("Break brittle blockers (glass, doors, fence gates) under the vanilla mobGriefing rule.").define("demolition",true);
        MOBILITY=b.comment("Climb ladders/vines and swim faster in water.").define("mobility",true);
        b.pop();
        b.push("migration");
        IMPORT_LEGACY=b.comment("Legacy save migration. Off by default: while on it suppresses squad assembly.").define("importLegacy",false);
        b.pop();
        SPEC=b.build();
    }

    // A JVM property that is set still wins, so a launch script keeps working; otherwise the config
    // value, and before the config is loaded the authored default (a feature is on unless told off).
    static boolean feature(String jvmDisableProp,ModConfigSpec.BooleanValue value){
        var p=System.getProperty(jvmDisableProp);
        if(p!=null)return !Boolean.parseBoolean(p);
        return !SPEC.isLoaded()||value.getAsBoolean();
    }
    // The positive form, for switches whose JVM property names the enabled state (elderUtility,
    // importLegacy) and whose authored default is not always "on".
    static boolean option(String jvmProp,boolean fallback,ModConfigSpec.BooleanValue value){
        var p=System.getProperty(jvmProp);
        if(p!=null)return Boolean.parseBoolean(p);
        return !SPEC.isLoaded()?fallback:value.getAsBoolean();
    }

    private NativeConfig(){}
}
