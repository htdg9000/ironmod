package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.ActionPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ClientInput {
    private static final String CATEGORY = "key.categories.ironmod";

    private static final KeyMapping ACTIVATE = key("activate", GLFW.GLFW_KEY_G);
    private static final KeyMapping FIRE = key("fire", GLFW.GLFW_KEY_R);
    private static final KeyMapping STEALTH = key("stealth", GLFW.GLFW_KEY_V);
    private static final KeyMapping GEAR = key("gear", GLFW.GLFW_KEY_J);
    private static final KeyMapping BEAM = key("beam", GLFW.GLFW_KEY_Z);
    private static final KeyMapping FOLD = key("fold", GLFW.GLFW_KEY_B);
    private static final KeyMapping DRONE = key("drone", GLFW.GLFW_KEY_H);

    private static Button inventoryButton;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.ironmod." + name, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ACTIVATE);
        event.register(FIRE);
        event.register(STEALTH);
        event.register(GEAR);
        event.register(BEAM);
        event.register(FOLD);
        event.register(DRONE);
    }

    public static void tick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        while (ACTIVATE.consumeClick()) {
            send(ActionPayload.Action.ACTIVATE);
        }
        while (DRONE.consumeClick()) {
            send(ActionPayload.Action.DRONE);
        }
        // Pilotando el dron no se dispara
        while (FIRE.consumeClick()) {
            if (!DroneClient.piloting()) {
                send(ActionPayload.Action.FIRE);
            }
        }
        while (STEALTH.consumeClick()) {
            send(ActionPayload.Action.STEALTH);
        }
        while (BEAM.consumeClick()) {
            if (!DroneClient.piloting()) {
                send(ActionPayload.Action.BEAM);
            }
        }
        while (FOLD.consumeClick()) {
            send(ActionPayload.Action.FOLD);
        }
        while (GEAR.consumeClick()) {
            send(ActionPayload.Action.OPEN_GEAR);
        }
    }

    static Component droneKeyName() {
        return DRONE.getTranslatedKeyMessage();
    }

    /** Nombre de la tecla asignada ahora mismo para guardar los canones. */
    static Component foldKeyName() {
        return FOLD.getTranslatedKeyMessage();
    }

    private static void send(ActionPayload.Action action) {
        PacketDistributor.sendToServer(new ActionPayload(action));
    }

    /** Boton en el inventario para abrir la ranura de artefacto. */
    public static void addInventoryButton(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen screen) {
            inventoryButton = Button.builder(Component.literal("\u2699"),
                            button -> send(ActionPayload.Action.OPEN_GEAR))
                    .bounds(screen.getGuiLeft() + 128, screen.getGuiTop() + 61, 20, 18)
                    .tooltip(Tooltip.create(Component.translatable("gui.ironmod.gear")))
                    .build();
            event.addListener(inventoryButton);
        }
    }

    /** El libro de recetas desplaza el inventario; el boton lo sigue. */
    public static void moveInventoryButton(ScreenEvent.Render.Pre event) {
        if (inventoryButton != null && event.getScreen() instanceof InventoryScreen screen) {
            inventoryButton.setX(screen.getGuiLeft() + 128);
        }
    }

    private ClientInput() {
    }
}
