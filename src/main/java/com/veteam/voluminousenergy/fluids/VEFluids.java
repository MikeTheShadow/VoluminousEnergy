package com.veteam.voluminousenergy.fluids;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static com.veteam.voluminousenergy.items.VEItems.VE_ITEM_REGISTRY;


public class VEFluids {
    public static DeferredRegister<Fluid> VE_FLUIDS = DeferredRegister.create(Registries.FLUID, VoluminousEnergy.MODID);
    public static DeferredRegister<Block> VE_FLUID_BLOCKS = DeferredRegister.create(Registries.BLOCK, VoluminousEnergy.MODID);

    // Oxygen
    public static Supplier<FlowingFluid> OXYGEN_REG = VE_FLUIDS.register("oxygen",
            Oxygen::OxygenFluid);
    public static Supplier<LiquidBlock> FLOWING_OXYGEN_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "oxygen_block",
            Oxygen::FlowingOxygenBlock);
    public static Supplier<Item> OXYGEN_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "oxygen_bucket",
            Oxygen::OxygenBucket);

    // Crude Oil
    public static Supplier<FlowingFluid> CRUDE_OIL_REG = VE_FLUIDS.register("crude_oil",
            CrudeOil::CrudeOilFluid);
    public static Supplier<LiquidBlock> FLOWING_CRUDE_OIL_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "crude_oil_block",
            CrudeOil::FlowingCrudeOilBlock);
    public static Supplier<Item> CRUDE_OIL_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "crude_oil_bucket",
            CrudeOil::CrudeOilBucket);

    // Naphtha
    public static Supplier<FlowingFluid> NAPHTHA_REG = VE_FLUIDS.register("naphtha",
            Naphtha::NaphthaFluid);
    public static Supplier<LiquidBlock> FLOWING_NAPHTHA_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "naphtha_block",
            Naphtha::FlowingNaphthaBlock);
    public static Supplier<Item> NAPHTHA_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "naphtha_bucket",
            Naphtha::NaphthaBucket);

    // Red Fuming Nitric Acid (Shortened to RFNA)
    public static Supplier<FlowingFluid> RFNA_REG = VE_FLUIDS.register("red_fuming_nitric_acid",
            RedFumingNitricAcid::RedFumingNitricAcidFluid);
    public static Supplier<LiquidBlock> FLOWING_RFNA_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "red_fuming_nitric_acid_block",
            RedFumingNitricAcid::FlowingRedFumingNitricAcidBlock);
    public static Supplier<Item> RFNA_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "red_fuming_nitric_acid_bucket",
            RedFumingNitricAcid::RedFumingNitricAcidBucket);

    // White Fuming Nitric Acid (Shortened to WFNA)
    public static Supplier<FlowingFluid> WFNA_REG = VE_FLUIDS.register("white_fuming_nitric_acid",
            WhiteFumingNitricAcid::WhiteFumingNitricAcidFluid);
    public static Supplier<LiquidBlock> FLOWING_WFNA_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "white_fuming_nitric_acid_block",
            WhiteFumingNitricAcid::FlowingWhiteFumingNitricAcidBlock);
    public static Supplier<Item> WFNA_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "white_fuming_nitric_acid_bucket",
            WhiteFumingNitricAcid::WhiteFumingNitricAcidBucket);

    // Mercury
    public static Supplier<FlowingFluid> MERCURY_REG = VE_FLUIDS.register("mercury",
            Mercury::MercuryFluid);
    public static Supplier<LiquidBlock> FLOWING_MERCURY_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "mercury_block",
            Mercury::FlowingMercuryBlock);
    public static Supplier<Item> MERCURY_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "mercury_bucket",
            Mercury::MercuryBucket);

    // Sulfuric Acid
    public static Supplier<FlowingFluid> SULFURIC_ACID_REG = VE_FLUIDS.register("sulfuric_acid",
            SulfuricAcid::SulfuricAcidFluid);
    public static Supplier<LiquidBlock> FLOWING_SULFURIC_ACID_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "sulfuric_acid_block",
            SulfuricAcid::FlowingSulfuricAcidBlock);
    public static Supplier<Item> SULFURIC_ACID_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "sulfuric_acid_bucket",
            SulfuricAcid::SulfuricAcidBucket);

    // Dinitrogen Tetroxide
    public static Supplier<FlowingFluid> DINITROGEN_TETROXIDE_REG = VE_FLUIDS.register("dinitrogen_tetroxide",
            DinitrogenTetroxide::DinitrogenTetroxideFluid);
    public static Supplier<LiquidBlock> FLOWING_DINITROGEN_TETROXIDE_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "dinitrogen_tetroxide_block",
            DinitrogenTetroxide::FlowingDinitrogenTetroxideBlock);
    public static Supplier<Item> DINITROGEN_TETROXIDE_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "dinitrogen_tetroxide_bucket",
            DinitrogenTetroxide::DinitrogenTetroxideBucket);

    // Compressed Air
    public static Supplier<FlowingFluid> COMPRESSED_AIR_REG = VE_FLUIDS.register("compressed_air",
            CompressedAir::CompressedAirFluid);
    public static Supplier<LiquidBlock> FLOWING_COMPRESSED_AIR_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "compressed_air_block",
            CompressedAir::FlowingCompressedAirBlock);
    public static Supplier<Item> COMPRESSED_AIR_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "compressed_air_bucket",
            CompressedAir::CompressedAirBucket);

    // Nitrogen
    public static Supplier<FlowingFluid> NITROGEN_REG = VE_FLUIDS.register("nitrogen",
            Nitrogen::NitrogenFluid);
    public static Supplier<LiquidBlock> FLOWING_NITROGEN_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "nitrogen_block",
            Nitrogen::FlowingNitrogenBlock);
    public static Supplier<Item> NITROGEN_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "nitrogen_bucket",
            Nitrogen::NitrogenBucket);

    // Biofuel
    public static Supplier<FlowingFluid> BIOFUEL_REG = VE_FLUIDS.register("biofuel",
            Biofuel::BiofuelFluid);
    public static Supplier<LiquidBlock> FLOWING_BIOFUEL_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "biofuel_block",
            Biofuel::FlowingBiofuelBlock);
    public static Supplier<Item> BIOFUEL_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "biofuel_bucket",
            Biofuel::BiofuelBucket);

    // Diesel
    public static Supplier<FlowingFluid> DIESEL_REG = VE_FLUIDS.register("diesel",
            Diesel::DieselFluid);
    public static Supplier<LiquidBlock> FLOWING_DIESEL_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "diesel_block",
            Diesel::FlowingDieselBlock);
    public static Supplier<Item> DIESEL_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "diesel_bucket",
            Diesel::DieselBucket);

    // Gasoline
    public static Supplier<FlowingFluid> GASOLINE_REG = VE_FLUIDS.register("gasoline",
            Gasoline::GasolineFluid);
    public static Supplier<LiquidBlock> FLOWING_GASOLINE_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "gasoline_block",
            Gasoline::FlowingGasolineBlock);
    public static Supplier<Item> GASOLINE_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "gasoline_bucket",
            Gasoline::GasolineBucket);

    // Nitroglycerin
    public static Supplier<FlowingFluid> NITROGLYCERIN_REG = VE_FLUIDS.register("nitroglycerin",
            Nitroglycerin::NitroglycerinFluid);
    public static Supplier<LiquidBlock> FLOWING_NITROGLYCERIN_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "nitroglycerin_block",
            Nitroglycerin::FlowingNitroglycerinBlock);
    public static Supplier<Item> NITROGLYCERIN_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "nitroglycerin_bucket",
            Nitroglycerin::NitroglycerinBucket);

    // Light Fuel
    public static Supplier<FlowingFluid> LIGHT_FUEL_REG = VE_FLUIDS.register("light_fuel",
            LightFuel::LightFuelFluid);
    public static Supplier<LiquidBlock> FLOWING_LIGHT_FUEL_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "light_fuel_block",
            LightFuel::FlowingLightFuelBlock);
    public static Supplier<Item> LIGHT_FUEL_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "light_fuel_bucket",
            LightFuel::LightFuelBucket);

    // Liquefied Coal
    public static Supplier<FlowingFluid> LIQUEFIED_COAL_REG = VE_FLUIDS.register("liquefied_coal",
            LiquefiedCoal::LiquefiedCoalFluid);
    public static Supplier<LiquidBlock> FLOWING_LIQUEFIED_COAL_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "liquefied_coal_block",
            LiquefiedCoal::FlowingLiquefiedCoalBlock);
    public static Supplier<Item> LIQUEFIED_COAL_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "liquefied_coal_bucket",
            LiquefiedCoal::LiquefiedCoalBucket);

    // Liquefied Coke
    public static Supplier<FlowingFluid> LIQUEFIED_COKE_REG = VE_FLUIDS.register("liquefied_coke",
            LiquefiedCoke::LiquefiedCokeFluid);
    public static Supplier<LiquidBlock> FLOWING_LIQUEFIED_COKE_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "liquefied_coke_block",
            LiquefiedCoke::FlowingLiquefiedCokeBlock);
    public static Supplier<Item> LIQUEFIED_COKE_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "liquefied_coke_bucket",
            LiquefiedCoke::LiquefiedCokeBucket);

    // Tree Sap
    public static Supplier<FlowingFluid> TREE_SAP_REG = VE_FLUIDS.register("tree_sap",
            TreeSap::TreeSapFluid);
    public static Supplier<LiquidBlock> FLOWING_TREE_SAP_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "tree_sap_block",
            TreeSap::FlowingTreeSapBlock);
    public static Supplier<Item> TREE_SAP_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "tree_sap_bucket",
            TreeSap::TreeSapBucket);

    // Treethanol
    public static Supplier<FlowingFluid> TREETHANOL_REG = VE_FLUIDS.register("treethanol",
            Treethanol::TreethanolFluid);
    public static Supplier<LiquidBlock> FLOWING_TREETHANOL_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "treethanol_block",
            Treethanol::FlowingTreethanolBlock);
    public static Supplier<Item> TREETHANOL_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "treethanol_bucket",
            Treethanol::TreethanolBucket);

    // Ammonia
    public static Supplier<FlowingFluid> AMMONIA_REG = VE_FLUIDS.register("ammonia",
            Ammonia::AmmoniaFluid);
    public static Supplier<LiquidBlock> FLOWING_AMMONIA_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "ammonia_block",
            Ammonia::FlowingAmmoniaBlock);
    public static Supplier<Item> AMMONIA_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "ammonia_bucket",
            Ammonia::AmmoniaBucket);

    // AmmoniumNitrateSolution
    public static Supplier<FlowingFluid> AMMONIUM_NITRATE_SOLUTION_REG = VE_FLUIDS.register("ammonium_nitrate_solution",
            AmmoniumNitrateSolution::AmmoniumNitrateSolutionFluid);
    public static Supplier<LiquidBlock> FLOWING_AMMONIUM_NITRATE_SOLUTION_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "ammonium_nitrate_solution_block",
            AmmoniumNitrateSolution::FlowingAmmoniumNitrateSolutionBlock);
    public static Supplier<Item> AMMONIUM_NITRATE_SOLUTION_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "ammonium_nitrate_solution_bucket",
            AmmoniumNitrateSolution::AmmoniumNitrateSolutionBucket);

    // Hydrogen
    public static Supplier<FlowingFluid> HYDROGEN_REG = VE_FLUIDS.register("hydrogen",
            Hydrogen::HydrogenFluid);
    public static Supplier<LiquidBlock> FLOWING_HYDROGEN_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "hydrogen_block",
            Hydrogen::FlowingHydrogenBlock);
    public static Supplier<Item> HYDROGEN_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "hydrogen_bucket",
            Hydrogen::HydrogenBucket);

    // Natural Gas
    public static Supplier<FlowingFluid> NATURAL_GAS_REG = VE_FLUIDS.register("natural_gas",
            NaturalGas::NaturalGasFluid);
    public static Supplier<LiquidBlock> FLOWING_NATURAL_GAS_BLOCK_REG = VERegistryHelper.registerBlock(VE_FLUID_BLOCKS, "natural_gas_block",
            NaturalGas::FlowingNaturalGasBlock);
    public static Supplier<Item> NATURAL_GAS_BUCKET_REG = VERegistryHelper.registerItem(VE_ITEM_REGISTRY, "natural_gas_bucket",
            NaturalGas::NaturalGasBucket);
}
