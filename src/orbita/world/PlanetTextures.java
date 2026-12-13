package orbita.world;

import orbita.render.Texture;

import java.awt.image.BufferedImage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class PlanetTextures {
    private PlanetTextures() {
    }

    public static void build(Universe u) {
        int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            Future<BufferedImage> sun = pool.submit(() -> sun(512, 256));
            Future<BufferedImage> mercury = pool.submit(() -> mercury(512, 256));
            Future<BufferedImage> venus = pool.submit(() -> venus(768, 384));
            Future<BufferedImage> venusClouds = pool.submit(() -> clouds(512, 256, 907, 0.40, 0.72, 255, 232, 170));
            Future<BufferedImage> earth = pool.submit(() -> earth(1536, 768, u.seed));
            Future<BufferedImage> earthClouds = pool.submit(() -> clouds(1024, 512, 71, 0.54, 0.52, 255, 255, 255));
            Future<BufferedImage> moon = pool.submit(() -> moon(512, 256));
            Future<BufferedImage> mars = pool.submit(() -> mars(768, 384));
            Future<BufferedImage> marsClouds = pool.submit(() -> clouds(384, 192, 907, 0.66, 0.22, 210, 160, 120));
            Future<BufferedImage> jupiter = pool.submit(() -> jupiter(1024, 512));
            Future<BufferedImage> saturn = pool.submit(() -> saturn(768, 384));
            Future<BufferedImage> saturnRings = pool.submit(() -> saturnRings(512));
            Future<BufferedImage> uranus = pool.submit(() -> uranus(512, 256));
            Future<BufferedImage> neptune = pool.submit(() -> neptune(512, 256));

            u.sun.texture = Texture.fromImage(sun.get(), true);
            u.mercury.texture = Texture.fromImage(mercury.get(), true);
            u.venus.texture = Texture.fromImage(venus.get(), true);
            u.venus.cloudTexture = Texture.fromImage(venusClouds.get(), true);
            u.earth.texture = Texture.fromImage(earth.get(), true);
            u.earth.cloudTexture = Texture.fromImage(earthClouds.get(), true);
            u.moon.texture = Texture.fromImage(moon.get(), true);
            u.mars.texture = Texture.fromImage(mars.get(), true);
            u.mars.cloudTexture = Texture.fromImage(marsClouds.get(), true);
            u.jupiter.texture = Texture.fromImage(jupiter.get(), true);
            u.saturn.texture = Texture.fromImage(saturn.get(), true);
            u.saturn.ringTexture = Texture.fromImage(saturnRings.get(), false);
            u.uranus.texture = Texture.fromImage(uranus.get(), true);
            u.neptune.texture = Texture.fromImage(neptune.get(), true);
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось сгенерировать текстуры планет", e);
        } finally {
            pool.shutdown();
        }
    }

    private static double[] dir(int x, int y, int w, int h) {
        double lon = (x + 0.5) / w * Math.PI * 2;
        double lat = (y + 0.5) / h * Math.PI;
        double sl = Math.sin(lat);
        return new double[]{sl * Math.cos(lon), Math.cos(lat), sl * Math.sin(lon)};
    }

    private static int rgb(double r, double g, double b) {
        int ri = (int) Math.max(0, Math.min(255, r * 255));
        int gi = (int) Math.max(0, Math.min(255, g * 255));
        int bi = (int) Math.max(0, Math.min(255, b * 255));
        return 0xff000000 | (ri << 16) | (gi << 8) | bi;
    }

    private static BufferedImage earth(int w, int h, long seed) {
        int salt = (int) (seed ^ (seed >>> 32));
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double landMask = continentalMask(d[0], d[1], d[2], salt);
                double detail = Noise.fbm(d[0] * 12, d[1] * 12, d[2] * 12, 4, 883 + salt);
                double latitude = Math.asin(Math.max(-1, Math.min(1, d[1])));
                double absLat = Math.abs(latitude);
                double r;
                double g;
                double b;
                if (landMask < 0.47) {
                    double depth = Noise.smoothstep(0.18, 0.47, landMask);
                    r = Noise.mix(0.012, 0.045, depth);
                    g = Noise.mix(0.055, 0.20, depth);
                    b = Noise.mix(0.22, 0.42, depth);
                    double shallow = Noise.smoothstep(0.40, 0.47, landMask);
                    r += shallow * 0.03;
                    g += shallow * 0.10;
                    b += shallow * 0.10;
                } else {
                    double land = Noise.smoothstep(0.47, 0.64, landMask);
                    double dryNoise = Noise.fbm(d[0] * 4.2 + 9, d[1] * 4.2, d[2] * 4.2, 5, 421 + salt);
                    double desertBand = Noise.smoothstep(0.24, 0.48,
                            1.0 - Math.abs(absLat - Math.toRadians(24)) / Math.toRadians(24));
                    double dry = Math.max(desertBand * 0.75, dryNoise * 0.45);
                    r = Noise.mix(0.12, 0.33, land) + (detail - 0.5) * 0.07;
                    g = Noise.mix(0.28, 0.43, land) + (detail - 0.5) * 0.07;
                    b = Noise.mix(0.10, 0.20, land) + (detail - 0.5) * 0.05;
                    r = Noise.mix(r, 0.61, dry * 0.62);
                    g = Noise.mix(g, 0.48, dry * 0.62);
                    b = Noise.mix(b, 0.25, dry * 0.62);
                    if (landMask > 0.68) {
                        double rock = Noise.smoothstep(0.68, 0.82, landMask);
                        r = Noise.mix(r, 0.46, rock);
                        g = Noise.mix(g, 0.44, rock);
                        b = Noise.mix(b, 0.40, rock);
                    }
                }
                double polar = Math.abs(d[1]);
                double ice = Noise.smoothstep(0.86, 0.94, polar + (detail - 0.5) * 0.035);
                if (ice > 0) {
                    r = Noise.mix(r, 0.92, ice);
                    g = Noise.mix(g, 0.95, ice);
                    b = Noise.mix(b, 0.98, ice);
                }
                img.setRGB(x, y, rgb(r, g, b));
            }
        }
        return img;
    }

    private static double continentalMask(double x, double y, double z, int salt) {
        double mask = Math.max(
                continentBlob(x, y, z, 8, 20, 1.00, 0.52),
                Math.max(
                        continentBlob(x, y, z, 48, 75, 0.98, 0.72),
                        Math.max(
                                continentBlob(x, y, z, 45, -100, 0.90, 0.62),
                                Math.max(
                                        continentBlob(x, y, z, -15, -60, 0.86, 0.46),
                                        Math.max(
                                                continentBlob(x, y, z, -25, 135, 0.72, 0.40),
                                                continentBlob(x, y, z, -82, 0, 0.95, 0.40))))));
        double noise = Noise.fbm(x * 2.2 + 4, y * 2.2, z * 2.2, 6, 1234 + salt);
        return mask * 0.82 + noise * 0.34 - 0.06;
    }

    private static double continentBlob(double x, double y, double z,
                                        double latDeg, double lonDeg,
                                        double weight, double radius) {
        double lat = Math.toRadians(latDeg);
        double lon = Math.toRadians(lonDeg);
        double cx = Math.cos(lat) * Math.cos(lon);
        double cy = Math.sin(lat);
        double cz = Math.cos(lat) * Math.sin(lon);
        double dot = Math.max(-1, Math.min(1, x * cx + y * cy + z * cz));
        double angle = Math.acos(dot);
        return weight * Math.exp(-(angle * angle) / (2 * radius * radius));
    }

    private static BufferedImage moon(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double base = Noise.fbm(d[0] * 3.4 + 2, d[1] * 3.4, d[2] * 3.4, 6, 77);
                double craters = Noise.fbm(d[0] * 14, d[1] * 14, d[2] * 14, 3, 991);
                double maria = Noise.fbm(d[0] * 1.6 + 7, d[1] * 1.6, d[2] * 1.6, 3, 420);
                double v = 0.46 + base * 0.20 + (craters - 0.5) * 0.12;
                if (maria < 0.44) v -= 0.10;
                v = Math.max(0.18, Math.min(0.84, v));
                img.setRGB(x, y, rgb(v, v * 0.99, v * 0.97));
            }
        }
        return img;
    }

    private static BufferedImage mercury(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double base = Noise.fbm(d[0] * 4.2 + 5, d[1] * 4.2, d[2] * 4.2, 6, 191);
                double craters = Noise.fbm(d[0] * 18, d[1] * 18, d[2] * 18, 3, 733);
                double v = 0.42 + base * 0.18 + (craters - 0.5) * 0.15;
                v = Math.max(0.16, Math.min(0.80, v));
                img.setRGB(x, y, rgb(v * 1.04, v * 0.99, v * 0.92));
            }
        }
        return img;
    }

    private static BufferedImage venus(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double n = Noise.fbm(d[0] * 2.4 + 12, d[1] * 2.4, d[2] * 2.4, 6, 441);
                double swirl = Noise.fbm(d[0] * 5.5, d[1] * 5.5, d[2] * 5.5, 4, 883);
                double band = Math.sin(d[1] * 10 + n * 3.4 + swirl * 1.5);
                double r = 0.78 + band * 0.05 + n * 0.10;
                double g = 0.58 + band * 0.06 + n * 0.12;
                double b = 0.28 + band * 0.03 + n * 0.08;
                img.setRGB(x, y, rgb(r, g, b));
            }
        }
        return img;
    }

    private static BufferedImage mars(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double n = Noise.fbm(d[0] * 2.6 + 12, d[1] * 2.6, d[2] * 2.6, 6, 555);
                double dark = Noise.fbm(d[0] * 5.5, d[1] * 5.5, d[2] * 5.5, 4, 991);
                double r = Noise.mix(0.54, 0.80, n);
                double g = Noise.mix(0.21, 0.42, n);
                double b = Noise.mix(0.12, 0.23, n);
                if (dark < 0.42) {
                    double k = Noise.smoothstep(0.42, 0.28, dark) * 0.55;
                    r = Noise.mix(r, 0.32, k);
                    g = Noise.mix(g, 0.21, k);
                    b = Noise.mix(b, 0.17, k);
                }
                double polar = Math.abs(d[1]);
                double ice = Noise.smoothstep(0.86, 0.93, polar + (n - 0.5) * 0.04);
                r = Noise.mix(r, 0.88, ice);
                g = Noise.mix(g, 0.86, ice);
                b = Noise.mix(b, 0.82, ice);
                img.setRGB(x, y, rgb(r, g, b));
            }
        }
        return img;
    }

    private static BufferedImage jupiter(int w, int h) {
        return gasGiant(w, h, 51,
                new float[]{0.86f, 0.79f, 0.65f},
                new float[]{0.64f, 0.43f, 0.27f},
                new float[]{0.93f, 0.89f, 0.79f},
                1.0f, 0.18f, 0.28f, 0.65f, 0.25f, 0.16f);
    }

    private static BufferedImage saturn(int w, int h) {
        return gasGiant(w, h, 72,
                new float[]{0.84f, 0.77f, 0.60f},
                new float[]{0.66f, 0.58f, 0.42f},
                new float[]{0.91f, 0.86f, 0.71f},
                0.0f, 0f, 0f, 0f, 0f, 0f);
    }

    private static BufferedImage uranus(int w, int h) {
        return gasGiant(w, h, 93,
                new float[]{0.56f, 0.80f, 0.84f},
                new float[]{0.44f, 0.67f, 0.74f},
                new float[]{0.64f, 0.86f, 0.88f},
                0.0f, 0f, 0f, 0f, 0f, 0f);
    }

    private static BufferedImage neptune(int w, int h) {
        return gasGiant(w, h, 113,
                new float[]{0.22f, 0.40f, 0.78f},
                new float[]{0.12f, 0.25f, 0.60f},
                new float[]{0.32f, 0.53f, 0.86f},
                1.0f, -0.42f, 2.1f, 0.22f, 0.10f, 0.24f);
    }

    private static BufferedImage gasGiant(int w, int h, int seed,
                                          float[] c1, float[] c2, float[] c3,
                                          float spot, float spotLat, float spotLon,
                                          float spotSize, float spotR, float spotG) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        double sl = Math.sin(spotLat);
        double cl = Math.cos(spotLat);
        double[] spotDir = {cl * Math.cos(spotLon), sl, cl * Math.sin(spotLon)};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double n = Noise.fbm(d[0] * 2.4 + seed, d[1] * 2.4, d[2] * 2.4, 5, seed);
                double fine = Noise.fbm(d[0] * 9, d[1] * 9, d[2] * 9, 3, seed + 19);
                double band = Math.sin(d[1] * 21 + n * 4.5 + fine * 1.8) * 0.5 + 0.5;
                double t = band;
                double r;
                double g;
                double b;
                if (t < 0.55) {
                    double k = t / 0.55;
                    r = Noise.mix(c1[0], c2[0], k);
                    g = Noise.mix(c1[1], c2[1], k);
                    b = Noise.mix(c1[2], c2[2], k);
                } else {
                    double k = (t - 0.55) / 0.45;
                    r = Noise.mix(c2[0], c3[0], k);
                    g = Noise.mix(c2[1], c3[1], k);
                    b = Noise.mix(c2[2], c3[2], k);
                }
                r += (fine - 0.5) * 0.06;
                g += (fine - 0.5) * 0.05;
                b += (fine - 0.5) * 0.04;
                if (spot > 0) {
                    double dot = d[0] * spotDir[0] + d[1] * spotDir[1] + d[2] * spotDir[2];
                    double angle = Math.acos(Math.max(-1, Math.min(1, dot)));
                    if (angle < spotSize) {
                        double k = 1 - angle / spotSize;
                        r = Noise.mix(r, spotR, k * 0.75);
                        g = Noise.mix(g, spotG, k * 0.75);
                        b = Noise.mix(b, 0.12, k * 0.75);
                    }
                }
                double polar = Math.abs(d[1]);
                double pole = Noise.smoothstep(0.92, 1.0, polar) * 0.18;
                r = Noise.mix(r, r * 0.75 + 0.08, pole);
                g = Noise.mix(g, g * 0.78 + 0.08, pole);
                b = Noise.mix(b, b * 0.82 + 0.10, pole);
                img.setRGB(x, y, rgb(r, g, b));
            }
        }
        return img;
    }

    private static BufferedImage sun(int w, int h) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double n = Noise.fbm(d[0] * 7, d[1] * 7, d[2] * 7, 5, 61);
                img.setRGB(x, y, rgb(1.0, 0.78 + n * 0.20, 0.38 + n * 0.32));
            }
        }
        return img;
    }

    private static BufferedImage clouds(int w, int h, int seed, double threshold, double opacity,
                                         int cr, int cg, int cb) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double[] d = dir(x, y, w, h);
                double n = Noise.fbm(d[0] * 3.0 + seed, d[1] * 3.0, d[2] * 3.0, 6, seed);
                n += (Noise.fbm(d[0] * 8, d[1] * 8, d[2] * 8, 3, seed + 9) - 0.5) * 0.12;
                double a = Noise.smoothstep(threshold, threshold + 0.16, n) * opacity;
                int alpha = (int) (Math.max(0, Math.min(1, a)) * 255);
                int color = (255 << 24) | (cr << 16) | (cg << 8) | cb;
                img.setRGB(x, y, (color & 0x00ffffff) | (alpha << 24));
            }
        }
        return img;
    }

    private static BufferedImage saturnRings(int w) {
        BufferedImage img = new BufferedImage(w, 2, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < w; x++) {
            double t = (x + 0.5) / w;
            double n = Noise.fbm(t * 9, 0.5, 0.5, 4, 17);
            double a = 0.30 + n * 0.55;
            if (t < 0.06 || t > 0.96) a *= 0.15;
            if (Math.abs(t - 0.33) < 0.018) a *= 0.08;
            if (Math.abs(t - 0.58) < 0.012) a *= 0.12;
            int alpha = (int) (Math.max(0, Math.min(1, a)) * 255);
            int color = (235 << 24) | (214 << 16) | (174 << 8) | 132;
            img.setRGB(x, 0, (color & 0x00ffffff) | (alpha << 24));
            img.setRGB(x, 1, (color & 0x00ffffff) | (alpha << 24));
        }
        return img;
    }
}
