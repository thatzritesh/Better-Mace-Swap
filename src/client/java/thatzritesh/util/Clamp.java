package thatzritesh.util;

/** Mth.clamp was removed in 26.4; this keeps its forgiving behaviour (no exception when min > max). */
public final class Clamp {
    private Clamp() {}

    public static double clamp(double v, double min, double max) {
        return v < min ? min : Math.min(v, max);
    }

    public static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(v, max);
    }

    public static int clamp(int v, int min, int max) {
        return v < min ? min : Math.min(v, max);
    }
}
