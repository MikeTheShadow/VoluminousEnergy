package com.veteam.voluminousenergy.blocks.blocks.storage.materials;

import com.veteam.voluminousenergy.blocks.blocks.VEBlock;
import com.veteam.voluminousenergy.datagen.VETagDataGenerator;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

public class AluminumBlock extends VEBlock {
    public AluminumBlock() {
        super(Block.Properties.of().setId(VERegistryHelper.currentBlockId())
                .sound(BlockSoundSets.METAL)
                .strength(2F)
                .requiresCorrectToolForDrops()
        );
        setRName("aluminum_block");
        VETagDataGenerator.setRequiresPickaxe(this);
        VETagDataGenerator.setRequiresStoneAndBlacklistLowerTiers(this);
    }
}