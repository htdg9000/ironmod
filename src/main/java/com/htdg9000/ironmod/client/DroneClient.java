package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.DroneInputPayload;
import com.htdg9000.ironmod.network.DronePayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Mirar y mandar por el dron: la camara pasa a el, los mandos de movimiento se desvian y el raton,
 * que sigue girando al jugador, marca hacia donde mira el dron.
 */
public final class DroneClient {
    private static int wanted = -1;
    private static int waited;
    private static boolean piloting;
    private static float savedYaw, savedPitch;
    private static CameraType savedCamera = CameraType.FIRST_PERSON;
    private static float forward, left, vertical;

    public static void handle(DronePayload payload) {
        if (payload.entityId() < 0) {
            release();
        } else {
            wanted = payload.entityId();
            waited = 0;
        }
    }

    static boolean piloting() {
        return piloting;
    }

    static void clear() {
        wanted = -1;
        piloting = false;
    }

    private static void release() {
        Minecraft mc = Minecraft.getInstance();
        if (piloting && mc.player != null) {
            mc.setCameraEntity(mc.player);
            mc.options.setCameraType(savedCamera);
            mc.player.setYRot(savedYaw);
            mc.player.setXRot(savedPitch);
        }
        piloting = false;
        wanted = -1;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (wanted < 0 || mc.level == null || mc.player == null) {
            return;
        }
        Entity drone = mc.level.getEntity(wanted);
        if (!mc.player.isAlive() || drone == null && (piloting || ++waited > 40)) {
            release();
            return;
        }
        if (drone == null) {
            return; // aun no ha llegado al cliente
        }
        if (!piloting) {
            piloting = true;
            savedYaw = mc.player.getYRot();
            savedPitch = mc.player.getXRot();
            savedCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setCameraEntity(drone);
            forward = left = vertical = 0;
            mc.player.displayClientMessage(Component.translatable("message.ironmod.drone_pilot",
                    ClientInput.droneKeyName()), true);
        }
        PacketDistributor.sendToServer(new DroneInputPayload(forward, left, vertical, mc.player.getYRot(),
                mc.player.getXRot(), mc.options.keySprint.isDown()));
    }

    /** Lo que se pulsa mueve el dron y no al jugador. */
    static void input(MovementInputUpdateEvent event) {
        if (!piloting) {
            return;
        }
        Input input = event.getInput();
        forward = input.forwardImpulse;
        left = input.leftImpulse;
        vertical = (input.jumping ? 1 : 0) - (input.shiftKeyDown ? 1 : 0);
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    /** Desde el dron no se golpea ni se usa nada. */
    static void interaction(InputEvent.InteractionKeyMappingTriggered event) {
        if (piloting) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    static void hand(RenderHandEvent event) {
        if (piloting) {
            event.setCanceled(true);
        }
    }

    static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (piloting && mc.player != null) {
            float partial = (float) event.getPartialTick();
            event.setYaw(mc.player.getViewYRot(partial));
            event.setPitch(mc.player.getViewXRot(partial));
        }
    }

    private DroneClient() {
    }
}
