package com.htdg9000.ironmod.suit;

import javax.annotation.Nullable;
import java.util.Locale;

public enum SuitModule {
    VISOR(ModuleSlot.HEAD),
    PLATING(ModuleSlot.CHEST),
    BATTERY(ModuleSlot.CHEST),
    STEALTH_DRONE(ModuleSlot.BACK),
    BLASTER(ModuleSlot.ARMS),
    HEAVY_BLASTER(ModuleSlot.ARMS),
    THRUSTER(ModuleSlot.FEET),
    MEGA_THRUSTER(ModuleSlot.FEET),
    CHEST_BEAM(ModuleSlot.CHEST),
    SPY_DRONE(ModuleSlot.SHOULDERS);

    private final ModuleSlot slot;

    SuitModule(ModuleSlot slot) {
        this.slot = slot;
    }

    public ModuleSlot slot() {
        return slot;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String itemName() {
        return key() + "_module";
    }

    @Nullable
    public static SuitModule byKey(String key) {
        for (SuitModule module : values()) {
            if (module.key().equals(key)) {
                return module;
            }
        }
        return null;
    }
}
