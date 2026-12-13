package orbita.world;

public final class Noise {
    private Noise() {
    }

    public static double hash(int x, int y, int z, int seed) {
        long h = seed;
        h = h * 73856093L ^ x * 19349663L;
        h = h * 83492791L ^ y * 2971215073L;
        h = h * 2654435761L ^ z * 668265263L;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (h & 0x7fffffffffffffffL) / (double) Long.MAX_VALUE;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    public static double value(double x, double y, double z, int seed) {
        int xi = fastFloor(x);
        int yi = fastFloor(y);
        int zi = fastFloor(z);
        double xf = x - xi;
        double yf = y - yi;
        double zf = z - zi;
        double u = fade(xf);
        double v = fade(yf);
        double w = fade(zf);

        double x00 = lerp(hash(xi, yi, zi, seed), hash(xi + 1, yi, zi, seed), u);
        double x10 = lerp(hash(xi, yi + 1, zi, seed), hash(xi + 1, yi + 1, zi, seed), u);
        double x01 = lerp(hash(xi, yi, zi + 1, seed), hash(xi + 1, yi, zi + 1, seed), u);
        double x11 = lerp(hash(xi, yi + 1, zi + 1, seed), hash(xi + 1, yi + 1, zi + 1, seed), u);

        double y0 = lerp(x00, x10, v);
        double y1 = lerp(x01, x11, v);
        return lerp(y0, y1, w);
    }

    public static double fbm(double x, double y, double z, int octaves, int seed) {
        double sum = 0;
        double amp = 0.5;
        double norm = 0;
        double freq = 1;
        for (int i = 0; i < octaves; i++) {
            sum += value(x * freq, y * freq, z * freq, seed + i * 131) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.03;
        }
        return sum / norm;
    }

    public static int fastFloor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    public static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.max(0, Math.min(1, (x - edge0) / (edge1 - edge0)));
        return t * t * (3 - 2 * t);
    }

    public static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
