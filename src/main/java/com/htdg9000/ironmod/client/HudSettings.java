package com.htdg9000.ironmod.client;

import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Donde y como ve cada jugador las barras del traje. Se guarda en config/ironmod-hud.properties. */
final class HudSettings {
    private static final Properties SAVED = load();
    static final HudSettings ENERGY = new HudSettings("", 0.98F, 0xFFE8C46E, 0xFFFFE9B0);
    /** La ventana del cuerpo mientras se pilota el dron; de serie, arriba a la izquierda. */
    static final HudSettings FEED = new HudSettings("feed.", 0F, 0F, 0, 0);
    static final HudSettings INTEGRITY = new HudSettings("integrity.", 0.02F, 0xFFD9534F, 0xFFFF9A90);

    private final String prefix;
    final int color;
    final int shine;
    /** 0 = barra vertical, 1 = sobre corazones y armadura, 2 = sobre la comida. */
    int style;
    /** Posicion de la barra vertical, de 0 a 1 sobre el hueco libre de la pantalla. */
    float x;
    float y;
    int height;
    int width;

    private HudSettings(String prefix, float defaultX, int color, int shine) {
        this(prefix, defaultX, 0.5F, color, shine);
    }

    private HudSettings(String prefix, float defaultX, float defaultY, int color, int shine) {
        this.prefix = prefix;
        this.color = color;
        this.shine = shine;
        style = (int) clamp(read("style", 0), 0, 2);
        x = clamp(read("x", defaultX), 0, 1);
        y = clamp(read("y", defaultY), 0, 1);
        height = (int) clamp(read("height", 60), 20, 150);
        width = (int) clamp(read("width", 6), 3, 16);
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("ironmod-hud.properties");
    }

    private static Properties load() {
        Properties saved = new Properties();
        if (Files.exists(file())) {
            try (Reader reader = Files.newBufferedReader(file())) {
                saved.load(reader);
            } catch (IOException error) {
                // Sin archivo legible se usan los valores por defecto
            }
        }
        return saved;
    }

    private float read(String key, float fallback) {
        try {
            return Float.parseFloat(SAVED.getProperty(prefix + key, Float.toString(fallback)));
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    void save() {
        SAVED.setProperty(prefix + "style", Integer.toString(style));
        SAVED.setProperty(prefix + "x", Float.toString(x));
        SAVED.setProperty(prefix + "y", Float.toString(y));
        SAVED.setProperty(prefix + "height", Integer.toString(height));
        SAVED.setProperty(prefix + "width", Integer.toString(width));
        try (Writer writer = Files.newBufferedWriter(file())) {
            SAVED.store(writer, "Barras del traje");
        } catch (IOException error) {
            // No es grave: se volvera a intentar en el proximo cambio
        }
    }
}
