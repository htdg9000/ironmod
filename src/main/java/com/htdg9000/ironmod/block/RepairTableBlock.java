package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.htdg9000.ironmod.registry.ModItems;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Mesa con brazo mecanico. Los ejes entran por los lados. */
public class RepairTableBlock extends HorizontalKineticBlock implements IBE<RepairTableBlockEntity> {
    public RepairTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction preferred = getPreferredHorizontalFacing(context);
        Player player = context.getPlayer();
        if (preferred != null && (player == null || !player.isShiftKeyDown())) {
            return defaultBlockState().setValue(HORIZONTAL_FACING, preferred.getClockWise());
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getClockWise().getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == getRotationAxis(state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        boolean accepted = stack.is(ModItems.SUIT_CASE.get()) || stack.is(ModItems.ARC_BRACELET.get());
        if (accepted && level.getBlockEntity(pos) instanceof RepairTableBlockEntity table
                && table.stored().isEmpty()) {
            if (!level.isClientSide) {
                table.setStored(stack.split(1));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (player.getMainHandItem().isEmpty()
                && level.getBlockEntity(pos) instanceof RepairTableBlockEntity table
                && !table.stored().isEmpty()) {
            if (!level.isClientSide) {
                player.setItemInHand(InteractionHand.MAIN_HAND, table.stored());
                table.setStored(ItemStack.EMPTY);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public Class<RepairTableBlockEntity> getBlockEntityClass() {
        return RepairTableBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends RepairTableBlockEntity> getBlockEntityType() {
        return ModBlockEntities.REPAIR_TABLE.get();
    }
}
