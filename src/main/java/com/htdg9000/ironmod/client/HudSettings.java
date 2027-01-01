package com.htdg9000.ironmod.client;

import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Como quiere ver cada jugador la energia del traje. Se guarda en config/ironmod-hud.properties. */
final class HudSettings {
    /** 0 = barra vertical, 1 = sobre corazones y armadura, 2 = sobre la comida. */
    static int style;
    /** Posicion de la barra vertical, de 0 a 1 sobre el hueco libre de la pantalla. */
    static float x = 0.98F;
    static float y = 0.5F;
    static int height = 60;
    static int width = 6;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("ironmod-hud.properties");
    }

    static {
        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                Properties saved = new Properties();
                saved.load(reader);
                style = (int) clamp(read(saved, "style", style), 0, 2);
                x = clamp(read(saved, "x", x), 0, 1);
                y = clamp(read(saved, "y", y), 0, 1);
                height = (int) clamp(read(saved, "height", height), 20, 150);
                width = (int) clamp(read(saved, "width", width), 3, 16);
            } catch (IOException error) {
                // Sin archivo legible se usan los valores por defecto
            }
        }
    }

    private static float read(Properties saved, String key, float fallback) {
        try {
            return Float.parseFloat(saved.getProperty(key, Float.toString(fallback)));
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    static void save() {
        Properties saved = new Properties();
        saved.setProperty("style", Integer.toString(style));
        saved.setProperty("x", Float.toString(x));
        saved.setProperty("y", Float.toString(y));
        saved.setProperty("height", Integer.toString(height));
        saved.setProperty("width", Integer.toString(width));
        try (Writer writer = Files.newBufferedWriter(file())) {
            saved.store(writer, "Indicador de energia del traje");
        } catch (IOException error) {
            // No es grave: se volvera a intentar en el proximo cambio
        }
    }

    private HudSettings() {
    }
}
