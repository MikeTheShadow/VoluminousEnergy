package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.fluids.RedFumingNitricAcid;
import com.veteam.voluminousenergy.fluids.SulfuricAcid;
import com.veteam.voluminousenergy.fluids.VEFlowingFluid;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.fluids.WhiteFumingNitricAcid;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.VEDamageTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.List;
import java.util.function.Supplier;

/**
 * Fluid properties, hazards, and item movement (specs fluids/movement and fluids/hazards). Each test
 * fills a one-block-wide stone shaft at the centre of the structure, capped so liquids cannot spread
 * and gases cannot rise into neighbouring tests.
 */
public class FluidTests {
    private static final BlockPos SHAFT = new BlockPos(2, 1, 2);
    private static final int TICKS = 100;
    private static final int FULL_EFFECT_TICKS = 1200;
    private static final int FIRE_REFRESH_MARGIN_TICKS = 20;
    private static final List<GasBlock> ASPHYXIANT_GASES = List.of(
            new GasBlock("hydrogen", VEFluids.FLOWING_HYDROGEN_BLOCK_REG),
            new GasBlock("natural_gas", VEFluids.FLOWING_NATURAL_GAS_BLOCK_REG),
            new GasBlock("ammonia", VEFluids.FLOWING_AMMONIA_BLOCK_REG),
            new GasBlock("nitrogen", VEFluids.FLOWING_NITROGEN_BLOCK_REG),
            new GasBlock("light_fuel", VEFluids.FLOWING_LIGHT_FUEL_BLOCK_REG));

