package com.htdg9000.ironmod.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

/**
 * La ventana con lo que ve tu cuerpo mientras pilotas el dron. Antes de cada fotograma se dibuja el
 * mundo desde tus ojos, se guarda en pequeno y despues el juego dibuja encima la vista del dron.
 */
final class DroneFeed {
    /** La ventana se refresca un fotograma de cada tres, para no doblar el coste. */
    private static final int EVERY = 3;

    private static RenderTarget feed;
    private static int frame;
    private static boolean ready;

    static void render(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!DroneClient.piloting() || mc.level == null || mc.player == null || mc.noRender) {
            ready = false;
            return;
        }
        if (ready && ++frame % EVERY != 0) {
            return;
        }
        RenderTarget main = mc.getMainRenderTarget();
        int width = Math.max(1, main.width / 3);
        int height = Math.max(1, main.height / 3);
        if (feed == null || feed.width != width || feed.height != height) {
            if (feed != null) {
                feed.destroyBuffers();
            }
            feed = new TextureTarget(width, height, false, Minecraft.ON_OSX);
        }

        Entity drone = mc.getCameraEntity();
        Camera camera = mc.gameRenderer.getMainCamera();
        // La altura de los ojos se suaviza dentro de la camara: sin esto se veria desde las rodillas
        float eyes = camera.eyeHeight;
        float eyesBefore = camera.eyeHeightOld;
        camera.eyeHeight = camera.eyeHeightOld = mc.player.getEyeHeight();
        mc.setCameraEntity(mc.player);
        try {
            main.bindWrite(true);
            mc.gameRenderer.renderLevel(event.getPartialTick());
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, feed.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, width, height,
                    GL30.GL_COLOR_BUFFER_BIT, GL30.GL_LINEAR);
            // El cielo se limpia con alfa 0 y el dibujado de la ventana saltaria esos puntos: todo opaco
            GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, feed.frameBufferId);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0, 0, 0, 1);
            RenderSystem.clear(GL30.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);
            ready = true;
        } finally {
            mc.setCameraEntity(drone);
            camera.eyeHeight = eyes;
            camera.eyeHeightOld = eyesBefore;
            main.clear(Minecraft.ON_OSX);
            main.bindWrite(true);
        }
    }

    static void overlay(GuiGraphics graphics, DeltaTracker delta) {
        if (!ready || !DroneClient.piloting()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int width = graphics.guiWidth() * 3 / 10;
        int height = width * feed.height / feed.width;
        int x = 6;
        int y = 16;
        graphics.fill(x - 2, y - 2, x + width + 2, y + height + 2, 0xFF1A130B);
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF9C7434);
        graphics.flush();

        // La imagen de OpenGL va de abajo arriba
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, feed.getColorTextureId());
        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance()
                .begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(pose, x, y, 0).setUv(0, 1);
        buffer.addVertex(pose, x, y + height, 0).setUv(0, 0);
        buffer.addVertex(pose, x + width, y + height, 0).setUv(1, 0);
        buffer.addVertex(pose, x + width, y, 0).setUv(1, 1);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        graphics.drawString(mc.font, Component.translatable("gui.ironmod.drone_feed"), x + 3, y + 3, 0xFFF4EBDD,
                true);
    }

    private DroneFeed() {
    }
}
