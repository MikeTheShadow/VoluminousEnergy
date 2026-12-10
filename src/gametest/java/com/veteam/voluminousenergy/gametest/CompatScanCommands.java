package com.veteam.voluminousenergy.gametest;

import com.mojang.brigadier.context.CommandContext;
import com.veteam.voluminousenergy.VoluminousEnergy;
import com.veteam.voluminousenergy.persistence.ChunkFluid;
import com.veteam.voluminousenergy.persistence.ChunkFluids;
import com.veteam.voluminousenergy.persistence.SingleChunkFluid;
import com.veteam.voluminousenergy.util.WorldUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.StringJoiner;

/**
 * Commands for the upgrade test (T4), which scans chunk fluids on the old version and reads them on the
 * new one. The harness copies this file into the old version's checkout, so it uses only APIs both share.
 * The read command never scans, so a lost entry shows as {@code none} instead of being rolled again.
 */
@EventBusSubscriber(modid = VoluminousEnergy.MODID)
public class CompatScanCommands {
    private static final List<BlockPos> POSITIONS = List.of(
            new BlockPos(10000, 64, 10000), new BlockPos(10160, 64, 10000),
            new BlockPos(10000, 64, 10640), new BlockPos(-4800, 64, 3200));

    private CompatScanCommands() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ve_autotest_scan").executes(context -> reply(context, true)));
        event.getDispatcher().register(Commands.literal("ve_autotest_scanned").executes(context -> reply(context, false)));
    }

    private static int reply(CommandContext<CommandSourceStack> context, boolean scan) {
        StringJoiner chunks = new StringJoiner(" ");
        for (BlockPos pos : POSITIONS) {
            ChunkPos chunkPos = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
            ChunkFluid chunkFluid = scan ? WorldUtil.getFluidFromPosition(context.getSource().getLevel(), pos)
                    : ChunkFluids.getInstance().getChunkFluid(chunkPos);
            chunks.add(chunkPos.x() + "," + chunkPos.z() + ":" + describe(chunkFluid));
        }
        context.getSource().sendSuccess(() -> Component.literal(chunks.toString()), false);
        return 1;
    }

    private static String describe(ChunkFluid chunkFluid) {
        if (chunkFluid == null) {
            return "none";
        }
        StringJoiner fluids = new StringJoiner("|");
        for (SingleChunkFluid fluid : chunkFluid.getFluids()) {
            fluids.add(BuiltInRegistries.FLUID.getKey(fluid.getFluid()) + "=" + fluid.getAmount());
        }
        return fluids.toString();
    }
}
