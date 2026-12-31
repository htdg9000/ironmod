package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Solo existe para poder dibujar el brazo. */
public class SmallArmBlockEntity extends BlockEntity {
    public SmallArmBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMALL_ARM.get(), pos, state);
    }
}
