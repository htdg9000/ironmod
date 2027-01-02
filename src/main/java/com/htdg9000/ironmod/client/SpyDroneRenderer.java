package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.entity.SpyDrone;
import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** El dron en el aire: el mismo modelo 3D que su objeto, con un leve balanceo. */
final class SpyDroneRenderer extends EntityRenderer<SpyDrone> {
    private final ItemRenderer items;

    SpyDroneRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
        shadowRadius = 0.2F;
    }

    @Override
    public void render(SpyDrone drone, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        pose.pushPose();
        pose.translate(0, 0.15F + Mth.sin((drone.tickCount + partial) * 0.25F) * 0.03F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(0.8F, 0.8F, 0.8F);
        ItemStack stack = new ItemStack(ModItems.MODULES.get(SuitModule.SPY_DRONE).get());
        GearSyncPayload pilot = ClientGearState.get(drone.pilotId());
        if (pilot != null) {
            pilot.suit().ifPresent(data -> stack.set(ModContent.SUIT_DATA.get(), data));
        }
        items.renderStatic(stack, ItemDisplayContext.NONE,
                light, OverlayTexture.NO_OVERLAY, pose, buffers, drone.level(), drone.getId());
        pose.popPose();
        super.render(drone, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SpyDrone drone) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
