package com.htdg9000.ironmod.network;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Copia en el cliente del equipo de cada jugador visible. No usa clases solo-cliente. */
public final class ClientGearState {
    private static final Map<Integer, GearSyncPayload> STATES = new ConcurrentHashMap<>();

    public static void update(GearSyncPayload payload) {
        STATES.put(payload.entityId(), payload);
    }

    @Nullable
    public static GearSyncPayload get(int entityId) {
        return STATES.get(entityId);
    }

    public static void clear() {
        STATES.clear();
    }

    private ClientGearState() {
    }
}
