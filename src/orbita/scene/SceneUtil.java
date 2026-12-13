package orbita.scene;

import orbita.Game;
import orbita.render.Camera;
import orbita.render.Mesh;
import orbita.render.Renderer;
import orbita.world.Astronaut;
import orbita.world.CelestialBody;
import orbita.world.Part;
import orbita.world.PartMeshes;
import orbita.world.RocketDesign;
import orbita.world.Stage;
import orbita.world.Universe;
import orbita.world.Vehicle;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;
import java.util.Locale;

public final class SceneUtil {
    private SceneUtil() {
    }

    public static final class Sky {
        public final float r;
        public final float g;
        public final float b;
        public final float stars;
        public final float atmosphere;

        Sky(float r, float g, float b, float stars, float atmosphere) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.stars = stars;
            this.atmosphere = atmosphere;
        }
    }

    public static Sky sky(Universe universe, Vector3d pos) {
        CelestialBody body = universe.dominantBody(pos);
        Vector3d r = new Vector3d(pos).sub(body.position);
        double dist = r.length();
        Vector3d up = new Vector3d(r).normalize();
        double alt = Math.max(0, dist - body.radius);
        Vector3d sunDir = new Vector3d(universe.sun.position).sub(pos).normalize();
        double day = smoothstep(-0.18, 0.18, up.dot(sunDir));
        double atmo = body.hasAtmosphere()
                ? Math.pow(Math.max(0, 1 - alt / body.atmosphereHeight), 0.75) : 0;

        double dr = 0.33, dg = 0.55, db = 0.86;
        switch (body.id) {
            case "mars" -> {
                dr = 0.66;
                dg = 0.45;
                db = 0.31;
            }
            case "venus" -> {
                dr = 0.86;
                dg = 0.72;
                db = 0.48;
            }
            case "jupiter" -> {
                dr = 0.72;
                dg = 0.62;
                db = 0.50;
            }
            case "saturn" -> {
                dr = 0.78;
                dg = 0.70;
                db = 0.55;
            }
            case "uranus" -> {
                dr = 0.55;
                dg = 0.78;
                db = 0.82;
            }
            case "neptune" -> {
                dr = 0.30;
                dg = 0.45;
                db = 0.82;
            }
            default -> {
            }
        }
        double nr = 0.004, ng = 0.007, nb = 0.018;
        double f = day * atmo;
        double rCol = nr + (dr - nr) * f;
        double gCol = ng + (dg - ng) * f;
        double bCol = nb + (db - nb) * f;
        double dusk = Math.max(0, 1 - Math.abs(day - 0.22) * 4.5) * atmo;
        rCol += dusk * 0.34;
        gCol += dusk * 0.12;
        bCol += dusk * 0.03;
        float stars = (float) Math.max(0, 1 - atmo * (0.35 + 0.65 * day));
        return new Sky((float) rCol, (float) gCol, (float) bCol, stars, (float) atmo);
    }

    public static void drawSystem(Game game, double time, boolean clouds, boolean atmosphere) {
        Renderer r = game.renderer;
        Universe u = game.universe;
        CelestialBody sun = u.sun;
        r.drawSunGlow(sun.position, sun.radius, 0.85f);
        r.drawSphere(sun.texture, sun.position, sun.radius, (float) (time * 0.006),
                false, new Vector3f(1f, 1f, 1f));
        r.drawSunGlow(sun.position, sun.radius * 0.55, 0.6f);

        for (CelestialBody b : u.bodies) {
            if (b.star) continue;
            if (b.texture == null) continue;
            float spin = (float) (time * (b.id.equals("earth") ? 0.012 : 0.02));
            r.drawSphere(b.texture, b.position, b.radius, spin, true, new Vector3f(1, 1, 1));
            if (clouds && b.cloudTexture != null) {
                r.drawClouds(b.cloudTexture, b.position, b.radius * 1.012, spin * 1.11f,
                        b.id.equals("earth") ? 0.55f : 0.35f);
            }
            if (b.ringTexture != null && b.ringOuter > 0) {
                r.drawRing(b.ringTexture, b.position, b.radius * b.ringOuter,
                        (float) b.ringTilt, spin * 0.35f, 0.95f);
            }
            if (atmosphere && b.hasAtmosphere()) {
                Vector3f color = switch (b.id) {
                    case "mars" -> new Vector3f(0.85f, 0.55f, 0.36f);
                    case "venus" -> new Vector3f(0.92f, 0.76f, 0.46f);
                    case "jupiter" -> new Vector3f(0.82f, 0.70f, 0.52f);
                    case "saturn" -> new Vector3f(0.86f, 0.78f, 0.58f);
                    case "uranus" -> new Vector3f(0.55f, 0.82f, 0.86f);
                    case "neptune" -> new Vector3f(0.32f, 0.50f, 0.88f);
                    default -> new Vector3f(0.32f, 0.58f, 1f);
                };
                float strength = switch (b.id) {
                    case "mars" -> 0.55f;
                    case "venus" -> 0.90f;
                    case "jupiter", "saturn", "uranus", "neptune" -> 0.55f;
                    default -> 0.85f;
                };
                r.drawAtmosphere(b.position, b.radius, color, strength);
            }
        }
    }

    public static Vector3d padPosition(Universe u) {
        Vector3d p = new Vector3d(u.terra.position);
        p.y += u.terra.radius;
        return p;
    }

    public static void drawPad(Game game) {
        Vector3d pad = padPosition(game.universe);
        Matrix4f model = new Matrix4f().translation(game.renderer.rel(pad));
        game.renderer.drawMesh(game.partMeshes.pad, model, new Vector3f(1, 1, 1), null, true);
        int lights = Math.max(0, Math.min(2, game.padLevel - 1));
        for (int l = 0; l < lights; l++) {
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 4 + i * Math.PI / 2;
                Vector3d light = new Vector3d(pad)
                        .add(Math.cos(a) * (14 + l * 3), 1.2, Math.sin(a) * (14 + l * 3));
                game.renderer.drawSphere(game.renderer.white(), light, 0.55f, 0,
                        false, new Vector3f(1f, 0.72f, 0.22f));
            }
        }
    }

    public static void drawScenery(Game game) {
        Vector3d pad = padPosition(game.universe);
        Matrix4f model = new Matrix4f().translation(game.renderer.rel(pad));
        game.renderer.drawMesh(game.partMeshes.scenery, model, new Vector3f(1, 1, 1), null, true);
    }

    public static void drawRocketDesign(Game game, RocketDesign design, Vector3d bottom, Quaternionf rot) {
        Matrix4f base = new Matrix4f().translation(game.renderer.rel(bottom)).rotate(rot);
        List<Part> stack = design.stack();
        float y = 0;
        for (int i = stack.size() - 1; i >= 0; i--) {
            Part p = stack.get(i);
            Mesh mesh = game.partMeshes.mesh(p);
            if (mesh == null) continue;
            Matrix4f m = new Matrix4f(base).translate(0, y, 0);
            game.renderer.drawMesh(mesh, m, new Vector3f(1, 1, 1), null, true);
            y += p.height;
        }
        drawRadials(game, design, base);
    }

    private static void drawRadials(Game game, RocketDesign design, Matrix4f base) {
        int total = design.radialCount();
        if (total <= 0) return;
        int index = 0;
        for (RocketDesign.Radial radial : design.radial()) {
            Mesh mesh = game.partMeshes.mesh(radial.part);
            if (mesh == null) continue;
            for (int i = 0; i < radial.count; i++) {
                double angle = Math.PI * 2 * index++ / total;
                float x = (float) (Math.cos(angle) * 0.96);
                float z = (float) (Math.sin(angle) * 0.96);
                Matrix4f m = new Matrix4f(base).translate(x, 0, z);
                game.renderer.drawMesh(mesh, m, new Vector3f(1, 1, 1), null, true);
            }
        }
    }

    public static void drawStation(Game game, org.joml.Vector3d pos, float spin) {
        Matrix4f model = new Matrix4f()
                .translation(game.renderer.rel(pos))
                .rotateY(spin);
        game.renderer.drawMesh(game.partMeshes.station, model,
                new Vector3f(1, 1, 1), null, true);
    }

    public static void drawAstronaut(Game game, Astronaut a) {
        float bob = (float) (Math.sin(a.walkPhase) * 0.055);
        float sway = (float) (Math.sin(a.walkPhase * 0.5) * 0.035);
        Matrix4f model = new Matrix4f()
                .translation(game.renderer.rel(a.pos))
                .translate(0, bob, 0)
                .rotate(a.rot)
                .rotateZ(sway);
        game.renderer.drawMesh(game.partMeshes.astronaut, model,
                new Vector3f(1, 1, 1), null, true);
    }

    public static void drawVehicle(Game game, Vehicle v) {
        Renderer r = game.renderer;
        PartMeshes pm = game.partMeshes;
        Matrix4f base = new Matrix4f().translation(r.rel(v.pos)).rotate(v.rot);
        float y = 0;
        for (int i = v.stageIndex; i < v.stages.size(); i++) {
            Stage s = v.stages.get(i);
            for (Part p : s.parts) {
                Mesh mesh = pm.mesh(p);
                if (mesh == null) continue;
                Matrix4f m = new Matrix4f(base).translate(0, y, 0);
                r.drawMesh(mesh, m, new Vector3f(1, 1, 1), null, true);
                y += p.height;
            }
        }
        if (v.stageIndex == 0) drawRadials(game, v.design, base);

        if (v.chute > 0.02) {
            Vector4f color = new Vector4f(1f, 1f, 1f, (float) Math.min(1f, v.chute * 1.4f));
            Matrix4f m = new Matrix4f(base)
                    .translate(0, y + 0.2f, 0)
                    .scale(0.25f + 0.75f * (float) v.chute);
            r.drawMeshTransparent(pm.canopy, m, color, null, true, false);
        }

        Stage cur = v.stage();
        if (!v.destroyed && v.throttle > 0.02 && cur.totalThrust() > 0
                && v.fuel[v.stageIndex] > 0.01 && !v.landed) {
            float flicker = 0.92f + (float) (Math.random() * 0.16);
            Matrix4f m = new Matrix4f(base)
                    .translate(0, -0.15f, 0)
                    .scale(1f, (0.55f + 0.85f * (float) v.throttle) * flicker, 1f);
            r.drawMeshTransparent(pm.flame, m, new Vector4f(1f, 1f, 1f, 0.92f),
                    null, false, true);
            r.drawGlow(v.pos, 1.8 + 2.6 * v.throttle,
                    new Vector4f(1f, 0.55f, 0.20f, 0.30f));
        }
    }

    public static void drawDebris(Game game, Vehicle.Debris d) {
        PartMeshes pm = game.partMeshes;
        Matrix4f base = new Matrix4f().translation(game.renderer.rel(d.pos)).rotate(d.rot);
        float y = 0;
        for (Part p : d.stage.parts) {
            Mesh mesh = pm.mesh(p);
            if (mesh == null) continue;
            Matrix4f m = new Matrix4f(base).translate(0, y, 0);
            game.renderer.drawMesh(mesh, m, new Vector3f(1, 1, 1), null, true);
            y += p.height;
        }
    }

    public static void orbitCamera(Camera cam, Vector3d target, double yaw, double pitch, double distance) {
        double cp = Math.cos(pitch);
        cam.position.set(
                target.x + Math.sin(yaw) * cp * distance,
                target.y + Math.sin(pitch) * distance,
                target.z + Math.cos(yaw) * cp * distance);
        cam.up.set(0, 1, 0);
        cam.lookAt(target);
    }

    public static double smoothstep(double a, double b, double x) {
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    public static String num(double value) {
        long v = Math.round(value);
        boolean neg = v < 0;
        String s = Long.toString(Math.abs(v));
        StringBuilder sb = new StringBuilder();
        int c = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            sb.append(s.charAt(i));
            c++;
            if (c % 3 == 0 && i > 0) sb.append(' ');
        }
        if (neg) sb.append('-');
        return sb.reverse().toString();
    }

    public static String altitude(double meters) {
        if (Math.abs(meters) >= 10_000) {
            return String.format(Locale.ROOT, "%.1f км", meters / 1000.0);
        }
        return num(meters) + " м";
    }

    public static String distance(double meters) {
        if (Math.abs(meters) >= 1000) {
            return num(meters / 1000.0) + " км";
        }
        return num(meters) + " м";
    }

    public static String speed(double v) {
        return num(v) + " м/с";
    }

    public static String time(double seconds) {
        if (seconds < 0) seconds = 0;
        long s = (long) seconds;
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        if (h > 0) return String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec);
        return String.format(Locale.ROOT, "%02d:%02d", m, sec);
    }

    public static String warpLabel(int index) {
        int[] warps = {1, 5, 25, 100, 500, 2500, 10000, 50000, 250000, 1000000};
        return "×" + num(warps[Math.max(0, Math.min(warps.length - 1, index))]);
    }

    public static int warpValue(int index) {
        int[] warps = {1, 5, 25, 100, 500, 2500, 10000, 50000, 250000, 1000000};
        return warps[Math.max(0, Math.min(warps.length - 1, index))];
    }

    public static String sasLabel(Vehicle v) {
        if (!v.sas) return "ВЫКЛ";
        return switch (v.sasMode) {
            case 2 -> "ПРОГРАД";
            case 3 -> "РЕТРОГРАД";
            default -> "СТАБ";
        };
    }

    public static String angle(double radians) {
        return String.format(Locale.ROOT, "%.0f°", Math.toDegrees(radians));
    }
}
