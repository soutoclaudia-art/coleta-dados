package br.terra.core;

/** Ruido de gradiente 2D deterministico e funcoes de hash. */
public final class Noise {
    private final long seed;
    private static final double[] GX = {1, -1, 0, 0, 0.7071, -0.7071, 0.7071, -0.7071};
    private static final double[] GZ = {0, 0, 1, -1, 0.7071, 0.7071, -0.7071, -0.7071};

    public Noise(long seed) { this.seed = seed; }

    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static double hash2(long seed, int x, int z) {
        long h = mix(seed + x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL);
        return (h >>> 11) * 0x1.0p-53;
    }

    public static double hash3(long seed, int x, int y, int z) {
        long h = mix(seed + x * 0x9E3779B97F4A7C15L + y * 0x632BE59BD9B4E019L + z * 0xC2B2AE3D27D4EB4FL);
        return (h >>> 11) * 0x1.0p-53;
    }

    private double grad(int ix, int iz, double fx, double fz) {
        int g = (int) (mix(seed + ix * 0x9E3779B97F4A7C15L + iz * 0xC2B2AE3D27D4EB4FL) & 7);
        return GX[g] * fx + GZ[g] * fz;
    }

    private static double fade(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }

    public double noise(double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        double a = grad(ix, iz, fx, fz);
        double b = grad(ix + 1, iz, fx - 1, fz);
        double c = grad(ix, iz + 1, fx, fz - 1);
        double d = grad(ix + 1, iz + 1, fx - 1, fz - 1);
        double u = fade(fx), v = fade(fz);
        double ab = a + (b - a) * u, cd = c + (d - c) * u;
        return (ab + (cd - ab) * v) * 1.4;
    }

    public double fbm(double x, double z, int oct) {
        double sum = 0, amp = 1, tot = 0, f = 1;
        for (int i = 0; i < oct; i++) {
            sum += noise(x * f + i * 31.7, z * f - i * 17.3) * amp;
            tot += amp;
            amp *= 0.5;
            f *= 2;
        }
        return sum / tot;
    }

    /** Ruido de valor 3D suave em [-1,1]. */
    public double noise3(double x, double y, double z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        double u = fade(fx), v = fade(fy), w = fade(fz);
        double c000 = hash3(seed, ix, iy, iz), c100 = hash3(seed, ix + 1, iy, iz);
        double c010 = hash3(seed, ix, iy + 1, iz), c110 = hash3(seed, ix + 1, iy + 1, iz);
        double c001 = hash3(seed, ix, iy, iz + 1), c101 = hash3(seed, ix + 1, iy, iz + 1);
        double c011 = hash3(seed, ix, iy + 1, iz + 1), c111 = hash3(seed, ix + 1, iy + 1, iz + 1);
        double x00 = c000 + (c100 - c000) * u, x10 = c010 + (c110 - c010) * u;
        double x01 = c001 + (c101 - c001) * u, x11 = c011 + (c111 - c011) * u;
        double y0 = x00 + (x10 - x00) * v, y1 = x01 + (x11 - x01) * v;
        return (y0 + (y1 - y0) * w) * 2 - 1;
    }
}
