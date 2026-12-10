package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.containers.iolisteners.ToolingStationSlotWithIOListening;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.fluids.VEFluids;
import com.veteam.voluminousenergy.items.AmmoniumNitrateBucket;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.batteries.VEEnergyItem;
import com.veteam.voluminousenergy.items.tools.VETools;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.items.tools.multitool.bits.BitItem;
import com.veteam.voluminousenergy.persistence.ChunkFluid;
import com.veteam.voluminousenergy.persistence.ChunkFluids;
import com.veteam.voluminousenergy.persistence.SingleChunkFluid;
import com.veteam.voluminousenergy.tools.Config;
import com.veteam.voluminousenergy.util.VECodecs;
import com.veteam.voluminousenergy.util.VEDataComponents;
import com.veteam.voluminousenergy.util.VEItemCapabilities;
import com.veteam.voluminousenergy.util.records.ChunkFluidData;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import oshi.util.tuples.Pair;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Items: solid fuels, batteries, the multitool, and the Ammonium Nitrate Bucket (test plan T2.23 to
 * T2.28), animal fat drops, tool tiers, the Solarium sheath, and tool repair (spec
 * items/tools-and-loot).
 */
public class ItemTests {
    private static final int COWS = 20;

    private ItemTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.large("item_solid_fuel_burn_times", 20, ItemTests::solidFuelBurnTimes));
        tests.add(GameTestDefinition.of("item_hopper_fuels_furnace", 60, ItemTests::hopperFuelsFurnace));
        tests.add(GameTestDefinition.of("item_battery_discharge_limits", 60, ItemTests::batteryDischargeLimits));
        tests.add(GameTestDefinition.of("item_multitool_abilities", 20, ItemTests::multitoolAbilities));
        tests.add(GameTestDefinition.of("item_multitool_fluid_tank", 20, ItemTests::multitoolFluidTank));
        tests.add(GameTestDefinition.of("item_ammonium_nitrate_bucket", 20, ItemTests::ammoniumNitrateBucket));
        tests.add(GameTestDefinition.of("item_animal_fat_from_fall_deaths", 20, ItemTests::animalFatFromFallDeaths));
        tests.add(GameTestDefinition.of("item_solarium_sheath_absorbs_new_damage", 20, ItemTests::solariumSheathAbsorbsNewDamage));
        tests.add(GameTestDefinition.of("item_tool_tiers_limit_harvests", 20, ItemTests::toolTiersLimitHarvests));
        tests.add(GameTestDefinition.of("item_multitool_takes_only_combustible_fuel", 20, ItemTests::multitoolTakesOnlyCombustibleFuel));
        tests.add(GameTestDefinition.of("item_multitool_energy_never_negative", 20, ItemTests::multitoolEnergyNeverNegative));
        tests.add(GameTestDefinition.of("item_fluid_scanner_depleted_chunk_rfid_and_full_inv", 20, ItemTests::fluidScannerDepletedChunkRfidAndFullInv));
        tests.add(GameTestDefinition.of("item_ammonium_nitrate_underwater_and_saplings", 40, ItemTests::ammoniumNitrateUnderwaterAndSaplings));
        tests.add(GameTestDefinition.of("item_solarium_one_durability_all_tools_and_tooltip", 20, ItemTests::solariumOneDurabilityAllToolsAndTooltip));
        tests.add(GameTestDefinition.of("item_multitool_refuel_guards", 20, ItemTests::multitoolRefuelGuards));
        tests.add(GameTestDefinition.of("item_audit_follow_up_fixes", 20, ItemTests::auditFollowUpFixes));
        tests.add(GameTestDefinition.of("item_tools_repair_with_their_material", 20, ItemTests::toolsRepairWithTheirMaterial));
    }

    private static Map<Supplier<? extends Item>, Integer> fuels() {
        Map<Supplier<? extends Item>, Integer> fuels = new LinkedHashMap<>();
        fuels.put(VEItems.PETCOKE, 4000);
        fuels.put(VEItems.COALCOKE, 3200);
        fuels.put(VEItems.ROSIN, 800);
        fuels.put(VEItems.ANIMAL_FAT, 200);
        fuels.put(VEItems.TINY_COAL, 200);
        fuels.put(VEItems.TINY_CHARCOAL, 200);
        fuels.put(VEItems.TINY_COAL_COKE, 200);
        fuels.put(VEItems.TINY_PETCOKE, 200);
        fuels.put(VEItems.TINY_ROSIN, 200);
        fuels.put(VEItems.CACTCHAR, 1600);
        fuels.put(VEItems.CANE_CHARCOAL, 1600);
        fuels.put(VEItems.TINY_CACTCHAR, 200);
        fuels.put(VEItems.TINY_CANE_CHARCOAL, 200);
        return fuels;
    }

    /**
     * T2.23: each fuel burns for its 26.2 time in a furnace and half of it in a blast furnace.
     */
    private static void solidFuelBurnTimes(GameTestHelper helper) {
        Map<BlockPos, Integer> expected = new LinkedHashMap<>();
        int column = 0;
        for (Map.Entry<Supplier<? extends Item>, Integer> fuel : fuels().entrySet()) {
            BlockPos furnacePos = new BlockPos(1 + column % 7, 1, 1 + column / 7 * 2);
            BlockPos blastPos = furnacePos.above(2);
            light(helper, furnacePos, Blocks.FURNACE, fuel.getKey().get());
            light(helper, blastPos, Blocks.BLAST_FURNACE, fuel.getKey().get());
            expected.put(furnacePos, fuel.getValue());
            expected.put(blastPos, fuel.getValue() / 2);
            ++column;
        }
        helper.runAfterDelay(3, () -> {
            for (Map.Entry<BlockPos, Integer> entry : expected.entrySet()) {
                AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(entry.getKey(), AbstractFurnaceBlockEntity.class);
                helper.assertValueEqual(litTotalTime(furnace), entry.getValue(), helper.getBlockState(entry.getKey()).getBlock() + " burn ticks at " + entry.getKey());
            }
            GameTestLog.pass(helper, "item_solid_fuel_burn_times", expected.size() + " furnaces");
        });
    }

    private static void light(GameTestHelper helper, BlockPos pos, Block furnaceBlock, Item fuel) {
        helper.setBlock(pos, furnaceBlock);
        AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(pos, AbstractFurnaceBlockEntity.class);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 20));
        furnace.setItem(1, new ItemStack(fuel));
    }

    private static int litTotalTime(AbstractFurnaceBlockEntity furnace) {
        try {
            Field field = AbstractFurnaceBlockEntity.class.getDeclaredField("litTotalTime");
            field.setAccessible(true);
            return field.getInt(furnace);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * T2.24: a hopper feeding a furnace's side puts Coal Coke in the fuel slot.
     */
    private static void hopperFuelsFurnace(GameTestHelper helper) {
        BlockPos furnacePos = new BlockPos(2, 1, 2);
        helper.setBlock(furnacePos, Blocks.FURNACE);
        BlockPos hopperPos = furnacePos.east();
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
        helper.getBlockEntity(hopperPos, HopperBlockEntity.class).setItem(0, new ItemStack(VEItems.COALCOKE.get(), 4));
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockEntity(furnacePos, AbstractFurnaceBlockEntity.class).getItem(1).is(VEItems.COALCOKE.get()),
                    "coal coke not in the fuel slot");
            GameTestLog.note("item_hopper_fuels_furnace", "");
        });
    }

    /**
     * T2.25: a Battery Box drains a battery without moving more than the transfer limits allow in a
     * tick.
     */
    private static void batteryDischargeLimits(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        VETileEntity box = MachineKit.place(helper, pos, VEBlocks.BATTERY_BOX.block().get());
        box.setSendsOutPower(true);
        VEEnergyItem batteryItem = (VEEnergyItem) VEItems.MERCURY_BATTERY.get();
        ItemStack battery = new ItemStack(batteryItem);
        battery.set(VEDataComponents.ENERGY.get(), batteryItem.getMaxEnergy());
        box.getInventory().setStack(0, battery);
        int limit = Math.min(Config.BATTERY_BOX_TRANSFER.get(), batteryItem.getMaxTransfer());

        int[] last = {box.getEnergy().getAmountAsInt()};
        helper.onEachTick(() -> {
            int now = box.getEnergy().getAmountAsInt();
            helper.assertTrue(now - last[0] <= limit, "more than " + limit + " FE moved in one tick");
            helper.assertTrue(now <= box.getEnergy().getCapacity(), "box above capacity");
            last[0] = now;
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(box.getEnergy().getAmountAsInt() > 0, "the box was not charged by the battery");
            ItemStack drained = box.getInventory().getStack(0).isEmpty() ? box.getInventory().getStack(1) : box.getInventory().getStack(0);
            helper.assertValueEqual(VEItemCapabilities.getEnergyHandler(drained).getAmountAsInt() + box.getEnergy().getAmountAsInt(),
                    batteryItem.getMaxEnergy(), "energy conserved between battery and box");
            GameTestLog.pass(helper, "item_battery_discharge_limits", "limit " + limit + " FE per tick");
        });
    }

    /**
     * T2.26: chain bits can no longer strip and scooper bits only douse, as 26.3 removed the other
     * abilities, and the multitool still does not strip logs or make paths.
     */
    private static void multitoolAbilities(GameTestHelper helper) {
        BitItem chain = VEMultitoolItems.IRON_CHAIN_BIT.get();
        BitItem scooper = VEMultitoolItems.IRON_SCOOPER_BIT.get();
        BitItem trimmer = VEMultitoolItems.IRON_TRIMMER_BIT.get();
        for (ItemAbility ability : ItemAbilities.DEFAULT_SHEARS_ACTIONS) {
            helper.assertFalse(chain.getBitItemData().canPerformAction(ability), "chain bit performs " + ability);
            helper.assertTrue(trimmer.getBitItemData().canPerformAction(ability), "trimmer bit cannot perform " + ability);
        }
        helper.assertTrue(scooper.getBitItemData().canPerformAction(ItemAbilities.SHOVEL_DOUSE), "scooper bit cannot douse");

        ServerPlayer player = MachineKit.mockPlayer(helper);
        BlockPos logPos = new BlockPos(1, 1, 1);
        BlockPos grassPos = new BlockPos(3, 1, 1);
        helper.setBlock(logPos, Blocks.OAK_LOG);
        helper.setBlock(grassPos, Blocks.GRASS_BLOCK);
        useMultitool(helper, player, chain, logPos);
        useMultitool(helper, player, scooper, grassPos);
        helper.assertBlockPresent(Blocks.OAK_LOG, logPos);
        helper.assertBlockPresent(Blocks.GRASS_BLOCK, grassPos);
        GameTestLog.pass(helper, "item_multitool_abilities", "");
    }

    private static void useMultitool(GameTestHelper helper, ServerPlayer player, BitItem bit, BlockPos pos) {
        ItemStack multitool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        multitool.set(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.of(new ItemStack(bit)));
        player.setItemInHand(InteractionHand.MAIN_HAND, multitool);
        BlockPos absolute = helper.absolutePos(pos);
        multitool.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
    }

    /**
     * T2.27: the multitool's tank fills and drains through the item fluid capability, and the
     * contents persist in the item.
     */
    private static void multitoolFluidTank(GameTestHelper helper) {
        ItemStack multitool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        ResourceHandler<FluidResource> tank = ItemAccess.forStack(multitool).getCapability(Capabilities.Fluid.ITEM);
        FluidResource gasoline = FluidResource.of(VEFluids.GASOLINE_REG.get());
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(tank.insert(gasoline, 1000, transaction), 1000, "gasoline inserted");
            transaction.commit();
        }
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(tank.extract(gasoline, 400, transaction), 400, "gasoline extracted");
            transaction.commit();
        }
        ResourceHandler<FluidResource> reread = ItemAccess.forStack(multitool.copy()).getCapability(Capabilities.Fluid.ITEM);
        helper.assertValueEqual(reread.getAmountAsInt(0), 600, "gasoline stored in the item");
        GameTestLog.pass(helper, "item_multitool_fluid_tank", "");
    }

    /**
     * T2.28: the Ammonium Nitrate Bucket grows a crop it is used on.
     */
    private static void ammoniumNitrateBucket(GameTestHelper helper) {
        ItemStack bucket = new ItemStack(VEFluids.AMMONIUM_NITRATE_SOLUTION_BUCKET_REG.get());
        // NeoForge gives the fluid capability only to plain BucketItems, on 26.2 as on 26.3.
        GameTestLog.value("item_ammonium_nitrate_bucket", "has_fluid_capability",
                ItemAccess.forStack(bucket).getCapability(Capabilities.Fluid.ITEM) != null);

        ServerPlayer player = MachineKit.mockPlayer(helper);
        BlockPos farmland = new BlockPos(2, 1, 2);
        BlockPos wheat = farmland.above();
        helper.setBlock(farmland, Blocks.FARMLAND);
        helper.setBlock(wheat, Blocks.WHEAT);
        // useOn also hands back an empty bucket through the player's connection, which a mock player lacks.
        AmmoniumNitrateBucket.applyFert(bucket, helper.getLevel(), helper.absolutePos(wheat), player);
        helper.assertTrue(helper.getBlockState(wheat).getValue(BlockStateProperties.AGE_7) > 0, "the wheat did not grow");
        GameTestLog.pass(helper, "item_ammonium_nitrate_bucket", "");
    }

    /**
     * A Solarium Pickaxe at 500 damage with one sheath hit left spends the sheath on the next damage and
     * takes the one after, and a repair passes straight through.
     */
    private static void solariumSheathAbsorbsNewDamage(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(VETools.SOLARIUM_PICKAXE.get());
        pickaxe.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 0);
        pickaxe.setDamageValue(500);
        helper.assertValueEqual(pickaxe.getDamageValue(), 500, "initial damage before restoring sheath");
        pickaxe.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 1);

        pickaxe.setDamageValue(501);
        helper.assertValueEqual(pickaxe.getDamageValue(), 500, "damage after the sheath took the hit");
        helper.assertValueEqual(pickaxe.get(VEDataComponents.SOLARIUM_DURABILITY_BONUS), 0, "sheath hits left");
        pickaxe.setDamageValue(501);
        helper.assertValueEqual(pickaxe.getDamageValue(), 501, "damage after the sheath ran out");
        pickaxe.setDamageValue(100);
        helper.assertValueEqual(pickaxe.getDamageValue(), 100, "damage after a repair");
        GameTestLog.pass(helper, "item_solarium_sheath_absorbs_new_damage", "");
    }

    /**
     * Aluminum Pickaxes cannot harvest Obsidian, Carbon Pickaxes cannot harvest Diamond Ore, Tungsten
     * Pickaxes cannot harvest Eighzo Ore, and any pickaxe harvests a Laser Pylon.
     */
    private static void toolTiersLimitHarvests(GameTestHelper helper) {
        helper.assertFalse(new ItemStack(VETools.ALUMINUM_PICKAXE.get()).isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "an Aluminum Pickaxe harvests Obsidian");
        helper.assertTrue(new ItemStack(VETools.ALUMINUM_PICKAXE.get()).isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "an Aluminum Pickaxe cannot harvest Diamond Ore");
        helper.assertFalse(new ItemStack(VETools.CARBON_PICKAXE.get()).isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "a Carbon Pickaxe harvests Diamond Ore");
        helper.assertFalse(new ItemStack(VETools.TUNGSTEN_PICKAXE.get()).isCorrectToolForDrops(VEBlocks.EIGHZO_ORE.get().defaultBlockState()), "a Tungsten Pickaxe harvests Eighzo Ore");
        helper.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(VEBlocks.DIMENSIONAL_LASER_PYLON.get().defaultBlockState()), "a pickaxe cannot harvest a Laser Pylon");
        GameTestLog.pass(helper, "item_tool_tiers_limit_harvests", "");
    }

    /**
     * A Multitool refuses Water and takes Diesel.
     */
    private static void multitoolTakesOnlyCombustibleFuel(GameTestHelper helper) {
        ResourceHandler<FluidResource> tank = ItemAccess.forStack(new ItemStack(VEMultitoolItems.MULTI_TOOL.get())).getCapability(Capabilities.Fluid.ITEM);
        try (Transaction transaction = Transaction.openRoot()) {
            helper.assertValueEqual(tank.insert(FluidResource.of(Fluids.WATER), 1000, transaction), 0, "Water taken by a Multitool");
            helper.assertValueEqual(tank.insert(FluidResource.of(VEFluids.DIESEL_REG.get()), 1000, transaction), 1000, "Diesel taken by a Multitool");
        }
        GameTestLog.pass(helper, "item_multitool_takes_only_combustible_fuel", "");
    }

    /**
     * An empty Multitool breaking blocks stays at 0 energy, and asking a fueled one for its mining
     * speed uses no fuel.
     */
    private static void multitoolEnergyNeverNegative(GameTestHelper helper) {
        ItemStack multitool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        ServerPlayer player = MachineKit.mockPlayer(helper);
        for (int block = 0; block < 20; block++) {
            multitool.mineBlock(helper.getLevel(), Blocks.SHORT_GRASS.defaultBlockState(), helper.absolutePos(BlockPos.ZERO), player);
        }
        helper.assertValueEqual(multitool.getOrDefault(VEDataComponents.MULTI_TOOL_ENERGY, 0), 0, "energy after breaking grass without fuel");

        ResourceHandler<FluidResource> tank = ItemAccess.forStack(multitool).getCapability(Capabilities.Fluid.ITEM);
        try (Transaction transaction = Transaction.openRoot()) {
            tank.insert(FluidResource.of(VEFluids.DIESEL_REG.get()), 1000, transaction);
            transaction.commit();
        }
        multitool.getDestroySpeed(Blocks.STONE.defaultBlockState());
        ResourceHandler<FluidResource> reread = ItemAccess.forStack(multitool.copy()).getCapability(Capabilities.Fluid.ITEM);
        helper.assertValueEqual(reread.getAmountAsInt(0), 1000, "Diesel left after asking for the mining speed");
        GameTestLog.pass(helper, "item_multitool_energy_never_negative", "");
    }

    /**
     * Scanning a chunk containing a 0 mB deposit omits empty fluid stacks on both the Fluid Scanner
     * and written RFID chips so network sync never throws, and scanning with a full inventory leaves
     * the empty RFID chip untouched.
     */
    private static void fluidScannerDepletedChunkRfidAndFullInv(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos clickPos = helper.absolutePos(new BlockPos(2, 1, 2));
        ChunkPos chunkPos = ChunkPos.containing(clickPos);
        ChunkFluids.loadInstance(level);
        ChunkFluid existing = ChunkFluids.getInstance().getChunkFluid(chunkPos);
        if (existing == null) {
            ArrayList<Pair<Fluid, Integer>> deposits = new ArrayList<>();
            deposits.add(new Pair<>(VEFluids.CRUDE_OIL_REG.get(), 0));
            deposits.add(new Pair<>(VEFluids.NATURAL_GAS_REG.get(), 500));
            ChunkFluids.getInstance().add(new ChunkFluid(chunkPos, deposits));
        } else {
            existing.getFluids().add(new SingleChunkFluid(VEFluids.CRUDE_OIL_REG.get(), 0));
        }

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack scanner = new ItemStack(VEItems.FLUID_SCANNER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, scanner);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(clickPos), Direction.UP, clickPos, false);

        // Non-sneak scan writes CHUNK_FLUID_DATA onto the scanner without any empty FluidStack.
        scanner.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        ChunkFluidData scannerData = scanner.get(VEDataComponents.CHUNK_FLUID_DATA);
        helper.assertTrue(scannerData != null, "FluidScanner did not store CHUNK_FLUID_DATA");
        helper.assertTrue(scannerData.fluids().stream().noneMatch(FluidStack::isEmpty),
                "FluidScanner stored an empty FluidStack: " + scannerData.fluids());
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        VECodecs.CHUNK_FLUID_STREAM_CODEC.encode(buf, scannerData);
        ChunkFluidData decoded = VECodecs.CHUNK_FLUID_STREAM_CODEC.decode(buf);
        helper.assertValueEqual(decoded.fluids().size(), scannerData.fluids().size(), "synced scanner fluid count");

        // Sneak scan with an empty RFID chip writes filtered fluids to a new chip.
        player.setShiftKeyDown(true);
        player.getInventory().setItem(1, new ItemStack(VEItems.RFID_CHIP.get(), 2));
        scanner.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        ItemStack writtenChip = ItemStack.EMPTY;
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack candidate = player.getInventory().getItem(slot);
            if (candidate.is(VEItems.RFID_CHIP.get()) && candidate.has(VEDataComponents.CHUNK_FLUID_DATA)) {
                writtenChip = candidate;
                break;
            }
        }
        helper.assertFalse(writtenChip.isEmpty(), "sneak scan did not write an RFID chip");
        ChunkFluidData chipData = writtenChip.get(VEDataComponents.CHUNK_FLUID_DATA);
        helper.assertTrue(chipData.fluids().stream().noneMatch(FluidStack::isEmpty),
                "written RFID chip contained an empty FluidStack");
        RegistryFriendlyByteBuf chipBuf = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        VECodecs.CHUNK_FLUID_STREAM_CODEC.encode(chipBuf, chipData);
        VECodecs.CHUNK_FLUID_STREAM_CODEC.decode(chipBuf);

        // Sneak scan with a full inventory and stack of 2 blank chips leaves them untouched.
        Player fullPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        fullPlayer.setShiftKeyDown(true);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            fullPlayer.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        ItemStack fullScanner = new ItemStack(VEItems.FLUID_SCANNER.get());
        fullPlayer.setItemInHand(InteractionHand.MAIN_HAND, fullScanner);
        fullPlayer.getInventory().setItem(1, new ItemStack(VEItems.RFID_CHIP.get(), 2));
        fullScanner.useOn(new UseOnContext(fullPlayer, InteractionHand.MAIN_HAND, hit));
        helper.assertValueEqual(fullPlayer.getInventory().getItem(1).getCount(), 2,
                "full-inventory scan consumed an empty RFID chip");

        // Sneak scan with a full inventory and a single blank chip (count 1) writes in place.
        fullPlayer.getInventory().setItem(1, new ItemStack(VEItems.RFID_CHIP.get(), 1));
        fullScanner.useOn(new UseOnContext(fullPlayer, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(fullPlayer.getInventory().getItem(1).has(VEDataComponents.CHUNK_FLUID_DATA),
                "full-inventory scan with single blank RFID chip did not write in place");
        GameTestLog.pass(helper, "item_fluid_scanner_depleted_chunk_rfid_and_full_inv", "");
    }

    /**
     * Using an Ammonium Nitrate Bucket underwater returns an empty bucket in survival, and using it
     * on Oak, Birch, Mangrove, and 2x2 Spruce saplings grows a single intact tree favoring vanilla
     * large variants with no sapling left underneath the trunk.
     */
    private static void ammoniumNitrateUnderwaterAndSaplings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Underwater survival bucket return
        BlockPos floorPos = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos waterPos = floorPos.above();
        level.setBlock(floorPos, Blocks.SAND.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(waterPos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
        Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bucket = new ItemStack(VEFluids.AMMONIUM_NITRATE_SOLUTION_BUCKET_REG.get());
        survival.setItemInHand(InteractionHand.MAIN_HAND, bucket);
        bucket.useOn(new UseOnContext(survival, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floorPos), Direction.UP, floorPos, false)));
        helper.assertValueEqual(survival.getInventory().countItem(Items.BUCKET), 1,
                "empty buckets returned after underwater Ammonium Nitrate use");

        // Grow Oak, Birch, Mangrove, and 2x2 Spruce high above the structure and clean up afterward.
        BlockPos pad = helper.absolutePos(new BlockPos(0, 120, 0));
        try {
            // 1x1 Oak -> Fancy Oak (logs at base, no sapling left, tall or branched oak)
            prepareDirtPad(level, pad, 3);
            level.setBlock(pad.above(), Blocks.OAK_SAPLING.defaultBlockState(), Block.UPDATE_ALL);
            useAmmoniumBucket(level, pad.above());
            helper.assertTrue(level.getBlockState(pad.above()).is(Blocks.OAK_LOG),
                    "Oak Sapling base after Ammonium Nitrate was " + level.getBlockState(pad.above()));
            clearRegion(level, pad.offset(-8, 0, -8), pad.offset(8, 28, 8));

            // 1x1 Birch -> Super Birch (height 5..13 vs normal Birch max 7); 5 trials prove Super Birch
            // is selected deterministically while checking every base log stays intact.
            int tallestBirch = 0;
            for (int trial = 0; trial < 5; trial++) {
                prepareDirtPad(level, pad, 3);
                level.setBlock(pad.above(), Blocks.BIRCH_SAPLING.defaultBlockState(), Block.UPDATE_ALL);
                useAmmoniumBucket(level, pad.above());
                helper.assertTrue(level.getBlockState(pad.above()).is(Blocks.BIRCH_LOG),
                        "Birch Sapling base after Ammonium Nitrate was " + level.getBlockState(pad.above()));
                int birchHeight = 0;
                while (birchHeight < 20 && level.getBlockState(pad.above(1 + birchHeight)).is(Blocks.BIRCH_LOG)) {
                    birchHeight++;
                }
                tallestBirch = Math.max(tallestBirch, birchHeight);
                clearRegion(level, pad.offset(-8, 0, -8), pad.offset(8, 28, 8));
            }
            helper.assertTrue(tallestBirch >= 8, "none of 5 Super Birch trials exceeded normal Birch max height 7 (max was " + tallestBirch + ")");

            // 1x1 Mangrove Propagule -> Mangrove tree (roots/log placed, propagule gone).
            // Radius 8 matches TALL_MANGROVE's maxRootWidth so roots never step off the floating pad.
            prepareDirtPad(level, pad, 8);
            level.setBlock(pad.above(), Blocks.MANGROVE_PROPAGULE.defaultBlockState(), Block.UPDATE_ALL);
            useAmmoniumBucket(level, pad.above());
            helper.assertFalse(level.getBlockState(pad.above()).is(Blocks.MANGROVE_PROPAGULE),
                    "Mangrove Propagule did not grow");
            boolean foundMangroveLog = false;
            for (BlockPos check : BlockPos.betweenClosed(pad.offset(-4, 1, -4), pad.offset(4, 18, 4))) {
                if (level.getBlockState(check).is(Blocks.MANGROVE_LOG)) {
                    foundMangroveLog = true;
                    break;
                }
            }
            helper.assertTrue(foundMangroveLog, "Mangrove Propagule grew no Mangrove Logs");
            clearRegion(level, pad.offset(-10, -2, -10), pad.offset(10, 28, 10));

            // 2x2 Spruce -> Mega Spruce with all 4 base logs intact
            prepareDirtPad(level, pad, 4);
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    level.setBlock(pad.offset(dx, 1, dz), Blocks.SPRUCE_SAPLING.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
            useAmmoniumBucket(level, pad.above());
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    BlockPos basePos = pad.offset(dx, 1, dz);
                    helper.assertTrue(level.getBlockState(basePos).is(BlockTags.LOGS),
                            "2x2 Spruce base at " + dx + "," + dz + " was " + level.getBlockState(basePos));
                }
            }
        } finally {
            clearRegion(level, pad.offset(-10, -2, -10), pad.offset(10, 35, 10));
        }
        GameTestLog.pass(helper, "item_ammonium_nitrate_underwater_and_saplings", "");
    }

    /**
     * All 5 Solarium tools survive {@code hurtAndBreak} at 1 remaining durability while their
     * protective sheath has hits left, Creative holders do not drain the sheath, and appending
     * tooltips never mutates item data components.
     */
    private static void solariumOneDurabilityAllToolsAndTooltip(GameTestHelper helper) {
        Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getAbilities().instabuild = true;
        List<Item> solariumTools = List.of(
                VETools.SOLARIUM_PICKAXE.get(),
                VETools.SOLARIUM_AXE.get(),
                VETools.SOLARIUM_SHOVEL.get(),
                VETools.SOLARIUM_HOE.get(),
                VETools.SOLARIUM_SWORD.get());
        for (Item tool : solariumTools) {
            ItemStack stack = new ItemStack(tool);
            int maxDamage = stack.getMaxDamage();
            stack.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 0);
            stack.setDamageValue(maxDamage - 1);
            stack.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 1);

            stack.hurtAndBreak(1, survival, EquipmentSlot.MAINHAND);
            helper.assertFalse(stack.isEmpty(), tool + " shattered at 1 durability despite active sheath");
            helper.assertValueEqual(stack.getDamageValue(), maxDamage - 1, tool + " damage after sheath absorbed hit");
            helper.assertValueEqual(stack.get(VEDataComponents.SOLARIUM_DURABILITY_BONUS), 0, tool + " sheath left");

            // Creative mode must not drain the protective sheath.
            ItemStack creativeStack = new ItemStack(tool);
            creativeStack.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 5);
            creativeStack.hurtAndBreak(1, creative, EquipmentSlot.MAINHAND);
            helper.assertValueEqual(creativeStack.get(VEDataComponents.SOLARIUM_DURABILITY_BONUS), 5,
                    tool + " sheath drained in Creative mode");
        }

        ItemStack freshPickaxe = new ItemStack(VETools.SOLARIUM_PICKAXE.get());
        helper.assertFalse(freshPickaxe.has(VEDataComponents.SOLARIUM_DURABILITY_BONUS), "fresh Solarium tool started with component");
        List<Component> tooltip = new ArrayList<>();
        freshPickaxe.getItem().appendHoverText(freshPickaxe, Item.TooltipContext.EMPTY, TooltipDisplay.DEFAULT, tooltip::add, TooltipFlag.NORMAL);
        helper.assertFalse(freshPickaxe.has(VEDataComponents.SOLARIUM_DURABILITY_BONUS), "tooltip mutated Solarium item components");
        String expectedHits = String.valueOf(Config.SOLARIUM_PROTECTIVE_SHEATH_HITS.get());
        helper.assertTrue(tooltip.stream().anyMatch(line -> line.getString().contains(expectedHits)),
                "Solarium tooltip did not display default sheath hits: " + tooltip);
        GameTestLog.pass(helper, "item_solarium_one_durability_all_tools_and_tooltip", "");
    }

    /**
     * {@code Multitool.refuel} neither drains legacy non-combustible fluid nor carries forward
     * legacy negative energy debt when refueling with Diesel.
     */
    private static void multitoolRefuelGuards(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Legacy non-combustible Water forced into the tank component must not be drained on mineBlock.
        ItemStack waterTool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        waterTool.set(VEDataComponents.SIMPLE_FLUID_DATA_TYPE, SimpleFluidContent.copyOf(new FluidStack(Fluids.WATER, 500)));
        waterTool.mineBlock(helper.getLevel(), Blocks.STONE.defaultBlockState(), helper.absolutePos(BlockPos.ZERO), player);
        helper.assertValueEqual(VEItemCapabilities.getFluidHandler(waterTool).getAmountAsInt(0), 500,
                "legacy Water drained by Multitool.refuel");

        // Legacy negative energy debt must clamp to 0 before adding Diesel usages.
        ItemStack debtTool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        debtTool.set(VEDataComponents.MULTI_TOOL_ENERGY, -20);
        try (Transaction transaction = Transaction.openRoot()) {
            VEItemCapabilities.getFluidHandler(debtTool).insert(FluidResource.of(VEFluids.DIESEL_REG.get()), 50, transaction);
            transaction.commit();
        }
        debtTool.mineBlock(helper.getLevel(), Blocks.STONE.defaultBlockState(), helper.absolutePos(BlockPos.ZERO), player);

        ItemStack cleanTool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        try (Transaction transaction = Transaction.openRoot()) {
            VEItemCapabilities.getFluidHandler(cleanTool).insert(FluidResource.of(VEFluids.DIESEL_REG.get()), 50, transaction);
            transaction.commit();
        }
        cleanTool.mineBlock(helper.getLevel(), Blocks.STONE.defaultBlockState(), helper.absolutePos(BlockPos.ZERO), player);

        helper.assertValueEqual(debtTool.getOrDefault(VEDataComponents.MULTI_TOOL_ENERGY, 0),
                cleanTool.getOrDefault(VEDataComponents.MULTI_TOOL_ENERGY, 0),
                "Multitool energy after refueling from legacy negative debt");
        GameTestLog.pass(helper, "item_multitool_refuel_guards", "");
    }

    private static void useAmmoniumBucket(ServerLevel level, BlockPos targetPos) {
        ItemStack bucket = new ItemStack(VEFluids.AMMONIUM_NITRATE_SOLUTION_BUCKET_REG.get());
        bucket.useOn(new UseOnContext(level, null, InteractionHand.MAIN_HAND, bucket,
                new BlockHitResult(Vec3.atCenterOf(targetPos), Direction.UP, targetPos, false)));
    }

    private static void prepareDirtPad(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setBlock(center.offset(dx, 0, dz), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void clearRegion(ServerLevel level, BlockPos from, BlockPos to) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * Cows killed by fall damage, with no attacker, drop their loot without crashing. Each rolls animal
     * fat half the time, so at least one of 20 drops some.
     */
    private static void animalFatFromFallDeaths(GameTestHelper helper) {
        for (int index = 0; index < COWS; index++) {
            Cow cow = helper.spawn(EntityTypes.COW, new BlockPos(2, 2, 2));
            cow.hurt(helper.getLevel().damageSources().fall(), Float.MAX_VALUE);
        }
        helper.runAfterDelay(1, () -> {
            helper.assertItemEntityPresent(VEItems.ANIMAL_FAT.get());
            GameTestLog.pass(helper, "item_animal_fat_from_fall_deaths", "");
        });
    }

    /**
     * Covers audit follow-up item fixes: AmmoniumNitrateBucket offhand crop return, UNBREAKABLE
     * Solarium sheath preservation, and BitItem custom component preservation on Tooling Station
     * unmount.
     */
    private static void auditFollowUpFixes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // 1. AmmoniumNitrateBucket used from offhand on Wheat returns empty bucket to offhand.
        BlockPos farmlandPos = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos cropPos = farmlandPos.above();
        level.setBlock(farmlandPos, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(cropPos, Blocks.WHEAT.defaultBlockState(), Block.UPDATE_ALL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack bucket = new ItemStack(VEFluids.AMMONIUM_NITRATE_SOLUTION_BUCKET_REG.get());
        player.setItemInHand(InteractionHand.OFF_HAND, bucket);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(cropPos), Direction.UP, cropPos, false);
        bucket.useOn(new UseOnContext(player, InteractionHand.OFF_HAND, hit));
        helper.assertTrue(player.getOffhandItem().is(Items.BUCKET),
                "AmmoniumNitrateBucket used from offhand did not return empty bucket to offhand: " + player.getOffhandItem());

        // 2. UNBREAKABLE Solarium Pickaxe does not drain sheath hits on hurtAndBreak, and Unbreaking III protects sheath hits.
        ItemStack pickaxe = new ItemStack(VETools.SOLARIUM_PICKAXE.get());
        pickaxe.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        pickaxe.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 5);
        pickaxe.hurtAndBreak(1, level, null, item -> {});
        helper.assertValueEqual(pickaxe.get(VEDataComponents.SOLARIUM_DURABILITY_BONUS), 5,
                "UNBREAKABLE Solarium Pickaxe drained sheath hits");

        ItemStack unbreakingPickaxe = new ItemStack(VETools.SOLARIUM_PICKAXE.get());
        Holder<Enchantment> unbreaking = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING);
        unbreakingPickaxe.enchant(unbreaking, 3);
        unbreakingPickaxe.set(VEDataComponents.SOLARIUM_DURABILITY_BONUS, 100);
        for (int hitIdx = 0; hitIdx < 100; hitIdx++) {
            unbreakingPickaxe.hurtAndBreak(1, level, null, item -> {});
        }
        int remainingSheath = unbreakingPickaxe.get(VEDataComponents.SOLARIUM_DURABILITY_BONUS);
        helper.assertTrue(remainingSheath > 40,
                "Unbreaking III did not protect Solarium sheath hits (remaining=" + remainingSheath + ")");

        // 3. ToolingStationSlotWithIOListening preserves custom names on unmounted BitItems.
        VETileEntity station = MachineKit.place(helper, new BlockPos(2, 1, 2), VEBlocks.TOOLING_STATION.block().get());
        ItemStack renamedBit = new ItemStack(VEMultitoolItems.SOLARIUM_DRILL_BIT.get());
        renamedBit.set(DataComponents.CUSTOM_NAME, Component.literal("Lucky Drill"));
        ItemStack multitool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        station.getInventory().setStack(2, multitool);
        station.getInventory().setStack(3, renamedBit);
        ToolingStationSlotWithIOListening listener = new ToolingStationSlotWithIOListening();
        listener.beforeClick(station.getInventory(), 2, false);
        List<ItemStack> savedBits = station.getInventory().getStack(2)
                .getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.of());
        helper.assertValueEqual(savedBits.size(), 1, "unmounted Multitool bit count");
        helper.assertValueEqual(savedBits.getFirst().get(DataComponents.CUSTOM_NAME), Component.literal("Lucky Drill"),
                "BitItem custom name was stripped on Tooling Station unmount");

        GameTestLog.pass(helper, "item_audit_follow_up_fixes", "");
    }

    /**
     * Every repairable mod item has at least one repair item, each material's pickaxe repairs with its
     * material, and an Aluminum Pickaxe refuses a Titanium Ingot.
     */
    private static void toolsRepairWithTheirMaterial(GameTestHelper helper) {
        for (DeferredHolder<Item, ? extends Item> entry : VEItems.VE_ITEM_REGISTRY.getEntries()) {
            Repairable repairable = new ItemStack(entry.get()).get(DataComponents.REPAIRABLE);
            if (repairable == null) {
                continue;
            }
            helper.assertTrue(repairable.items().size() > 0, entry.getId() + " has no repair items");
        }

        Map<Item, Item> repairItems = Map.of(
                VETools.CARBON_PICKAXE.get(), VEItems.CARBON_BRICK.get(),
                VETools.ALUMINUM_PICKAXE.get(), VEItems.ALUMINUM_INGOT.get(),
                VETools.TITANIUM_PICKAXE.get(), VEItems.TITANIUM_INGOT.get(),
                VETools.TUNGSTEN_PICKAXE.get(), VEItems.TUNGSTEN_INGOT.get(),
                VETools.TUNGSTEN_STEEL_PICKAXE.get(), VEItems.TUNGSTEN_STEEL_INGOT.get(),
                VETools.NIGHALITE_PICKAXE.get(), VEItems.NIGHALITE_INGOT.get(),
                VETools.EIGHZO_PICKAXE.get(), VEItems.EIGHZO_INGOT.get(),
                VETools.SOLARIUM_PICKAXE.get(), VEItems.SOLARIUM_INGOT.get());
        repairItems.forEach((pickaxe, material) -> helper.assertTrue(
                new ItemStack(pickaxe).isValidRepairItem(new ItemStack(material)), pickaxe + " does not repair with " + material));
        helper.assertFalse(new ItemStack(VETools.ALUMINUM_PICKAXE.get()).isValidRepairItem(new ItemStack(VEItems.TITANIUM_INGOT.get())),
                "an Aluminum Pickaxe repairs with a Titanium Ingot");
        GameTestLog.pass(helper, "item_tools_repair_with_their_material", "");
    }
}
