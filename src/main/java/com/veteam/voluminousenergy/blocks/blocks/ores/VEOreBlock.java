package com.veteam.voluminousenergy.blocks.blocks.ores;

import com.veteam.voluminousenergy.blocks.blocks.VEBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class VEOreBlock extends VEBlock {
    public VEOreBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    protected int xpOnDrop(RandomSource randomSource) {
        return Mth.nextInt(randomSource, 2, 5);
    }

    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, @Nullable BlockEntity blockEntity, @Nullable Entity breaker, ItemStack tool) {
        return OreExperience.roll(level, tool);
    }
}
