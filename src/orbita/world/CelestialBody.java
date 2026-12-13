package orbita.world;

import org.joml.Vector3d;
import org.joml.Vector3f;

public final class CelestialBody {
    public final String id;
    public final String name;
    public final String kind;
    public final double radius;
    public final double mu;
    public final double atmosphereHeight;
    public final double seaLevelDensity;
    public final double scaleHeight;
    public final CelestialBody parent;
    public double orbitRadius;
    public double orbitPhase;
    public double orbitInclination;
    public final boolean star;
    public final Vector3f baseColor;

    public final Vector3d position = new Vector3d();
    public final Vector3d velocity = new Vector3d();

    public orbita.render.Texture texture;
    public orbita.render.Texture cloudTexture;
    public orbita.render.Texture ringTexture;
    public boolean solid = true;
    public double ringInner;
    public double ringOuter;
    public double ringTilt;

    public CelestialBody(String id, String name, String kind, double radius, double mu,
                         double atmosphereHeight, double seaLevelDensity, double scaleHeight,
                         CelestialBody parent, double orbitRadius, double orbitPhase,
                         double orbitInclination, boolean star, Vector3f baseColor) {
        this.id = id;
        this.name = name;
        this.kind = kind;
        this.radius = radius;
        this.mu = mu;
        this.atmosphereHeight = atmosphereHeight;
        this.seaLevelDensity = seaLevelDensity;
        this.scaleHeight = scaleHeight;
        this.parent = parent;
        this.orbitRadius = orbitRadius;
        this.orbitPhase = orbitPhase;
        this.orbitInclination = orbitInclination;
        this.star = star;
        this.baseColor = baseColor;
    }

    public double angularSpeed() {
        if (parent == null) return 0;
        return Math.sqrt(parent.mu / (orbitRadius * orbitRadius * orbitRadius));
    }

    public double orbitalPeriod() {
        if (parent == null) return Double.POSITIVE_INFINITY;
        return Math.PI * 2 / angularSpeed();
    }

    public double surfaceGravity() {
        return mu / (radius * radius);
    }

    public boolean hasAtmosphere() {
        return atmosphereHeight > 0;
    }

    public double densityAt(double altitude) {
        if (atmosphereHeight <= 0 || altitude >= atmosphereHeight || altitude < -radius) return 0;
        double h = Math.max(0, altitude);
        return seaLevelDensity * Math.exp(-h / scaleHeight);
    }

    @Override
    public String toString() {
        return name;
    }
}
