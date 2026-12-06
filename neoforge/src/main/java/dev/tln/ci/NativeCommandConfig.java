package dev.tln.ci;

import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Bounded server settings for the native command system. */
final class NativeCommandConfig {
    record Settings(int recruitRange, int cooldownTicks, int windupTicks, int batchSize,
                    int interceptRange, int pursuitRange, int returnRadius, int verticalRange) {
        Settings {
            recruitRange = Mth.clamp(recruitRange, 4, 48);
            cooldownTicks = Mth.clamp(cooldownTicks, 20, 1200);
            windupTicks = Mth.clamp(windupTicks, 5, 100);
            batchSize = Mth.clamp(batchSize, 1, 4);
            pursuitRange = Mth.clamp(pursuitRange, 4, 32);
            interceptRange = Math.min(Mth.clamp(interceptRange, 3, 24), pursuitRange);
            returnRadius = Math.min(Mth.clamp(returnRadius, 1, 8), interceptRange);
            verticalRange = Mth.clamp(verticalRange, 1, 8);
        }
    }

    static final Settings DEFAULTS = new Settings(24, 40, 15, 1, 8, 12, 4, 3);
    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue RECRUIT_RANGE, COOLDOWN, WINDUP, BATCH_SIZE;
    private static final ModConfigSpec.IntValue INTERCEPT, PURSUIT, RETURN_RADIUS, VERTICAL;

    static {
        var builder = new ModConfigSpec.Builder();
        builder.push("recruitment");
        RECRUIT_RANGE = builder.comment("Distance from the commander in blocks.").defineInRange("range", DEFAULTS.recruitRange(), 4, 48);
        COOLDOWN = builder.comment("Recovery in ticks after the flag signal, including interrupted signals.").defineInRange("cooldownTicks", DEFAULTS.cooldownTicks(), 20, 1200);
        WINDUP = builder.comment("Ticks between raising the command flag and assigning a vacancy.").defineInRange("windupTicks", DEFAULTS.windupTicks(), 5, 100);
        BATCH_SIZE = builder.comment("Maximum recruits per flag signal. The squad and world limits still apply.").defineInRange("batchSize", DEFAULTS.batchSize(), 1, 4);
        builder.pop();
        builder.push("guard");
        INTERCEPT = builder.comment("Initial interception distance from the commander, capped at pursuitRange.").defineInRange("interceptRange", DEFAULTS.interceptRange(), 3, 24);
        PURSUIT = builder.comment("Maximum pursuit distance from the commander in blocks.").defineInRange("pursuitRange", DEFAULTS.pursuitRange(), 4, 32);
        RETURN_RADIUS = builder.comment("Distance from the commander at which a returning guard can intercept again.").defineInRange("returnRadius", DEFAULTS.returnRadius(), 1, 8);
        VERTICAL = builder.comment("Maximum height difference between the commander and a threat.").defineInRange("verticalRange", DEFAULTS.verticalRange(), 1, 8);
        builder.pop();
        SPEC = builder.build();
    }

    private NativeCommandConfig() {}

    static Settings current() {
        if (!SPEC.isLoaded()) return DEFAULTS;
        return new Settings(RECRUIT_RANGE.get(), COOLDOWN.get(), WINDUP.get(), BATCH_SIZE.get(),
                INTERCEPT.get(), PURSUIT.get(), RETURN_RADIUS.get(), VERTICAL.get());
    }
}
