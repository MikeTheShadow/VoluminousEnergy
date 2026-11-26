package com.veteam.voluminousenergy.items.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.util.recipe.VERecipeCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.veteam.voluminousenergy.util.recipe.VERecipeCodecs.REGISTRY_OXIDIZER_FLUID_CODEC;

public class OxidizerFluidsData {

    // Replaced whole on each load so readers on another thread never see it half built.
    private static volatile Map<Fluid, OxidizerProperties> oxidizerFluidData = Map.of();

    /**
     * How strongly an oxidizer boosts a burn and how many mB of it one Combustion Generator burn consumes.
     */
    public record OxidizerProperties(float multiplier, int amount) {
    }

    /**
     * Loads the oxidizer fluid data from the server's data packs, replacing what was loaded before.
     * Fluid tags are resolved here, so it runs after the server has bound them.
     */
    public static void loadData(ResourceManager manager) {
        Map<Fluid, OxidizerProperties> data = new HashMap<>();
        ResourceLocation prefix = ResourceLocation.fromNamespaceAndPath("voluminousenergy", "fluid_data/oxidizers");
        Map<ResourceLocation, Resource> resourceLocations = manager.listResources(prefix.getPath(), s -> s.getPath().endsWith(".json"));

        for (Resource resource : resourceLocations.values()) {
            try (BufferedReader reader = resource.openAsReader()) {
                JsonElement jsonElement = JsonParser.parseReader(reader);
                if (jsonElement != null) {
                    DataResult<VERecipeCodecs.RegistryOxidizerValue> result = REGISTRY_OXIDIZER_FLUID_CODEC.parse(JsonOps.INSTANCE, jsonElement);
                    result.resultOrPartial(VoluminousEnergy.LOGGER::error).ifPresent(entry -> {
                        OxidizerProperties properties = new OxidizerProperties(entry.multiplier(), entry.amount());
                        for (Fluid fluid : entry.getFluids()) {
                            data.put(fluid, properties);
                        }
                    });
                }
            } catch (IOException e) {
                VoluminousEnergy.LOGGER.error("Unable to read oxidizer fluid data ", e);
            }
        }
        oxidizerFluidData = Map.copyOf(data);
    }


    public static boolean isOxidizer(FluidStack stack) {
        return oxidizerFluidData.containsKey(stack.getFluid());
    }


    public static float getOxidizerMultiplier(FluidStack stack) {
        OxidizerProperties properties = getProperties(stack.getFluid());
        return properties == null ? 0 : properties.multiplier();
    }

    public static int getOxidizerAmount(Fluid fluid) {
        OxidizerProperties properties = getProperties(fluid);
        return properties == null ? 0 : properties.amount();
    }

    @Nullable
    private static OxidizerProperties getProperties(Fluid fluid) {
        for (var data : oxidizerFluidData.entrySet()) {
            if (data.getKey().isSame(fluid)) {
                return data.getValue();
            }
        }
        return null;
    }

    public static List<Fluid> getAllOxidizerFluids() {
        return new ArrayList<>(oxidizerFluidData.keySet());
    }

    public static HashMap<Fluid, OxidizerProperties> getDataForNetworkTransfer() {
        return new HashMap<>(oxidizerFluidData);
    }

    public static void updateFromPacket(HashMap<Fluid, OxidizerProperties> data) {
        oxidizerFluidData = Map.copyOf(data);
    }
}