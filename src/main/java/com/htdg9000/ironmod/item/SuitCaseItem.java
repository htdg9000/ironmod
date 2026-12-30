package com.htdg9000.ironmod.item;

import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.ModuleSlot;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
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

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                SuitManager.storeInArtifactSlot(serverPlayer, hand);
            } else {
                SuitManager.deploy(serverPlayer, hand);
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
