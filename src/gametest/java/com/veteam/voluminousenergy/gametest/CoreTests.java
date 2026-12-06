package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.util.NumberUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Registries the mod adds to at startup and data that loads with the server (spec
 * core/lifecycle-and-data).
 */
public class CoreTests {
    private static final List<String> SOUNDS = List.of("energy_beam_activate", "energy_beam_fired", "air_compressor_active",
            "aqueoulizer_active", "compressor_active", "crusher_active", "furnace_active", "general_machine_noise",
            "implosion_compressor_active");

    private CoreTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.of("core_sound_events_registered", 20, CoreTests::soundEventsRegistered));
        tests.add(GameTestDefinition.of("core_advancements_load", 20, CoreTests::advancementsLoad));
        tests.add(GameTestDefinition.of("core_small_amounts_display_whole", 20, CoreTests::smallAmountsDisplayWhole));
    }

    /**
     * Fluid and energy amounts under 1 000 display without a trailing {@code .0}.
     */
    private static void smallAmountsDisplayWhole(GameTestHelper helper) {
        helper.assertValueEqual(NumberUtil.numberToString4Fluids(250), "250 mB", "250 mB displayed");
        helper.assertValueEqual(NumberUtil.numberToString4FE(500), "500 FE", "500 FE displayed");
        GameTestLog.pass(helper, "core_small_amounts_display_whole", "");
    }

    /**
     * All 18 Voluminous Energy advancements load.
     */
    private static void advancementsLoad(GameTestHelper helper) {
        long loaded = helper.getLevel().getServer().getAdvancements().getAllAdvancements().stream()
                .filter(advancement -> advancement.id().getNamespace().equals(VoluminousEnergy.MODID))
                .count();
        helper.assertValueEqual(loaded, 18L, "Voluminous Energy advancements loaded");
        GameTestLog.pass(helper, "core_advancements_load", "");
    }

    /**
     * Every machine sound resolves from the sound event registry, as {@code /playsound} needs.
     */
    private static void soundEventsRegistered(GameTestHelper helper) {
        for (String sound : SOUNDS) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VoluminousEnergy.MODID, sound);
            helper.assertTrue(BuiltInRegistries.SOUND_EVENT.containsKey(id), id + " is not a registered sound event");
        }
        GameTestLog.pass(helper, "core_sound_events_registered", "");
    }
}
