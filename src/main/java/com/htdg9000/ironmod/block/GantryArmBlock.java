package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Brazo del portico. Gira como un engranaje: eje por debajo o ruedas dentadas al lado. */
public class GantryArmBlock extends KineticBlock implements IBE<GantryArmBlockEntity>, ICogWheel {
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 6, 13);

    public GantryArmBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public Class<GantryArmBlockEntity> getBlockEntityClass() {
        return GantryArmBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GantryArmBlockEntity> getBlockEntityType() {
        return ModBlockEntities.GANTRY_ARM.get();
    }
}
