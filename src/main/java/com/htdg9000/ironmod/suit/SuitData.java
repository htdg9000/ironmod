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
        List<Integer> fixedColors = new ArrayList<>(PIECES * ZONES);
        for (int i = 0; i < PIECES * ZONES; i++) {
            fixedColors.add(i < colors.size() ? colors.get(i) & 0xFFFFFF : DEFAULT_ZONE_COLORS[i % ZONES]);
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
        return colors.get(piece * ZONES + zone);
    }

    /** @param piece indice de pieza, o -1 para pintar todas */
    public static int defaultColor(int zone) {
        return DEFAULT_ZONE_COLORS[zone];
    }

    public SuitData withColor(int piece, int zone, int rgb) {
        if (zone < 0 || zone >= ZONES || piece < -1 || piece >= PIECES) {
            return this;
        }
        List<Integer> copy = new ArrayList<>(colors);
        for (int p = 0; p < PIECES; p++) {
            if (piece == -1 || piece == p) {
                copy.set(p * ZONES + zone, rgb & 0xFFFFFF);
            }
        }
        return new SuitData(copy, modules, integrity, energy, folds);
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
