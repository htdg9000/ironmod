package com.htdg9000.ironmod.registry;

import com.htdg9000.ironmod.block.SmallArmBlock;
import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.block.GantryArmBlock;
import com.htdg9000.ironmod.block.RepairTableBlock;
import com.htdg9000.ironmod.block.SuitCaseBlock;
import com.htdg9000.ironmod.block.SuitGantryBlock;
import com.htdg9000.ironmod.block.SuitStationBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(IronMod.MODID);

    public static final DeferredBlock<SuitStationBlock> SUIT_STATION =
            BLOCKS.register("suit_station", () -> new SuitStationBlock(properties()));

    public static final DeferredBlock<RepairTableBlock> REPAIR_TABLE =
            BLOCKS.register("repair_table", () -> new RepairTableBlock(properties()));

    public static final DeferredBlock<SuitCaseBlock> SUIT_CASE =
            BLOCKS.register("suit_case", () -> new SuitCaseBlock(properties().strength(0.8F, 6.0F)));

    public static final DeferredBlock<SuitGantryBlock> SUIT_GANTRY =
            BLOCKS.register("suit_gantry", () -> new SuitGantryBlock(properties()));

    public static final DeferredBlock<GantryArmBlock> GANTRY_ARM =
            BLOCKS.register("gantry_arm", () -> new GantryArmBlock(properties()));

    public static final DeferredBlock<SmallArmBlock> SMALL_ARM =
            BLOCKS.register("small_gantry_arm", () -> new SmallArmBlock(properties()));

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(2.5F, 6.0F)
                .sound(SoundType.COPPER)
                .noOcclusion();
    }

    private ModBlocks() {
    }
}
