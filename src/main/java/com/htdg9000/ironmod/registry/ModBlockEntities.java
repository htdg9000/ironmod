package com.htdg9000.ironmod.registry;

import com.htdg9000.ironmod.block.SmallArmBlockEntity;
import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.block.GantryArmBlockEntity;
import com.htdg9000.ironmod.block.RepairTableBlockEntity;
import com.htdg9000.ironmod.block.SuitCaseBlockEntity;
import com.htdg9000.ironmod.block.SuitGantryBlockEntity;
import com.htdg9000.ironmod.block.SuitStationBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IronMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuitStationBlockEntity>> SUIT_STATION =
            TYPES.register("suit_station", () -> BlockEntityType.Builder
                    .of(SuitStationBlockEntity::new, ModBlocks.SUIT_STATION.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RepairTableBlockEntity>> REPAIR_TABLE =
            TYPES.register("repair_table", () -> BlockEntityType.Builder
                    .of(RepairTableBlockEntity::create, ModBlocks.REPAIR_TABLE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuitCaseBlockEntity>> SUIT_CASE =
            TYPES.register("suit_case", () -> BlockEntityType.Builder
                    .of(SuitCaseBlockEntity::new, ModBlocks.SUIT_CASE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuitGantryBlockEntity>> SUIT_GANTRY =
            TYPES.register("suit_gantry", () -> BlockEntityType.Builder
                    .of(SuitGantryBlockEntity::new, ModBlocks.SUIT_GANTRY.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GantryArmBlockEntity>> GANTRY_ARM =
            TYPES.register("gantry_arm", () -> BlockEntityType.Builder
                    .of(GantryArmBlockEntity::new, ModBlocks.GANTRY_ARM.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmallArmBlockEntity>> SMALL_ARM =
            TYPES.register("small_gantry_arm", () -> BlockEntityType.Builder
                    .of(SmallArmBlockEntity::new, ModBlocks.SMALL_ARM.get())
                    .build(null));

    private ModBlockEntities() {
    }
}
