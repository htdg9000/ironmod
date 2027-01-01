package com.htdg9000.ironmod.suit;

/** Tiempos, en ticks, de la secuencia de puesta. Los comparten servidor y cliente. */
public final class SuitSequence {
    public static final int RIGHT_BOOT = 4;
    public static final int LEFT_BOOT = 10;
    public static final int RIGHT_LEG = 18;
    public static final int LEFT_LEG = 22;
    public static final int CHEST = 34;
    public static final int RIGHT_ARM = 44;
    public static final int LEFT_ARM = 48;
    public static final int HELMET = 60;
    /** Lo que tarda cada placa en llegar a su sitio. */
    public static final int RISE = 12;
    public static final int[] STARTS = {
            RIGHT_BOOT, LEFT_BOOT, RIGHT_LEG, LEFT_LEG, CHEST, RIGHT_ARM, LEFT_ARM, HELMET};
    public static final int MASK_START = 74;
    public static final int MASK_END = 84;
    public static final int END = 100;

    /** Las luces estan apagadas hasta cerrar la mascara; luego parpadean y se quedan. */
    public static boolean lit(float age) {
        return age >= END - 6 || age >= MASK_END && (int) (age - MASK_END) / 3 % 2 == 0;
    }

    private SuitSequence() {
    }
}
