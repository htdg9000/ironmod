package com.htdg9000.ironmod.ponder;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.registry.ModBlocks;
import com.htdg9000.ironmod.registry.ModItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class ModPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return IronMod.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.addStoryBoard(ModItems.SUIT_CASE.getId(), "suit_case", ModScenes::suitCase);
        helper.addStoryBoard(ModBlocks.SUIT_STATION.getId(), "suit_station", ModScenes::suitStation);
        helper.addStoryBoard(ModBlocks.REPAIR_TABLE.getId(), "repair_table", ModScenes::repairTable);
    }
}
