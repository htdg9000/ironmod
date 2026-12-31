package com.htdg9000.ironmod.registry;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.item.ArcBraceletItem;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitModuleItem;
import com.htdg9000.ironmod.item.SuitPieceItem;
import com.htdg9000.ironmod.suit.SuitModule;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IronMod.MODID);

    public static final DeferredItem<SuitCaseItem> SUIT_CASE =
            ITEMS.register("suit_case", () -> new SuitCaseItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<ArcBraceletItem> ARC_BRACELET =
            ITEMS.register("arc_bracelet", () -> new ArcBraceletItem(new Item.Properties().stacksTo(1)));

    // Las piezas solo existen mientras el traje esta desplegado
    public static final DeferredItem<SuitPieceItem> SUIT_HELMET = piece("suit_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<SuitPieceItem> SUIT_CHESTPLATE = piece("suit_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<SuitPieceItem> SUIT_LEGGINGS = piece("suit_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<SuitPieceItem> SUIT_BOOTS = piece("suit_boots", ArmorItem.Type.BOOTS);

    public static final Map<SuitModule, DeferredItem<SuitModuleItem>> MODULES = new EnumMap<>(SuitModule.class);

    static {
        for (SuitModule module : SuitModule.values()) {
            MODULES.put(module, ITEMS.register(module.itemName(),
                    () -> new SuitModuleItem(module, new Item.Properties().stacksTo(1))));
        }
    }

    public static final DeferredItem<BlockItem> SUIT_GANTRY =
            ITEMS.registerSimpleBlockItem("suit_gantry", ModBlocks.SUIT_GANTRY);
    public static final DeferredItem<BlockItem> GANTRY_ARM =
            ITEMS.registerSimpleBlockItem("gantry_arm", ModBlocks.GANTRY_ARM);
    public static final DeferredItem<BlockItem> SMALL_ARM =
            ITEMS.registerSimpleBlockItem("small_gantry_arm", ModBlocks.SMALL_ARM);
    public static final DeferredItem<BlockItem> SUIT_STATION =
            ITEMS.registerSimpleBlockItem("suit_station", ModBlocks.SUIT_STATION);
    public static final DeferredItem<BlockItem> REPAIR_TABLE =
            ITEMS.registerSimpleBlockItem("repair_table", ModBlocks.REPAIR_TABLE);

    private static DeferredItem<SuitPieceItem> piece(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new SuitPieceItem(ModContent.SUIT_MATERIAL, type,
                new Item.Properties().stacksTo(1)));
    }

    public static List<ItemStack> creativeItems() {
        List<ItemStack> list = new ArrayList<>();
        list.add(new ItemStack(SUIT_CASE.get()));
        list.add(new ItemStack(ARC_BRACELET.get()));
        list.add(new ItemStack(SUIT_GANTRY.get()));
        list.add(new ItemStack(GANTRY_ARM.get()));
        list.add(new ItemStack(SMALL_ARM.get()));
        list.add(new ItemStack(SUIT_STATION.get()));
        list.add(new ItemStack(REPAIR_TABLE.get()));
        MODULES.values().forEach(item -> list.add(new ItemStack(item.get())));
        return list;
    }

    private ModItems() {
    }
}
