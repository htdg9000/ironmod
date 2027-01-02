package com.htdg9000.ironmod;

import com.htdg9000.ironmod.network.ModNetwork;
import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.htdg9000.ironmod.registry.ModBlocks;
import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModEntities;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitEvents;
import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(IronMod.MODID)
public class IronMod {
    public static final String MODID = "ironmod";

    public IronMod(IEventBus modBus) {
        ModContent.COMPONENTS.register(modBus);
        ModContent.ATTACHMENTS.register(modBus);
        ModContent.ARMOR_MATERIALS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.TYPES.register(modBus);
        ModContent.MENUS.register(modBus);
        ModEntities.TYPES.register(modBus);
        ModContent.TABS.register(modBus);

        modBus.addListener(ModNetwork::register);
        modBus.addListener(this::commonSetup);
        SuitEvents.register(NeoForge.EVENT_BUS);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Impacto de estres de la mesa de reparacion (4 SU por RPM)
        event.enqueueWork(() -> BlockStressValues.IMPACTS.register(ModBlocks.REPAIR_TABLE.get(), () -> 4.0));
        event.enqueueWork(() -> BlockStressValues.IMPACTS.register(ModBlocks.GANTRY_ARM.get(), () -> 2.0));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
