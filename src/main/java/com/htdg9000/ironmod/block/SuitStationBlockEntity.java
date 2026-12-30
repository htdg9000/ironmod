package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.menu.SuitStationContainer;
import com.htdg9000.ironmod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SuitStationBlockEntity extends BlockEntity {
    private final SuitStationContainer container = new SuitStationContainer(true, this::setChanged,
            player -> Container.stillValidBlockEntity(this, player));

    public SuitStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUIT_STATION.get(), pos, state);
    }

    public SuitStationContainer container() {
        return container;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, container.rawItems(), registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        container.rawItems().clear();
        ContainerHelper.loadAllItems(tag, container.rawItems(), registries);
    }
}
