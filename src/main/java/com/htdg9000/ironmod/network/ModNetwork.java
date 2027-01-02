package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.menu.GearContainer;
import com.htdg9000.ironmod.menu.GearMenu;
import com.htdg9000.ironmod.menu.SuitStationMenu;
import com.htdg9000.ironmod.suit.Drones;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, ModNetwork::onAction);
        registrar.playToServer(ColorPayload.TYPE, ColorPayload.STREAM_CODEC, ModNetwork::onColor);
        registrar.playToServer(DeviceModePayload.TYPE, DeviceModePayload.STREAM_CODEC, ModNetwork::onDeviceMode);
        registrar.playToServer(DroneInputPayload.TYPE, DroneInputPayload.STREAM_CODEC, ModNetwork::onDroneInput);
        registrar.playToClient(DronePayload.TYPE, DronePayload.STREAM_CODEC,
                (payload, context) -> com.htdg9000.ironmod.client.DroneClient.handle(payload));
        registrar.playToClient(GearSyncPayload.TYPE, GearSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientGearState.update(payload));
        registrar.playToClient(BeamPayload.TYPE, BeamPayload.STREAM_CODEC,
                (payload, context) -> com.htdg9000.ironmod.client.BeamRenderer.set(payload));
        registrar.playToClient(ShotPayload.TYPE, ShotPayload.STREAM_CODEC,
                (payload, context) -> com.htdg9000.ironmod.client.BeamRenderer.shot(payload));
        registrar.playToClient(BombPayload.TYPE, BombPayload.STREAM_CODEC,
                (payload, context) -> com.htdg9000.ironmod.client.BombRenderer.handle(payload));
        registrar.playToClient(SuitUpPayload.TYPE, SuitUpPayload.STREAM_CODEC,
                (payload, context) -> com.htdg9000.ironmod.client.SuitUpAnimation.start(payload.entityId()));
    }

    private static void onAction(ActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        switch (payload.action()) {
            case ACTIVATE -> SuitManager.activate(player);
            case FIRE -> SuitManager.fire(player);
            case BEAM -> SuitManager.fireChestBeam(player);
            case FOLD -> SuitManager.toggleDevices(player);
            case DRONE -> Drones.toggle(player);
            case STEALTH -> SuitManager.toggleStealth(player);
            case OPEN_GEAR -> {
                if (player.isAlive() && !player.isSpectator()) {
                    player.openMenu(new SimpleMenuProvider(
                            (id, inventory, p) -> new GearMenu(id, inventory, new GearContainer(player)),
                            Component.translatable("gui.ironmod.gear")));
                }
            }
        }
    }

    private static void onColor(ColorPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof SuitStationMenu menu
                && menu.containerId == payload.containerId()
                && menu.stillValid(player)) {
            menu.paint(payload.piece(), payload.zone(), payload.color());
        }
    }

    private static void onDeviceMode(DeviceModePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player
                && player.containerMenu instanceof SuitStationMenu menu
                && menu.containerId == payload.containerId()
                && menu.stillValid(player)) {
            menu.setDeviceMode(SuitData.Device.values()[Math.floorMod(payload.device(),
                    SuitData.Device.values().length)], payload.mode());
        }
    }

    private static void onDroneInput(DroneInputPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            var drone = SuitManager.gear(player).drone();
            if (drone != null && !drone.isRemoved() && !drone.returning()) {
                drone.steer(payload.forward(), payload.left(), payload.vertical(), payload.yaw(), payload.pitch(),
                        payload.fast());
            }
        }
    }

    private ModNetwork() {
    }
}
