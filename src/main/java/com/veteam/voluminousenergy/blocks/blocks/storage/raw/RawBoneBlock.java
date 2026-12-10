package com.veteam.voluminousenergy.blocks.blocks.storage.raw;

import com.veteam.voluminousenergy.blocks.blocks.VEBlock;
import com.veteam.voluminousenergy.datagen.VETagDataGenerator;
import com.veteam.voluminousenergy.util.VERegistryHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;

public class RawBoneBlock extends VEBlock {
    public RawBoneBlock() {
        super(Block.Properties.of().setId(VERegistryHelper.currentBlockId())
                .sound(BlockSoundSets.BONE_BLOCK)
                .strength(2F)
                .requiresCorrectToolForDrops()
        );
        setRName("raw_bone_block");
        VETagDataGenerator.setRequiresPickaxe(this);
        VETagDataGenerator.setRequiresStoneAndBlacklistLowerTiers(this);
    }
}
