package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.suit.SuitSequence;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** Que jugadores se estan vistiendo y desde cuando. */
public final class SuitUpAnimation {
    private static final Map<Integer, Long> STARTS = new HashMap<>();
    /** Ticks que faltan para devolver la camara a primera persona. */
    private static int camera;

    public static void start(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        STARTS.put(entityId, mc.level.getGameTime());
        // En primera persona no se veria nada: se mira de frente mientras dura
        if (mc.player != null && mc.player.getId() == entityId
                && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            camera = SuitSequence.END + 4;
        }
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (camera > 0 && --camera == 0 && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }

    /** Ticks desde que empezo, o un valor mayor que el final si no se esta vistiendo. */
    static float age(LivingEntity entity) {
        Long start = STARTS.get(entity.getId());
        if (start == null) {
            return SuitSequence.END;
        }
        float age = entity.level().getGameTime() - start
                + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        if (age >= SuitSequence.END || age < 0) {
            STARTS.remove(entity.getId());
            return SuitSequence.END;
        }
        return age;
    }

    private SuitUpAnimation() {
    }
}
