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

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.veteam.voluminousenergy.util.recipe.VERecipeCodecs.REGISTRY_COMBUSTION_FLUID_CODEC;

public class CombustibleFluidsData {

    // Replaced whole on each load so readers on another thread never see it half built.
    private static volatile Map<Fluid, Integer> combustibleFluidData = Map.of();

    /**
     * Loads the combustion fluid data from the server's data packs, replacing what was loaded before.
     * Fluid tags are resolved here, so it runs after the server has bound them.
     */
    public static void loadData(ResourceManager manager) {
        Map<Fluid, Integer> data = new HashMap<>();
        ResourceLocation prefix = ResourceLocation.fromNamespaceAndPath("voluminousenergy", "fluid_data/combustion");
        Map<ResourceLocation, Resource> resourceLocations = manager.listResources(prefix.getPath(), s -> s.getPath().endsWith(".json"));

        for (Resource resource : resourceLocations.values()) {
            try (BufferedReader reader = resource.openAsReader()) {
                JsonElement jsonElement = JsonParser.parseReader(reader);
                if (jsonElement != null) {
                    DataResult<VERecipeCodecs.RegistryFluidValue> result = REGISTRY_COMBUSTION_FLUID_CODEC.parse(JsonOps.INSTANCE, jsonElement);
                    result.resultOrPartial(VoluminousEnergy.LOGGER::error).ifPresent(entry -> {
                        for (Fluid fluid : entry.getAsValuePair().fluids) {
                            data.put(fluid, (int) entry.value());
                        }
                    });
                }
            } catch (IOException e) {
                VoluminousEnergy.LOGGER.error("Unable to read combustion fluid data ", e);
            }
        }
        combustibleFluidData = Map.copyOf(data);
    }

    public static boolean isCombustible(FluidStack stack) {
        return combustibleFluidData.containsKey(stack.getFluid());
    }

    public static boolean isCombustible(Fluid fluid) {
        return combustibleFluidData.containsKey(fluid);
    }

    public static int getEnergyPerTick(FluidStack stack) {
        return combustibleFluidData.getOrDefault(stack.getFluid(), 0);
    }

    public static List<Fluid> getAllCombustibleFluids() {
        return new ArrayList<>(combustibleFluidData.keySet());
    }

    public static HashMap<Fluid, Integer> getDataForNetworkTransfer() {
        return new HashMap<>(combustibleFluidData);
    }

    public static void updateFromPacket(HashMap<Fluid, Integer> data) {
        combustibleFluidData = Map.copyOf(data);
    }
}
