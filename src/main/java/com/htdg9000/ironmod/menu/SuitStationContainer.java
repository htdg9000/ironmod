package com.htdg9000.ironmod.menu;

import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitModuleItem;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.ModuleSlot;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitModule;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Ranura 0: maletin. Ranuras 1-5: modulos.
 * Mientras el maletin esta dentro, sus modulos son objetos reales en las ranuras 1-5;
 * al sacarlo se vuelven a guardar en el. Asi nunca existen en dos sitios a la vez.
 */
public class SuitStationContainer implements Container {
    public static final int SIZE = 1 + ModuleSlot.values().length;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final boolean server;
    private final Runnable onChange;
    private final Predicate<Player> validity;

    public SuitStationContainer(boolean server, Runnable onChange, Predicate<Player> validity) {
        this.server = server;
        this.onChange = onChange;
        this.validity = validity;
    }

    /** Acceso directo para guardar y cargar, sin mover modulos. */
    public NonNullList<ItemStack> rawItems() {
        return items;
    }

    private void pack() {
        ItemStack caseStack = items.get(0);
        if (!server || !caseStack.is(ModItems.SUIT_CASE.get())) {
            return;
        }
        List<String> modules = new ArrayList<>();
        for (int i = 1; i < SIZE; i++) {
            modules.add(items.get(i).getItem() instanceof SuitModuleItem item ? item.module().key() : "");
            items.set(i, ItemStack.EMPTY);
        }
        SuitCaseItem.setData(caseStack, SuitCaseItem.data(caseStack).withModules(modules));
    }

    private void unpack() {
        ItemStack caseStack = items.get(0);
        if (!server || !caseStack.is(ModItems.SUIT_CASE.get())) {
            return;
        }
        SuitData data = SuitCaseItem.data(caseStack);
        for (ModuleSlot slot : ModuleSlot.values()) {
            SuitModule module = data.module(slot);
            items.set(1 + slot.ordinal(), module == null
                    ? ItemStack.EMPTY
                    : new ItemStack(ModItems.MODULES.get(module).get()));
        }
        SuitCaseItem.setData(caseStack, data.withoutModules());
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        return removeItemNoUpdate(slot);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (items.get(slot).isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (slot == 0) {
            pack();
        }
        ItemStack out = items.get(slot);
        items.set(slot, ItemStack.EMPTY);
        setChanged();
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack old = items.get(slot);
        if (slot == 0 && old != stack) {
            if (!old.isEmpty()) {
                pack();
            }
            items.set(0, stack);
            if (!stack.isEmpty()) {
                unpack();
            }
        } else {
            items.set(slot, stack);
        }
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        onChange.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return validity.test(player);
    }

    @Override
    public void clearContent() {
        items.clear();
        setChanged();
    }

    /** Vacia el contenedor al romper la estacion. */
    public List<ItemStack> removeAll() {
        pack();
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
            if (!items.get(i).isEmpty()) {
                out.add(items.get(i));
                items.set(i, ItemStack.EMPTY);
            }
        }
        setChanged();
        return out;
    }
}
