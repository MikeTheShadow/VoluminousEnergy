package com.veteam.voluminousenergy.gametest;

import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.fluids.VEFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Gaseous fluid flow matches the recordings made on 26.3 (spec fluids/gases). Each test builds a sealed
 * stone room, places a source, and records every gaseous fluid block and its level property, which
 * encodes source, amount, and falling, at fixed ticks.
 */
public class GaseousFluidFlowTests {
    private static final String RECORDINGS = "autotest_fixtures/26.3/gaseous_flow/";
    private static final int WIDTH = 9;
    private static final int HEIGHT = 8;
    private static final BlockPos SOURCE = new BlockPos(4, 1, 4);

    private GaseousFluidFlowTests() {
    }

    private record GaseousFluid(String name, Supplier<LiquidBlock> block) {
    }

    private record Change(int tick, BlockPos pos, boolean placeSource) {
    }

    private record Room(String name, Predicate<BlockPos> stone, BlockPos source, List<Change> changes, List<Integer> snapshots) {
    }

    static void register(List<GameTestDefinition> tests) {
        List<GaseousFluid> fluids = List.of(
                new GaseousFluid("hydrogen", VEFluids.FLOWING_HYDROGEN_BLOCK_REG),
                new GaseousFluid("natural_gas", VEFluids.FLOWING_NATURAL_GAS_BLOCK_REG),
                new GaseousFluid("ammonia", VEFluids.FLOWING_AMMONIA_BLOCK_REG),
                new GaseousFluid("nitrogen", VEFluids.FLOWING_NITROGEN_BLOCK_REG),
                new GaseousFluid("oxygen", VEFluids.FLOWING_OXYGEN_BLOCK_REG),
                new GaseousFluid("light_fuel", VEFluids.FLOWING_LIGHT_FUEL_BLOCK_REG));
        List<Integer> forming = List.of(10, 30, 60, 120);
        List<Room> rooms = List.of(
                new Room("column", pos -> false, SOURCE, List.of(), forming),
                new Room("ceiling", pos -> pos.getY() == 3, SOURCE, List.of(), forming),
                new Room("ledges", pos -> pos.getY() == 3 && pos.getX() <= 4 || pos.getY() == 5 && pos.getX() >= 4,
                        new BlockPos(3, 1, 4), List.of(), forming),
                // A walled two-block pocket under a low ceiling, so only the source sits diagonally below gas spreading beyond the walls
                new Room("pocket_source", pos -> pos.getY() == 3 || pocketWall(pos), SOURCE, List.of(), forming),
                new Room("second_source", pos -> false, SOURCE,
                        List.of(new Change(41, new BlockPos(5, 3, 4), true)), List.of(40, 60, 80, 120)),
                new Room("removed_source", pos -> pos.getY() == 4, SOURCE,
                        List.of(new Change(61, SOURCE, false)), List.of(60, 80, 120, 200)));
        for (GaseousFluid fluid : fluids) {
            for (Room room : rooms) {
                String name = "gaseous_flow_" + fluid.name() + "_" + room.name();
                tests.add(GameTestDefinition.large(name, 240, helper -> run(helper, name, fluid, room)));
            }
        }
    }

    private static boolean pocketWall(BlockPos pos) {
        BlockPos beside = SOURCE.east();
        return pos.getY() == 1 && !pos.equals(SOURCE) && !pos.equals(beside)
                && (pos.distManhattan(SOURCE) == 1 || pos.distManhattan(beside) == 1);
    }

    private static void run(GameTestHelper helper, String name, GaseousFluid fluid, Room room) {
        LiquidBlock block = fluid.block().get();
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, WIDTH - 1, HEIGHT - 1, WIDTH - 1)) {
            boolean shell = pos.getX() == 0 || pos.getX() == WIDTH - 1 || pos.getZ() == 0 || pos.getZ() == WIDTH - 1
                    || pos.getY() == 0 || pos.getY() == HEIGHT - 1;
            helper.setBlock(pos, shell || room.stone().test(pos) ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        helper.setBlock(room.source(), block.defaultBlockState());

        for (Change change : room.changes()) {
            BlockState state = change.placeSource() ? block.defaultBlockState() : Blocks.AIR.defaultBlockState();
            helper.runAtTickTime(change.tick(), () -> helper.setBlock(change.pos(), state));
        }

        List<String> recording = new ArrayList<>();
        for (int tick : room.snapshots()) {
            helper.runAtTickTime(tick, () -> {
                String line = "t" + tick + " " + snapshot(helper, block);
                recording.add(line);
                GameTestLog.value(name, "snapshot", line);
                if (recording.size() == room.snapshots().size()) {
                    compare(helper, name, recording);
                }
            });
        }
    }

    private static String snapshot(GameTestHelper helper, LiquidBlock block) {
        StringBuilder cells = new StringBuilder();
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, WIDTH - 1, HEIGHT - 1, WIDTH - 1)) {
            BlockState state = helper.getBlockState(pos);
            if (state.is(block)) {
                cells.append(pos.getX()).append(',').append(pos.getY()).append(',').append(pos.getZ())
                        .append('=').append(state.getValue(LiquidBlock.LEVEL)).append(';');
            }
        }
        return cells.toString();
    }

    private static void compare(GameTestHelper helper, String name, List<String> recording) {
        Identifier id = Identifier.fromNamespaceAndPath(VoluminousEnergy.MODID, RECORDINGS + name + ".txt");
        Optional<Resource> resource = helper.getLevel().getServer().getResourceManager().getResource(id);
        helper.assertTrue(resource.isPresent(), "No 26.3 recording at " + id);
        try (BufferedReader reader = resource.get().openAsReader()) {
            List<String> expected = reader.lines().toList();
            for (int index = 0; index < recording.size(); index++) {
                GameTestLog.assertEqual(helper, recording.get(index), index < expected.size() ? expected.get(index) : "", name + " snapshot " + index);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        GameTestLog.pass(helper, name, "snapshots=" + recording.size());
    }
}
