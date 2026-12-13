package orbita.world;

import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Солнечная система в игровом масштабе.
 *
 * Радиусы тел уменьшены примерно в 10 раз, расстояния — в 25 раз.
 * Гравитация у поверхности оставлена близкой к реальной, поэтому массы тел
 * пересчитаны как mu = g * R^2. Масса Солнца подобрана так, чтобы внутренние
 * перелёты оставались играбельными.
 */
public final class Universe {
    public final CelestialBody sun;
    public final CelestialBody mercury;
    public final CelestialBody venus;
    public final CelestialBody earth;
    public final CelestialBody moon;
    public final CelestialBody mars;
    public final CelestialBody jupiter;
    public final CelestialBody saturn;
    public final CelestialBody uranus;
    public final CelestialBody neptune;

    /** Совместимые имена для старого кода: Земля, Луна и Марс. */
    public final CelestialBody terra;
    public final CelestialBody luna;
    public final CelestialBody ares;

    public final List<CelestialBody> bodies = new ArrayList<>();
    public final List<CelestialBody> stars = new ArrayList<>();
    public final long seed;

    private double time;

    public Universe() {
        this(0L);
    }

    public Universe(long seed) {
        this.seed = seed;
        sun = new CelestialBody("sun", "Солнце", "звезда", 69_600_000, 6.0e15,
                0, 0, 0, null, 0, 0, 0, true, new Vector3f(1f, 0.88f, 0.55f));
        sun.solid = false;

        mercury = new CelestialBody("mercury", "Меркурий", "планета", 243_970, 2.20e11,
                0, 0, 0, sun, 2.316e9, 0.9, 0.12, false,
                new Vector3f(0.56f, 0.54f, 0.50f));

        venus = new CelestialBody("venus", "Венера", "планета", 605_180, 3.25e12,
                70_000, 2.0, 5_000, sun, 4.328e9, -0.6, 0.06, false,
                new Vector3f(0.88f, 0.74f, 0.45f));

        earth = new CelestialBody("earth", "Земля", "планета", 637_100, 3.981e12,
                60_000, 1.225, 5_600, sun, 5.984e9, -2.25, 0.5, false,
                new Vector3f(0.36f, 0.62f, 0.95f));

        moon = new CelestialBody("moon", "Луна", "спутник", 173_740, 4.889e10,
                0, 0, 0, earth, 15_376_000, 1.15, 0.09, false,
                new Vector3f(0.64f, 0.64f, 0.67f));

        mars = new CelestialBody("mars", "Марс", "планета", 338_950, 4.263e11,
                30_000, 0.020, 4_000, sun, 9.116e9, 2.0, 0.03, false,
                new Vector3f(0.78f, 0.36f, 0.22f));

        jupiter = new CelestialBody("jupiter", "Юпитер", "газовый гигант", 6_991_100, 1.212e15,
                250_000, 0.50, 20_000, sun, 31.14e9, 0.4, 0.02, false,
                new Vector3f(0.80f, 0.68f, 0.52f));
        jupiter.solid = false;

        saturn = new CelestialBody("saturn", "Сатурн", "газовый гигант", 5_823_200, 3.54e14,
                250_000, 0.30, 20_000, sun, 57.34e9, -1.5, 0.04, false,
                new Vector3f(0.86f, 0.78f, 0.60f));
        saturn.solid = false;
        saturn.ringInner = 1.28;
        saturn.ringOuter = 2.32;
        saturn.ringTilt = 0.47;

        uranus = new CelestialBody("uranus", "Уран", "газовый гигант", 2_536_200, 5.70e13,
                200_000, 0.20, 18_000, sun, 114.9e9, 2.6, 0.01, false,
                new Vector3f(0.55f, 0.80f, 0.84f));
        uranus.solid = false;

        neptune = new CelestialBody("neptune", "Нептун", "газовый гигант", 2_462_200, 6.76e13,
                200_000, 0.20, 18_000, sun, 179.8e9, -2.8, 0.03, false,
                new Vector3f(0.22f, 0.40f, 0.82f));
        neptune.solid = false;

        terra = earth;
        luna = moon;
        ares = mars;

        bodies.add(sun);
        bodies.add(mercury);
        bodies.add(venus);
        bodies.add(earth);
        bodies.add(moon);
        bodies.add(mars);
        bodies.add(jupiter);
        bodies.add(saturn);
        bodies.add(uranus);
        bodies.add(neptune);
        stars.add(sun);
        if (seed != 0) {
            Random rnd = new Random(seed);
            for (CelestialBody b : bodies) {
                if (b.star) continue;
                b.orbitPhase += (rnd.nextDouble() * 2 - 1) * 0.42;
                b.orbitRadius *= 0.90 + rnd.nextDouble() * 0.20;
                b.orbitInclination += (rnd.nextDouble() * 2 - 1) * 0.025;
            }
        }
    }

