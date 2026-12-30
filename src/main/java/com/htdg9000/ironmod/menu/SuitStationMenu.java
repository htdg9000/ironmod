package com.htdg9000.ironmod.menu;

import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitModuleItem;
import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.ModuleSlot;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SuitStationMenu extends AbstractContainerMenu {
    public static final int CASE_X = 80;
    public static final int CASE_Y = 18;
    public static final int MODULE_Y = 40;
    public static final int INVENTORY_X = 43;
    public static final int INVENTORY_Y = 154;

    private final Container container;

    public SuitStationMenu(int id, Inventory inventory) {
        this(id, inventory, new SuitStationContainer(false, () -> { }, player -> true));
    }

    public SuitStationMenu(int id, Inventory inventory, Container container) {
        super(ModContent.STATION_MENU.get(), id);
        this.container = container;

        addSlot(new Slot(container, 0, CASE_X, CASE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.SUIT_CASE.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (ModuleSlot moduleSlot : ModuleSlot.values()) {
            int i = moduleSlot.ordinal();
            addSlot(new Slot(container, 1 + i, CASE_X, MODULE_Y + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return hasCase()
                            && stack.getItem() instanceof SuitModuleItem item
                            && item.module().slot() == moduleSlot;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column,
                        INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    public boolean hasCase() {
        return container.getItem(0).is(ModItems.SUIT_CASE.get());
    }

    public ItemStack caseStack() {
        return container.getItem(0);
    }

    public void paint(int piece, int zone, int color) {
        if (hasCase()) {
            ItemStack stack = container.getItem(0);
            SuitCaseItem.setData(stack, SuitCaseItem.data(stack).withColor(piece, zone, color));
            container.setChanged();
            broadcastChanges();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        int own = SuitStationContainer.SIZE;
        if (index < own) {
            ItemStack stack = container.removeItemNoUpdate(index);
            if (!moveItemStackTo(stack, own, slots.size(), true) || !stack.isEmpty()) {
                if (!stack.isEmpty()) {
                    container.setItem(index, stack);
                }
            }
        } else {
            ItemStack stack = slot.getItem();
            boolean moved = false;
            if (stack.is(ModItems.SUIT_CASE.get())) {
                moved = moveItemStackTo(stack, 0, 1, false);
            } else if (stack.getItem() instanceof SuitModuleItem) {
                moved = moveItemStackTo(stack, 1, own, false);
            }
            if (moved && stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else if (moved) {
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
