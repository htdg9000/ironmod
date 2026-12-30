package com.htdg9000.ironmod.item;

import com.htdg9000.ironmod.suit.SuitModule;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class SuitModuleItem extends Item {
    private final SuitModule module;

    public SuitModuleItem(SuitModule module, Properties properties) {
        super(properties);
        this.module = module;
    }

    public SuitModule module() {
        return module;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("gui.ironmod.slot." + module.slot().key()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.ironmod.module." + module.key()).withStyle(ChatFormatting.GRAY));
    }
}
