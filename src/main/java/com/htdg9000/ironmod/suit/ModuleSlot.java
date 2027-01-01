package com.htdg9000.ironmod.suit;

import java.util.Locale;

/** Huecos de modulo del traje, en el orden en que aparecen en la estacion. */
public enum ModuleSlot {
    HEAD, CHEST, BACK, ARMS, FEET, SHOULDERS, LEGS;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
