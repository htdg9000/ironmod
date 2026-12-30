package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitModuleItem;
import com.htdg9000.ironmod.menu.SuitStationMenu;
import com.htdg9000.ironmod.network.ColorPayload;
import com.htdg9000.ironmod.suit.ModuleSlot;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class SuitStationScreen extends AbstractContainerScreen<SuitStationMenu> {
    private static final int[] PALETTE = {
            0xB98F45, 0xD9B45B, 0xC46A45, 0x8B8F94, 0x4C5258, 0x23262B, 0xE9E6DC, 0x8E1F2B,
            0xD6372E, 0xE8772E, 0xF2C230, 0x5E9B34, 0x2F6B45, 0x2A8C8C, 0x3C6FD1, 0x23356B,
            0x6B3FA0, 0xC052B0, 0xE88FA8, 0x7A5230, 0x7FF0E6, 0xFFFFFF, 0xFFE9A8, 0x101010
    };
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final String[] PIECE_KEYS = {"all", "head", "chest", "legs", "feet"};
    private static final String[] ZONE_KEYS = {"primary", "secondary", "lights"};

    private static final int RIGHT_X = 108;
    private static final int SWATCH_Y = 62;
    private static final int SWATCH = 16;

    private int piece = -1;
    private int zone = 0;
    private EditBox hex;
    private ArmorStand preview;

    public SuitStationScreen(SuitStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 248;
        imageHeight = 236;
        inventoryLabelX = SuitStationMenu.INVENTORY_X;
        inventoryLabelY = 143;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(pieceLabel(), button -> {
            piece = piece == SuitData.PIECES - 1 ? -1 : piece + 1;
            button.setMessage(pieceLabel());
        }).bounds(leftPos + RIGHT_X, topPos + 18, 128, 18).build());
        addRenderableWidget(Button.builder(zoneLabel(), button -> {
            zone = (zone + 1) % SuitData.ZONES;
            button.setMessage(zoneLabel());
        }).bounds(leftPos + RIGHT_X, topPos + 39, 128, 18).build());

        hex = new EditBox(font, leftPos + RIGHT_X, topPos + 116, 72, 16, Component.translatable("gui.ironmod.hex"));
        hex.setMaxLength(7);
        hex.setHint(Component.literal("#RRGGBB"));
        hex.setFilter(text -> text.matches("#?[0-9a-fA-F]{0,6}"));
        addRenderableWidget(hex);
        addRenderableWidget(Button.builder(Component.translatable("gui.ironmod.apply"), button -> applyHex())
                .bounds(leftPos + RIGHT_X + 76, topPos + 115, 52, 18).build());
    }

    private Component pieceLabel() {
        return Component.translatable("gui.ironmod.piece",
                Component.translatable("gui.ironmod.piece." + PIECE_KEYS[piece + 1]));
    }

    private Component zoneLabel() {
        return Component.translatable("gui.ironmod.zone",
                Component.translatable("gui.ironmod.zone." + ZONE_KEYS[zone]));
    }

    private void paint(int color) {
        if (menu.hasCase()) {
            PacketDistributor.sendToServer(new ColorPayload(menu.containerId, piece, zone, color));
        }
    }

    private void applyHex() {
        String text = hex.getValue().replace("#", "");
        if (text.length() == 6) {
            paint(Integer.parseInt(text.toUpperCase(Locale.ROOT), 16));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < PALETTE.length; i++) {
            int x = leftPos + RIGHT_X + (i % 8) * SWATCH;
            int y = topPos + SWATCH_Y + (i / 8) * SWATCH;
            if (mouseX >= x && mouseX < x + SWATCH && mouseY >= y && mouseY < y + SWATCH) {
                paint(PALETTE[i]);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Mientras se escribe el color, la tecla del inventario no cierra la pantalla
        if (hex != null && hex.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            if (keyCode == GLFW.GLFW_KEY_ENTER) {
                applyHex();
            } else {
                hex.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            int index = menu.slots.indexOf(hoveredSlot);
            if (index == 0) {
                graphics.renderTooltip(font, Component.translatable("gui.ironmod.slot.case"), mouseX, mouseY);
            } else if (index <= ModuleSlot.values().length) {
                graphics.renderTooltip(font, Component.translatable(
                        "gui.ironmod.slot." + ModuleSlot.values()[index - 1].key()), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiStyle.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiStyle.slot(graphics, leftPos, topPos, slot);
        }
        // Inicial de cada hueco de modulo vacio
        for (ModuleSlot slot : ModuleSlot.values()) {
            Slot menuSlot = menu.slots.get(1 + slot.ordinal());
            if (!menuSlot.hasItem()) {
                graphics.drawCenteredString(font, Component.translatable("gui.ironmod.short." + slot.key()),
                        leftPos + menuSlot.x + 8, topPos + menuSlot.y + 4, 0xFFD9C9A3);
            }
        }

        graphics.fill(leftPos + 8, topPos + 18, leftPos + 72, topPos + 118, 0xFF2B2F36);
        renderPreview(graphics, mouseX, mouseY);

        for (int i = 0; i < PALETTE.length; i++) {
            int x = leftPos + RIGHT_X + (i % 8) * SWATCH;
            int y = topPos + SWATCH_Y + (i / 8) * SWATCH;
            boolean hovered = mouseX >= x && mouseX < x + SWATCH && mouseY >= y && mouseY < y + SWATCH;
            graphics.fill(x, y, x + SWATCH, y + SWATCH, hovered ? 0xFFFFFFFF : 0xFF3A2C17);
            graphics.fill(x + 1, y + 1, x + SWATCH - 1, y + SWATCH - 1, 0xFF000000 | PALETTE[i]);
        }
    }

    private void renderPreview(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!menu.hasCase() || minecraft == null || minecraft.level == null) {
            graphics.drawCenteredString(font, "?", leftPos + 40, topPos + 64, 0xFF8B8F94);
            return;
        }
        if (preview == null) {
            preview = new ArmorStand(minecraft.level, 0, 0, 0);
        }
        SuitData data = SuitCaseItem.data(menu.caseStack());
        for (EquipmentSlot slot : ARMOR) {
            ItemStack wanted = SuitManager.makePiece(slot, data);
            if (!ItemStack.matches(preview.getItemBySlot(slot), wanted)) {
                preview.setItemSlot(slot, wanted);
            }
        }
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                leftPos + 8, topPos + 18, leftPos + 72, topPos + 118,
                40, 0.0625F, mouseX, mouseY, preview);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, GuiStyle.TEXT, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiStyle.TEXT, false);
        if (menu.hasCase()) {
            SuitData data = SuitCaseItem.data(menu.caseStack());
            // Los modulos estan en las ranuras, asi que los maximos se calculan desde ellas
            int maxIntegrity = SuitData.BASE_INTEGRITY + (chestHas(SuitModule.PLATING) ? SuitData.PLATING_BONUS : 0);
            int maxEnergy = SuitData.BASE_ENERGY + (chestHas(SuitModule.BATTERY) ? SuitData.BATTERY_BONUS : 0);
            graphics.drawString(font, "\u2764 " + Math.min(data.integrity(), maxIntegrity) + "/" + maxIntegrity,
                    8, 121, 0xFF8E1F2B, false);
            graphics.drawString(font, "\u26A1 " + Math.min(data.energy(), maxEnergy) + "/" + maxEnergy,
                    8, 131, 0xFF23356B, false);
        }
    }

    private boolean chestHas(SuitModule module) {
        ItemStack stack = menu.slots.get(1 + ModuleSlot.CHEST.ordinal()).getItem();
        return stack.getItem() instanceof SuitModuleItem item && item.module() == module;
    }
}
