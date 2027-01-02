package com.htdg9000.ironmod.menu;

import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitModuleItem;
import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.ModuleSlot;
import com.htdg9000.ironmod.suit.SuitData;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SuitStationMenu extends AbstractContainerMenu {
    public static final int CASE_X = 152;
    public static final int CASE_Y = 132;
    public static final int INVENTORY_X = 80;
    public static final int INVENTORY_Y = 156;
    /** Posicion de cada hueco de modulo, a los lados de la armadura: cabeza, pecho, espalda, brazos, pies, hombros, piernas. */
    public static final int[][] MODULE_POSITIONS = {
            {92, 26}, {92, 88}, {212, 40}, {92, 119}, {212, 112}, {92, 57}, {212, 76}};

    /** Solo en el cliente: la pestana de personalizar esconde modulos e inventario. */
    private boolean slotsShown = true;

    private final Container container;

    /** La del portico: el traje es el que llevas puesto y no se puede sacar de su ranura. */
    public static SuitStationMenu gantry(int id, Inventory inventory, Container container) {
        return new SuitStationMenu(ModContent.GANTRY_MENU.get(), id, inventory, container, true);
    }

    public static SuitStationMenu gantryClient(int id, Inventory inventory) {
        return gantry(id, inventory, new SuitStationContainer(false, () -> { }, player -> true));
    }

    private final boolean locked;

    private SuitStationMenu(MenuType<?> type, int id, Inventory inventory, Container container, boolean locked) {
        super(type, id);
        this.container = container;
        this.locked = locked;

        // En el portico el maletin es virtual y no se muestra
        addSlot(new Slot(container, 0, locked ? -2000 : CASE_X, CASE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !locked && stack.is(ModItems.SUIT_CASE.get());
            }

            @Override
            public boolean mayPickup(Player player) {
                return !locked;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (ModuleSlot moduleSlot : ModuleSlot.values()) {
            int i = moduleSlot.ordinal();
            addSlot(new Slot(container, 1 + i, MODULE_POSITIONS[i][0], MODULE_POSITIONS[i][1]) {
                @Override
                public boolean isActive() {
                    return slotsShown;
                }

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
                addSlot(inventorySlot(inventory, 9 + row * 9 + column,
                        INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(inventorySlot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    private Slot inventorySlot(Inventory inventory, int index, int x, int y) {
        return new Slot(inventory, index, x, y) {
            @Override
            public boolean isActive() {
                return slotsShown;
            }
        };
    }

    public void showSlots(boolean shown) {
        slotsShown = shown;
    }

    public boolean isLocked() {
        return locked;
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

    public void setDeviceMode(SuitData.Device device, int mode) {
        if (hasCase()) {
            ItemStack stack = container.getItem(0);
            SuitCaseItem.setData(stack, SuitCaseItem.data(stack).withMode(device, mode));
            container.setChanged();
            broadcastChanges();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || (locked && index == 0)) {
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
            if (stack.is(ModItems.SUIT_CASE.get()) && !locked) {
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
