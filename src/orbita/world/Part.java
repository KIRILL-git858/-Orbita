package orbita.world;

import org.joml.Vector3f;

public final class Part {
    public enum Kind {POD, CHUTE, HEATSHIELD, TANK, ENGINE, ION, DECOUPLER, FINS, LEGS,
        BATTERY, SOLAR, ANTENNA, AI, RCS, DOCK, BOOSTER, FAIRING}

    public final String id;
    public final String name;
    public final String description;
    public final Kind kind;
    public final double dryMass;
    public final double fuel;
    public final double thrust;
    public final double isp;
    public final double dragArea;
    public final double stability;
    public final double height;
    public final double radius;
    public final Vector3f color;

    public Part(String id, String name, String description, Kind kind,
                double dryMass, double fuel, double thrust, double isp,
                double dragArea, double stability, double height, double radius, Vector3f color) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.kind = kind;
        this.dryMass = dryMass;
        this.fuel = fuel;
        this.thrust = thrust;
        this.isp = isp;
        this.dragArea = dragArea;
        this.stability = stability;
        this.height = height;
        this.radius = radius;
        this.color = color;
    }

    public boolean isTopPart() {
        return kind == Kind.POD || kind == Kind.CHUTE;
    }

    public boolean isEngine() {
        return kind == Kind.ENGINE;
    }

    public boolean isTank() {
        return kind == Kind.TANK;
    }

    public double wetMass() {
        return dryMass + fuel;
    }
}
