package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.entity.SpyDrone;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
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
        // El juego solo rehace la lista de trozos visibles al girar, no al cambiar de sitio: sin esto
        // la ventana ensenaria lo que ve el dron. Tampoco puede ocultar trozos tapados desde el otro sitio.
        boolean cull = mc.smartCull;
        mc.smartCull = false;
        mc.levelRenderer.prevCamRotX = Double.NaN;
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
            mc.smartCull = cull;
            mc.levelRenderer.prevCamRotX = Double.NaN;
            camera.eyeHeight = eyes;
            camera.eyeHeightOld = eyesBefore;
            main.clear(Minecraft.ON_OSX);
            main.bindWrite(true);
        }
    }

    /** A partir de aqui la senal falla. */
    private static final double WEAK = 20;

    /** La barra de distancia ocupa el sitio de la de experiencia. */
    static void hideExperience(RenderGuiLayerEvent.Pre event) {
        if (DroneClient.piloting() && (event.getName().equals(VanillaGuiLayers.EXPERIENCE_BAR)
                || event.getName().equals(VanillaGuiLayers.EXPERIENCE_LEVEL))) {
            event.setCanceled(true);
        }
    }

    static void overlay(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Entity drone = mc.getCameraEntity();
        if (!DroneClient.piloting() || mc.player == null || drone == null) {
            return;
        }
        double distance = drone.position().distanceTo(mc.player.position());
        if (distance > WEAK) {
            interference(graphics, mc, (float) Math.min(1, (distance - WEAK) / (SpyDrone.RANGE - WEAK)));
        }
        distanceBar(graphics, mc, distance);
        if (ready) {
            window(graphics, mc);
        }
    }

    /** Nieve y rayas que saltan; cuanto mas lejos, mas. */
    private static void interference(GuiGraphics graphics, Minecraft mc, float strength) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        RandomSource random = RandomSource.create(mc.level.getGameTime() / 2 * 341873128712L);
        graphics.fill(0, 0, width, height, (int) (30 + 80 * strength) << 24 | 0x808890);
        int specks = (int) (250 + 1600 * strength);
        for (int i = 0; i < specks; i++) {
            int x = random.nextInt(width);
            int y = random.nextInt(height);
            int grey = random.nextInt(256);
            graphics.fill(x, y, x + 1 + random.nextInt(4), y + 1 + random.nextInt(2),
                    (int) (90 + 140 * strength) << 24 | grey * 0x010101);
        }
        int tears = 2 + (int) (7 * strength);
        for (int i = 0; i < tears; i++) {
            int y = random.nextInt(height);
            graphics.fill(0, y, width, y + 1 + random.nextInt(2 + (int) (6 * strength)),
                    (int) (50 + 100 * strength) << 24 | (random.nextBoolean() ? 0xD8E0E8 : 0x101418));
        }
    }

    private static void distanceBar(GuiGraphics graphics, Minecraft mc, double distance) {
        int x = graphics.guiWidth() / 2 - 91;
        int y = graphics.guiHeight() - 29;
        int filled = (int) Math.round(180 * Math.min(1, distance / SpyDrone.RANGE));
        boolean weak = distance > WEAK;
        graphics.fill(x, y, x + 182, y + 5, 0xFF1A130B);
        graphics.fill(x + 1, y + 1, x + 181, y + 4, 0xFF3A342E);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + 4, weak ? 0xFFD9534F : 0xFF7FD06A);
        // La marca de donde empieza a fallar
        int mark = x + 1 + (int) Math.round(180 * WEAK / SpyDrone.RANGE);
        graphics.fill(mark, y - 1, mark + 1, y + 6, 0xFFE8C46E);
        Component meters = Component.translatable("gui.ironmod.drone.distance", (int) Math.round(distance));
        graphics.drawString(mc.font, meters, x + 186, y - 1, weak ? 0xFFFF9A90 : 0xFFF4EBDD, true);
        if (weak) {
            Component text = Component.translatable("gui.ironmod.drone.weak");
            graphics.drawString(mc.font, text, graphics.guiWidth() / 2 - mc.font.width(text) / 2, y - 12,
                    mc.level.getGameTime() / 8 % 2 == 0 ? 0xFFFF5A4A : 0xFFFFB0A0, true);
        }
    }

    private static void window(GuiGraphics graphics, Minecraft mc) {
        int width = graphics.guiWidth() * 3 / 10;
        int height = width * feed.height / feed.width;
        int x = 6 + Math.round(HudSettings.FEED.x * (graphics.guiWidth() - width - 12));
        int y = 16 + Math.round(HudSettings.FEED.y * (graphics.guiHeight() - height - 22));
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
