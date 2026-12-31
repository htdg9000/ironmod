package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.item.ArcBraceletItem;
import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public final class SuitHud {
    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.screen instanceof SuitStationScreen) {
            return;
        }
        GearSyncPayload state = ClientGearState.get(player.getId());
        if (state == null) {
            return;
        }
        int y = 6;
        if (state.suit().isPresent()) {
            SuitData data = state.suit().get();
            y = line(graphics, Component.translatable("tooltip.ironmod.integrity",
                    data.integrity(), data.maxIntegrity()), y, 0xFFFFC9C9);
            y = line(graphics, Component.translatable("tooltip.ironmod.energy",
                    data.energy(), data.maxEnergy()), y, 0xFF9FE8FF);
            if (data.has(SuitModule.VISOR)) {
                double dx = player.getX() - player.xOld;
                double dy = player.getY() - player.yOld;
                double dz = player.getZ() - player.zOld;
                int speed = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz) * 20);
                y = line(graphics, Component.translatable("hud.ironmod.visor",
                        (int) Math.floor(player.getY()), speed), y, 0xFFCFFFCF);
            }
            if (state.stealth()) {
                line(graphics, Component.translatable("hud.ironmod.stealth"), y, 0xFFD6B8FF);
            }
        } else if (state.gauntlet() && state.artifact().is(ModItems.ARC_BRACELET.get())) {
            line(graphics, Component.translatable("tooltip.ironmod.energy",
                    ArcBraceletItem.charge(state.artifact()), ArcBraceletItem.MAX_CHARGE), y, 0xFF9FE8FF);
        }
    }

    private static int line(GuiGraphics graphics, Component text, int y, int color) {
        graphics.drawString(Minecraft.getInstance().font, text, 6, y, color, true);
        return y + 10;
    }

    private SuitHud() {
    }
}
