package com.htdg9000.ironmod.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Estado completo de un traje. Es inmutable.
 *
 * @param colors    12 colores RGB: 4 piezas (casco, pecho, piernas, botas) x 3 zonas
 *                  (principal, secundario, luces)
 * @param modules   5 huecos de modulo ({@link ModuleSlot}); cadena vacia = hueco libre
 */
public record SuitData(List<Integer> colors, List<String> modules, int integrity, int energy,
                       int folds) {
    /** Como se pliegan canones y propulsores: se guardan solos, siempre fuera, o con su tecla. */
    public static final int CANNON_AUTO = 0;
    public static final int CANNON_OUT = 1;
    public static final int CANNON_KEY = 2;
    private static final int FOLDED = 4;
    private static final int DRONE_AWAY = 1 << 6;

    /** Cada aparato ocupa tres bits de {@code folds}. */
    public enum Device {
        CANNONS, THRUSTERS;

        private int shift() {
            return ordinal() * 3;
        }

        /** Asi un cero guardado significa "siempre fuera" tambien en los propulsores. */
        private int flip() {
            return this == CANNONS ? 0 : CANNON_OUT;
        }
    }

    public static final int PIECES = 4;
    /** Los aparatos se pintan como piezas aparte. */
    public static final int CANNON_PIECE = 4;
    public static final int THRUSTER_PIECE = 5;
    public static final int DRONE_PIECE = 6;
    public static final int PAINTABLE = 7;
    /** Un aparato sin color propio lleva el de la pieza en la que va. */
    public static final int INHERIT = 1 << 24;
    private static final int[] PARENT = {1, 3, 1};
    public static final int ZONES = 3;

    public static final int BASE_INTEGRITY = 400;
    public static final int PLATING_BONUS = 250;
    public static final int BASE_ENERGY = 2400;
    public static final int BATTERY_BONUS = 2400;
    public static final int MIN_DEPLOY_INTEGRITY = 40;

    private static final int[] DEFAULT_ZONE_COLORS = {0xF9C552, 0xACB0B6, 0xEBFFFA};

    public static final Codec<SuitData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.listOf().fieldOf("colors").forGetter(SuitData::colors),
            Codec.STRING.listOf().fieldOf("modules").forGetter(SuitData::modules),
            Codec.INT.fieldOf("integrity").forGetter(SuitData::integrity),
            Codec.INT.fieldOf("energy").forGetter(SuitData::energy),
            Codec.INT.optionalFieldOf("cannon", CANNON_OUT).forGetter(SuitData::folds)
    ).apply(instance, SuitData::new));

    public static final StreamCodec<ByteBuf, SuitData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SuitData::colors,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SuitData::modules,
            ByteBufCodecs.VAR_INT, SuitData::integrity,
            ByteBufCodecs.VAR_INT, SuitData::energy,
            ByteBufCodecs.VAR_INT, SuitData::folds,
            SuitData::new);

    public SuitData {
        List<Integer> fixedColors = new ArrayList<>(PAINTABLE * ZONES);
        for (int i = 0; i < PAINTABLE * ZONES; i++) {
            boolean device = i >= PIECES * ZONES;
            int color = i < colors.size() ? colors.get(i) : device ? INHERIT : DEFAULT_ZONE_COLORS[i % ZONES];
            fixedColors.add(device && color == INHERIT ? INHERIT : color & 0xFFFFFF);
        }
        List<String> fixedModules = new ArrayList<>();
        for (int i = 0; i < ModuleSlot.values().length; i++) {
            fixedModules.add(i < modules.size() ? modules.get(i) : "");
        }
        colors = List.copyOf(fixedColors);
        modules = List.copyOf(fixedModules);
    }

    public static SuitData createDefault() {
        return new SuitData(List.of(), List.of(), BASE_INTEGRITY, BASE_ENERGY, CANNON_OUT);
    }

    public int color(int piece, int zone) {
        int color = colors.get(piece * ZONES + zone);
        return color == INHERIT ? colors.get(PARENT[piece - PIECES] * ZONES + zone) : color;
    }

    /** @param piece indice de pieza, o -1 para pintar todas */
    public static int defaultColor(int zone) {
        return DEFAULT_ZONE_COLORS[zone];
    }

    /** Pintar todo (-1) deja ademas los aparatos siguiendo a sus piezas. */
    public SuitData withColor(int piece, int zone, int rgb) {
        if (zone < 0 || zone >= ZONES || piece < -1 || piece >= PAINTABLE) {
            return this;
        }
        List<Integer> copy = new ArrayList<>(colors);
        for (int p = 0; p < PAINTABLE; p++) {
            if (piece == p) {
                copy.set(p * ZONES + zone, p >= PIECES && rgb == INHERIT ? INHERIT : rgb & 0xFFFFFF);
            } else if (piece == -1) {
                copy.set(p * ZONES + zone, p < PIECES ? rgb & 0xFFFFFF : INHERIT);
            }
        }
        return new SuitData(copy, modules, integrity, energy, folds);
    }

    public SuitData withColors(List<Integer> newColors) {
        return new SuitData(newColors, modules, integrity, energy, folds);
    }

    @Nullable
    public SuitModule module(ModuleSlot slot) {
        return SuitModule.byKey(modules.get(slot.ordinal()));
    }

    public boolean has(SuitModule module) {
        return module(module.slot()) == module;
    }

    public boolean hasBlaster() {
        return has(SuitModule.BLASTER) || has(SuitModule.HEAVY_BLASTER);
    }

    public int mode(Device device) {
        return (folds >> device.shift() & 3) ^ device.flip();
    }

    /** Guardado con la tecla; solo cuenta en el modo de tecla. */
    public boolean folded(Device device) {
        return (folds >> device.shift() & FOLDED) != 0;
    }

    public boolean hasDevice(Device device) {
        return device == Device.CANNONS ? hasBlaster()
                : has(SuitModule.THRUSTER) || has(SuitModule.MEGA_THRUSTER);
    }

    /** El hombro esta vacio: el dron espia vuela o esta roto. */
    public boolean droneAway() {
        return (folds & DRONE_AWAY) != 0;
    }

    public SuitData withDroneAway(boolean away) {
        return withFolds(away ? folds | DRONE_AWAY : folds & ~DRONE_AWAY);
    }

    public SuitData withFolds(int value) {
        return new SuitData(colors, modules, integrity, energy, value);
    }

    public SuitData withMode(Device device, int mode) {
        if (mode < CANNON_AUTO || mode > CANNON_KEY) {
            return this;
        }
        return withFolds(folds & ~(3 << device.shift()) | (mode ^ device.flip()) << device.shift());
    }

    public SuitData withFolded(Device device, boolean folded) {
        int bit = FOLDED << device.shift();
        return withFolds(folded ? folds | bit : folds & ~bit);
    }

    public int maxIntegrity() {
        return BASE_INTEGRITY + (has(SuitModule.PLATING) ? PLATING_BONUS : 0);
    }

    public int maxEnergy() {
        return BASE_ENERGY + (has(SuitModule.BATTERY) ? BATTERY_BONUS : 0);
    }

    public SuitData withIntegrity(int value) {
        return new SuitData(colors, modules, Math.max(0, Math.min(value, maxIntegrity())), energy, folds);
    }

    public SuitData withEnergy(int value) {
        return new SuitData(colors, modules, integrity, Math.max(0, Math.min(value, maxEnergy())), folds);
    }

    /** Quita los modulos sin recortar resistencia ni energia (se usa dentro de la estacion). */
    public SuitData withoutModules() {
        return new SuitData(colors, List.of(), integrity, energy, folds);
    }

    /** Instala los modulos y recorta resistencia y energia a los nuevos maximos. */
    public SuitData withModules(List<String> newModules) {
        SuitData next = new SuitData(colors, newModules, integrity, energy, folds);
        return next.withIntegrity(next.integrity).withEnergy(next.energy);
    }
}
