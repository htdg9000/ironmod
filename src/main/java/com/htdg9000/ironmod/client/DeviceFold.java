package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.suit.SuitData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/** Pliega y despliega poco a poco los canones y los propulsores. */
final class DeviceFold {
    /** Lo que tarda en salir o en guardarse. */
    private static final float TICKS = 4F;

    private static final class State {
        float out;
        double time;
    }

    private static final Map<Integer, State> STATES = new HashMap<>();

    static void clear() {
        STATES.clear();
    }

    /**
     * Cuanto esta fuera un aparato de un brazo o pierna: 0 guardado, 1 desplegado.
     *
     * @param used si se esta usando ahora mismo, que lo saca en cualquier modo
     */
    static float out(LivingEntity entity, SuitData data, SuitData.Device device, boolean left, boolean used) {
        Minecraft mc = Minecraft.getInstance();
        // La figura del editor los ensena siempre
        if (!(entity instanceof Player) || mc.level == null) {
            return 1;
        }
        boolean wanted = used || switch (data.mode(device)) {
            case SuitData.CANNON_AUTO -> false;
            case SuitData.CANNON_KEY -> !data.folded(device);
            default -> true;
        };
        double now = mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
        int key = entity.getId() * 4 + device.ordinal() * 2 + (left ? 1 : 0);
        State state = STATES.get(key);
        if (state == null) {
            state = new State();
            state.out = wanted ? 1 : 0;
            state.time = now;
            STATES.put(key, state);
        }
        float step = (float) Math.max(0, now - state.time) / TICKS;
        state.time = now;
        state.out = Mth.clamp(state.out + (wanted ? step : -step), 0, 1);
        return state.out;
    }

    /** El modelo es compartido: se escribe todo en cada dibujo. El canon encoge hacia dentro del brazo. */
    static void cannon(ModelPart part, boolean installed, float out) {
        part.visible = installed && out > 0;
        part.xScale = 0.35F + 0.65F * out;
        part.yScale = 0.8F + 0.2F * out;
        part.zScale = 0.6F + 0.4F * out;
    }

    /** El propulsor se mete en la pantorrilla. */
    static void thruster(ModelPart part, boolean installed, float out) {
        part.visible = installed && out > 0;
        part.xScale = 0.5F + 0.5F * out;
        part.yScale = 0.9F + 0.1F * out;
        part.zScale = 0.35F + 0.65F * out;
    }

    private DeviceFold() {
    }
}
