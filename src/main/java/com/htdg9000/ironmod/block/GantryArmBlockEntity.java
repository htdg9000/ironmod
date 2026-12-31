package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class GantryArmBlockEntity extends KineticBlockEntity {
    public GantryArmBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GANTRY_ARM.get(), pos, state);
    }
}
