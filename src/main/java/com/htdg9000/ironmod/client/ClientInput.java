package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.ActionPayload;
import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitModule;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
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
    }

    public static void tick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        while (ACTIVATE.consumeClick()) {
            send(ActionPayload.Action.ACTIVATE);
        }
        while (FIRE.consumeClick()) {
            send(ActionPayload.Action.FIRE);
        }
        while (STEALTH.consumeClick()) {
            send(ActionPayload.Action.STEALTH);
        }
        while (BEAM.consumeClick()) {
            send(ActionPayload.Action.BEAM);
        }
        while (GEAR.consumeClick()) {
            send(ActionPayload.Action.OPEN_GEAR);
        }
        boost(player);
    }

    /** El mega propulsor empuja en la direccion de la mirada al correr volando. */
    private static void boost(LocalPlayer player) {
        GearSyncPayload state = ClientGearState.get(player.getId());
        if (state == null || state.suit().isEmpty() || Minecraft.getInstance().isPaused()) {
            return;
        }
        SuitData data = state.suit().get();
        if (!data.has(SuitModule.MEGA_THRUSTER) || data.energy() <= 0
                || !player.getAbilities().flying || !player.isSprinting()) {
            return;
        }
        Vec3 motion = player.getDeltaMovement().add(player.getLookAngle().scale(0.12));
        if (motion.length() > 1.8) {
            motion = motion.normalize().scale(1.8);
        }
        player.setDeltaMovement(motion);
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
