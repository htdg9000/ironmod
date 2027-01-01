package com.htdg9000.ironmod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Laser propio: una cinta siempre de cara a la camara, blanca por dentro y de color por fuera,
 * con el borde difuminado. Todas las posiciones son relativas a la camara.
 */
final class Laser {
    /** Cortes a lo ancho: posicion (de -1 a 1), cuanto blanco lleva y opacidad. */
    private static final float[][] PROFILE = {
            {-1, 0, 0}, {-0.6F, 0, 0.55F}, {-0.38F, 0.1F, 0.95F}, {-0.2F, 1, 1},
            {0.2F, 1, 1}, {0.38F, 0.1F, 0.95F}, {0.6F, 0, 0.55F}, {1, 0, 0}};
    private static final double SEGMENT = 0.5;

    /**
     * @param width     medio ancho del haz, contando el halo
     * @param startSize ancho en la salida respecto al resto (se abre en los primeros bloques)
     * @param endSize   ancho en la punta respecto al resto
     * @param time      anima las ondas que recorren el haz
     */
    static void beam(VertexConsumer buffer, Matrix4f pose, Vec3 from, Vec3 to, float width, int rgb, float alpha,
                     float startSize, float endSize, float time) {
        Vec3 line = to.subtract(from);
        double length = line.length();
        if (length < 0.01 || alpha <= 0) {
            return;
        }
        Vec3 direction = line.scale(1 / length);
        int segments = Math.max(1, (int) Math.ceil(length / SEGMENT));
        Vec3 previous = from;
        Vec3 previousSide = side(from, direction, width * startSize);
        for (int i = 1; i <= segments; i++) {
            double along = length * i / segments;
            Vec3 point = from.add(direction.scale(along));
            double open = Math.min(1, along / 2);
            double size = (startSize + (1 - startSize) * open) * (1 + (endSize - 1) * along / length);
            double ripple = 1 + 0.12 * Math.sin(along * 3 - time * 1.8);
            Vec3 side = side(point, direction, width * size * ripple);
            for (int band = 0; band < PROFILE.length - 1; band++) {
                float[] a = PROFILE[band];
                float[] b = PROFILE[band + 1];
                vertex(buffer, pose, previous.add(previousSide.scale(a[0])), rgb, a[1], a[2] * alpha);
                vertex(buffer, pose, previous.add(previousSide.scale(b[0])), rgb, b[1], b[2] * alpha);
                vertex(buffer, pose, point.add(side.scale(b[0])), rgb, b[1], b[2] * alpha);
                vertex(buffer, pose, point.add(side.scale(a[0])), rgb, a[1], a[2] * alpha);
            }
            previous = point;
            previousSide = side;
        }
    }

    /** Destello redondo, para la boca del arma y el punto de impacto. */
    static void flare(VertexConsumer buffer, Matrix4f pose, Vec3 center, float radius, int rgb, float alpha) {
        Vec3 view = center.normalize();
        Vec3 u = view.cross(new Vec3(0, 1, 0));
        u = u.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : u.normalize();
        Vec3 v = u.cross(view);
        int sides = 14;
        for (int i = 0; i < sides; i++) {
            Vec3 a = around(u, v, Math.PI * 2 * i / sides);
            Vec3 b = around(u, v, Math.PI * 2 * (i + 1) / sides);
            Vec3 innerA = center.add(a.scale(radius * 0.4));
            Vec3 innerB = center.add(b.scale(radius * 0.4));
            vertex(buffer, pose, center, rgb, 1, alpha);
            vertex(buffer, pose, innerA, rgb, 0.4F, alpha * 0.9F);
            vertex(buffer, pose, innerB, rgb, 0.4F, alpha * 0.9F);
            vertex(buffer, pose, center, rgb, 1, alpha);
            vertex(buffer, pose, innerA, rgb, 0.4F, alpha * 0.9F);
            vertex(buffer, pose, center.add(a.scale(radius)), rgb, 0, 0);
            vertex(buffer, pose, center.add(b.scale(radius)), rgb, 0, 0);
            vertex(buffer, pose, innerB, rgb, 0.4F, alpha * 0.9F);
        }
    }

    private static Vec3 around(Vec3 u, Vec3 v, double angle) {
        return u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
    }

    private static Vec3 side(Vec3 point, Vec3 direction, double width) {
        Vec3 side = direction.cross(point);
        return side.lengthSqr() < 1.0E-8 ? Vec3.ZERO : side.normalize().scale(width);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f pose, Vec3 at, int rgb, float white, float alpha) {
        int red = mix(rgb >> 16 & 255, white);
        int green = mix(rgb >> 8 & 255, white);
        int blue = mix(rgb & 255, white);
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
                .setColor(red, green, blue, Math.round(Math.max(0, Math.min(1, alpha)) * 255));
    }

    private static int mix(int channel, float white) {
        return Math.round(channel + (255 - channel) * white);
    }

    private Laser() {
    }
}
