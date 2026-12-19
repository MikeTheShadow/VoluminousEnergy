package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.blocks.blocks.VEBlocks;
import com.veteam.voluminousenergy.blocks.containers.VEContainer;
import com.veteam.voluminousenergy.blocks.containers.VEContainerFactory;
import com.veteam.voluminousenergy.blocks.containers.VEContainers;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntities;
import com.veteam.voluminousenergy.blocks.tiles.VETileEntity;
import com.veteam.voluminousenergy.blocks.tiles.inventory.VEItemStackHandler;
import com.veteam.voluminousenergy.items.VEItems;
import com.veteam.voluminousenergy.items.tools.multitool.VEMultitoolItems;
import com.veteam.voluminousenergy.recipe.CrusherRecipe;
import com.veteam.voluminousenergy.recipe.VERecipe;
import com.veteam.voluminousenergy.tools.networking.packets.BatteryBoxSendOutPowerPacket;
import com.veteam.voluminousenergy.tools.networking.packets.BatteryBoxSendOutPowerPacket.BatteryBoxSendOutPowerPayload;
import com.veteam.voluminousenergy.tools.networking.packets.DirectionButtonPacket;
import com.veteam.voluminousenergy.tools.networking.packets.DirectionButtonPacket.DirectionButtonPayload;
import com.veteam.voluminousenergy.tools.networking.packets.TankDirectionPacket;
import com.veteam.voluminousenergy.tools.networking.packets.TankDirectionPacket.TankDirectionPayload;
import com.veteam.voluminousenergy.util.VEDataComponents;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.payload.AdvancedOpenScreenPayload;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * Machine menus on the server, with a mock player (test plan T2.19 to T2.22): shift-click and
 * upgrade slot rules, Tooling Station Multitool swaps (spec items/multitool), and machine packets
 * (spec machines/gui-and-networking).
 */