    private FluidTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("fluid_densities", 20, FluidTests::fluidDensities));
        tests.add(GameTestDefinition.of("fluid_sulfuric_acid_ignores_fire_resistance", TICKS, FluidTests::sulfuricAcidIgnoresFireResistance));
        tests.add(GameTestDefinition.of("fluid_red_fuming_acid_strongest_and_ignites", TICKS, FluidTests::redFumingAcidStrongestAndIgnites));
        tests.add(GameTestDefinition.of("fluid_mercury_poisons", TICKS, FluidTests::mercuryPoisons));
        for (GasBlock gas : ASPHYXIANT_GASES) {
            addAsphyxiationTest(tests, gas, MobEffects.WATER_BREATHING, "water_breathing");
        }
        tests.add(GameTestDefinition.of("fluid_oxygen_refills_air", TICKS, FluidTests::oxygenRefillsAir));
        tests.add(GameTestDefinition.of("fluid_undead_ignore_asphyxiation", TICKS, FluidTests::undeadIgnoreAsphyxiation));
        tests.add(GameTestDefinition.of("fluid_item_floats_in_mercury", TICKS, FluidTests::itemFloatsInMercury));
        tests.add(GameTestDefinition.of("fluid_item_sinks_in_gasoline", TICKS, FluidTests::itemSinksInGasoline));
        tests.add(GameTestDefinition.of("fluid_item_falls_through_gas", TICKS, FluidTests::itemFallsThroughGas));
        tests.add(GameTestDefinition.of("fluid_gas_column_lifts_from_base", TICKS, FluidTests::gasColumnLiftsFromBase));
        addAsphyxiationTest(tests, ASPHYXIANT_GASES.get(1), MobEffects.CONDUIT_POWER, "conduit_power");
        tests.add(GameTestDefinition.of("fluid_respiration_slows_asphyxiation", TICKS, FluidTests::respirationSlowsAsphyxiation));
        tests.add(GameTestDefinition.of("fluid_white_fuming_acid_ignites_for_fire_duration", TICKS, FluidTests::whiteFumingAcidIgnitesForFireDuration));
        tests.add(GameTestDefinition.of("fluid_fuming_acid_fire_burns_down", TICKS, FluidTests::fumingAcidFireBurnsDown));
        tests.add(GameTestDefinition.of("fluid_fuming_acid_spares_fire_immune", TICKS, FluidTests::fumingAcidSparesFireImmune));
        tests.add(GameTestDefinition.of("fluid_mercury_poison_disabled_by_config", TICKS, FluidTests::mercuryPoisonDisabledByConfig));
        tests.add(GameTestDefinition.of("fluid_zombie_paths_around_acid", TICKS, FluidTests::zombiePathsAroundAcid));
        tests.add(GameTestDefinition.of("fluid_red_fuming_acid_kills_unresisted_mob_with_acid", TICKS, FluidTests::redFumingAcidKillsUnresistedMobWithAcid));
        tests.add(GameTestDefinition.of("fluid_fuming_acid_short_and_zero_fire_duration", TICKS, FluidTests::fumingAcidShortAndZeroFireDuration));
        tests.add(GameTestDefinition.of("fluid_blaze_takes_acid_damage_in_wfna", TICKS, FluidTests::blazeTakesAcidDamageInWfna));
        tests.add(GameTestDefinition.of("fluid_mercury_preserves_higher_poison", TICKS, FluidTests::mercuryPreservesHigherPoison));
        tests.add(GameTestDefinition.of("fluid_jump_in_gaseous_fluid_matches_air", TICKS, FluidTests::jumpInGaseousFluidMatchesAir));
        tests.add(GameTestDefinition.of("fluid_flowing_liquid_does_not_push", TICKS, FluidTests::flowingLiquidDoesNotPush));
    }

    private record FluidValues(String name, Supplier<FlowingFluid> fluid, int density) {
    }

    private record GasBlock(String name, Supplier<LiquidBlock> block) {
    }

    private static void addAsphyxiationTest(List<GameTestDefinition> tests, GasBlock gas, Holder<MobEffect> protection, String protectionName) {
        String name = "fluid_" + gas.name() + "_asphyxiates_through_" + protectionName;
        tests.add(GameTestDefinition.of(name, TICKS, helper -> asphyxiatesThroughEffect(helper, name, gas.block(), protection)));
    }

    /**
     * Every fluid is registered once and has the density of the real substance, 0 or less for a gaseous
     * fluid, and exactly the gaseous fluids are tagged lighter than air.
     */
    private static void fluidDensities(GameTestHelper helper) {
        List<FluidValues> expected = List.of(
                new FluidValues("hydrogen", VEFluids.HYDROGEN_REG, -1),
                new FluidValues("natural_gas", VEFluids.NATURAL_GAS_REG, -1),
                new FluidValues("ammonia", VEFluids.AMMONIA_REG, -1),
                new FluidValues("nitrogen", VEFluids.NITROGEN_REG, 0),
                new FluidValues("oxygen", VEFluids.OXYGEN_REG, 0),
                new FluidValues("compressed_air", VEFluids.COMPRESSED_AIR_REG, 0),
                new FluidValues("light_fuel", VEFluids.LIGHT_FUEL_REG, 0),
                new FluidValues("gasoline", VEFluids.GASOLINE_REG, 740),
                new FluidValues("naphtha", VEFluids.NAPHTHA_REG, 720),
                new FluidValues("treethanol", VEFluids.TREETHANOL_REG, 789),
                new FluidValues("dinitrogen_tetroxide", VEFluids.DINITROGEN_TETROXIDE_REG, 1440),
                new FluidValues("diesel", VEFluids.DIESEL_REG, 840),
                new FluidValues("biofuel", VEFluids.BIOFUEL_REG, 880),
                new FluidValues("ammonium_nitrate_solution", VEFluids.AMMONIUM_NITRATE_SOLUTION_REG, 1230),
                new FluidValues("wfna", VEFluids.WFNA_REG, 1510),
                new FluidValues("rfna", VEFluids.RFNA_REG, 1550),
                new FluidValues("sulfuric_acid", VEFluids.SULFURIC_ACID_REG, 1830),
                new FluidValues("nitroglycerin", VEFluids.NITROGLYCERIN_REG, 1600),
                new FluidValues("crude_oil", VEFluids.CRUDE_OIL_REG, 900),
                new FluidValues("tree_sap", VEFluids.TREE_SAP_REG, 1050),
                new FluidValues("liquefied_coal", VEFluids.LIQUEFIED_COAL_REG, 1200),
                new FluidValues("liquefied_coke", VEFluids.LIQUEFIED_COKE_REG, 1250),
                new FluidValues("mercury", VEFluids.MERCURY_REG, 13534));
        for (FluidValues values : expected) {
            Fluid fluid = values.fluid().get();
            helper.assertTrue(fluid instanceof VEFlowingFluid, values.name() + " is not a Voluminous Energy fluid");
            helper.assertValueEqual(((VEFlowingFluid) fluid).getTraits().density(), values.density(), values.name() + " density");
            helper.assertValueEqual(BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(Tags.Fluids.LIGHTER_THAN_AIR), values.density() <= 0,
                    values.name() + " lighter than air");
        }
        helper.assertValueEqual(VEFluids.VE_FLUIDS.getEntries().size(), expected.size(), "registered fluids");
        GameTestLog.pass(helper, "fluid_densities", "fluids=" + expected.size());
    }

    /**
     * Sulfuric Acid deals its acid damage through Fire Resistance and does not ignite.
     */
    private static void sulfuricAcidIgnoresFireResistance(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_SULFURIC_ACID_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        pig.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FULL_EFFECT_TICKS));
        float expectedDamage = Config.ACID_DAMAGE.get().floatValue() * SulfuricAcid.ACID_STRENGTH;
        helper.runAfterDelay(5, () -> {
            assertLastDamage(helper, pig, VEDamageTypes.ACID);
            helper.assertValueEqual(pig.getMaxHealth() - pig.getHealth(), expectedDamage, "acid damage taken");
            helper.assertValueEqual(pig.getRemainingFireTicks() > 0, false, "set on fire by sulfuric acid");
            GameTestLog.pass(helper, "fluid_sulfuric_acid_ignores_fire_resistance", "damage=" + expectedDamage);
        });
    }

    /**
     * Red Fuming Nitric Acid deals 1.5 times the base acid damage and sets entities on fire.
     */
    private static void redFumingAcidStrongestAndIgnites(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_RFNA_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        pig.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FULL_EFFECT_TICKS));
        float expectedDamage = Config.ACID_DAMAGE.get().floatValue() * RedFumingNitricAcid.ACID_STRENGTH;
        helper.runAfterDelay(5, () -> {
            assertLastDamage(helper, pig, VEDamageTypes.ACID);
            helper.assertValueEqual(pig.getMaxHealth() - pig.getHealth(), expectedDamage, "acid damage taken");
            helper.assertValueEqual(pig.getRemainingFireTicks() > 0, true, "set on fire by red fuming nitric acid");
            GameTestLog.pass(helper, "fluid_red_fuming_acid_strongest_and_ignites", "damage=" + expectedDamage);
        });
    }

    /**
     * Mercury poisons entities in it and cannot drown them.
     */
    private static void mercuryPoisons(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_MERCURY_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(pig.hasEffect(MobEffects.POISON), true, "poisoned by mercury");
            helper.assertValueEqual(VEFluids.MERCURY_REG.get().canDrownIn(pig), false, "can drown in mercury");
            GameTestLog.pass(helper, "fluid_mercury_poisons", "");
        });
    }

    /**
     * A pig under an underwater breathing effect with its head in an asphyxiant gas drains its remaining
     * air and takes asphyxiation damage with the asphyxiation death message.
     */
    private static void asphyxiatesThroughEffect(GameTestHelper helper, String name, Supplier<LiquidBlock> gas, Holder<MobEffect> protection) {
        fillShaft(helper, gas, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        pig.addEffect(new MobEffectInstance(protection, FULL_EFFECT_TICKS));
        pig.setAirSupply(10);
        helper.runAfterDelay(40, () -> {
            assertLastDamage(helper, pig, VEDamageTypes.ASPHYXIATION);
            assertDeathMessage(helper, pig, "death.attack.voluminousenergy.asphyxiation");
            helper.assertValueEqual(pig.getHealth() < pig.getMaxHealth(), true, "hurt while asphyxiating");
            GameTestLog.pass(helper, name, "health=" + pig.getHealth());
        });
    }

    /**
     * Respiration III makes a pig's air drain in Nitrogen markedly slower than one point per tick, without
     * stopping it.
     */
    private static void respirationSlowsAsphyxiation(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_NITROGEN_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        Holder<Enchantment> respiration = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.RESPIRATION);
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        helmet.enchant(respiration, 3);
        pig.setItemSlot(EquipmentSlot.HEAD, helmet);
        int startAir = pig.getMaxAirSupply();
        pig.setAirSupply(startAir);
        int ticks = 40;
        helper.runAfterDelay(ticks, () -> {
            int drained = startAir - pig.getAirSupply();
            helper.assertValueEqual(drained > 0, true, "air drained with respiration");
            helper.assertValueEqual(drained < ticks * 3 / 4, true, "air drain slowed by respiration");
            GameTestLog.pass(helper, "fluid_respiration_slows_asphyxiation", "drained=" + drained + " over " + ticks + " ticks");
        });
    }

    /**
     * Oxygen refills a pig's air supply.
     */
    private static void oxygenRefillsAir(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_OXYGEN_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        int startAir = pig.getMaxAirSupply() / 2;
        pig.setAirSupply(startAir);
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(pig.getAirSupply() > startAir, true, "air refilled in oxygen");
            GameTestLog.pass(helper, "fluid_oxygen_refills_air", "air=" + pig.getAirSupply());
        });
    }

    /**
     * A husk, which does not breathe, takes no asphyxiation damage in Nitrogen.
     */
    private static void undeadIgnoreAsphyxiation(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_NITROGEN_BLOCK_REG, 2);
        Husk husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, SHAFT);
        husk.setAirSupply(0);
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "husk health");
            GameTestLog.pass(helper, "fluid_undead_ignore_asphyxiation", "air=" + husk.getAirSupply());
        });
    }

    /**
     * An iron ingot dropped into Mercury rises to the surface.
     */
    private static void itemFloatsInMercury(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_MERCURY_BLOCK_REG, 1);
        Vec3 start = new Vec3(2.5D, 1.1D, 2.5D);
        ItemEntity ingot = helper.spawnItem(Items.IRON_INGOT, start);
        double startY = helper.absoluteVec(start).y;
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(ingot.getY() > startY, true, "ingot rose in mercury");
            GameTestLog.pass(helper, "fluid_item_floats_in_mercury", "rise=" + (ingot.getY() - startY));
        });
    }

    /**
     * An iron ingot dropped into Gasoline sinks.
     */
    private static void itemSinksInGasoline(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_GASOLINE_BLOCK_REG, 2);
        Vec3 start = new Vec3(2.5D, 2.5D, 2.5D);
        ItemEntity ingot = helper.spawnItem(Items.IRON_INGOT, start);
        double startY = helper.absoluteVec(start).y;
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(ingot.getY() < startY, true, "ingot sank in gasoline");
            GameTestLog.pass(helper, "fluid_item_sinks_in_gasoline", "drop=" + (startY - ingot.getY()));
        });
    }

    /**
     * An iron ingot dropped at the top of a Hydrogen column falls to the floor.
     */
    private static void itemFallsThroughGas(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_HYDROGEN_BLOCK_REG, 3);
        Vec3 start = new Vec3(2.5D, 3.5D, 2.5D);
        ItemEntity ingot = helper.spawnItem(Items.IRON_INGOT, start);
        double floorY = helper.absoluteVec(new Vec3(2.5D, 1.0D, 2.5D)).y;
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(ingot.getY() < floorY + 0.5D, true, "ingot reached the floor through hydrogen");
            GameTestLog.pass(helper, "fluid_item_falls_through_gas", "height=" + (ingot.getY() - floorY));
        });
    }

    /**
     * A pig standing on the floor in the source block at the base of a rising Natural Gas column is lifted
     * without jumping. The room is wider than the usual shaft because gas only rises once it can spread
     * sideways.
     */
    private static void gasColumnLiftsFromBase(GameTestHelper helper) {
        int ceiling = 4;
        for (int y = 0; y <= ceiling; y++) {
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    boolean inRoom = x > 0 && x < 4 && z > 0 && z < 4 && y > 0 && y < ceiling;
                    helper.setBlock(new BlockPos(x, y, z), inRoom ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
                }
            }
        }
        helper.setBlock(SHAFT, VEFluids.FLOWING_NATURAL_GAS_BLOCK_REG.get().defaultBlockState());
        helper.runAfterDelay(30, () -> {
            FluidState column = helper.getLevel().getFluidState(helper.absolutePos(SHAFT.above()));
            helper.assertValueEqual(!column.isSource() && column.is(VEFluids.NATURAL_GAS_REG.get()), true, "flowing gas above the source");
            Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
            double floorY = pig.getY();
            helper.runAfterDelay(40, () -> {
                helper.assertValueEqual(pig.getY() > floorY + 1.0D, true, "pig rose from the column's base");
                GameTestLog.pass(helper, "fluid_gas_column_lifts_from_base", "rise=" + (pig.getY() - floorY));
            });
        });
    }

    /**
     * White Fuming Nitric Acid deals its acid damage through Fire Resistance and keeps an entity burning
     * for at least the configured acid fire duration, less the second it waits before refreshing it.
     */
    private static void whiteFumingAcidIgnitesForFireDuration(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_WFNA_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        pig.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FULL_EFFECT_TICKS));
        float expectedDamage = Config.ACID_DAMAGE.get().floatValue() * WhiteFumingNitricAcid.ACID_STRENGTH;
        int fireDuration = Config.ACID_FIRE_DURATION.get();
        helper.runAfterDelay(5, () -> {
            assertLastDamage(helper, pig, VEDamageTypes.ACID);
            assertDeathMessage(helper, pig, "death.attack.voluminousenergy.acid");
            helper.assertValueEqual(pig.getMaxHealth() - pig.getHealth(), expectedDamage, "acid damage taken");
            helper.assertValueEqual(pig.getRemainingFireTicks() >= fireDuration - FIRE_REFRESH_MARGIN_TICKS, true, "fire ticks near the acid fire duration of " + fireDuration);
            GameTestLog.pass(helper, "fluid_white_fuming_acid_ignites_for_fire_duration", "fire_ticks=" + pig.getRemainingFireTicks());
        });
    }

    /**
     * Fire from White Fuming Nitric Acid burns down while the entity stays in it, rather than being
     * pinned at the full duration on every tick.
     */
    private static void fumingAcidFireBurnsDown(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_WFNA_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        pig.setPermanentlyInvulnerable(true);
        int fireDuration = Config.ACID_FIRE_DURATION.get();
        helper.runAfterDelay(10, () -> {
            int fireTicks = pig.getRemainingFireTicks();
            helper.assertTrue(fireTicks > 0 && fireTicks < fireDuration - 5, "fire ticks after 10 ticks in the acid: " + fireTicks);
            GameTestLog.pass(helper, "fluid_fuming_acid_fire_burns_down", "fire_ticks=" + fireTicks);
        });
    }

    /**
     * A Blaze in White Fuming Nitric Acid is not set on fire.
     */
    private static void fumingAcidSparesFireImmune(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_WFNA_BLOCK_REG, 1);
        Blaze blaze = helper.spawnWithNoFreeWill(EntityTypes.BLAZE, SHAFT);
        blaze.setPermanentlyInvulnerable(true);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(blaze.getRemainingFireTicks() <= 0, "a Blaze in fuming acid has " + blaze.getRemainingFireTicks() + " fire ticks");
            GameTestLog.pass(helper, "fluid_fuming_acid_spares_fire_immune", "");
        });
    }

    /**
     * Mercury poisons nothing while Mercury Poison Duration is 0.
     */
    private static void mercuryPoisonDisabledByConfig(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        LiquidBlock mercury = VEFluids.FLOWING_MERCURY_BLOCK_REG.get();
        int previous = Config.MERCURY_POISON_DURATION.get();
        try {
            Config.MERCURY_POISON_DURATION.set(0);
            mercury.defaultBlockState().entityInside(helper.getLevel(), helper.absolutePos(SHAFT), pig, InsideBlockEffectApplier.NOOP, true);
        } finally {
            Config.MERCURY_POISON_DURATION.set(previous);
        }
        helper.assertFalse(pig.hasEffect(MobEffects.POISON), "poisoned by Mercury with its poison duration at 0");
        GameTestLog.pass(helper, "fluid_mercury_poison_disabled_by_config", "");
    }

    /**
     * A Pig without Fire Resistance standing in Red Fuming Nitric Acid dies to
     * {@code voluminousenergy:acid} with the acid death message rather than vanilla {@code onFire}.
     */
    private static void redFumingAcidKillsUnresistedMobWithAcid(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_RFNA_BLOCK_REG, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        helper.runAfterDelay(35, () -> {
            helper.assertFalse(pig.isAlive(), "the Pig survived 35 ticks in Red Fuming Nitric Acid with health " + pig.getHealth());
            assertLastDamage(helper, pig, VEDamageTypes.ACID);
            assertDeathMessage(helper, pig, "death.attack.voluminousenergy.acid");
            GameTestLog.pass(helper, "fluid_red_fuming_acid_kills_unresisted_mob_with_acid", "");
        });
    }

    /**
     * When {@code Acid Fire Duration} is 0, fuming acid deals acid damage without igniting or
     * resetting fire-immunity grace ticks; when set below 20 (such as 10), it still ignites cleanly.
     */
    private static void fumingAcidShortAndZeroFireDuration(GameTestHelper helper) {
        LiquidBlock rfna = VEFluids.FLOWING_RFNA_BLOCK_REG.get();
        BlockPos absPos = helper.absolutePos(SHAFT);
        int previous = Config.ACID_FIRE_DURATION.get();
        try {
            Pig zeroPig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
            zeroPig.setRemainingFireTicks(-20);
            Config.ACID_FIRE_DURATION.set(0);
            rfna.defaultBlockState().entityInside(helper.getLevel(), absPos, zeroPig, InsideBlockEffectApplier.NOOP, true);
            helper.assertTrue(zeroPig.getHealth() < zeroPig.getMaxHealth(), "Pig took no acid damage with fire duration 0");
            helper.assertValueEqual(zeroPig.getRemainingFireTicks(), -20, "fire ticks altered when fire duration is 0");

            Pig shortPig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
            Config.ACID_FIRE_DURATION.set(10);
            rfna.defaultBlockState().entityInside(helper.getLevel(), absPos, shortPig, InsideBlockEffectApplier.NOOP, true);
            int fireTicks = shortPig.getRemainingFireTicks();
            helper.assertTrue(fireTicks > 0 && fireTicks <= 10, "short fire duration 10 produced " + fireTicks + " fire ticks");

            Pig twentyPig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
            Config.ACID_FIRE_DURATION.set(20);
            rfna.defaultBlockState().entityInside(helper.getLevel(), absPos, twentyPig, InsideBlockEffectApplier.NOOP, false);
            helper.assertValueEqual(twentyPig.getRemainingFireTicks(), 21,
                    "fire duration 20 did not set target ticks to 21 to preserve afterburn");

            Pig burningPig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
            Config.ACID_FIRE_DURATION.set(80);
            burningPig.setRemainingFireTicks(100);
            rfna.defaultBlockState().entityInside(helper.getLevel(), absPos, burningPig, InsideBlockEffectApplier.NOOP, false);
            helper.assertValueEqual(burningPig.getRemainingFireTicks(), 99,
                    "already-burning mob at multiple of 20 was not nudged off onFire damage tick");
        } finally {
            Config.ACID_FIRE_DURATION.set(previous);
        }
        GameTestLog.pass(helper, "fluid_fuming_acid_short_and_zero_fire_duration", "");
    }

    /**
     * A Blaze in White Fuming Nitric Acid takes acid damage despite fire immunity and is not ignited.
     */
    private static void blazeTakesAcidDamageInWfna(GameTestHelper helper) {
        fillShaft(helper, VEFluids.FLOWING_WFNA_BLOCK_REG, 1);
        Blaze blaze = helper.spawnWithNoFreeWill(EntityTypes.BLAZE, SHAFT);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(blaze.getHealth() < blaze.getMaxHealth(), "Blaze took no acid damage in WFNA");
            assertLastDamage(helper, blaze, VEDamageTypes.ACID);
            helper.assertTrue(blaze.getRemainingFireTicks() <= 0, "Blaze was set on fire in WFNA");
            GameTestLog.pass(helper, "fluid_blaze_takes_acid_damage_in_wfna", "");
        });
    }

    /**
     * Mercury does not downgrade an entity's existing Poison II effect to Poison I.
     */
    private static void mercuryPreservesHigherPoison(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, SHAFT);
        pig.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
        VEFluids.FLOWING_MERCURY_BLOCK_REG.get().defaultBlockState()
                .entityInside(helper.getLevel(), helper.absolutePos(SHAFT), pig, InsideBlockEffectApplier.NOOP, true);
        MobEffectInstance poison = pig.getEffect(MobEffects.POISON);
        helper.assertTrue(poison != null && poison.getAmplifier() == 1,
                "Mercury downgraded Poison II to " + poison);
        GameTestLog.pass(helper, "fluid_mercury_preserves_higher_poison", "");
    }

    /**
     * A zombie heading across a recessed trough of Sulfuric Acid with a dry walkway around it takes
     * the dry walkway.
     */
    private static void zombiePathsAroundAcid(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean inTrough = x == 2 && z < 4;
                helper.setBlock(new BlockPos(x, 1, z), inTrough
                        ? VEFluids.FLOWING_SULFURIC_ACID_BLOCK_REG.get().defaultBlockState()
                        : Blocks.STONE.defaultBlockState());
                helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR.defaultBlockState());
            }
        }
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(0, 2, 0));
        zombie.setPermanentlyInvulnerable(true);

        // Ground navigation plans only once the zombie stands on the floor.
        helper.runAfterDelay(2, () -> {
            Path path = zombie.getNavigation().createPath(helper.absolutePos(new BlockPos(4, 2, 0)), 0);
            helper.assertTrue(path != null && path.canReach(), "the zombie found no way across");
            for (int index = 0; index < path.getNodeCount(); index++) {
                BlockPos node = path.getNodePos(index);
                helper.assertFalse(helper.getLevel().getBlockState(node).is(VEFluids.FLOWING_SULFURIC_ACID_BLOCK_REG.get())
                        || helper.getLevel().getBlockState(node.below()).is(VEFluids.FLOWING_SULFURIC_ACID_BLOCK_REG.get()),
                        "the zombie's path crosses acid at " + node);
            }
            GameTestLog.pass(helper, "fluid_zombie_paths_around_acid", "nodes=" + path.getNodeCount());
        });
    }

    /**
     * A pig standing in a still gaseous fluid jumps as high as one standing in air.
     */
    private static void jumpInGaseousFluidMatchesAir(GameTestHelper helper) {
        BlockPos inFluid = new BlockPos(1, 1, 2);
        BlockPos inAir = new BlockPos(3, 1, 2);
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 1, 4, 4, 3)) {
            boolean shaft = pos.getZ() == 2 && (pos.getX() == 1 || pos.getX() == 3) && pos.getY() > 0 && pos.getY() < 4;
            helper.setBlock(pos, shaft ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
        }
        // Sources do not lift, so the column is still
        for (int height = 0; height < 3; height++) {
            helper.setBlock(inFluid.above(height), VEFluids.FLOWING_NITROGEN_BLOCK_REG.get().defaultBlockState());
        }
        Pig submerged = helper.spawnWithNoFreeWill(EntityTypes.PIG, inFluid);
        Pig dry = helper.spawnWithNoFreeWill(EntityTypes.PIG, inAir);
        double[] floor = new double[2];
        double[] peak = new double[2];
        helper.runAfterDelay(10, () -> {
            floor[0] = submerged.getY();
            floor[1] = dry.getY();
            submerged.getJumpControl().jump();
            dry.getJumpControl().jump();
        });
        for (int delay = 11; delay <= 30; delay++) {
            helper.runAfterDelay(delay, () -> {
                peak[0] = Math.max(peak[0], submerged.getY() - floor[0]);
                peak[1] = Math.max(peak[1], dry.getY() - floor[1]);
            });
        }
        helper.runAfterDelay(31, () -> {
            helper.assertTrue(peak[1] > 1.0D, "the pig in air did not jump: " + peak[1]);
            helper.assertTrue(Math.abs(peak[0] - peak[1]) < 0.05D, "jump of " + peak[0] + " in the gaseous fluid, " + peak[1] + " in air");
            GameTestLog.pass(helper, "fluid_jump_in_gaseous_fluid_matches_air", "peak=" + peak[0] + " air=" + peak[1]);
        });
    }

    /**
     * A mob standing in flowing liquid is not carried along by it.
     */
    private static void flowingLiquidDoesNotPush(GameTestHelper helper) {
        BlockPos source = new BlockPos(1, 1, 2);
        BlockPos downstream = new BlockPos(2, 1, 2);
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 1, 4, 2, 3)) {
            boolean channel = pos.getZ() == 2 && pos.getX() > 0 && pos.getX() < 4 && pos.getY() > 0;
            helper.setBlock(pos, channel ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
        }
        helper.setBlock(source, VEFluids.FLOWING_DIESEL_BLOCK_REG.get().defaultBlockState());
        helper.runAfterDelay(30, () -> {
            FluidState flow = helper.getLevel().getFluidState(helper.absolutePos(downstream));
            helper.assertTrue(flow.is(VEFluids.DIESEL_REG.get()) && !flow.isSource(), "no flowing diesel downstream");
            Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, downstream);
            double startX = pig.getX();
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(Math.abs(pig.getX() - startX) < 0.01D, "the flow moved the pig by " + (pig.getX() - startX));
                GameTestLog.pass(helper, "fluid_flowing_liquid_does_not_push", "moved=" + (pig.getX() - startX));
            });
        });
    }

    /**
     * Builds a stone shaft one block wide over {@link #SHAFT}, with a floor and a cap, and fills it with
     * source blocks of the fluid up to the given depth.
     */
    private static void fillShaft(GameTestHelper helper, Supplier<LiquidBlock> fluidBlock, int depth) {
        for (int y = 0; y <= depth + 1; y++) {
            for (int x = SHAFT.getX() - 1; x <= SHAFT.getX() + 1; x++) {
                for (int z = SHAFT.getZ() - 1; z <= SHAFT.getZ() + 1; z++) {
                    boolean inShaft = x == SHAFT.getX() && z == SHAFT.getZ() && y >= SHAFT.getY() && y <= depth;
                    helper.setBlock(new BlockPos(x, y, z), inShaft ? fluidBlock.get().defaultBlockState() : Blocks.STONE.defaultBlockState());
                }
            }
        }
        FluidState placed = helper.getLevel().getFluidState(helper.absolutePos(SHAFT));
        helper.assertValueEqual(placed.isSource(), true, "shaft holds a source block");
    }

    private static void assertLastDamage(GameTestHelper helper, LivingEntity entity, ResourceKey<DamageType> type) {
        DamageSource lastDamage = entity.getLastDamageSource();
        helper.assertValueEqual(lastDamage != null && lastDamage.is(type), true, "last damage was " + type.identifier());
    }

    /**
     * Asserts that the entity's death message from its last damage uses the given translation key and
     * that the key has a translation.
     */
    private static void assertDeathMessage(GameTestHelper helper, LivingEntity entity, String key) {
        DamageSource lastDamage = entity.getLastDamageSource();
        boolean usesKey = lastDamage != null
                && lastDamage.getLocalizedDeathMessage(entity).getContents() instanceof TranslatableContents translatable
                && translatable.getKey().equals(key);
        helper.assertValueEqual(usesKey, true, "death message uses " + key);
        helper.assertValueEqual(Language.getInstance().has(key), true, "translation exists for " + key);
    }
}
