package com.htdg9000.ironmod.item;

import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.ModuleSlot;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
import com.htdg9000.ironmod.block.SuitCaseBlockEntity;
import com.htdg9000.ironmod.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** El maletin: guarda el traje entero con sus colores y modulos. */
public class SuitCaseItem extends Item {
    public SuitCaseItem(Properties properties) {
        super(properties);
    }

    public static SuitData data(ItemStack stack) {
        SuitData data = stack.get(ModContent.SUIT_DATA.get());
        return data != null ? data : SuitData.createDefault();
    }

    public static void setData(ItemStack stack, SuitData data) {
        stack.set(ModContent.SUIT_DATA.get(), data);
    }

    public static ItemStack create(SuitData data) {
        ItemStack stack = new ItemStack(ModItems.SUIT_CASE.get());
        setData(stack, data);
        return stack;
    }

    /** Clic derecho sobre un bloque: el maletin se abre en el suelo. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        BlockPlaceContext place = new BlockPlaceContext(context);
        Level level = place.getLevel();
        BlockPos pos = place.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (!place.canPlace() || !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }
        BlockState state = ModBlocks.SUIT_CASE.get().getStateForPlacement(place);
        if (!level.isUnobstructed(state, pos, CollisionContext.of(player))) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, state);
            if (level.getBlockEntity(pos) instanceof SuitCaseBlockEntity entity) {
                entity.setStored(stack.split(1));
            }
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                SuitManager.storeInArtifactSlot(serverPlayer, hand);
            } else {
                serverPlayer.displayClientMessage(Component.translatable("message.ironmod.place_case"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SuitData data = data(stack);
        tooltip.add(Component.translatable("tooltip.ironmod.integrity", data.integrity(), data.maxIntegrity())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.ironmod.energy", data.energy(), data.maxEnergy())
                .withStyle(ChatFormatting.AQUA));
        for (ModuleSlot slot : ModuleSlot.values()) {
            SuitModule module = data.module(slot);
            if (module != null) {
                tooltip.add(Component.literal("+ ")
                        .append(Component.translatable("item.ironmod." + module.itemName()))
                        .withStyle(ChatFormatting.GOLD));
            }
        }
        tooltip.add(Component.translatable("tooltip.ironmod.suit_case").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        SuitData data = data(stack);
        return data.integrity() < data.maxIntegrity();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        SuitData data = data(stack);
        return Mth.clamp(Math.round(13F * data.integrity() / data.maxIntegrity()), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        SuitData data = data(stack);
        float fraction = Mth.clamp((float) data.integrity() / data.maxIntegrity(), 0F, 1F);
        return Mth.hsvToRgb(fraction / 3F, 1F, 1F);
    }
}
