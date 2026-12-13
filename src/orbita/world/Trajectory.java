package orbita.world;

import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Trajectory {
    private Trajectory() {
    }

    public static List<Vector3d> sample(Universe universe, Vehicle v, int count) {
        if (v.landed || v.destroyed) return Collections.emptyList();
        CelestialBody body = v.dominant;
        Orbit o = v.orbit;
        if (o == null) return Collections.emptyList();

        Vector3d relPos = new Vector3d(v.pos).sub(body.position);
        Vector3d relVel = new Vector3d(v.vel).sub(body.velocity);
        boolean conic = o.isBound() && o.periapsis > body.radius + 500
                && o.semiMajor > 0 && o.eccentricity < 0.999;
        if (conic) {
            return conicPoints(body, relPos, relVel, count);
        }
        return ballisticPoints(universe, body, v.pos, v.vel, count);
    }

    private static List<Vector3d> conicPoints(CelestialBody body, Vector3d relPos, Vector3d relVel, int count) {
        List<Vector3d> out = new ArrayList<>(count);
        Vector3d h = new Vector3d(relPos).cross(relVel);
        if (h.lengthSquared() < 1e-12) return out;
        h.normalize();
        double r = relPos.length();
        double v2 = relVel.lengthSquared();
        Vector3d evec = new Vector3d(relPos).mul(v2 - body.mu / r)
                .sub(new Vector3d(relVel).mul(relPos.dot(relVel))).div(body.mu);
        double e = evec.length();
        if (e < 1e-6) {
            evec.set(relPos).normalize();
        } else {
            evec.normalize();
        }
        Vector3d vdir = new Vector3d(h).cross(evec).normalize();
        double sma = 1.0 / (2.0 / r - v2 / body.mu);
        double p = sma * (1 - e * e);
        if (p <= 0) return out;
        for (int i = 0; i <= count; i++) {
            double nu = Math.PI * 2 * i / count;
            double rr = p / (1 + e * Math.cos(nu));
            Vector3d point = new Vector3d(body.position)
                    .fma(rr * Math.cos(nu), evec)
                    .fma(rr * Math.sin(nu), vdir);
            out.add(point);
        }
        return out;
    }

    private static List<Vector3d> ballisticPoints(Universe universe, CelestialBody body,
                                                   Vector3d startPos, Vector3d startVel, int count) {
        List<Vector3d> out = new ArrayList<>();
        Vector3d pos = new Vector3d(startPos);
        Vector3d vel = new Vector3d(startVel);
        double dt = 1.2;
        out.add(new Vector3d(pos));
        for (int i = 0; i < count; i++) {
            Vector3d r = new Vector3d(pos).sub(body.position);
            double d = Math.max(1, r.length());
            Vector3d acc = new Vector3d(r).mul(-body.mu / (d * d * d));
            vel.fma(dt, acc);
            pos.fma(dt, vel);
            out.add(new Vector3d(pos));
            if (pos.distance(body.position) < body.radius) break;
        }
        return out;
    }

    public static Vector3d apoapsisPoint(Vehicle v) {
        if (v.landed || v.orbit == null || !v.orbit.isBound() || v.orbit.eccentricity > 0.999) return null;
        return apsisPoint(v, Math.PI);
    }

    public static Vector3d periapsisPoint(Vehicle v) {
        if (v.landed || v.orbit == null || v.orbit.eccentricity > 0.999) return null;
        return apsisPoint(v, 0);
    }

    private static Vector3d apsisPoint(Vehicle v, double nu) {
        CelestialBody body = v.dominant;
        Vector3d relPos = new Vector3d(v.pos).sub(body.position);
        Vector3d relVel = new Vector3d(v.vel).sub(body.velocity);
        Vector3d h = new Vector3d(relPos).cross(relVel);
        if (h.lengthSquared() < 1e-12) return null;
        h.normalize();
        double r = relPos.length();
        double v2 = relVel.lengthSquared();
        Vector3d evec = new Vector3d(relPos).mul(v2 - body.mu / r)
                .sub(new Vector3d(relVel).mul(relPos.dot(relVel))).div(body.mu);
        double e = evec.length();
        if (e < 1e-6) evec.set(relPos).normalize();
        else evec.normalize();
        if (v.orbit.eccentricity >= 1 && nu == Math.PI) return null;
        Vector3d vdir = new Vector3d(h).cross(evec).normalize();
        double sma = 1.0 / (2.0 / r - v2 / body.mu);
        double p = sma * (1 - e * e);
        if (p <= 0) return null;
        double rr = p / (1 + e * Math.cos(nu));
        return new Vector3d(body.position)
                .fma(rr * Math.cos(nu), evec)
                .fma(rr * Math.sin(nu), vdir);
    }
}
