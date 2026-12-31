package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class GantryArmBlockEntity extends KineticBlockEntity {
    public GantryArmBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GANTRY_ARM.get(), pos, state);
    }

    /** La plataforma a la que sirve este brazo (en diagonal), o null. */
    public SuitGantryBlockEntity gantry() {
        if (level == null) {
            return null;
        }
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                if (level.getBlockEntity(worldPosition.offset(x, 0, z)) instanceof SuitGantryBlockEntity found) {
                    return found;
                }
            }
        }
        return null;
    }
}
