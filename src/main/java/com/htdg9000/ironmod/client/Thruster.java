package com.htdg9000.ironmod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Llama de propulsor: tres lenguas con volumen, una dentro de otra, que tiemblan. No se parece a los
 * lasers a proposito: es gorda, corta y se deshace en la punta.
 */
final class Thruster {
    /** A lo largo de la llama: posicion, grosor y opacidad. */
    private static final float[][] SHAPE = {
            {0, 0.65F, 1}, {0.18F, 1, 0.9F}, {0.4F, 0.82F, 0.65F}, {0.65F, 0.55F, 0.4F}, {1, 0.05F, 0}};
    private static final int SIDES = 9;

    /** Colores de fuera a dentro. */
    private static final int[] FIRE = {0xFF4A05, 0xFFA718, 0xC4ECFF};
    private static final int[] PLASMA = {0x1B36E8, 0x18A4FF, 0xE6FDFF};

    static void flame(VertexConsumer buffer, Matrix4f pose, Vec3 nozzle, Vec3 direction, float length,
                      float radius, float power, boolean blue, float clock) {
        int[] colors = blue ? PLASMA : FIRE;
        Vec3 u = direction.cross(new Vec3(1, 0, 0));
        u = u.lengthSqr() < 0.001 ? direction.cross(new Vec3(0, 0, 1)) : u;
        u = u.normalize();
        Vec3 v = direction.cross(u).normalize();
        float flicker = 1 + 0.12F * (float) (Math.sin(clock * 2.9) + Math.sin(clock * 4.7) * 0.5);

        tongue(buffer, pose, nozzle, direction, u, v, length * flicker, radius, colors[0], 0.5F, clock);
        tongue(buffer, pose, nozzle, direction, u, v, length * 0.68F * flicker, radius * 0.68F, colors[1], 0.8F,
                clock + 2);
        tongue(buffer, pose, nozzle, direction, u, v, length * 0.36F, radius * 0.4F, colors[2], 1, clock + 4);

        // Boca encendida
        Laser.flare(buffer, pose, nozzle, radius * 1.3F, colors[1], 0.75F);
        // A toda potencia aparecen los nudos brillantes del chorro
        if (power > 0.55F) {
            float strength = Math.min(1, (power - 0.55F) * 3);
            for (int i = 1; i <= 3; i++) {
                Laser.flare(buffer, pose, nozzle.add(direction.scale(length * 0.22 * i)),
                        radius * (0.75F - i * 0.14F), colors[2], strength * (0.9F - i * 0.18F));
            }
        }
    }

    private static void tongue(VertexConsumer buffer, Matrix4f pose, Vec3 nozzle, Vec3 direction, Vec3 u, Vec3 v,
                               float length, float radius, int rgb, float alpha, float clock) {
        for (int ring = 0; ring < SHAPE.length - 1; ring++) {
            for (int i = 0; i < SIDES; i++) {
                corner(buffer, pose, nozzle, direction, u, v, length, radius, rgb, alpha, clock, ring, i);
                corner(buffer, pose, nozzle, direction, u, v, length, radius, rgb, alpha, clock, ring, i + 1);
                corner(buffer, pose, nozzle, direction, u, v, length, radius, rgb, alpha, clock, ring + 1, i + 1);
                corner(buffer, pose, nozzle, direction, u, v, length, radius, rgb, alpha, clock, ring + 1, i);
            }
        }
    }

    private static void corner(VertexConsumer buffer, Matrix4f pose, Vec3 nozzle, Vec3 direction, Vec3 u, Vec3 v,
                               float length, float radius, int rgb, float alpha, float clock, int ring, int side) {
        double angle = Math.PI * 2 * side / SIDES;
        // El contorno tiembla mas cuanto mas lejos de la boca
        double wobble = 1 + 0.32 * SHAPE[ring][0] * Math.sin(clock * 3.3 + (side % SIDES) * 2.4 + ring * 1.9);
        double width = radius * SHAPE[ring][1] * wobble;
        Vec3 at = nozzle.add(direction.scale(length * SHAPE[ring][0]))
                .add(u.scale(Math.cos(angle) * width)).add(v.scale(Math.sin(angle) * width));
        Laser.vertex(buffer, pose, at, rgb, 0, alpha * SHAPE[ring][2]);
    }

    private Thruster() {
    }
}
