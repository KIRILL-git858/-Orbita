package orbita.world;

import orbita.render.Mesh;
import orbita.render.MeshBuilder;
import orbita.render.Renderer;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.Random;

public final class SurfacePatch implements AutoCloseable {
    public final CelestialBody body;
    private final Vector3d up = new Vector3d();
    private final Quaternionf rotation = new Quaternionf();
    private final Mesh mesh;

    public SurfacePatch(CelestialBody body, Vector3d site, double size, int grid, long seed) {
        this.body = body;
        up.set(site).sub(body.position).normalize();
        rotation.rotationTo(new Vector3f(0, 1, 0),
                new Vector3f((float) up.x, (float) up.y, (float) up.z));
        mesh = build(size, grid, seed);
    }

    private Mesh build(double size, int grid, long seed) {
        Random rnd = new Random(seed);
        double radius = body.radius;
        float br;
        float bg;
        float bb;
        switch (body.id) {
            case "earth" -> {
                br = 0.23f;
                bg = 0.36f;
                bb = 0.14f;
            }
            case "moon" -> {
                br = 0.58f;
                bg = 0.57f;
                bb = 0.54f;
            }
            case "mercury" -> {
                br = 0.52f;
                bg = 0.50f;
                bb = 0.47f;
            }
            case "venus" -> {
                br = 0.78f;
                bg = 0.66f;
                bb = 0.42f;
            }
            case "mars" -> {
                br = 0.66f;
                bg = 0.42f;
                bb = 0.29f;
            }
            default -> {
                br = 0.45f;
                bg = 0.43f;
                bb = 0.40f;
            }
        }

        boolean earth = body.id.equals("earth");
        int craterCount = (body.id.equals("moon") ? 46 : earth ? 3 : 30) + 3;
        double[] cx = new double[craterCount];
        double[] cz = new double[craterCount];
        double[] cr = new double[craterCount];
        cx[0] = -size * 0.030;
        cz[0] = -size * 0.025;
        cr[0] = size * 0.010;
        cx[1] = -size * 0.050;
        cz[1] = size * 0.010;
        cr[1] = size * 0.012;
        cx[2] = size * 0.030;
        cz[2] = -size * 0.040;
        cr[2] = size * 0.016;
        for (int i = 3; i < craterCount; i++) {
            cx[i] = (rnd.nextDouble() * 1.84 - 0.92) * size;
            cz[i] = (rnd.nextDouble() * 1.84 - 0.92) * size;
            cr[i] = size * (0.012 + rnd.nextDouble() * 0.055);
        }

        MeshBuilder mb = new MeshBuilder();
        int rings = Math.max(96, grid);
        int segments = 288;
        double centerY = radius + 0.08;
        int center = mb.vertex(0, (float) centerY, 0, 0, 1, 0, 0, 0);
        int[][] idx = new int[rings + 1][segments + 1];
        for (int i = 1; i <= rings; i++) {
            double t = (double) i / rings;
            double rr = size * Math.pow(t, 1.55);
            for (int j = 0; j <= segments; j++) {
                double a = Math.PI * 2 * j / segments;
                double x = Math.cos(a) * rr;
                double z = Math.sin(a) * rr;
                double y = Math.sqrt(Math.max(0, radius * radius - rr * rr)) + 0.08;
                float nx = (float) (x / radius);
                float ny = (float) (y / radius);
                float nz = (float) (z / radius);

                double n = Noise.value(x * 0.03, z * 0.03, 0.5, (int) (seed & 0x7fffffff));
                double fine = Noise.value(x * 0.37 + 11, z * 0.37 + 5, 0.5,
                        (int) ((seed >> 8) & 0x7fffffff));
                double shade = 0.84 + n * 0.24 + (fine - 0.5) * 0.10;
                double distSite = Math.hypot(x, z);
                if (!earth) {
                    for (int c = 0; c < craterCount; c++) {
                        double d = Math.hypot(x - cx[c], z - cz[c]);
                        if (d < cr[c] * 0.82) {
                            shade *= 0.66;
                        } else if (d < cr[c] * 1.06) {
                            shade *= 1.16;
                        }
                    }
                }
                if (distSite < 42) shade = 0.95 + n * 0.08;
                shade = Math.max(0.55, Math.min(1.18, shade));
                mb.color((float) (br * shade), (float) (bg * shade), (float) (bb * shade));
                idx[i][j] = mb.vertex((float) x, (float) y, (float) z, nx, ny, nz, 0, 0);
            }
        }
        for (int j = 0; j < segments; j++) {
            mb.triangle(center, idx[1][j], idx[1][j + 1]);
        }
        for (int i = 1; i < rings; i++) {
            for (int j = 0; j < segments; j++) {
                int a = idx[i][j];
                int b = idx[i][j + 1];
                int c = idx[i + 1][j];
                int d = idx[i + 1][j + 1];
                mb.triangle(a, d, c);
                mb.triangle(a, b, d);
            }
        }

        for (int i = 0; i < (earth ? 22 : 90); i++) {
            double ang = rnd.nextDouble() * Math.PI * 2;
            double rr = 45 + rnd.nextDouble() * size * 0.72;
            double x = Math.cos(ang) * rr;
            double z = Math.sin(ang) * rr;
            double y = Math.sqrt(Math.max(0, radius * radius - rr * rr)) + 0.08;
            float s = (float) (0.18 + rnd.nextDouble() * 1.15);
            float shade = (float) (0.78 + rnd.nextDouble() * 0.18);
            mb.color(br * shade, bg * shade, bb * shade);
            mb.addBox((float) x, (float) (y + s * 0.45), (float) z,
                    s * 1.35f, s * 0.9f, s * 1.10f);
        }
        return mb.build();
    }

    public Vector3d center() {
        return new Vector3d(body.position).fma(body.radius, up);
    }

    public void draw(Renderer renderer) {
        Matrix4f model = new Matrix4f()
                .translation(renderer.rel(body.position))
                .rotate(rotation);
        renderer.drawMesh(mesh, model, new Vector3f(1, 1, 1), null, true);
    }

    @Override
    public void close() {
        mesh.close();
    }
}
