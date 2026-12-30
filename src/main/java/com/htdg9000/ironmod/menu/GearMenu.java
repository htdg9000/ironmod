package com.htdg9000.ironmod.menu;

import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class GearMenu extends AbstractContainerMenu {
    private final Container container;

    public GearMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1));
    }

    public GearMenu(int id, Inventory inventory, Container container) {
        super(ModContent.GEAR_MENU.get(), id);
        this.container = container;
        addSlot(new Slot(container, 0, 80, 20) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isArtifact(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 51 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 109));
        }
    }

    private static boolean isArtifact(ItemStack stack) {
        return stack.is(ModItems.SUIT_CASE.get()) || stack.is(ModItems.ARC_BRACELET.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        boolean moved = index == 0
                ? moveItemStackTo(stack, 1, slots.size(), true)
                : isArtifact(stack) && moveItemStackTo(stack, 0, 1, false);
        if (moved) {
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
