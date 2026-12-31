package com.htdg9000.ironmod.registry;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.menu.GearMenu;
import com.htdg9000.ironmod.menu.SuitStationMenu;
import com.htdg9000.ironmod.suit.PlayerGear;
import com.htdg9000.ironmod.suit.SuitData;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.Map;

/** Componentes, datos del jugador, material de armadura, menus y pestana creativa. */
public final class ModContent {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, IronMod.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, IronMod.MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, IronMod.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, IronMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IronMod.MODID);

    /** Todo lo que define un traje: colores, modulos, resistencia y energia. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SuitData>> SUIT_DATA =
            COMPONENTS.register("suit_data", () -> DataComponentType.<SuitData>builder()
                    .persistent(SuitData.CODEC)
                    .networkSynchronized(SuitData.STREAM_CODEC)
                    .build());

    /** Carga de la pulsera de rayos. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE =
            COMPONENTS.register("charge", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerGear>> GEAR =
            ATTACHMENTS.register("gear", () -> AttachmentType.serializable(PlayerGear::new).copyOnDeath().build());

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SUIT_MATERIAL =
            ARMOR_MATERIALS.register("suit", () -> new ArmorMaterial(
                    Map.of(ArmorItem.Type.HELMET, 3,
                            ArmorItem.Type.CHESTPLATE, 8,
                            ArmorItem.Type.LEGGINGS, 6,
                            ArmorItem.Type.BOOTS, 3,
                            ArmorItem.Type.BODY, 8),
                    0,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.EMPTY,
                    // El orden de las capas coincide con las zonas de color
                    List.of(new ArmorMaterial.Layer(IronMod.id("suit"), "_primary", false),
                            new ArmorMaterial.Layer(IronMod.id("suit"), "_secondary", false),
                            new ArmorMaterial.Layer(IronMod.id("suit"), "_lights", false),
                            // Fondo oscuro, sin tinte
                            new ArmorMaterial.Layer(IronMod.id("suit"), "_base", false),
                            // Brillo y sombra metalicos, derivados del color principal
                            new ArmorMaterial.Layer(IronMod.id("suit"), "_shine", false),
                            new ArmorMaterial.Layer(IronMod.id("suit"), "_shade", false)),
                    2.0F,
                    0.0F));

    public static final DeferredHolder<MenuType<?>, MenuType<SuitStationMenu>> STATION_MENU =
            MENUS.register("suit_station", () -> new MenuType<>(SuitStationMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<SuitStationMenu>> GANTRY_MENU =
            MENUS.register("suit_gantry",
                    () -> new MenuType<>(SuitStationMenu::gantryClient, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<GearMenu>> GEAR_MENU =
            MENUS.register("gear", () -> new MenuType<>(GearMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ironmod"))
                    .icon(() -> new ItemStack(ModItems.SUIT_CASE.get()))
                    .displayItems((parameters, output) -> ModItems.creativeItems().forEach(output::accept))
                    .build());

    private ModContent() {
    }
}
