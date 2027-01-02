package com.htdg9000.ironmod.suit;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.Objects;

/** Datos del jugador: la ranura de artefacto y lo que lleva desplegado. */
public class PlayerGear implements INBTSerializable<CompoundTag> {
    private ItemStack artifact = ItemStack.EMPTY;
    @Nullable
    private SuitData suit;
    private boolean caseFromSlot;
    private boolean gauntlet;
    private boolean stealth;

    // No se guardan
    private boolean dirty = true;
    private long nextShot;
    /** Ticks de la secuencia de puesta del traje; -1 si no esta en marcha. No se guarda. */
    private int suitUp = -1;
    /** Ticks del rayo del pecho en marcha; -1 si no dispara. No se guarda. */
    private int beam = -1;
    private long nextBeam;
    private boolean leftHand;
    private boolean flying;
    /** Ticks cargando la bomba del blaster pesado; -1 si no carga. No se guarda. */
    private int charge = -1;

    /** El dron espia fuera del hombro; no se guarda. */
    @Nullable
    private com.htdg9000.ironmod.entity.SpyDrone drone;

    @Nullable
    public com.htdg9000.ironmod.entity.SpyDrone drone() {
        return drone;
    }

    public void setDrone(@Nullable com.htdg9000.ironmod.entity.SpyDrone value) {
        drone = value;
    }

    public ItemStack artifact() {
        return artifact;
    }

    public void setArtifact(ItemStack stack) {
        artifact = stack;
        dirty = true;
    }

    /** Traje desplegado, o {@code null} si no lleva ninguno. */
    @Nullable
    public SuitData suit() {
        return suit;
    }

    public void setSuit(@Nullable SuitData data) {
        if (!Objects.equals(suit, data)) {
            suit = data;
            dirty = true;
        }
    }

    public boolean caseFromSlot() {
        return caseFromSlot;
    }

    public void setCaseFromSlot(boolean value) {
        caseFromSlot = value;
    }

    public boolean gauntlet() {
        return gauntlet;
    }

    public void setGauntlet(boolean value) {
        if (gauntlet != value) {
            gauntlet = value;
            dirty = true;
        }
    }

    public boolean stealth() {
        return stealth;
    }

    public void setStealth(boolean value) {
        if (stealth != value) {
            stealth = value;
            dirty = true;
        }
    }

    public boolean flying() {
        return flying;
    }

    public void setFlying(boolean value) {
        if (flying != value) {
            flying = value;
            dirty = true;
        }
    }

    public int charge() {
        return charge;
    }

    public void setCharge(int ticks) {
        charge = ticks;
    }

    public void markDirty() {
        dirty = true;
    }

    public boolean consumeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public int suitUp() {
        return suitUp;
    }

    public void setSuitUp(int ticks) {
        suitUp = ticks;
    }

    public int beam() {
        return beam;
    }

    public void setBeam(int ticks) {
        beam = ticks;
    }

    public long nextBeam() {
        return nextBeam;
    }

    public void setNextBeam(long time) {
        nextBeam = time;
    }

    /** Alterna la mano que dispara; devuelve true si toca la izquierda. */
    public boolean nextHandIsLeft() {
        leftHand = !leftHand;
        return leftHand;
    }

    public boolean leftHand() {
        return leftHand;
    }

    public long nextShot() {
        return nextShot;
    }

    public void setNextShot(long time) {
        nextShot = time;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.put("artifact", artifact.saveOptional(provider));
        if (suit != null) {
            tag.put("suit", SuitData.CODEC.encodeStart(NbtOps.INSTANCE, suit).getOrThrow());
        }
        tag.putBoolean("caseFromSlot", caseFromSlot);
        tag.putBoolean("gauntlet", gauntlet);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        artifact = ItemStack.parseOptional(provider, tag.getCompound("artifact"));
        suit = tag.contains("suit")
                ? SuitData.CODEC.parse(NbtOps.INSTANCE, tag.get("suit")).result().orElse(null)
                : null;
        caseFromSlot = tag.getBoolean("caseFromSlot");
        gauntlet = tag.getBoolean("gauntlet");
        dirty = true;
    }
}
