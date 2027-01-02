package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitModuleItem;
import com.htdg9000.ironmod.menu.SuitStationMenu;
import com.htdg9000.ironmod.network.DeviceModePayload;
import com.htdg9000.ironmod.network.ColorPayload;
import com.htdg9000.ironmod.suit.ModuleSlot;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
import net.minecraft.client.gui.GuiGraphics;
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

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SuitStationScreen extends AbstractContainerScreen<SuitStationMenu> {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final String[] PIECE_KEYS = {"all", "head", "chest", "legs", "feet", "cannons", "thrusters", "drone"};
    private static final String[] ZONE_KEYS = {"primary", "secondary", "lights"};
    private static final String[] TAB_KEYS = {"modules", "customize", "extras"};
    /** El objeto que se dibuja atenuado en cada hueco vacio. */
    private static final SuitModule[] HINTS = {SuitModule.VISOR, SuitModule.PLATING,
            SuitModule.STEALTH_DRONE, SuitModule.BLASTER, SuitModule.THRUSTER, SuitModule.SPY_DRONE, null};

    private static final int[] PALETTE = {
            0xF9C552, 0xB98F45, 0xC46A45, 0x7A5230,
            0xD6372E, 0x8E1F2B, 0xE8772E, 0xF2C230,
            0x5E9B34, 0x2F6B45, 0x2A8C8C, 0x7FF0E6,
            0x3C6FD1, 0x23356B, 0x6B3FA0, 0xC052B0,
            0xE88FA8, 0xEBFFFA, 0xFFFFFF, 0xFFE9A8,
            0xACB0B6, 0x4C5258, 0x23262B, 0x101010
    };
    private static final int SWATCH = 12;
    private static final int SWATCH_X = 56;
    private static final int SWATCH_Y = 158;
    private static final int WHEEL_SIZE = 64;
    private static final int WHEEL_X = 114;
    private static final int WHEEL_Y = 162;
    private static final int VALUE_X = 187;
    private static final int RESET_X = 206;
    private static final int RESET_Y = 208;
    private static final int TEXT = 0xFFF4EBDD;
    private static final int MUTED = 0xFFB9AC98;
    private static final int ACCENT = 0xFFE8C46E;
    private static final int BRASS = 0xFF9C7434;
    private static final int OUTLINE = 0xFF1A130B;
    private static final int PANEL = 0xE61D1916;
    private static ResourceLocation wheel;

    private static final String[] STYLE_KEYS = {"vertical", "health", "food"};
    private static final String[] HUD_BARS = {"energy", "integrity"};
    /** Pantalla en miniatura donde se coloca la barra. */
    private static final int MINI_X = 80;
    private static final int MINI_Y = 48;
    private static final int MINI_W = 160;
    private static final int MINI_H = 90;

    private int tab = 0;
    /** Dentro de personalizar: ajustes del indicador de energia en vez de los colores. */
    private boolean energyHud;
    /** Hueco cuyo aparato se esta ajustando. */
    private ModuleSlot selected = ModuleSlot.ARMS;
    private static final int[] CANNON_MODES = {SuitData.CANNON_AUTO, SuitData.CANNON_OUT, SuitData.CANNON_KEY};
    private static final String[] CANNON_KEYS = {"auto", "out", "key"};
    /** Barra que se esta ajustando. */
    private HudSettings hud = HudSettings.ENERGY;
    private int piece = -1;
    private int zone = 0;
    private ArmorStand preview;
    private float hue;
    private float saturation;
    private float value = 1;
    /** Ultimo color recibido del maletin; -1 obliga a releerlo. */
    private int seen = -1;
    /** Color elegido pendiente de enviar; -1 si no hay. */
    private int pending = -1;
    /** 0 = nada, 1 = rueda, 2 = barra de brillo. */
    private int dragging = 0;

    public SuitStationScreen(SuitStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 320;
        imageHeight = 236;
    }

    @Override
    protected void init() {
        super.init();
        showTab(tab);
    }

    /** 0 = modulos, 1 = personalizar, 2 = opciones extra. */
    public void showTab(int next) {
        tab = next;
        energyHud = false;
        menu.showSlots(tab == 0);
        dragging = 0;
        seen = -1;
    }

    public void showDevices() {
        showDevices(ModuleSlot.ARMS);
    }

    public void showDevices(ModuleSlot slot) {
        showTab(2);
        selected = slot;
    }

    /** El aparato plegable que hay en ese hueco, o {@code null}. */
    private SuitData.Device device(ModuleSlot slot) {
        // Los modulos estan en las ranuras, no en el maletin
        if (!menu.hasCase() || !(menu.slots.get(1 + slot.ordinal()).getItem().getItem() instanceof SuitModuleItem item)) {
            return null;
        }
        return switch (item.module()) {
            case BLASTER, HEAVY_BLASTER -> SuitData.Device.CANNONS;
            case THRUSTER, MEGA_THRUSTER -> SuitData.Device.THRUSTERS;
            default -> null;
        };
    }

    /** El hueco elegido, o el primero con algo que ajustar. */
    private ModuleSlot shown() {
        if (hasOptions(selected)) {
            return selected;
        }
        for (ModuleSlot slot : ModuleSlot.values()) {
            if (hasOptions(slot)) {
                return slot;
            }
        }
        return null;
    }

    private List<ModuleSlot> installed() {
        List<ModuleSlot> slots = new ArrayList<>();
        for (ModuleSlot slot : ModuleSlot.values()) {
            if (!menu.slots.get(1 + slot.ordinal()).getItem().isEmpty()) {
                slots.add(slot);
            }
        }
        return slots;
    }

    private int extraX(int index, int count) {
        return leftPos + 160 - (count * 24 - 4) / 2 + index * 24;
    }

    private boolean clickExtras(double mouseX, double mouseY) {
        List<ModuleSlot> installed = installed();
        for (int i = 0; i < installed.size(); i++) {
            if (hasOptions(installed.get(i))
                    && inside(mouseX, mouseY, extraX(i, installed.size()), topPos + 147, 20, 20)) {
                selected = installed.get(i);
                playClick();
                return true;
            }
        }
        ModuleSlot shown = shown();
        if (shown == null) {
            return false;
        }
        if (device(shown) == null) {
            if (inside(mouseX, mouseY, leftPos + FEED_X, topPos + FEED_Y, FEED_W, FEED_H)) {
                dragging = 4;
                placeFeed(mouseX, mouseY);
                playClick();
                return true;
            }
            return false;
        }
        for (int i = 0; i < CANNON_MODES.length; i++) {
            if (inside(mouseX, mouseY, leftPos + 80, topPos + 185 + i * 16, 160, 15)) {
                PacketDistributor.sendToServer(new DeviceModePayload(menu.containerId, device(shown).ordinal(),
                        CANNON_MODES[i]));
                playClick();
                return true;
            }
        }
        return false;
    }

    /** Los augments puestos, en fila; sombreados los que no tienen nada que ajustar. */
    private void renderExtras(GuiGraphics graphics, int mouseX, int mouseY) {
        List<ModuleSlot> installed = installed();
        ModuleSlot shown = shown();
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < installed.size(); i++) {
            ItemStack stack = menu.slots.get(1 + installed.get(i).ordinal()).getItem();
            boolean options = hasOptions(installed.get(i));
            int x = extraX(i, installed.size());
            box(graphics, x, topPos + 147, 20, 20, installed.get(i) == shown);
            graphics.renderFakeItem(stack, x + 2, topPos + 149);
            if (!options) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x + 2, topPos + 149, x + 18, topPos + 165, 0xC0101014);
                graphics.pose().popPose();
            }
            if (inside(mouseX, mouseY, x, topPos + 147, 20, 20)) {
                hovered = stack;
            }
        }
        panel(graphics, leftPos + 72, topPos + 170, 176, 66);
        SuitData.Device device = shown == null ? null : device(shown);
        Component title = Component.translatable(shown == null ? "gui.ironmod.extras.none"
                : device == null ? "gui.ironmod.drone.camera"
                : device == SuitData.Device.CANNONS ? "gui.ironmod.cannons" : "gui.ironmod.thrusters");
        graphics.drawString(font, title, leftPos + 160 - font.width(title) / 2, topPos + 175, ACCENT, false);
        if (device != null) {
            int mode = SuitCaseItem.data(menu.caseStack()).mode(device);
            for (int i = 0; i < CANNON_MODES.length; i++) {
                Component text = Component.translatable("gui.ironmod.cannons." + CANNON_KEYS[i],
                        ClientInput.foldKeyName());
                option(graphics, text, leftPos + 80, topPos + 185 + i * 16, 160, 15, mode == CANNON_MODES[i],
                        mouseX, mouseY);
            }
        }
        if (shown != null && device == null) {
            renderFeedPlace(graphics);
        }
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered.getHoverName(), mouseX, mouseY);
        }
    }

    /** Lo que se puede pintar: el traje y los aparatos que lleve puestos. Los indices van desde -1. */
    private List<Integer> paintable() {
        List<Integer> pieces = new ArrayList<>(List.of(-1, 0, 1, 2, 3));
        if (device(ModuleSlot.ARMS) != null) {
            pieces.add(SuitData.CANNON_PIECE);
        }
        if (device(ModuleSlot.FEET) != null) {
            pieces.add(SuitData.THRUSTER_PIECE);
        }
        if (!menu.slots.get(1 + ModuleSlot.SHOULDERS.ordinal()).getItem().isEmpty()) {
            pieces.add(SuitData.DRONE_PIECE);
        }
        return pieces;
    }

    /** Ajustes extra: los aparatos que se pliegan y la camara del cuerpo del dron. */
    private boolean hasOptions(ModuleSlot slot) {
        return device(slot) != null || slot == ModuleSlot.SHOULDERS && menu.hasCase()
                && menu.slots.get(1 + slot.ordinal()).getItem().getItem() instanceof SuitModuleItem item
                && item.module() == SuitModule.SPY_DRONE;
    }

    /** Pantalla en miniatura donde se coloca la ventana del cuerpo. */
    private static final int FEED_X = 112;
    private static final int FEED_Y = 183;
    private static final int FEED_W = 96;
    private static final int FEED_H = 50;

    private void placeFeed(double mouseX, double mouseY) {
        int width = FEED_W * 3 / 10;
        int height = FEED_H * 3 / 10;
        HudSettings.FEED.x = HudSettings.clamp((float) ((mouseX - leftPos - FEED_X - width / 2.0)
                / (FEED_W - width)), 0, 1);
        HudSettings.FEED.y = HudSettings.clamp((float) ((mouseY - topPos - FEED_Y - height / 2.0)
                / (FEED_H - height)), 0, 1);
    }

    private void renderFeedPlace(GuiGraphics graphics) {
        int x = leftPos + FEED_X;
        int y = topPos + FEED_Y;
        graphics.fill(x - 1, y - 1, x + FEED_W + 1, y + FEED_H + 1, BRASS);
        graphics.fill(x, y, x + FEED_W, y + FEED_H, 0xFF2B3440);
        int width = FEED_W * 3 / 10;
        int height = FEED_H * 3 / 10;
        int wx = x + Math.round(HudSettings.FEED.x * (FEED_W - width));
        int wy = y + Math.round(HudSettings.FEED.y * (FEED_H - height));
        graphics.fill(wx, wy, wx + width, wy + height, ACCENT);
        graphics.fill(wx + 1, wy + 1, wx + width - 1, wy + height - 1, 0xFF6FA35A);
    }

    private void paint(int target, int color) {
        if (menu.hasCase()) {
            PacketDistributor.sendToServer(new ColorPayload(menu.containerId, piece, target, color));
        }
    }

    /** Devuelve las tres zonas de la pieza elegida a sus colores de fabrica. */
    private void reset() {
        for (int i = 0; i < ZONE_KEYS.length; i++) {
            // Un aparato vuelve a llevar el color de su pieza
            paint(i, piece >= SuitData.PIECES ? SuitData.INHERIT : SuitData.defaultColor(i));
        }
        pending = -1;
        seen = -1;
    }

    /** Se envia como mucho una vez por tick mientras se arrastra. */
    private void flush() {
        if (pending >= 0) {
            paint(zone, pending);
            pending = -1;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        flush();
    }

    private int picked() {
        return java.awt.Color.HSBtoRGB(hue, saturation, value) & 0xFFFFFF;
    }

    private void pick(double mouseX, double mouseY) {
        if (dragging == 1) {
            double dx = mouseX - (leftPos + WHEEL_X + WHEEL_SIZE / 2.0);
            double dy = mouseY - (topPos + WHEEL_Y + WHEEL_SIZE / 2.0);
            hue = (float) (Math.atan2(dy, dx) / (Math.PI * 2));
            if (hue < 0) {
                hue += 1;
            }
            saturation = (float) Math.min(1, Math.sqrt(dx * dx + dy * dy) / (WHEEL_SIZE / 2.0));
        } else {
            value = (float) Math.max(0, Math.min(1, 1 - (mouseY - topPos - WHEEL_Y) / WHEEL_SIZE));
        }
        pending = picked();
    }

    /** Disco de tono y saturacion a brillo maximo; el brillo se aplica al dibujarlo. */
    private static ResourceLocation wheelTexture() {
        if (wheel == null) {
            int size = WHEEL_SIZE * 2;
            NativeImage image = new NativeImage(size, size, true);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    double dx = x + 0.5 - size / 2.0;
                    double dy = y + 0.5 - size / 2.0;
                    double distance = Math.sqrt(dx * dx + dy * dy) / (size / 2.0);
                    if (distance > 1) {
                        image.setPixelRGBA(x, y, 0);
                        continue;
                    }
                    int rgb = java.awt.Color.HSBtoRGB((float) (Math.atan2(dy, dx) / (Math.PI * 2)),
                            (float) distance, 1);
                    // NativeImage guarda los pixeles como ABGR
                    image.setPixelRGBA(x, y, 0xFF000000 | (rgb & 0x00FF00)
                            | (rgb & 0xFF) << 16 | (rgb >> 16 & 0xFF));
                }
            }
            wheel = IronMod.id("dynamic/color_wheel");
            Minecraft.getInstance().getTextureManager().register(wheel, new DynamicTexture(image));
        }
        return wheel;
    }

    public void showIntegrityHud() {
        showEnergyHud();
        hud = HudSettings.INTEGRITY;
    }

    public void showEnergyHud() {
        showTab(1);
        energyHud = true;
    }

    private boolean clickHud(double mouseX, double mouseY) {
        for (int i = 0; i < HUD_BARS.length; i++) {
            if (inside(mouseX, mouseY, leftPos + 24 + i * 92, topPos + 206, 88, 18)) {
                hud = i == 0 ? HudSettings.ENERGY : HudSettings.INTEGRITY;
                playClick();
                return true;
            }
        }
        for (int i = 0; i < STYLE_KEYS.length; i++) {
            if (inside(mouseX, mouseY, leftPos + 12 + i * 100, topPos + 24, 96, 16)) {
                hud.style = i;
                return saveHud();
            }
        }
        if (hud.style == 0) {
            if (inside(mouseX, mouseY, leftPos + MINI_X, topPos + MINI_Y, MINI_W, MINI_H)) {
                dragging = 3;
                placeBar(mouseX, mouseY);
                playClick();
                return true;
            }
            for (int row = 0; row < 2; row++) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    if (inside(mouseX, mouseY, leftPos + 160 + sign * 40 - 9, topPos + 152 + row * 22, 18, 16)) {
                        if (row == 0) {
                            hud.height = (int) HudSettings.clamp(hud.height + sign * 10, 20, 150);
                        } else {
                            hud.width = (int) HudSettings.clamp(hud.width + sign, 3, 16);
                        }
                        return saveHud();
                    }
                }
            }
        }
        if (inside(mouseX, mouseY, leftPos + 224, topPos + 206, 72, 18)) {
            energyHud = false;
            seen = -1;
            playClick();
            return true;
        }
        return false;
    }

    private boolean saveHud() {
        hud.save();
        playClick();
        return true;
    }

    private void placeBar(double mouseX, double mouseY) {
        hud.x = HudSettings.clamp((float) ((mouseX - leftPos - MINI_X) / MINI_W), 0, 1);
        hud.y = HudSettings.clamp((float) ((mouseY - topPos - MINI_Y) / MINI_H), 0, 1);
    }

    private void renderEnergyHud(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int i = 0; i < STYLE_KEYS.length; i++) {
            option(graphics, Component.translatable("gui.ironmod.hud." + STYLE_KEYS[i]),
                    leftPos + 12 + i * 100, topPos + 24, 96, 16, hud.style == i, mouseX, mouseY);
        }
        int x = leftPos + MINI_X;
        int y = topPos + MINI_Y;
        panel(graphics, x - 4, y - 4, MINI_W + 8, MINI_H + 8);
        // Referencias: barra rapida, corazones y comida
        graphics.fill(x + 50, y + MINI_H - 7, x + 110, y + MINI_H - 1, 0xFF55504A);
        graphics.fill(x + 50, y + MINI_H - 12, x + 78, y + MINI_H - 9, 0xFFD9534F);
        graphics.fill(x + 82, y + MINI_H - 12, x + 110, y + MINI_H - 9, 0xFFB07A3C);
        // Las dos barras, cada una donde este puesta; a un tercio de escala, aproximadamente
        for (HudSettings other : new HudSettings[]{HudSettings.ENERGY, HudSettings.INTEGRITY}) {
            if (other.style == 0) {
                int barWidth = Math.max(2, other.width / 2);
                int barHeight = Math.max(6, other.height / 3);
                SuitHud.bar(graphics, other, x + Math.round(other.x * (MINI_W - barWidth - 2)) + 1,
                        y + Math.round(other.y * (MINI_H - barHeight - 2)) + 1, barWidth, barHeight, 0.75F, true);
            } else {
                boolean stacked = other == HudSettings.INTEGRITY && HudSettings.ENERGY.style == other.style;
                SuitHud.bar(graphics, other, other.style == 1 ? x + 50 : x + 82,
                        y + MINI_H - (stacked ? 20 : 16), 28, 2, 0.75F, false);
            }
        }
        if (hud.style == 0) {
            for (int row = 0; row < 2; row++) {
                int rowY = topPos + 152 + row * 22;
                Component text = Component.translatable(row == 0 ? "gui.ironmod.hud.height" : "gui.ironmod.hud.width",
                        row == 0 ? hud.height : hud.width);
                graphics.drawString(font, text, leftPos + 160 - font.width(text) / 2, rowY + 4, TEXT, true);
                option(graphics, Component.literal("-"), leftPos + 111, rowY, 18, 16, false, mouseX, mouseY);
                option(graphics, Component.literal("+"), leftPos + 191, rowY, 18, 16, false, mouseX, mouseY);
            }
        }
        for (int i = 0; i < HUD_BARS.length; i++) {
            option(graphics, Component.translatable("gui.ironmod.hud." + HUD_BARS[i]), leftPos + 24 + i * 92,
                    topPos + 206, 88, 18, (hud == HudSettings.INTEGRITY) == (i == 1), mouseX, mouseY);
        }
        option(graphics, Component.translatable("gui.ironmod.hud.back"), leftPos + 224, topPos + 206, 72, 18,
                false, mouseX, mouseY);
    }

    // ------------------------------------------------------------------ zonas pulsables

    private int tabX(int index) {
        return leftPos + 27 + index * 90;
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < TAB_KEYS.length; i++) {
            if (inside(mouseX, mouseY, tabX(i), topPos + 1, 86, 16)) {
                showTab(i);
                playClick();
                return true;
            }
        }
        if (tab == 2) {
            return clickExtras(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
        }
        if (tab == 1 && energyHud) {
            return clickHud(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
        }
        if (tab == 1) {
            flush();
            if (inside(mouseX, mouseY, leftPos + 216, topPos + 114, 80, 16)) {
                energyHud = true;
                playClick();
                return true;
            }
            List<Integer> pieces = paintable();
            for (int i = 0; i < pieces.size(); i++) {
                if (inside(mouseX, mouseY, leftPos + 24, topPos + 28 + i * 13, 80, 12)) {
                    piece = pieces.get(i);
                    seen = -1;
                    playClick();
                    return true;
                }
            }
            for (int i = 0; i < ZONE_KEYS.length; i++) {
                if (inside(mouseX, mouseY, leftPos + 216, topPos + 48 + i * 18, 80, 14)) {
                    zone = i;
                    seen = -1;
                    playClick();
                    return true;
                }
            }
            if (button == 0 && menu.hasCase()) {
                double dx = mouseX - (leftPos + WHEEL_X + WHEEL_SIZE / 2.0);
                double dy = mouseY - (topPos + WHEEL_Y + WHEEL_SIZE / 2.0);
                if (dx * dx + dy * dy <= WHEEL_SIZE * WHEEL_SIZE / 4.0) {
                    dragging = 1;
                } else if (inside(mouseX, mouseY, leftPos + VALUE_X - 2, topPos + WHEEL_Y, 14, WHEEL_SIZE)) {
                    dragging = 2;
                }
                if (dragging != 0) {
                    pick(mouseX, mouseY);
                    return true;
                }
            }
            for (int i = 0; i < PALETTE.length; i++) {
                if (inside(mouseX, mouseY, leftPos + SWATCH_X + i % 4 * SWATCH,
                        topPos + SWATCH_Y + i / 4 * SWATCH, SWATCH, SWATCH)) {
                    paint(zone, PALETTE[i]);
                    seen = -1;
                    playClick();
                    return true;
                }
            }
            if (inside(mouseX, mouseY, leftPos + RESET_X, topPos + RESET_Y, 52, 18)) {
                reset();
                playClick();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Los huecos quedan fuera del panel clasico: un clic alli no tira el objeto. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
        return false;
    }

    private void playClick() {
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging == 3) {
            placeBar(mouseX, mouseY);
            return true;
        }
        if (dragging == 4) {
            placeFeed(mouseX, mouseY);
            return true;
        }
        if (dragging != 0) {
            pick(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging == 3) {
            hud.save();
        }
        if (dragging == 4) {
            HudSettings.FEED.save();
        }
        if (dragging != 0) {
            dragging = 0;
            flush();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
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

    /** Marco de laton con remaches, al estilo de Create. */
    private void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x + 1, y, x + width - 1, y + height, OUTLINE);
        graphics.fill(x, y + 1, x + width, y + height - 1, OUTLINE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, BRASS);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, ACCENT);
        graphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, OUTLINE);
        graphics.fill(x + 4, y + 4, x + width - 4, y + height - 4, PANEL);
        for (int cx : new int[] {x + 1, x + width - 3}) {
            for (int cy : new int[] {y + 1, y + height - 3}) {
                graphics.fill(cx, cy, cx + 2, cy + 2, 0xFFFFE9B0);
            }
        }
    }

    private void box(GuiGraphics graphics, int x, int y, int width, int height, boolean selected) {
        graphics.fill(x, y, x + width, y + height, OUTLINE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, selected ? ACCENT : 0xFF6B5A3E);
        graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, 0xF2141210);
    }

    /** Placa: de laton cuando esta elegida, oscura si no. */
    private void option(GuiGraphics graphics, Component text, int x, int y, int width, int height,
                        boolean selected, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, x, y, width, height);
        graphics.fill(x, y, x + width, y + height, OUTLINE);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1,
                selected ? 0xFFD9B45B : hover ? 0xFF4A3F31 : 0xFF2B2621);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 2, selected ? 0xFFFFE9B0 : 0xFF5C503F);
        graphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, selected ? BRASS : 0xFF1F1B17);
        graphics.drawString(font, text, x + (width - font.width(text)) / 2, y + (height - 8) / 2,
                selected ? OUTLINE : TEXT, false);
    }

    private void bar(GuiGraphics graphics, int x, int value, int max, int color) {
        int top = topPos + 24;
        int height = 114;
        box(graphics, x - 1, top - 1, 10, height + 2, false);
        int filled = max <= 0 ? 0 : (height - 2) * Math.min(value, max) / max;
        int bottom = top + height - 1;
        graphics.fill(x + 1, bottom - filled, x + 7, bottom, color);
        graphics.fill(x + 1, bottom - filled, x + 3, bottom, 0x40FFFFFF);
        for (int y = bottom - 11; y > top; y -= 11) {
            graphics.fill(x + 1, y, x + 7, y + 1, 0x90141210);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        for (int i = 0; i < TAB_KEYS.length; i++) {
            option(graphics, Component.translatable("gui.ironmod.tab." + TAB_KEYS[i]),
                    tabX(i), topPos + 1, 86, 16, tab == i, mouseX, mouseY);
        }
        if (tab == 1 && energyHud) {
            renderEnergyHud(graphics, mouseX, mouseY);
            return;
        }
        renderPedestal(graphics);
        renderPreview(graphics, mouseX, mouseY);
        renderBars(graphics);
        if (!menu.isLocked()) {
            Slot caseSlot = menu.slots.get(0);
            box(graphics, leftPos + caseSlot.x - 2, topPos + caseSlot.y - 2, 20, 20, !caseSlot.hasItem());
        }
        if (tab == 0) {
            renderModules(graphics);
        } else if (tab == 1) {
            renderColors(graphics, mouseX, mouseY);
        } else {
            renderExtras(graphics, mouseX, mouseY);
        }
    }

    /** Peana eliptica bajo la armadura. */
    private void renderPedestal(GuiGraphics graphics) {
        int cx = leftPos + 160;
        int cy = topPos + 129;
        for (int dy = -7; dy <= 7; dy++) {
            int half = (int) (44 * Math.sqrt(1 - dy * dy / 56.0));
            graphics.fill(cx - half, cy + dy, cx + half, cy + dy + 1, 0xB0141210);
            graphics.fill(cx - half, cy + dy, cx - half + 3, cy + dy + 1, BRASS);
            graphics.fill(cx + half - 3, cy + dy, cx + half, cy + dy + 1, BRASS);
        }
        graphics.fill(cx - 20, cy + 7, cx + 20, cy + 8, ACCENT);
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
            int textY = y - 12;
            if (slot == ModuleSlot.HEAD) {
                textX = x - font.width(label) - 8;
                textY = y + 4;
            }
            graphics.fill(textX - 4, textY - 2, textX + font.width(label) + 4, textY + 9, OUTLINE);
            graphics.fill(textX - 3, textY - 1, textX + font.width(label) + 3, textY + 9, PANEL);
            graphics.drawString(font, label, textX, textY, menuSlot.hasItem() ? ACCENT : TEXT, false);
            box(graphics, x - 2, y - 2, 20, 20, menuSlot.hasItem());
            if (!menuSlot.hasItem() && HINTS[i] != null) {
                graphics.renderFakeItem(new ItemStack(ModItems.MODULES.get(HINTS[i]).get()), x, y);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x, y, x + 16, y + 16, 0xC0101014);
                graphics.pose().popPose();
            }
        }
        panel(graphics, leftPos + 72, topPos + 148, 176, 88);
        for (Slot slot : menu.slots) {
            if (slot.index > ModuleSlot.values().length) {
                box(graphics, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, false);
            }
        }
    }

    private void renderColors(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Integer> pieces = paintable();
        if (!pieces.contains(piece)) {
            piece = -1;
        }
        panel(graphics, leftPos + 20, topPos + 24, 88, pieces.size() * 13 + 7);
        for (int i = 0; i < pieces.size(); i++) {
            option(graphics, Component.translatable("gui.ironmod.piece." + PIECE_KEYS[pieces.get(i) + 1]),
                    leftPos + 24, topPos + 28 + i * 13, 80, 12, piece == pieces.get(i), mouseX, mouseY);
        }
        panel(graphics, leftPos + 212, topPos + 42, 88, 64);
        panel(graphics, leftPos + 212, topPos + 110, 88, 24);
        option(graphics, Component.translatable("gui.ironmod.hud"), leftPos + 216, topPos + 114, 80, 16,
                false, mouseX, mouseY);
        SuitData data = menu.hasCase() ? SuitCaseItem.data(menu.caseStack()) : null;
        for (int i = 0; i < ZONE_KEYS.length; i++) {
            int y = topPos + 48 + i * 18;
            option(graphics, Component.translatable("gui.ironmod.zone." + ZONE_KEYS[i]),
                    leftPos + 216, y, 80, 16, zone == i, mouseX, mouseY);
            if (data != null) {
                // Muestra del color actual junto al nombre de cada zona
                graphics.fill(leftPos + 219, y + 4, leftPos + 227, y + 12, OUTLINE);
                graphics.fill(leftPos + 220, y + 5, leftPos + 226, y + 11,
                        0xFF000000 | data.color(Math.max(piece, 0), i));
            }
        }
        if (data == null) {
            return;
        }
        int current = data.color(Math.max(piece, 0), zone);
        if (current != seen && dragging == 0) {
            seen = current;
            float[] hsv = java.awt.Color.RGBtoHSB(current >> 16 & 0xFF, current >> 8 & 0xFF, current & 0xFF, null);
            hue = hsv[0];
            saturation = hsv[1];
            value = hsv[2];
        }

        panel(graphics, leftPos + 50, topPos + 152, 214, 84);
        for (int i = 0; i < PALETTE.length; i++) {
            int sx = leftPos + SWATCH_X + i % 4 * SWATCH;
            int sy = topPos + SWATCH_Y + i / 4 * SWATCH;
            graphics.fill(sx, sy, sx + SWATCH, sy + SWATCH,
                    inside(mouseX, mouseY, sx, sy, SWATCH, SWATCH) ? 0xFFFFFFFF : OUTLINE);
            graphics.fill(sx + 1, sy + 1, sx + SWATCH - 1, sy + SWATCH - 1, 0xFF000000 | PALETTE[i]);
        }
        int x = leftPos + WHEEL_X;
        int y = topPos + WHEEL_Y;
        ResourceLocation texture = wheelTexture();
        RenderSystem.enableBlend();
        graphics.setColor(value, value, value, 1);
        graphics.blit(texture, x, y, WHEEL_SIZE, WHEEL_SIZE, 0, 0,
                WHEEL_SIZE * 2, WHEEL_SIZE * 2, WHEEL_SIZE * 2, WHEEL_SIZE * 2);
        graphics.setColor(1, 1, 1, 1);
        double angle = hue * Math.PI * 2;
        int markX = x + WHEEL_SIZE / 2 + (int) Math.round(Math.cos(angle) * saturation * (WHEEL_SIZE / 2 - 1));
        int markY = y + WHEEL_SIZE / 2 + (int) Math.round(Math.sin(angle) * saturation * (WHEEL_SIZE / 2 - 1));
        graphics.fill(markX - 3, markY - 3, markX + 4, markY + 4, OUTLINE);
        graphics.fill(markX - 2, markY - 2, markX + 3, markY + 3, 0xFFFFFFFF);
        graphics.fill(markX - 1, markY - 1, markX + 2, markY + 2, 0xFF000000 | picked());

        int barX = leftPos + VALUE_X;
        graphics.fill(barX - 1, y - 1, barX + 11, y + WHEEL_SIZE + 1, OUTLINE);
        graphics.fillGradient(barX, y, barX + 10, y + WHEEL_SIZE,
                0xFF000000 | java.awt.Color.HSBtoRGB(hue, saturation, 1), 0xFF000000);
        int knob = y + Math.round((1 - value) * (WHEEL_SIZE - 1));
        graphics.fill(barX - 3, knob - 2, barX + 13, knob + 3, OUTLINE);
        graphics.fill(barX - 2, knob - 1, barX + 12, knob + 2, 0xFFFFFFFF);

        int sampleX = leftPos + RESET_X;
        graphics.fill(sampleX, y, sampleX + 52, y + 28, OUTLINE);
        graphics.fill(sampleX + 1, y + 1, sampleX + 51, y + 27, BRASS);
        graphics.fill(sampleX + 3, y + 3, sampleX + 49, y + 25, 0xFF000000 | picked());
        String code = String.format(Locale.ROOT, "#%06X", picked());
        graphics.drawString(font, code, sampleX + 26 - font.width(code) / 2, y + 33, MUTED, false);
        option(graphics, Component.translatable("gui.ironmod.reset"), sampleX, topPos + RESET_Y, 52, 18,
                false, mouseX, mouseY);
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
        // Los modulos estan en las ranuras: la figura los lleva puestos
        List<String> modules = new ArrayList<>();
        for (ModuleSlot slot : ModuleSlot.values()) {
            modules.add(menu.slots.get(1 + slot.ordinal()).getItem().getItem()
                    instanceof SuitModuleItem item ? item.module().key() : "");
        }
        SuitData data = SuitCaseItem.data(menu.caseStack()).withModules(modules);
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
