package com.htdg9000.ironmod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

/** Paneles de estilo laton dibujados sin texturas. */
final class GuiStyle {
    static final int TEXT = 0xFF3A2C17;

    static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF3A2C17);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFE6C77A);
        graphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, 0xFFD9C9A3);
    }

    static void slot(GuiGraphics graphics, int left, int top, Slot slot) {
        int x = left + slot.x - 1;
        int y = top + slot.y - 1;
        graphics.fill(x, y, x + 18, y + 18, 0xFF5B4A2E);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF9C8B68);
    }

    private GuiStyle() {
    }
}
