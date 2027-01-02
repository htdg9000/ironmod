package com.htdg9000.ironmod.client;

import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.htdg9000.ironmod.suit.SuitSequence;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.minecraft.client.Minecraft;
import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.block.SuitCaseBlockEntity;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.registry.ModBlocks;
import com.htdg9000.ironmod.network.ClientGearState;
import java.util.Map;
import com.htdg9000.ironmod.suit.SuitModule;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.registry.ModEntities;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import com.htdg9000.ironmod.ponder.ModPonderPlugin;
import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = IronMod.MODID, dist = Dist.CLIENT)
public class IronModClient {
    public IronModClient(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class,
                event -> event.enqueueWork(() -> PonderIndex.addPlugin(new ModPonderPlugin())));
        modBus.addListener(RegisterKeyMappingsEvent.class, ClientInput::registerKeys);
        modBus.addListener(RegisterMenuScreensEvent.class, event -> {
            event.register(ModContent.GANTRY_MENU.get(), SuitStationScreen::new);
            event.register(ModContent.GEAR_MENU.get(), GearScreen::new);
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerBlockEntityRenderer(ModBlockEntities.REPAIR_TABLE.get(), RepairTableRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.GANTRY_ARM.get(), GantryArmRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.SMALL_ARM.get(), SmallArmRenderer::new);
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event ->
                event.registerEntityRenderer(ModEntities.SPY_DRONE.get(), SpyDroneRenderer::new));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> DroneClient.tick());
        NeoForge.EVENT_BUS.addListener(MovementInputUpdateEvent.class, DroneClient::input);
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, DroneClient::interaction);
        NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, DroneClient::hand);
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeCameraAngles.class, DroneClient::camera);
        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, DroneFeed::render);
        NeoForge.EVENT_BUS.addListener(RenderGuiLayerEvent.Pre.class, DroneFeed::hideExperience);
        modBus.addListener(RegisterGuiLayersEvent.class,
                event -> event.registerAboveAll(IronMod.id("drone_feed"), DroneFeed::overlay));
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class, SuitModels::registerLayers);
        modBus.addListener(EntityRenderersEvent.AddLayers.class, IronModClient::addLayers);
        modBus.addListener(ModelEvent.RegisterAdditional.class, event -> {
            event.register(GearModels.GAUNTLET);
            event.register(GearModels.REPAIR_ARM);
        });
        modBus.addListener(RegisterColorHandlersEvent.Item.class, IronModClient::itemColors);
        modBus.addListener(RegisterColorHandlersEvent.Block.class, event -> event.register(
                (state, level, pos, tint) -> level != null && pos != null && tint >= 0
                        && level.getBlockEntity(pos) instanceof SuitCaseBlockEntity entity
                        ? SuitModels.tint(SuitCaseItem.data(entity.stored()), 1, tint) : -1,
                ModBlocks.SUIT_CASE.get()));
        modBus.addListener(RegisterClientExtensionsEvent.class, IronModClient::armorColors);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> SuitUpAnimation.tick());
        // Quieto mientras se viste, pero sin el zoom que provocaria quedarse sin velocidad
        NeoForge.EVENT_BUS.addListener(ComputeFovModifierEvent.class, event -> {
            if (SuitUpAnimation.age(event.getPlayer()) < SuitSequence.END) {
                event.setNewFovModifier(1.0F);
            } else if (event.getPlayer() == Minecraft.getInstance().player) {
                event.setNewFovModifier(event.getNewFovModifier() * SuitFlight.fov());
            }
        });
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, BeamRenderer::render);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> BeamRenderer.tick());
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, BombRenderer::render);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> BombRenderer.tick());
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, SuitFlight::control);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> SuitFlight.tick());
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeCameraAngles.class, SuitFlight::camera);
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, SuitFlight::render);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, RenderPlayerEvent.Pre.class,
                SuitFlight::tiltPlayer);
        NeoForge.EVENT_BUS.addListener(RenderPlayerEvent.Post.class, SuitFlight::untiltPlayer);
        NeoForge.EVENT_BUS.addListener(RenderNameTagEvent.class, SuitFlight::nameTag);
        // Con el editor abierto, ni el HUD ni la mano deben asomar detrás de la interfaz.
        NeoForge.EVENT_BUS.addListener(RenderGuiEvent.Pre.class, event -> {
            if (Minecraft.getInstance().screen instanceof SuitStationScreen) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, event -> {
            if (Minecraft.getInstance().screen instanceof SuitStationScreen) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, AimArm::render);
        modBus.addListener(RegisterGuiLayersEvent.class,
                event -> event.registerAboveAll(IronMod.id("suit_hud"), SuitHud::render));

        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, ClientInput::tick);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, ClientInput::addInventoryButton);
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Pre.class, ClientInput::moveInventoryButton);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> {
            ClientGearState.clear();
            SuitFlight.clear();
            BombRenderer.clear();
            AimArm.clear();
            DeviceFold.clear();
            DroneClient.clear();
        });
        NeoForge.EVENT_BUS.addListener(RenderPlayerEvent.Pre.class, GearModels::hideStealthedPlayer);
        NeoForge.EVENT_BUS.addListener(RenderArmEvent.class, GearModels::renderFirstPerson);
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        SuitModels.reload();
        for (PlayerSkin.Model skin : event.getSkins()) {
            EntityRenderer<? extends Player> renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new SuitGearLayer(playerRenderer));
            }
        }
    }

    private static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            return SuitModels.tint(SuitCaseItem.data(stack), 1, layer);
        }, ModItems.SUIT_CASE.get(), ModItems.SUIT_HELMET.get(), ModItems.SUIT_CHESTPLATE.get(),
                ModItems.SUIT_LEGGINGS.get(), ModItems.SUIT_BOOTS.get());
        // Los modulos con modelo 3D: de serie con los colores de fabrica; el dron en vuelo, con los suyos
        Map.of(SuitModule.BLASTER, SuitData.CANNON_PIECE, SuitModule.HEAVY_BLASTER, SuitData.CANNON_PIECE,
                SuitModule.THRUSTER, SuitData.THRUSTER_PIECE, SuitModule.MEGA_THRUSTER, SuitData.THRUSTER_PIECE,
                SuitModule.SPY_DRONE, SuitData.DRONE_PIECE).forEach((module, piece) -> event.register(
                (stack, zone) -> {
                    SuitData data = stack.get(ModContent.SUIT_DATA.get());
                    return 0xFF000000 | (data == null ? SuitData.defaultColor(zone) : data.color(piece, zone));
                }, ModItems.MODULES.get(module).get()));
    }

    private static void armorColors(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot,
                                                          HumanoidModel<?> original) {
                return SuitModels.get(entity, stack, slot);
            }

            @Override
            public int getArmorLayerTintColor(ItemStack stack, LivingEntity entity, ArmorMaterial.Layer layer,
                                              int layerIdx, int fallbackColor) {
                SuitModels.drawingLayer(stack, layerIdx);
                // Nucleo y visor apagados hasta que termina de vestirse
                if (layerIdx == 2 && !SuitSequence.lit(SuitUpAnimation.age(entity))) {
                    return 0xFF303438;
                }
                if (stack.getItem() instanceof ArmorItem armor) {
                    return SuitModels.tint(stack, armor.getEquipmentSlot(), layerIdx);
                }
                return 0xFFFFFFFF;
            }
        }, ModItems.SUIT_HELMET.get(), ModItems.SUIT_CHESTPLATE.get(),
                ModItems.SUIT_LEGGINGS.get(), ModItems.SUIT_BOOTS.get());
    }
}