public class MenuTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final int TOP_LEFT_PLAYER_SLOT = 9;
    private static final int LASER_UPGRADE_SLOT = 3;
    private static final int MULTITOOL_SLOT = 2;
    private static final int FIRST_BIT_SLOT = 3;
    private static final int LAST_BIT_SLOT = 6;

    private MenuTests() {
    }

    static void register(List<GameTestDefinition> tests) {
        tests.add(GameTestDefinition.large("menu_slots_match_machines", 20, MenuTests::slotsMatchMachines));
        tests.add(GameTestDefinition.of("menu_quick_move", 40, MenuTests::quickMove));
        tests.add(GameTestDefinition.of("menu_slot_write_back", 20, MenuTests::slotWriteBack));
        tests.add(GameTestDefinition.of("menu_tooling_station_listener", 20, MenuTests::toolingStationListener));
        tests.add(GameTestDefinition.of("menu_experience_listener", 20, MenuTests::experienceListener));
        tests.add(GameTestDefinition.of("menu_shift_click_top_left_player_slot", 20, MenuTests::shiftClickTopLeftPlayerSlot));
        tests.add(GameTestDefinition.of("menu_shift_click_upgrade_without_upgrade_slot", 20, MenuTests::shiftClickUpgradeWithoutUpgradeSlot));
        tests.add(GameTestDefinition.of("menu_shift_click_upgrade_into_upgrade_slot", 20, MenuTests::shiftClickUpgradeIntoUpgradeSlot));
        tests.add(GameTestDefinition.of("menu_saved_consumption_and_upgrade_slot_ignored", 20, MenuTests::savedConsumptionAndUpgradeSlotIgnored));
        tests.add(GameTestDefinition.of("menu_dimensional_laser_upgrade_slot_refuses_other_items", 20, MenuTests::dimensionalLaserUpgradeSlotRefusesOtherItems));
        tests.add(GameTestDefinition.of("menu_tooling_station_cursor_swap", 20, MenuTests::toolingStationCursorSwap));
        tests.add(GameTestDefinition.of("menu_tooling_station_hotbar_swap", 20, MenuTests::toolingStationHotbarSwap));
        tests.add(GameTestDefinition.of("menu_tooling_station_pickup", 20, MenuTests::toolingStationPickup));
        tests.add(GameTestDefinition.of("menu_tooling_station_shift_click", 20, MenuTests::toolingStationShiftClick));
        tests.add(GameTestDefinition.of("menu_tooling_station_shift_click_full_inventory", 20, MenuTests::toolingStationShiftClickFullInventory));
        tests.add(GameTestDefinition.of("menu_battery_box_packet_ignored_by_tank", 20, MenuTests::batteryBoxPacketIgnoredByTank));
        tests.add(GameTestDefinition.of("menu_direction_packets_ignore_invalid_directions", 20, MenuTests::directionPacketsIgnoreInvalidDirections));
        tests.add(GameTestDefinition.of("menu_power_screen_overflow_and_zero_max", 20, MenuTests::powerScreenOverflowAndZeroMax));
        tests.add(GameTestDefinition.of("menu_tank_direction_ignores_ignore_direction_tank", 20, MenuTests::tankDirectionIgnoresIgnoreDirectionTank));
        tests.add(GameTestDefinition.of("menu_direction_packet_null_container", 20, MenuTests::directionPacketNullContainer));
        tests.add(GameTestDefinition.large("menu_opens_for_used_block", 20, MenuTests::opensForUsedBlock));
    }

    private static AbstractContainerMenu open(VETileEntity tile, ServerPlayer player) {
        return tile.createMenu(1, player.getInventory(), player);
    }

    /**
     * T2.19: every machine menu has one slot per inventory slot, each backed by the machine's own
     * inventory at its index, followed by the player's 36 slots.
     */
    private static void slotsMatchMachines(GameTestHelper helper) {
        ServerPlayer player = MachineKit.mockPlayer(helper);
        List<Block> machines = MachineKit.machineBlocks();
        int checked = 0;
        for (int index = 0; index < machines.size(); index++) {
            BlockPos pos = new BlockPos(1 + index % 7, 1, 1 + index / 7 % 7);
            VETileEntity tile = MachineKit.place(helper, pos, machines.get(index));
            String name = MachineKit.name(machines.get(index));
            AbstractContainerMenu menu = open(tile, player);
            if (menu == null || tile.getInventory() == null) {
                continue;
            }
            int size = tile.getInventory().size();
            helper.assertValueEqual(menu.slots.size(), size + 36, name + " menu slot count");
            BitSet indices = new BitSet();
            for (int slot = 0; slot < size; slot++) {
                Slot menuSlot = menu.getSlot(slot);
                helper.assertTrue(menuSlot instanceof VEContainerFactory.VESlot veSlot && veSlot.getResourceHandler() == tile.getInventory(),
                        name + " menu slot " + slot + " is not backed by the machine");
                indices.set(menuSlot.getSlotIndex());
            }
            helper.assertValueEqual(indices.cardinality(), size, name + " distinct inventory indices");
            ++checked;
        }
        GameTestLog.pass(helper, "menu_slots_match_machines", checked + " menus");
    }

    /**
     * T2.20: shift-clicking moves ore from the player into a Crusher's input, and a result from its
     * output back to the player.
     */
    private static void quickMove(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        ServerPlayer player = MachineKit.mockPlayer(helper);
        helper.runAfterDelay(2, () -> {
            AbstractContainerMenu menu = open(crusher, player);
            int machineSlots = crusher.getInventory().size();
            player.getInventory().setItem(10, new ItemStack(Items.IRON_ORE, 5));
            menu.quickMoveStack(player, machineSlots + 1);
            helper.assertValueEqual(crusher.getInventory().getStack(0).getCount(), 5, "iron ore moved into the crusher");
            helper.assertTrue(player.getInventory().getItem(10).isEmpty(), "iron ore left in the player inventory");

            crusher.getInventory().setStack(1, new ItemStack(Items.GRAVEL, 7));
            menu.quickMoveStack(player, 1);
            helper.assertTrue(crusher.getInventory().getStack(1).isEmpty(), "gravel left in the crusher output");
            helper.assertValueEqual(player.getInventory().countItem(Items.GRAVEL), 7, "gravel in the player inventory");
            GameTestLog.pass(helper, "menu_quick_move", "");
        });
    }

    /**
     * T2.21: a stack set through a menu slot lands in the machine.
     */
    private static void slotWriteBack(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        AbstractContainerMenu menu = open(crusher, MachineKit.mockPlayer(helper));
        menu.getSlot(0).set(new ItemStack(Items.IRON_ORE, 3));
        helper.assertValueEqual(crusher.getInventory().getStack(0).getCount(), 3, "iron ore in the crusher after a slot write");
        ItemStack shown = menu.getSlot(0).getItem();
        shown.shrink(1);
        menu.getSlot(0).setChanged();
        helper.assertValueEqual(crusher.getInventory().getStack(0).getCount(), 2, "iron ore after editing the slot's stack and marking it changed");
        GameTestLog.pass(helper, "menu_slot_write_back", "");
    }

    /**
     * T2.22: putting a multitool into the Tooling Station lays out its bits, and taking it out packs
     * them back into the tool.
     */
    private static void toolingStationListener(GameTestHelper helper) {
        VETileEntity station = MachineKit.place(helper, MACHINE, VEBlocks.TOOLING_STATION.block().get());
        ServerPlayer player = MachineKit.mockPlayer(helper);
        AbstractContainerMenu menu = open(station, player);
        menu.setCarried(multitoolWith(VEMultitoolItems.IRON_DRILL_BIT.get()));

        menu.clicked(MULTITOOL_SLOT, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(station.getInventory().getStack(FIRST_BIT_SLOT).is(VEMultitoolItems.IRON_DRILL_BIT.get()), "the drill bit was not laid out in the station");

        menu.clicked(MULTITOOL_SLOT, 0, ContainerInput.PICKUP, player);
        for (int slot = FIRST_BIT_SLOT; slot <= LAST_BIT_SLOT; slot++) {
            helper.assertTrue(station.getInventory().getStack(slot).isEmpty(), "bit slot " + slot + " not emptied when the multitool was taken");
        }
        List<ItemStack> bits = menu.getCarried().getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.of());
        helper.assertValueEqual(bits.size(), 1, "bits packed into the taken multitool");
        GameTestLog.pass(helper, "menu_tooling_station_listener", "");
    }

    /**
     * T2.22: taking a result from a Crusher output awards the recipes the Crusher used.
     */
    private static void experienceListener(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        ServerPlayer player = MachineKit.mockPlayer(helper);
        VERecipe recipe = VERecipe.getCachedRecipes(CrusherRecipe.RECIPE_TYPE).getFirst();
        crusher.recordRecipeUsed(recipe);
        crusher.getInventory().setStack(1, recipe.getResult(0).copy());

        Slot output = open(crusher, player).getSlot(1);
        ItemStack taken = output.remove(64);
        output.onTake(player, taken);
        helper.assertTrue(crusher.getRecipesUsed().isEmpty(), "used recipes not awarded when the result was taken");
        GameTestLog.pass(helper, "menu_experience_listener", "");
    }

    /**
     * Shift-clicking the only item in the top-left main inventory slot of an otherwise full inventory
     * in an Aluminum Tank leaves one item, not two.
     */
    private static void shiftClickTopLeftPlayerSlot(GameTestHelper helper) {
        Player player = MachineKit.mockPlayer(helper);
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        inventory.setItem(TOP_LEFT_PLAYER_SLOT, new ItemStack(Items.DIAMOND));
        VEContainer menu = open(helper, VEBlocks.ALUMINUM_TANK.block().get(), VEContainers.ALUMINUM_TANK_FACTORY, player);

        menu.quickMoveStack(player, menuIndexOfMainInventorySlot(menu, TOP_LEFT_PLAYER_SLOT));
        helper.assertValueEqual(count(player, menu.getTileEntity(), Items.DIAMOND), 1, "diamonds in the player and tank inventories");
        GameTestLog.pass(helper, "menu_shift_click_top_left_player_slot", "");
    }

    /**
     * Shift-clicking a Quartz Multiplier in a Battery Box, which has no upgrade slot, leaves it in the
     * player inventory.
     */
    private static void shiftClickUpgradeWithoutUpgradeSlot(GameTestHelper helper) {
        Player player = MachineKit.mockPlayer(helper);
        Item quartz = VEItems.QUARTZ_MULTIPLIER.get();
        player.getInventory().setItem(TOP_LEFT_PLAYER_SLOT, new ItemStack(quartz));
        VEContainer menu = open(helper, VEBlocks.BATTERY_BOX.block().get(), VEContainers.BATTERY_BOX_FACTORY, player);

        menu.quickMoveStack(player, menuIndexOfMainInventorySlot(menu, TOP_LEFT_PLAYER_SLOT));
        helper.assertValueEqual(player.getInventory().countItem(quartz), 1, "quartz multipliers in the player inventory");
        GameTestLog.pass(helper, "menu_shift_click_upgrade_without_upgrade_slot", "");
    }

    /**
     * A placed Crusher exposes its upgrade slot before any menu opens, factory instances do not share
     * energy storage state, and shift-clicking a Quartz Multiplier moves it into the upgrade slot.
     */
    private static void shiftClickUpgradeIntoUpgradeSlot(GameTestHelper helper) {
        int upgradeSlot = VEContainers.CRUSHER_FACTORY.upgradeSlotId();
        BlockPos absPos = helper.absolutePos(MACHINE);
        VETileEntity createdFirst = VETileEntities.CRUSHER_FACTORY.create(absPos, VEBlocks.CRUSHER.block().get().defaultBlockState());
        helper.assertValueEqual(createdFirst.getEnergy().getUpgradeSlotId(), upgradeSlot, "fresh factory Crusher upgrade slot");
        createdFirst.getEnergy().setUpgradeSlotId(-1);
        VETileEntity createdSecond = VETileEntities.CRUSHER_FACTORY.create(absPos, VEBlocks.CRUSHER.block().get().defaultBlockState());
        helper.assertValueEqual(createdSecond.getEnergy().getUpgradeSlotId(), upgradeSlot, "second factory Crusher upgrade slot after mutating first");

        Player player = MachineKit.mockPlayer(helper);
        Item quartz = VEItems.QUARTZ_MULTIPLIER.get();
        player.getInventory().setItem(TOP_LEFT_PLAYER_SLOT, new ItemStack(quartz));
        VEContainer menu = open(helper, VEBlocks.CRUSHER.block().get(), VEContainers.CRUSHER_FACTORY, player);

        helper.assertValueEqual(menu.getTileEntity().getEnergy().getUpgradeSlotId(), upgradeSlot, "the Crusher's upgrade slot");
        helper.assertValueEqual(menu.getUpgradeSlotId(), upgradeSlot, "the menu's upgrade slot");
        menu.quickMoveStack(player, menuIndexOfMainInventorySlot(menu, TOP_LEFT_PLAYER_SLOT));
        helper.assertTrue(menu.getTileEntity().getInventory().getStack(upgradeSlot).is(quartz), "the Quartz Multiplier is not in the upgrade slot");
        GameTestLog.pass(helper, "menu_shift_click_upgrade_into_upgrade_slot", "");
    }

    /**
     * Loading a Crusher whose save holds a stale consumption and a -1 upgrade slot keeps the values
     * its factory set.
     */
    private static void savedConsumptionAndUpgradeSlotIgnored(GameTestHelper helper) {
        VETileEntity crusher = MachineKit.place(helper, MACHINE, VEBlocks.CRUSHER.block().get());
        int consumption = crusher.getEnergy().getConsumption();
        CompoundTag saved = crusher.saveWithoutMetadata(helper.getLevel().registryAccess());
        CompoundTag energyTag = saved.getCompoundOrEmpty("energy");
        helper.assertFalse(energyTag.isEmpty(), "saved Crusher had no nested energy compound");
        energyTag.putInt("energy_consumption", consumption + 1000);
        energyTag.putInt("upgrade_slot", -1);
        saved.put("energy", energyTag);

        crusher.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        helper.assertValueEqual(crusher.getEnergy().getConsumption(), consumption, "consumption after load");
        helper.assertValueEqual(crusher.getEnergy().getUpgradeSlotId(), VEContainers.CRUSHER_FACTORY.upgradeSlotId(), "upgrade slot after load");
        GameTestLog.pass(helper, "menu_saved_consumption_and_upgrade_slot_ignored", "");
    }

    /**
     * The Dimensional Laser's upgrade slot refuses cobblestone and accepts a Quartz Multiplier.
     */
    private static void dimensionalLaserUpgradeSlotRefusesOtherItems(GameTestHelper helper) {
        VETileEntity laser = MachineKit.place(helper, MACHINE, VEBlocks.DIMENSIONAL_LASER.block().get());
        helper.assertFalse(laser.getInventory().isValid(LASER_UPGRADE_SLOT, ItemResource.of(Items.COBBLESTONE)), "the upgrade slot accepts cobblestone");
        helper.assertTrue(laser.getInventory().isValid(LASER_UPGRADE_SLOT, ItemResource.of(VEItems.QUARTZ_MULTIPLIER.get())), "the upgrade slot refuses a Quartz Multiplier");
        GameTestLog.pass(helper, "menu_dimensional_laser_upgrade_slot_refuses_other_items", "");
    }

    /**
     * Clicking Tooling Station slot 2, which holds Multitool A with a Solarium Drill Bit, with an empty
     * Multitool B on the cursor leaves the bit on A and no bits on B or in the bit slots.
     */
    private static void toolingStationCursorSwap(GameTestHelper helper) {
        Station station = stationWithMountedMultitool(helper);
        ItemStack incoming = named(multitoolWith(), "B");
        station.menu().setCarried(incoming);

        station.menu().clicked(MULTITOOL_SLOT, 0, ContainerInput.PICKUP, station.player());
        assertBits(helper, station.menu().getCarried(), "Multitool A", VEMultitoolItems.SOLARIUM_DRILL_BIT.get());
        ItemStack mounted = station.inventory().getStack(MULTITOOL_SLOT);
        helper.assertTrue(mounted.has(DataComponents.CUSTOM_NAME), "Multitool B is not in slot 2");
        assertBits(helper, mounted, "Multitool B");
        assertBitSlots(helper, station);
        GameTestLog.pass(helper, "menu_tooling_station_cursor_swap", "");
    }

    /**
     * Swapping Multitool A in slot 2 with Multitool B on the hotbar leaves A's bits on A and shows
     * B's bits in the bit slots.
     */
    private static void toolingStationHotbarSwap(GameTestHelper helper) {
        Station station = stationWithMountedMultitool(helper);
        station.player().getInventory().setItem(0, named(multitoolWith(VEMultitoolItems.IRON_TRIMMER_BIT.get()), "B"));

        station.menu().clicked(MULTITOOL_SLOT, 0, ContainerInput.SWAP, station.player());
        assertBits(helper, station.player().getInventory().getItem(0), "Multitool A", VEMultitoolItems.SOLARIUM_DRILL_BIT.get());
        assertBits(helper, station.inventory().getStack(MULTITOOL_SLOT), "Multitool B");
        assertBitSlots(helper, station, VEMultitoolItems.IRON_TRIMMER_BIT.get());
        GameTestLog.pass(helper, "menu_tooling_station_hotbar_swap", "");
    }

    /**
     * Picking Multitool A up out of slot 2 with an empty cursor keeps its bit on it.
     */
    private static void toolingStationPickup(GameTestHelper helper) {
        Station station = stationWithMountedMultitool(helper);

        station.menu().clicked(MULTITOOL_SLOT, 0, ContainerInput.PICKUP, station.player());
        assertBits(helper, station.menu().getCarried(), "Multitool A", VEMultitoolItems.SOLARIUM_DRILL_BIT.get());
        assertBitSlots(helper, station);
        GameTestLog.pass(helper, "menu_tooling_station_pickup", "");
    }

    /**
     * Shift-clicking Multitool A out of slot 2 moves it to the player inventory with its bit.
     */
    private static void toolingStationShiftClick(GameTestHelper helper) {
        Station station = stationWithMountedMultitool(helper);

        station.menu().clicked(MULTITOOL_SLOT, 0, ContainerInput.QUICK_MOVE, station.player());
        Inventory inventory = station.player().getInventory();
        int slot = findMultitool(inventory);
        helper.assertTrue(slot >= 0, "Multitool A is not in the player inventory");
        assertBits(helper, inventory.getItem(slot), "Multitool A", VEMultitoolItems.SOLARIUM_DRILL_BIT.get());
        assertBitSlots(helper, station);
        GameTestLog.pass(helper, "menu_tooling_station_shift_click", "");
    }

    /**
     * Shift-clicking Multitool A with a full player inventory leaves it in slot 2 with its bit still in
     * the bit slots.
     */
    private static void toolingStationShiftClickFullInventory(GameTestHelper helper) {
        Station station = stationWithMountedMultitool(helper);
        Inventory inventory = station.player().getInventory();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
        }

        station.menu().clicked(MULTITOOL_SLOT, 0, ContainerInput.QUICK_MOVE, station.player());
        ItemStack mounted = station.inventory().getStack(MULTITOOL_SLOT);
        helper.assertTrue(mounted.is(VEMultitoolItems.MULTI_TOOL.get()), "Multitool A left slot 2");
        assertBits(helper, mounted, "Multitool A");
        assertBitSlots(helper, station, VEMultitoolItems.SOLARIUM_DRILL_BIT.get());
        GameTestLog.pass(helper, "menu_tooling_station_shift_click_full_inventory", "");
    }

    /**
     * A Battery Box send-out-power packet sent while an Aluminum Tank's menu is open leaves the tank
     * alone, and the tank keeps ticking.
     */
    private static void batteryBoxPacketIgnoredByTank(GameTestHelper helper) {
        Player player = MachineKit.mockPlayer(helper);
        VEContainer menu = open(helper, VEBlocks.ALUMINUM_TANK.block().get(), VEContainers.ALUMINUM_TANK_FACTORY, player);
        MachineKit.place(helper, MACHINE.east(), VEBlocks.CRUSHER.block().get());

        BatteryBoxSendOutPowerPacket.handlePacket(new BatteryBoxSendOutPowerPayload(true), menu);
        helper.assertFalse(menu.getTileEntity().sendsOutPower(), "the tank sends out power");
        helper.runAfterDelay(2, () -> GameTestLog.pass(helper, "menu_battery_box_packet_ignored_by_tank", ""));
    }

    /**
     * Slot and tank direction packets naming a direction outside 0 to 5 change nothing and leave the
     * slot on its face.
     */
    private static void directionPacketsIgnoreInvalidDirections(GameTestHelper helper) {
        Player player = MachineKit.mockPlayer(helper);
        VEContainer menu = open(helper, VEBlocks.DISTILLATION_UNIT.block().get(), VEContainers.DISTILLATION_UNIT_FACTORY, player);
        VETileEntity unit = menu.getTileEntity();
        unit.getInventory().setStack(0, new ItemStack(Items.BUCKET));
        int facesExposingSlot = facesExposingSlotZero(unit);
        Direction slotDirection = unit.getSlotManagers().getFirst().getDirection();
        Direction tankDirection = unit.getRelationalTank(0).getSideDirection();

        DirectionButtonPacket.handlePacket(new DirectionButtonPayload(99, 0), menu);
        TankDirectionPacket.handlePacket(new TankDirectionPayload(-1, 0), menu);
        helper.assertValueEqual(unit.getSlotManagers().getFirst().getDirection(), slotDirection, "slot 0 direction");
        helper.assertValueEqual(unit.getRelationalTank(0).getSideDirection(), tankDirection, "tank 0 direction");
        helper.assertValueEqual(facesExposingSlotZero(unit), facesExposingSlot, "faces exposing slot 0");
        GameTestLog.pass(helper, "menu_direction_packets_ignore_invalid_directions", "");
    }

    /**
     * {@link VEContainer#powerScreen(int)} scales huge buffers without 32-bit overflow and returns 0
     * without dividing by zero when maximum energy is 0.
     */
    private static void powerScreenOverflowAndZeroMax(GameTestHelper helper) {
        Player player = MachineKit.mockPlayer(helper);
        VEContainer laserMenu = open(helper, VEBlocks.DIMENSIONAL_LASER.block().get(), VEContainers.DIMENSIONAL_LASER_FACTORY, player);
        VETileEntity laser = laserMenu.getTileEntity();
        laser.getEnergy().set(100_000_000);
        int scaled = laserMenu.powerScreen(50);
        helper.assertTrue(scaled >= 8 && scaled <= 10, "Dimensional Laser powerScreen(50) at 100M FE was " + scaled);

        VEContainer tankMenu = open(helper, VEBlocks.ALUMINUM_TANK.block().get(), VEContainers.ALUMINUM_TANK_FACTORY, player);
        helper.assertValueEqual(tankMenu.powerScreen(50), 0, "powerScreen(50) on a tank with null energy");

        setEnergyCapacity(laser.getEnergy(), 0);
        helper.assertValueEqual(laserMenu.powerScreen(50), 0, "powerScreen(50) when maxEnergy == 0");
        GameTestLog.pass(helper, "menu_power_screen_overflow_and_zero_max", "scaled=" + scaled);
    }

    private static void setEnergyCapacity(SimpleEnergyHandler storage, int capacity) {
        try {
            Field field = SimpleEnergyHandler.class.getDeclaredField("capacity");
            field.setAccessible(true);
            field.setInt(storage, capacity);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Sending {@link TankDirectionPacket} to an {@code ignoreDirection} tank (like an Aluminum Tank)
     * never duplicates the tank entry in {@code CapabilityMap}.
     */
    private static void tankDirectionIgnoresIgnoreDirectionTank(GameTestHelper helper) {
        Player player = MachineKit.mockPlayer(helper);
        VEContainer menu = open(helper, VEBlocks.ALUMINUM_TANK.block().get(), VEContainers.ALUMINUM_TANK_FACTORY, player);
        VETileEntity tank = menu.getTileEntity();
        for (int attempt = 0; attempt < 5; attempt++) {
            TankDirectionPacket.handlePacket(new TankDirectionPayload(Direction.UP.get3DDataValue(), 0), menu);
        }
        for (Direction side : Direction.values()) {
            int count = tank.getCapabilityMap().getFluidHandler(side, tank).size();
            helper.assertValueEqual(count, 1, "tank count on face " + side + " after TankDirectionPacket");
        }
        GameTestLog.pass(helper, "menu_tank_direction_ignores_ignore_direction_tank", "");
    }

    /**
     * Sending {@link DirectionButtonPacket} or {@link TankDirectionPacket} with a null container
     * completes cleanly without throwing {@link NullPointerException}.
     */
    private static void directionPacketNullContainer(GameTestHelper helper) {
        DirectionButtonPacket.handlePacket(new DirectionButtonPayload(Direction.UP.get3DDataValue(), 0), null);
        TankDirectionPacket.handlePacket(new TankDirectionPayload(Direction.UP.get3DDataValue(), 0), null);
        GameTestLog.pass(helper, "menu_direction_packet_null_container", "");
    }

    private static int facesExposingSlotZero(VETileEntity tile) {
        int faces = 0;
        for (Direction side : Direction.values()) {
            if (!tile.getCapabilityMap().getItemStackHandler(side, tile).getResource(0).isEmpty()) {
                faces++;
            }
        }
        return faces;
    }

    private record Station(VEContainer menu, Player player) {
        VEItemStackHandler inventory() {
            return menu.getTileEntity().getInventory();
        }
    }

    /**
     * A Tooling Station whose slot 2 holds Multitool A, placed there from the cursor, with its
     * Solarium Drill Bit moved into bit slot 3.
     */
    private static Station stationWithMountedMultitool(GameTestHelper helper) {
        Player player = MachineKit.mockPlayer(helper);
        VEContainer menu = open(helper, VEBlocks.TOOLING_STATION.block().get(), VEContainers.TOOLING_STATION_FACTORY, player);
        Station station = new Station(menu, player);
        menu.setCarried(multitoolWith(VEMultitoolItems.SOLARIUM_DRILL_BIT.get()));

        menu.clicked(MULTITOOL_SLOT, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty(), "Multitool A was not placed in slot 2");
        assertBits(helper, station.inventory().getStack(MULTITOOL_SLOT), "mounted Multitool A");
        assertBitSlots(helper, station, VEMultitoolItems.SOLARIUM_DRILL_BIT.get());
        return station;
    }

    private static ItemStack multitoolWith(Item... bits) {
        ItemStack multitool = new ItemStack(VEMultitoolItems.MULTI_TOOL.get());
        List<ItemStack> stacks = new ArrayList<>();
        for (Item bit : bits) {
            stacks.add(new ItemStack(bit));
        }
        multitool.set(VEDataComponents.ITEM_STACK_LIST_COMPONENT, stacks);
        return multitool;
    }

    private static ItemStack named(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    /**
     * Using each machine or tank block opens its menu and sends that block's position to the client.
     */
    private static void opensForUsedBlock(GameTestHelper helper) {
        ServerPlayer player = MachineKit.mockPlayer(helper);
        List<CustomPacketPayload> payloads = recordPayloads(helper, player);
        List<Block> machines = MachineKit.machineBlocks();
        for (int index = 0; index < machines.size(); index++) {
            BlockPos pos = new BlockPos(1 + index % 7, 1, 1 + index / 7 % 7);
            MachineKit.place(helper, pos, machines.get(index));
            BlockPos worldPos = helper.absolutePos(pos);
            String name = MachineKit.name(machines.get(index));
            player.containerMenu = player.inventoryMenu;
            payloads.clear();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(worldPos), Direction.UP, worldPos, false);
            helper.getLevel().getBlockState(worldPos).useWithoutItem(helper.getLevel(), player, hit);
            helper.assertTrue(player.containerMenu instanceof VEContainer, name + " did not open its menu");
            helper.assertTrue(payloads.size() == 1 && payloads.getFirst() instanceof AdvancedOpenScreenPayload,
                    name + " sent " + payloads + " instead of one open-screen payload");
            byte[] data = ((AdvancedOpenScreenPayload) payloads.getFirst()).additionalData();
            BlockPos sentPos = new FriendlyByteBuf(Unpooled.wrappedBuffer(data)).readBlockPos();
            GameTestLog.assertEqual(helper, sentPos, worldPos, name + " position sent to the client");
        }
        GameTestLog.pass(helper, "menu_opens_for_used_block", "machines=" + machines.size());
    }

    /**
     * Gives the mock player a connection that drops packets and records custom payloads in the returned list.
     */
    private static List<CustomPacketPayload> recordPayloads(GameTestHelper helper, ServerPlayer player) {
        List<CustomPacketPayload> payloads = new ArrayList<>();
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(player.getGameProfile(), false);
        player.connection = new ServerGamePacketListenerImpl(helper.getLevel().getServer(), connection, player, cookie) {
            @Override
            public void send(Packet<?> packet) {
            }

            @Override
            public void send(CustomPacketPayload payload) {
                payloads.add(payload);
            }
        };
        return payloads;
    }

    private static int findMultitool(Inventory inventory) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot).is(VEMultitoolItems.MULTI_TOOL.get())) {
                return slot;
            }
        }
        return -1;
    }

    private static void assertBits(GameTestHelper helper, ItemStack multitool, String name, Item... expected) {
        helper.assertTrue(multitool.is(VEMultitoolItems.MULTI_TOOL.get()), name + " is not a Multitool");
        List<ItemStack> bits = multitool.getOrDefault(VEDataComponents.ITEM_STACK_LIST_COMPONENT, List.of());
        helper.assertValueEqual(bits.size(), expected.length, "bits on " + name);
        for (int index = 0; index < expected.length; index++) {
            helper.assertTrue(bits.get(index).is(expected[index]), name + " holds " + bits.get(index) + " instead of " + expected[index]);
        }
    }

    /**
     * Asserts the bit slots hold the expected bits from slot 3 on and nothing after them.
     */
    private static void assertBitSlots(GameTestHelper helper, Station station, Item... expected) {
        for (int slot = FIRST_BIT_SLOT; slot <= LAST_BIT_SLOT; slot++) {
            ItemStack stack = station.inventory().getStack(slot);
            int index = slot - FIRST_BIT_SLOT;
            if (index < expected.length) {
                helper.assertTrue(stack.is(expected[index]), "bit slot " + slot + " holds " + stack + " instead of " + expected[index]);
            } else {
                helper.assertTrue(stack.isEmpty(), "bit slot " + slot + " holds " + stack);
            }
        }
    }

    private static VEContainer open(GameTestHelper helper, Block block, VEContainerFactory factory, Player player) {
        MachineKit.place(helper, MACHINE, block);
        return factory.create(0, helper.getLevel(), helper.absolutePos(MACHINE), player.getInventory(), player);
    }

    /**
     * The menu index of a main inventory slot (9 to 35); the menu lists the player's main inventory
     * and then the hotbar after the machine's slots.
     */
    private static int menuIndexOfMainInventorySlot(VEContainer menu, int inventorySlot) {
        return menu.slots.size() - Inventory.INVENTORY_SIZE + inventorySlot - Inventory.getSelectionSize();
    }

    private static int count(Player player, VETileEntity tile, Item item) {
        int total = player.getInventory().countItem(item);
        for (int slot = 0; slot < tile.getInventory().size(); slot++) {
            ItemStack stack = tile.getInventory().getStack(slot);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
