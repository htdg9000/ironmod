package com.htdg9000.ironmod.item;

import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.suit.SuitManager;
import net.minecraft.ChatFormatting;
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

/** Pulsera de rayos: funciona sola, en la mano o en la ranura de artefacto. */
public class ArcBraceletItem extends Item {
    public static final int MAX_CHARGE = 600;
    public static final int SHOT_COST = 30;

    public ArcBraceletItem(Properties properties) {
        super(properties);
    }

    public static int charge(ItemStack stack) {
        Integer value = stack.get(ModContent.CHARGE.get());
        return value != null ? value : MAX_CHARGE;
    }

    public static void setCharge(ItemStack stack, int value) {
        stack.set(ModContent.CHARGE.get(), Mth.clamp(value, 0, MAX_CHARGE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                SuitManager.storeInArtifactSlot(serverPlayer, hand);
            } else {
                SuitManager.fireBracelet(serverPlayer, player.getItemInHand(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.ironmod.energy", charge(stack), MAX_CHARGE)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.ironmod.arc_bracelet").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) < MAX_CHARGE;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * charge(stack) / MAX_CHARGE);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x6FD8FF;
    }
}
