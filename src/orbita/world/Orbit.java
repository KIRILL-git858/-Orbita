package orbita.world;

import org.joml.Vector3d;

public final class Orbit {
    public final double mu;
    public final double r;
    public final double v;
    public final double energy;
    public final double semiMajor;
    public final double eccentricity;
    public final double apoapsis;
    public final double periapsis;
    public final double period;
    public final Vector3d normal;

    private Orbit(double mu, double r, double v, double energy, double semiMajor,
                  double eccentricity, double apoapsis, double periapsis, double period,
                  Vector3d normal) {
        this.mu = mu;
        this.r = r;
        this.v = v;
        this.energy = energy;
        this.semiMajor = semiMajor;
        this.eccentricity = eccentricity;
        this.apoapsis = apoapsis;
        this.periapsis = periapsis;
        this.period = period;
        this.normal = normal;
    }

    public static Orbit fromState(CelestialBody body, Vector3d pos, Vector3d vel) {
        Vector3d rv = new Vector3d(pos).sub(body.position);
        Vector3d vv = new Vector3d(vel).sub(body.velocity);
        double r = rv.length();
        if (r < 1) r = 1;
        double v2 = vv.lengthSquared();
        double mu = body.mu;
        double energy = v2 / 2 - mu / r;
        double sma = -mu / (2 * energy);
        Vector3d h = new Vector3d(rv).cross(vv);
        double hLen = h.length();
        if (hLen > 1e-9) h.normalize(); else h.set(0, 1, 0);
        Vector3d evec = new Vector3d(rv).mul(v2 - mu / r).sub(new Vector3d(vv).mul(rv.dot(vv))).div(mu);
        double e = evec.length();
        double ap = sma > 0 ? sma * (1 + e) : Double.POSITIVE_INFINITY;
        double pe = sma * (1 - e);
        double period = sma > 0 ? Math.PI * 2 * Math.sqrt(sma * sma * sma / mu) : Double.POSITIVE_INFINITY;
        return new Orbit(mu, r, Math.sqrt(v2), energy, sma, e, ap, pe, period, h);
    }

    public boolean isBound() {
        return energy < 0 && semiMajor > 0;
    }

    public double altitudeApoapsis(CelestialBody body) {
        return apoapsis - body.radius;
    }

    public double altitudePeriapsis(CelestialBody body) {
        return periapsis - body.radius;
    }

    public String periodString() {
        if (!Double.isFinite(period)) return "—";
        double sec = period;
        if (sec < 3600) return String.format("%.0f мин", sec / 60);
        if (sec < 86400) return String.format("%.1f ч", sec / 3600);
        return String.format("%.2f сут", sec / 86400);
    }
}
