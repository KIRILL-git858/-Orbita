package orbita.world;

import java.util.List;

public final class Stage {
    public final List<Part> parts;
    public final Part engine;
    public final double dryMass;
    public final double fuel;
    public final double dragArea;
    public final double stability;
    public final double height;
    public final boolean top;
    public final double extraThrust;
    public final double extraIsp;
    public final int radialCount;

    public Stage(List<Part> parts, Part engine, double dryMass, double fuel,
                 double dragArea, double stability, double height, boolean top) {
        this(parts, engine, dryMass, fuel, dragArea, stability, height, top, 0, 0, 0);
    }

    public Stage(List<Part> parts, Part engine, double dryMass, double fuel,
                 double dragArea, double stability, double height, boolean top,
                 double extraThrust, double extraIsp, int radialCount) {
        this.parts = parts;
        this.engine = engine;
        this.dryMass = dryMass;
        this.fuel = fuel;
        this.dragArea = dragArea;
        this.stability = stability;
        this.height = height;
        this.top = top;
        this.extraThrust = extraThrust;
        this.extraIsp = extraIsp;
        this.radialCount = radialCount;
    }

    public double totalThrust() {
        return (engine == null ? 0 : engine.thrust) + extraThrust;
    }

    public double effectiveIsp() {
        double main = engine == null ? 0 : engine.thrust;
        if (main + extraThrust <= 0) return 0;
        return (main * (engine == null ? 0 : engine.isp) + extraThrust * extraIsp)
                / (main + extraThrust);
    }
}
