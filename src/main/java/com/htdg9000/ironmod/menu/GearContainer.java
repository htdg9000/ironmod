package com.htdg9000.ironmod.menu;

import com.htdg9000.ironmod.suit.PlayerGear;
import com.htdg9000.ironmod.suit.SuitManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** La ranura de artefacto vista como inventario de una casilla. */
public class GearContainer implements Container {
    private final ServerPlayer owner;

    public GearContainer(ServerPlayer owner) {
        this.owner = owner;
    }

    private PlayerGear gear() {
        return SuitManager.gear(owner);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return gear().artifact().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return gear().artifact();
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return amount > 0 ? removeItemNoUpdate(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack out = gear().artifact();
        gear().setArtifact(ItemStack.EMPTY);
        return out;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        gear().setArtifact(stack);
    }

    @Override
    public void setChanged() {
        gear().markDirty();
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && owner.isAlive();
    }

    @Override
    public void clearContent() {
        gear().setArtifact(ItemStack.EMPTY);
    }
}
