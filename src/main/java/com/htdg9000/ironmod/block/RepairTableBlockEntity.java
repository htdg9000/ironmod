package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.item.ArcBraceletItem;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitData;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Repara y recarga muy despacio mientras recibe rotacion. Cuanta mas velocidad, antes acaba. */
public class RepairTableBlockEntity extends KineticBlockEntity {
    /** RPM acumuladas por punto de resistencia: a 32 RPM, un punto cada 32 ticks. */
    private static final float REPAIR_COST = 1024F;
    /** RPM acumuladas por punto de energia. */
    private static final float CHARGE_COST = 32F;

    private ItemStack stored = ItemStack.EMPTY;
    private float repairProgress;
    private float chargeProgress;

    public RepairTableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static RepairTableBlockEntity create(BlockPos pos, BlockState state) {
        return new RepairTableBlockEntity(ModBlockEntities.REPAIR_TABLE.get(), pos, state);
    }

    public ItemStack stored() {
        return stored;
    }

    public void setStored(ItemStack stack) {
        stored = stack;
        repairProgress = 0;
        chargeProgress = 0;
        setChanged();
        sendData();
    }

    /** Solo para las escenas de Ponder: no sincroniza nada. */
    public void setStoredForPonder(ItemStack stack) {
        stored = stack;
    }

    public boolean needsWork() {
        if (stored.is(ModItems.SUIT_CASE.get())) {
            SuitData data = SuitCaseItem.data(stored);
            return data.integrity() < data.maxIntegrity() || data.energy() < data.maxEnergy();
        }
        return stored.is(ModItems.ARC_BRACELET.get())
                && ArcBraceletItem.charge(stored) < ArcBraceletItem.MAX_CHARGE;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide || !needsWork()) {
            return;
        }
        float speed = Math.abs(getSpeed());
        if (speed == 0) {
            return;
        }

        if (stored.is(ModItems.SUIT_CASE.get())) {
            SuitData data = SuitCaseItem.data(stored);
            int repaired = 0;
            if (data.integrity() < data.maxIntegrity()) {
                repairProgress += speed;
                repaired = (int) (repairProgress / REPAIR_COST);
                repairProgress -= repaired * REPAIR_COST;
            }
            int charged = 0;
            if (data.energy() < data.maxEnergy()) {
                chargeProgress += speed;
                charged = (int) (chargeProgress / CHARGE_COST);
                chargeProgress -= charged * CHARGE_COST;
            }
            if (repaired > 0 || charged > 0) {
                SuitCaseItem.setData(stored, data.withIntegrity(data.integrity() + repaired)
                        .withEnergy(data.energy() + charged));
                setChanged();
            }
        } else {
            chargeProgress += speed;
            int charged = (int) (chargeProgress / CHARGE_COST);
            if (charged > 0) {
                chargeProgress -= charged * CHARGE_COST;
                ArcBraceletItem.setCharge(stored, ArcBraceletItem.charge(stored) + charged);
                setChanged();
            }
        }

        ServerLevel serverLevel = (ServerLevel) level;
        if (!needsWork()) {
            sendData();
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1F, 1F);
        } else if (level.getGameTime() % 10 == 0) {
            sendData();
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.95, worldPosition.getZ() + 0.5,
                    3, 0.15, 0.02, 0.15, 0.02);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (stored.is(ModItems.SUIT_CASE.get())) {
            SuitData data = SuitCaseItem.data(stored);
            tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.ironmod.integrity",
                    data.integrity(), data.maxIntegrity())).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.ironmod.energy",
                    data.energy(), data.maxEnergy())).withStyle(ChatFormatting.AQUA));
            return true;
        }
        if (stored.is(ModItems.ARC_BRACELET.get())) {
            tooltip.add(Component.literal("    ").append(Component.translatable("tooltip.ironmod.energy",
                    ArcBraceletItem.charge(stored), ArcBraceletItem.MAX_CHARGE)).withStyle(ChatFormatting.AQUA));
            return true;
        }
        return added;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !stored.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stored);
            stored = ItemStack.EMPTY;
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Stored", stored.saveOptional(registries));
        tag.putFloat("RepairProgress", repairProgress);
        tag.putFloat("ChargeProgress", chargeProgress);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        stored = ItemStack.parseOptional(registries, tag.getCompound("Stored"));
        repairProgress = tag.getFloat("RepairProgress");
        chargeProgress = tag.getFloat("ChargeProgress");
    }
}
