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
import com.htdg9000.ironmod.registry.ModItems;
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
    private static final String[] TAB_KEYS = {"modules", "customize"};
    /** El objeto que se dibuja atenuado en cada hueco vacio. */
    private static final SuitModule[] HINTS = {SuitModule.VISOR, SuitModule.PLATING,
            SuitModule.STEALTH_DRONE, SuitModule.BLASTER, SuitModule.THRUSTER};

    private static final int SWATCH = 16;
    private static final int COLUMNS = 12;
    private static final int SWATCH_X = 64;
    private static final int SWATCH_Y = 158;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int ACCENT = 0xFFE8C46E;
    private static final int SHADE = 0xA0101014;

    private int tab = 0;
    private int piece = -1;
    private int zone = 0;
    private EditBox hex;
    private Button apply;
    private ArmorStand preview;

    public SuitStationScreen(SuitStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 320;
        imageHeight = 236;
    }

    @Override
    protected void init() {
        super.init();
        hex = new EditBox(font, leftPos + 96, topPos + 196, 72, 16, Component.translatable("gui.ironmod.hex"));
        hex.setMaxLength(7);
        hex.setHint(Component.literal("#RRGGBB"));
        hex.setFilter(text -> text.matches("#?[0-9a-fA-F]{0,6}"));
        addRenderableWidget(hex);
        apply = addRenderableWidget(Button.builder(Component.translatable("gui.ironmod.apply"), button -> applyHex())
                .bounds(leftPos + 172, topPos + 195, 52, 18).build());
        showTab(tab);
    }

    /** 0 = modulos, 1 = personalizar. */
    public void showTab(int next) {
        tab = next;
        menu.showSlots(tab == 0);
        hex.visible = tab == 1;
        hex.setFocused(false);
        apply.visible = tab == 1;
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

    // ------------------------------------------------------------------ zonas pulsables

    private int tabX(int index) {
        return leftPos + 72 + index * 90;
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TAB_KEYS.length; i++) {
            if (inside(mouseX, mouseY, tabX(i), topPos + 2, 86, 14)) {
                showTab(i);
                return true;
            }
        }
        if (tab == 1) {
            for (int i = 0; i < PIECE_KEYS.length; i++) {
                if (inside(mouseX, mouseY, leftPos + 24, topPos + 30 + i * 18, 80, 14)) {
                    piece = i - 1;
                    return true;
                }
            }
            for (int i = 0; i < ZONE_KEYS.length; i++) {
                if (inside(mouseX, mouseY, leftPos + 216, topPos + 48 + i * 18, 80, 14)) {
                    zone = i;
                    return true;
                }
            }
            for (int i = 0; i < PALETTE.length; i++) {
                if (inside(mouseX, mouseY, leftPos + SWATCH_X + (i % COLUMNS) * SWATCH,
                        topPos + SWATCH_Y + (i / COLUMNS) * SWATCH, SWATCH, SWATCH)) {
                    paint(PALETTE[i]);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Los huecos quedan fuera del panel clasico: un clic alli no tira el objeto. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
        return false;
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

    // ------------------------------------------------------------------ dibujo

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    /** Sin desenfoque: el mundo se sigue viendo detras. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x70000000);
        renderBg(graphics, partialTick, mouseX, mouseY);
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

    private void box(GuiGraphics graphics, int x, int y, int width, int height, boolean selected) {
        graphics.fill(x, y, x + width, y + height, selected ? ACCENT : 0xFF55555C);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xF0101014);
    }

    private void option(GuiGraphics graphics, Component text, int x, int y, int width, boolean selected,
                        int mouseX, int mouseY) {
        box(graphics, x, y, width, 14, selected || inside(mouseX, mouseY, x, y, width, 14));
        graphics.drawCenteredString(font, text, x + width / 2, y + 3, selected ? ACCENT : TEXT);
    }

    private void bar(GuiGraphics graphics, int x, int value, int max, int color) {
        int top = topPos + 22;
        int height = 118;
        box(graphics, x, top, 8, height, false);
        int filled = max <= 0 ? 0 : (height - 2) * Math.min(value, max) / max;
        graphics.fill(x + 1, top + height - 1 - filled, x + 7, top + height - 1, color);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < TAB_KEYS.length; i++) {
            option(graphics, Component.translatable("gui.ironmod.tab." + TAB_KEYS[i]),
                    tabX(i), topPos + 2, 86, tab == i, mouseX, mouseY);
        }
        renderPreview(graphics, mouseX, mouseY);
        renderBars(graphics);
        if (!menu.isLocked()) {
            Slot caseSlot = menu.slots.get(0);
            box(graphics, leftPos + caseSlot.x - 1, topPos + caseSlot.y - 1, 18, 18, !caseSlot.hasItem());
        }
        if (tab == 0) {
            renderModules(graphics);
        } else {
            renderColors(graphics, mouseX, mouseY);
        }
    }

    private void renderModules(GuiGraphics graphics) {
        for (ModuleSlot slot : ModuleSlot.values()) {
            int i = slot.ordinal();
            Slot menuSlot = menu.slots.get(1 + i);
            int x = leftPos + menuSlot.x;
            int y = topPos + menuSlot.y;
            boolean left = menuSlot.x < imageWidth / 2;
            Component label = Component.translatable("gui.ironmod.module." + slot.key());
            int textX = left ? x + 18 - font.width(label) : x - 2;
            graphics.fill(textX - 3, y - 13, textX + font.width(label) + 3, y - 3, SHADE);
            graphics.drawString(font, label, textX, y - 12, TEXT, false);
            box(graphics, x - 2, y - 2, 20, 20, menuSlot.hasItem());
            if (!menuSlot.hasItem()) {
                graphics.renderFakeItem(new ItemStack(ModItems.MODULES.get(HINTS[i]).get()), x, y);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x, y, x + 16, y + 16, 0xC0101014);
                graphics.pose().popPose();
            }
        }
        graphics.fill(leftPos + 76, topPos + 152, leftPos + 244, topPos + 234, SHADE);
        for (Slot slot : menu.slots) {
            if (slot.index > ModuleSlot.values().length) {
                box(graphics, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, false);
            }
        }
    }

    private void renderColors(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < PIECE_KEYS.length; i++) {
            option(graphics, Component.translatable("gui.ironmod.piece." + PIECE_KEYS[i]),
                    leftPos + 24, topPos + 30 + i * 18, 80, piece == i - 1, mouseX, mouseY);
        }
        for (int i = 0; i < ZONE_KEYS.length; i++) {
            option(graphics, Component.translatable("gui.ironmod.zone." + ZONE_KEYS[i]),
                    leftPos + 216, topPos + 48 + i * 18, 80, zone == i, mouseX, mouseY);
        }
        for (int i = 0; i < PALETTE.length; i++) {
            int x = leftPos + SWATCH_X + (i % COLUMNS) * SWATCH;
            int y = topPos + SWATCH_Y + (i / COLUMNS) * SWATCH;
            graphics.fill(x, y, x + SWATCH, y + SWATCH,
                    inside(mouseX, mouseY, x, y, SWATCH, SWATCH) ? TEXT : 0xFF101014);
            graphics.fill(x + 1, y + 1, x + SWATCH - 1, y + SWATCH - 1, 0xFF000000 | PALETTE[i]);
        }
    }

    private void renderBars(GuiGraphics graphics) {
        if (!menu.hasCase()) {
            return;
        }
        SuitData data = SuitCaseItem.data(menu.caseStack());
        // Los modulos estan en las ranuras, asi que los maximos se calculan desde ellas
        int maxIntegrity = SuitData.BASE_INTEGRITY + (chestHas(SuitModule.PLATING) ? SuitData.PLATING_BONUS : 0);
        int maxEnergy = SuitData.BASE_ENERGY + (chestHas(SuitModule.BATTERY) ? SuitData.BATTERY_BONUS : 0);
        bar(graphics, leftPos + 6, data.integrity(), maxIntegrity, 0xFFD9534F);
        bar(graphics, leftPos + 306, data.energy(), maxEnergy, ACCENT);
        graphics.drawString(font, "\u2764 " + Math.min(data.integrity(), maxIntegrity), leftPos + 2, topPos + 143,
                TEXT, true);
        String energy = "\u26A1 " + Math.min(data.energy(), maxEnergy);
        graphics.drawString(font, energy, leftPos + 318 - font.width(energy), topPos + 143, TEXT, true);
    }

    private void renderPreview(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!menu.hasCase() || minecraft == null || minecraft.level == null) {
            graphics.drawCenteredString(font, Component.translatable("gui.ironmod.slot.case"),
                    leftPos + 160, topPos + 70, 0xFFB0B0B8);
            return;
        }
        if (preview == null) {
            preview = new ArmorStand(minecraft.level, 0, 0, 0);
            preview.setInvisible(true); // solo la armadura, sin el soporte
        }
        SuitData data = SuitCaseItem.data(menu.caseStack());
        for (EquipmentSlot slot : ARMOR) {
            ItemStack wanted = SuitManager.makePiece(slot, data);
            if (!ItemStack.matches(preview.getItemBySlot(slot), wanted)) {
                preview.setItemSlot(slot, wanted);
            }
        }
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                leftPos + 116, topPos + 20, leftPos + 204, topPos + 130,
                52, 0.0625F, mouseX, mouseY, preview);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Sin titulos: las pestanas ya lo dicen todo
    }

    private boolean chestHas(SuitModule module) {
        ItemStack stack = menu.slots.get(1 + ModuleSlot.CHEST.ordinal()).getItem();
        return stack.getItem() instanceof SuitModuleItem item && item.module() == module;
    }
}
