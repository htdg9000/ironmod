package com.htdg9000.ironmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Al disparar se levanta hacia la mira el brazo que dispara, en primera y en tercera persona.
 * Tambien dice donde queda la boca del canon, que es de donde salen los rayos.
 */
public final class AimArm {
    private static final float SCALE = 0.52F;
    /** La boca del canon respecto al hombro, en pixeles: hacia fuera y a lo largo del brazo. */
    private static final float MUZZLE_OUT = 4.6F;
    private static final float HEAVY_OUT = 5.2F;
    private static final float MUZZLE_ALONG = 11F;

    private record Aim(boolean left, boolean charging, long start, int duration) {
    }

    private static final Map<Integer, Aim> AIMS = new HashMap<>();

    /** Hasta cuando se sigue usando cada brazo. */
    private static final Map<Integer, Long> USED = new HashMap<>();

    /** Si ese brazo esta disparando o acaba de hacerlo. */
    static boolean inUse(int entityId, boolean left) {
        Minecraft mc = Minecraft.getInstance();
        Long until = USED.get(entityId * 2 + (left ? 1 : 0));
        return mc.level != null && until != null && mc.level.getGameTime() < until;
    }

    static void clear() {
        USED.clear();
        AIMS.clear();
    }

    static void raise(int entityId, float side, int ticks, boolean charge) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            AIMS.put(entityId, new Aim(side < 0, charge, mc.level.getGameTime(), ticks));
            USED.put(entityId * 2 + (side < 0 ? 1 : 0), mc.level.getGameTime() + ticks + 20);
        }
    }

    /** Ticks que lleva levantado el brazo, o -1 si no esta apuntando. */
    private static float age(Aim aim, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (aim == null || mc.level == null) {
            return -1;
        }
        float age = mc.level.getGameTime() - aim.start() + partial;
        return age < 0 || age >= aim.duration() ? -1 : age;
    }

    private static float raised(Aim aim, float age) {
        // Sube de golpe y baja al final
        return Mth.clamp(Math.min((age + 1) / 2.5F, (aim.duration() - age) / 3F), 0, 1);
    }

    /** Coloca el brazo de primera persona; el origen queda en el hombro. */
    private static void place(PoseStack pose, Aim aim, float age) {
        float raise = raised(aim, age);
        float side = aim.left() ? -1 : 1;
        // Retroceso al disparar; cargando, tiembla cada vez mas
        float kick = aim.charging() ? 0 : Math.max(0, 1 - age / 5F);
        float shiver = aim.charging() ? Math.min(1, age / 20F) * 0.008F : 0;
        pose.translate(side * 0.33F + Mth.sin(age * 5.3F) * shiver,
                -0.25F - (1 - raise) * 0.6F + Mth.sin(age * 7.1F) * shiver,
                -0.74F + kick * 0.09F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 13));
        pose.mulPose(Axis.XP.rotationDegrees(14 + kick * 9));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 65));
        // Del espacio del modelo (brazo colgando) al brazo extendido hacia delante
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(SCALE, SCALE, SCALE);
        // El punto de agarre es el extremo de la mano
        pose.translate(side / 16F, -10F / 16F, 0);
    }

    static void render(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen instanceof SuitStationScreen) {
            return;
        }
        Aim aim = AIMS.get(mc.player.getId());
        float age = age(aim, event.getPartialTick());
        if (age < 0) {
            return;
        }
        // Mientras apunta no se ve lo que lleve en las manos
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            event.setCanceled(true);
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        place(pose, aim, age);
        boolean drawn = SuitModels.renderAimArm(mc.player, aim.left() ? HumanoidArm.LEFT : HumanoidArm.RIGHT, pose,
                event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
        if (drawn) {
            event.setCanceled(true);
        }
    }

    /** En tercera persona: el brazo apunta a donde mira la cabeza, aunque el cuerpo vaya tumbado. */
    public static void pose(HumanoidModel<?> model, LivingEntity entity, float headYaw, float headPitch,
                            float ageInTicks) {
        float partial = ageInTicks - entity.tickCount;
        Aim aim = AIMS.get(entity.getId());
        float age = age(aim, partial);
        if (age < 0) {
            return;
        }
        float yaw = entity.getViewYRot(partial) * Mth.DEG_TO_RAD;
        float lean = SuitFlight.forwardLean(entity.getId(), partial, -Mth.sin(yaw), Mth.cos(yaw));
        float raise = raised(aim, age);
        float kick = aim.charging() ? 0 : Math.max(0, 1 - age / 5F);
        ModelPart arm = aim.left() ? model.leftArm : model.rightArm;
        float aimed = -Mth.HALF_PI + headPitch * Mth.DEG_TO_RAD - lean - kick * 0.25F;
        arm.xRot = Mth.lerp(raise, arm.xRot, aimed);
        arm.yRot = Mth.lerp(raise, arm.yRot, headYaw * Mth.DEG_TO_RAD);
        arm.zRot = Mth.lerp(raise, arm.zRot, 0);
    }

    /** Boca del canon en el mundo, tal como se esta viendo. */
    static Vec3 muzzle(LivingEntity entity, float side, boolean heavy, float partial) {
        Minecraft mc = Minecraft.getInstance();
        float sign = side < 0 ? -1 : 1;
        float out = heavy ? HEAVY_OUT : MUZZLE_OUT;
        Aim aim = AIMS.get(entity.getId());
        float age = age(aim, partial);
        if (entity == mc.player && mc.options.getCameraType().isFirstPerson() && age >= 0) {
            PoseStack pose = new PoseStack();
            place(pose, aim, age);
            Vector3f at = pose.last().pose().transformPosition(
                    new Vector3f(-sign * out / 16F, MUZZLE_ALONG / 16F, 0));
            // La mano se dibuja con un campo de vision fijo de 70 grados; el mundo, con el del jugador
            double world = mc.options.fov().get() * SuitFlight.fov() * (mc.player.getAbilities().flying ? 1.1 : 1);
            float k = (float) (Math.tan(Math.toRadians(world) / 2) / Math.tan(Math.toRadians(35)));
            Camera camera = mc.gameRenderer.getMainCamera();
            return camera.getPosition()
                    .add(new Vec3(camera.getLeftVector()).scale(-at.x * k))
                    .add(new Vec3(camera.getUpVector()).scale(at.y * k))
                    .add(new Vec3(camera.getLookVector()).scale(-at.z));
        }
        // Hombro del muneco (a 0,9375 de escala) y desde ahi hasta la boca siguiendo la mirada
        Vec3 look = entity.getViewVector(partial);
        float yaw = entity.getViewYRot(partial) * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        double lateral = (5 + out) / 16 * 0.9375;
        Vector3f shoulder = new Vector3f((float) (right.x * sign * lateral),
                (entity.isCrouching() ? 1.08F : 1.29F) - 0.9F, (float) (right.z * sign * lateral));
        Quaternionf tilt = SuitFlight.tiltOf(entity.getId(), partial);
        tilt.transform(shoulder);
        return entity.getPosition(partial).add(shoulder.x, shoulder.y + 0.9, shoulder.z)
                .add(look.scale(MUZZLE_ALONG / 16 * 0.9375));
    }
}
