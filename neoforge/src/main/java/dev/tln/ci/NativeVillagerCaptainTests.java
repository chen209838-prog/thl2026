package dev.tln.ci;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;
import java.util.function.Consumer;

@GameTestHolder(CombatBootstrap.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NativeVillagerCaptainTests {
    private static final String SPECIES_ID = "minecraft:zombie_villager";
    private static final RoleRegistry.Species SPECIES = CombatBootstrap.ROLES.species(SPECIES_ID).orElseThrow();

    private record Squad(ZombieVillager captain, ZombieVillager member, ZombieVillager other, Mob enemy,
                         CombatWorldData ledger) {
        void claim(ZombieVillager mob, String role) {
            if (!ledger.claim(captain.getUUID(), role, mob.getUUID(), SPECIES.seats().keySet()))
                throw new AssertionError("could not claim squad seat " + role);
            mob.getPersistentData().putString(NativeConversion.BUDGET_ROLE, role);
        }

        void consider(NativeSkills skills) {
            skills.consider(captain, CombatBootstrap.ROLES, -captain.getUUID().hashCode());
            captain.goalSelector.tick();
        }
    }

    @GameTest(template = "smoke", timeoutTicks = 100)
    public static void nativeVillagerCaptainWithdrawal(GameTestHelper h) {
        var s = setup(h, "control");
        s.claim(s.other(), "control");
        s.other().setHealth(s.other().getMaxHealth() * .55f);
        var skills = new NativeSkills((level, pos) -> true);
        h.runAfterDelay(3, () -> {
            double initialX = s.member().getX();
            long cooldown = h.getLevel().getGameTime() + NativeVillagerCaptain.COOLDOWN;
            h.assertTrue(NativeSkills.enemy(s.captain(), s.enemy()), "the target is a visible vanilla enemy");
            s.consider(skills);
            h.assertTrue(s.captain().getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                    "the standard role scheduler spends the cooldown on the sword signal");
            h.startSequence().thenExecuteAfter(8, () ->
                h.assertTrue(!NativeVillagerCaptain.withdrawing(s.member()), "no withdrawal during the sword windup"))
                .thenWaitUntil(() -> h.assertTrue(NativeVillagerCaptain.withdrawing(s.member()),
                        "the more wounded registered member receives the order"))
                .thenWaitUntil(() -> h.assertTrue(s.member().getX() < s.captain().getX() - 1.5
                                && s.member().getX() < initialX - 3,
                        "the member walks to a real post behind the captain. Member delta X="
                                + (s.member().getX() - initialX) + ", relative X="
                                + (s.member().getX() - s.captain().getX())))
                .thenExecute(() -> {
                    h.assertTrue(!NativeVillagerCaptain.withdrawing(s.other()), "only one wounded member withdraws");
                    var restored = EntityType.ZOMBIE_VILLAGER.create(h.getLevel());
                    restored.load(s.captain().saveWithoutId(new CompoundTag()));
                    h.assertTrue(restored.getPersistentData().getLong(NativeSkills.NEXT) == cooldown,
                            "spent cooldown survives entity save and load");
                    finish(h, s, "nativeVillagerCaptainWithdrawal");
                });
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeVillagerCaptainBoundaries(GameTestHelper h) {
        var s = setup(h, "guard");
        s.claim(s.other(), "guard");
        s.other().setHealth(3);
        var rejected = new NativeSkills((level, pos) -> true);
        h.assertTrue(s.ledger().release(s.captain().getUUID(), "assault", s.member().getUUID()),
                "remove the actual seat but preserve the member metadata");
        h.assertTrue(!rejected.begin(s.captain(), s.enemy(), "rally", 0),
                "an unregistered member and a registered guard cannot be chosen");
        s.claim(s.member(), "assault");
        var outside = new NativeSkills((level, pos) -> pos.getX() >= s.captain().blockPosition().getX());
        h.runAfterDelay(3, () -> {
            s.captain().setTarget(s.other());
            h.assertTrue(!rejected.begin(s.captain(), s.other(), "rally", 0), "an ally cannot trigger the order");
            s.captain().setTarget(s.enemy());
            s.consider(outside);
            h.assertTrue(s.captain().getPersistentData().getLong(NativeSkills.NEXT) > h.getLevel().getGameTime(),
                    "the valid combat setup starts the windup");
            h.runAfterDelay(NativeVillagerCaptain.WINDUP + 4, () -> {
                h.assertTrue(!NativeVillagerCaptain.withdrawing(s.member()) && s.member().getNavigation().isDone(),
                        "the order cannot send a member to a post across the region boundary");
                finish(h, s, "nativeVillagerCaptainBoundaries");
            });
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 65)
    public static void nativeVillagerCaptainInterrupt(GameTestHelper h) {
        var s = setup(h, "guard");
        var skills = new NativeSkills((level, pos) -> true);
        h.runAfterDelay(3, () -> {
            s.consider(skills);
            long cooldown = s.captain().getPersistentData().getLong(NativeSkills.NEXT);
            h.runAfterDelay(5, () -> {
                Consumer<LivingDamageEvent.Post> listener = event -> {
                    if (event.getEntity() == s.captain() && event.getNewDamage() > 0) skills.interrupt(s.captain());
                };
                NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, listener);
                try {
                    h.assertTrue(s.captain().hurt(h.getLevel().damageSources().generic(), 6),
                            "the captain takes real damage during the windup");
                } finally {
                    NeoForge.EVENT_BUS.unregister(listener);
                }
                h.runAfterDelay(NativeVillagerCaptain.WINDUP, () -> {
                    h.assertTrue(!NativeVillagerCaptain.withdrawing(s.member())
                                    && s.captain().getPersistentData().getLong(NativeSkills.NEXT) == cooldown
                                    && cooldown > h.getLevel().getGameTime(),
                            "damage cancels the upcoming order and the spent cooldown remains");
                    finish(h, s, "nativeVillagerCaptainInterrupt");
                });
            });
        });
    }

    @GameTest(template = "smoke", timeoutTicks = 85)
    public static void nativeVillagerCaptainCuring(GameTestHelper h) {
        var s = setup(h, "guard");
        var skills = new NativeSkills((level, pos) -> true);
        NativeProfessionVisuals.refresh(s.captain());
        h.assertTrue(NativeProfessionVisuals.state(s.captain()).outfit() == NativeProfessionVisuals.Outfit.ZOMBIE_VILLAGER_CAPTAIN,
                "uncured captain has its battle outfit");
        var oldOutfit = NativeProfessionVisuals.snapshot(s.captain());
        Consumer<LivingConversionEvent.Post> convert = event -> {
            if (event.getEntity() != s.captain() || !(event.getOutcome() instanceof Villager cured)) return;
            skills.leave(s.captain());
            NativeConversion.inherit(s.captain(), cured, CombatBootstrap.ROLES, s.ledger());
        };
        h.runAfterDelay(3, () -> {
            s.consider(skills);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(!s.member().getNavigation().isDone(),
                    "the member first executes the withdrawal"))
                .thenExecute(() -> {
                    var player = h.makeMockPlayer(GameType.SURVIVAL);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE));
                    s.captain().addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100));
                    s.captain().mobInteract(player, InteractionHand.MAIN_HAND);
                    h.assertTrue(s.captain().isConverting(), "vanilla consumes the golden apple to start curing");
                    NativeProfessionVisuals.refresh(s.captain());
                    h.assertTrue(NativeProfessionVisuals.state(s.captain()).outfit() == NativeProfessionVisuals.Outfit.NONE,
                            "curing clears the battle outfit while keeping the zombie villager");
                })
                .thenWaitUntil(() -> h.assertTrue(!NativeVillagerCaptain.withdrawing(s.member())
                                && s.member().getNavigation().isDone(),
                        "the active order releases navigation as soon as curing starts"))
                .thenExecute(() -> {
                    NeoForge.EVENT_BUS.addListener(LivingConversionEvent.Post.class, convert);
                    h.runAfterDelay(10, () -> NeoForge.EVENT_BUS.unregister(convert));
                    var nbt = new CompoundTag();
                    s.captain().addAdditionalSaveData(nbt);
                    nbt.putInt("ConversionTime", 1);
                    s.captain().readAdditionalSaveData(nbt);
                })
                .thenWaitUntil(() -> h.assertTrue(s.captain().isRemoved(), "vanilla completes the cure"))
                .thenExecute(() -> {
                    var cured = h.getLevel().getEntitiesOfClass(Villager.class, s.captain().getBoundingBox().inflate(2));
                    h.assertTrue(cured.size() == 1 && MobState.read(cured.getFirst().getPersistentData()).isEmpty()
                                    && !s.ledger().hasSquad(s.captain().getUUID())
                                    && s.ledger().owns(s.captain().getUUID(), "assault", s.member().getUUID()),
                            "the cured villager inherits no combat profession and the retired squad retains its seat budget");
                    var villager = cured.getFirst();
                    var stale = new NativeProfessionVisuals.Snapshot(villager.getId(), villager.getUUID(),
                            oldOutfit.outfit(), oldOutfit.phase(), oldOutfit.elapsed());
                    h.assertTrue(!stale.apply(villager, h.getLevel().getGameTime()), "cured villager rejects battle outfits");
                    finish(h, s, "nativeVillagerCaptainCuring");
                });
        });
    }

    private static Squad setup(GameTestHelper h, String otherRole) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 7; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            h.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
        }
        var captain = mob(h, new BlockPos(4, 1, 3), "captain", Optional.empty(), false);
        new MobState(SPECIES_ID, "captain", 0, 2, Optional.of(captain.getUUID()), false).write(captain.getPersistentData());
        captain.getPersistentData().putBoolean(NativeSquads.LIVE, true);
        var member = mob(h, new BlockPos(6, 1, 4), "assault", Optional.of(captain.getUUID()), true);
        member.setHealth(member.getMaxHealth() * .35f);
        var other = mob(h, new BlockPos(6, 1, 5), otherRole, Optional.of(captain.getUUID()), true);
        var enemyPos = new BlockPos(7, 1, 3);
        var enemy = h.spawnWithNoFreeWill(EntityType.VILLAGER, enemyPos);
        var at = h.absolutePos(enemyPos);
        enemy.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        captain.setTarget(enemy);
        var ledger = CombatWorldData.get(h.getLevel().getServer());
        h.assertTrue(ledger.open(captain.getUUID()), "open the captain's ledger");
        var squad = new Squad(captain, member, other, enemy, ledger);
        squad.claim(member, "assault");
        return squad;
    }

    private static ZombieVillager mob(GameTestHelper h, BlockPos pos, String role, Optional<java.util.UUID> leader,
                                      boolean extra) {
        var mob = h.spawn(EntityType.ZOMBIE_VILLAGER, pos);
        mob.setBaby(false);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        var at = h.absolutePos(pos);
        mob.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        var state = new MobState(SPECIES_ID, role, 0, 2, leader, extra);
        state.write(mob.getPersistentData());
        h.assertTrue(NativeEquipment.applyOnce(mob, state, SPECIES), "equip the real registry kit");
        return mob;
    }

    private static void finish(GameTestHelper h, Squad squad, String test) {
        squad.ledger().close(squad.captain().getUUID());
        LogUtils.getLogger().info("TLN_GAMETEST_PASS {}", test);
        h.succeed();
    }
}
