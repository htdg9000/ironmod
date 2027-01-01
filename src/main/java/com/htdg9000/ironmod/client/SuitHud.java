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
            gauge(graphics, minecraft, HudSettings.INTEGRITY, (float) data.integrity() / data.maxIntegrity());
            gauge(graphics, minecraft, HudSettings.ENERGY, (float) data.energy() / data.maxEnergy());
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

    private static void gauge(GuiGraphics graphics, Minecraft minecraft, HudSettings hud, float amount) {
        float fill = HudSettings.clamp(amount, 0, 1);
        if (hud.style == 0) {
            int x = Math.round(hud.x * (graphics.guiWidth() - hud.width - 2)) + 1;
            int y = Math.round(hud.y * (graphics.guiHeight() - hud.height - 2)) + 1;
            bar(graphics, hud, x, y, hud.width, hud.height, fill, true);
            return;
        }
        // En horizontal: en la primera fila libre sobre la columna elegida
        boolean health = hud.style == 1;
        int x = graphics.guiWidth() / 2 + (health ? -91 : 10);
        int row = health ? minecraft.gui.leftHeight : minecraft.gui.rightHeight;
        bar(graphics, hud, x, graphics.guiHeight() - row + 3, 81, 5, fill, false);
        // La siguiente barra de esa columna va encima
        if (health) {
            minecraft.gui.leftHeight += 8;
        } else {
            minecraft.gui.rightHeight += 8;
        }
    }

    static void bar(GuiGraphics graphics, HudSettings hud, int x, int y, int width, int height, float fill,
                    boolean vertical) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF1A130B);
        graphics.fill(x, y, x + width, y + height, 0xFF2B2621);
        if (vertical) {
            int level = Math.round(height * fill);
            graphics.fill(x, y + height - level, x + width, y + height, hud.color);
            graphics.fill(x, y + height - level, x + Math.max(1, width / 3), y + height, hud.shine);
        } else {
            int level = Math.round(width * fill);
            graphics.fill(x, y, x + level, y + height, hud.color);
            graphics.fill(x, y, x + level, y + Math.max(1, height / 3), hud.shine);
        }
    }

    private static int line(GuiGraphics graphics, Component text, int y, int color) {
        graphics.drawString(Minecraft.getInstance().font, text, 6, y, color, true);
        return y + 10;
    }

    private SuitHud() {
    }
}
