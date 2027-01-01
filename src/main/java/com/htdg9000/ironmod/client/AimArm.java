package com.htdg9000.ironmod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** En primera persona, al disparar se levanta hacia la mira el brazo que dispara, con su canon. */
final class AimArm {
    private static final float SCALE = 0.52F;

    private static boolean left;
    private static boolean charging;
    private static long start;
    private static int duration;

    /** Solo interesa lo que dispara el jugador local. */
    static void raise(int entityId, float side, int ticks, boolean charge) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.player.getId() != entityId) {
            return;
        }
        left = side < 0;
        start = mc.level.getGameTime();
        duration = ticks;
        charging = charge;
    }

    static void render(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen instanceof SuitStationScreen) {
            return;
        }
        float age = mc.level.getGameTime() - start + event.getPartialTick();
        if (age < 0 || age >= duration) {
            return;
        }
        // Mientras apunta no se ve lo que lleve en las manos
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            event.setCanceled(true);
            return;
        }
        // Sube de golpe y baja al final
        float raise = Mth.clamp(Math.min((age + 1) / 2.5F, (duration - age) / 3F), 0, 1);
        float side = left ? -1 : 1;
        // Retroceso al disparar; cargando, tiembla cada vez mas
        float kick = charging ? 0 : Math.max(0, 1 - age / 5F);
        float shiver = charging ? Math.min(1, age / 20F) * 0.008F : 0;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // La palma queda donde nace el laser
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
        boolean drawn = SuitModels.renderAimArm(mc.player, left ? HumanoidArm.LEFT : HumanoidArm.RIGHT, pose,
                event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
        if (drawn) {
            event.setCanceled(true);
        }
    }

    private AimArm() {
    }
}