    public void setTime(double t) {
        this.time = t;
        updatePositions();
    }

    public double time() {
        return time;
    }

    public void updatePositions() {
        for (CelestialBody b : bodies) {
            if (b.parent == null) {
                b.position.set(0, 0, 0);
                b.velocity.set(0, 0, 0);
                continue;
            }
            double w = b.angularSpeed();
            double a = b.orbitPhase + w * time;
            double ca = Math.cos(a);
            double sa = Math.sin(a);
            double tilt = b.orbitInclination;
            double ct = Math.cos(tilt);
            double st = Math.sin(tilt);
            double x = ca * b.orbitRadius;
            double z = sa * b.orbitRadius * ct;
            double y = sa * b.orbitRadius * st;
            b.position.set(b.parent.position.x + x, b.parent.position.y + y, b.parent.position.z + z);
            b.velocity.set(
                    b.parent.velocity.x - sa * b.orbitRadius * w,
                    b.parent.velocity.y + ca * b.orbitRadius * w * st,
                    b.parent.velocity.z + ca * b.orbitRadius * w * ct);
        }
    }

    public CelestialBody byId(String id) {
        for (CelestialBody b : bodies) {
            if (b.id.equals(id)) return b;
        }
        return null;
    }

    public CelestialBody dominantBody(Vector3d pos) {
        CelestialBody best = sun;
        double bestG = -1;
        for (CelestialBody b : bodies) {
            double dx = pos.x - b.position.x;
            double dy = pos.y - b.position.y;
            double dz = pos.z - b.position.z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 < 1) d2 = 1;
            double g = b.mu / d2;
            if (g > bestG) {
                bestG = g;
                best = b;
            }
        }
        return best;
    }

    public double altitude(CelestialBody body, Vector3d pos) {
        return Math.sqrt(
                (pos.x - body.position.x) * (pos.x - body.position.x)
                        + (pos.y - body.position.y) * (pos.y - body.position.y)
                        + (pos.z - body.position.z) * (pos.z - body.position.z)) - body.radius;
    }

    public Vector3d relativePosition(CelestialBody body, Vector3d pos, Vector3d out) {
        return out.set(pos).sub(body.position);
    }

    public Vector3d relativeVelocity(CelestialBody body, Vector3d vel, Vector3d out) {
        return out.set(vel).sub(body.velocity);
    }

    public double distanceTo(CelestialBody body, Vector3d pos) {
        return pos.distance(body.position);
    }

    public CelestialBody bodyBelow(Vector3d pos) {
        for (CelestialBody b : bodies) {
            if (pos.distance(b.position) <= b.radius + 2) return b;
        }
        return null;
    }

    public CelestialBody nearestBody(Vector3d pos, boolean includeStar) {
        CelestialBody best = null;
        double bestAlt = Double.MAX_VALUE;
        for (CelestialBody b : bodies) {
            if (!includeStar && b.star) continue;
            double alt = pos.distance(b.position) - b.radius;
            if (alt < bestAlt) {
                bestAlt = alt;
                best = b;
            }
        }
        return best;
    }
}
