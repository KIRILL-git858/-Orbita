package orbita.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

public final class RocketDesign {
    public static final double G0 = 9.80665;

    public static final class Radial {
        public final Part part;
        public final int count;

        Radial(Part part, int count) {
            this.part = part;
            this.count = count;
        }
    }

    private final List<Part> stack = new ArrayList<>();
    private final List<Radial> radial = new ArrayList<>();
    private final Deque<List<Part>> history = new ArrayDeque<>();
    private List<Stage> stagesCache;
    private Stats statsCache;

    public RocketDesign() {
        reset();
    }

    public void reset() {
        history.clear();
        stack.clear();
        radial.clear();
        stack.add(Parts.POD);
        invalidate();
    }

    public void buildDefault() {
        stack.clear();
        stack.add(Parts.POD);
        add(Parts.CHUTE);
        add(Parts.TANK_M);
        add(Parts.LEGS);
        add(Parts.ENGINE_S);
        add(Parts.DECOUPLER);
        add(Parts.TANK_M);
        add(Parts.TANK_M);
        add(Parts.TANK_M);
        add(Parts.FINS);
        add(Parts.ENGINE_M);
    }

    public List<Part> stack() {
        return Collections.unmodifiableList(stack);
    }

    public void setStack(List<Part> parts) {
        remember();
        stack.clear();
        stack.addAll(parts);
        invalidate();
    }

    public boolean add(Part part) {
        if (part.kind == Part.Kind.POD) {
            if (hasKind(Part.Kind.POD)) return false;
            remember();
            stack.add(0, part);
        } else if (part.kind == Part.Kind.CHUTE) {
            if (hasKind(Part.Kind.CHUTE)) return false;
            remember();
            stack.add(0, part);
        } else if (part.kind == Part.Kind.HEATSHIELD
                || part.kind == Part.Kind.FAIRING) {
            if (hasKind(part.kind)) return false;
            remember();
            int index = 0;
            while (index < stack.size()
                    && (stack.get(index).kind == Part.Kind.POD
                    || stack.get(index).kind == Part.Kind.CHUTE
                    || stack.get(index).kind == Part.Kind.HEATSHIELD
                    || stack.get(index).kind == Part.Kind.FAIRING)) {
                index++;
            }
            stack.add(index, part);
        } else {
            remember();
            stack.add(part);
        }
        invalidate();
        return true;
    }

    public List<Radial> radial() {
        return Collections.unmodifiableList(radial);
    }

    public int radialCount() {
        int n = 0;
        for (Radial r : radial) n += r.count;
        return n;
    }

    public boolean addRadial(Part part, int count) {
        if (part.kind != Part.Kind.BOOSTER || count < 2 || count > 4 || count % 2 != 0) {
            return false;
        }
        if (radialCount() + count > 4) return false;
        radial.add(new Radial(part, count));
        invalidate();
        return true;
    }

    public boolean removeLastRadial() {
        if (radial.isEmpty()) return false;
        radial.remove(radial.size() - 1);
        invalidate();
        return true;
    }

    public boolean insertAt(int index, Part part) {
        if ((part.kind == Part.Kind.POD || part.kind == Part.Kind.CHUTE
                || part.kind == Part.Kind.HEATSHIELD || part.kind == Part.Kind.FAIRING)
                && hasKind(part.kind)) {
            return false;
        }
        remember();
        int pos = Math.max(0, Math.min(stack.size(), index));
        stack.add(pos, part);
        invalidate();
        return true;
    }
    public boolean removeLast() {
        if (stack.size() <= 1) return false;
        remember();
        stack.remove(stack.size() - 1);
        invalidate();
        return true;
    }

    public void removeTopAttachment() {
        if (!stack.isEmpty() && stack.get(0).kind == Part.Kind.CHUTE) {
            remember();
            stack.remove(0);
            invalidate();
        }
    }

    private void remember() {
        history.push(new ArrayList<>(stack));
        while (history.size() > 40) history.removeLast();
    }

    public boolean undo() {
        if (history.isEmpty()) return false;
        List<Part> previous = history.pop();
        stack.clear();
        stack.addAll(previous);
        invalidate();
        return true;
    }

    public boolean hasKind(Part.Kind kind) {
        for (Part p : stack) if (p.kind == kind) return true;
        return false;
    }

    public boolean hasPod() {
        return hasKind(Part.Kind.POD);
    }

    public boolean hasChute() {
        return hasKind(Part.Kind.CHUTE);
    }

    private void invalidate() {
        stagesCache = null;
        statsCache = null;
    }

    public List<Stage> stages() {
        if (stagesCache != null) return stagesCache;
        List<Part> rev = new ArrayList<>(stack);
        Collections.reverse(rev);
        List<Stage> stages = new ArrayList<>();
        List<Part> cur = new ArrayList<>();
        for (Part p : rev) {
            cur.add(p);
            if (p.kind == Part.Kind.DECOUPLER) {
                stages.add(makeStage(cur, false));
                cur = new ArrayList<>();
            }
        }
        if (!cur.isEmpty()) stages.add(makeStage(cur, true));
        if (!stages.isEmpty()) {
            Stage last = stages.get(stages.size() - 1);
            stages.set(stages.size() - 1, new Stage(last.parts, last.engine, last.dryMass,
                    last.fuel, last.dragArea, last.stability, last.height, true));
        }
        if (!radial.isEmpty() && !stages.isEmpty()) {
            Stage base = stages.get(0);
            double dry = base.dryMass;
            double fuel = base.fuel;
            double drag = base.dragArea;
            double thrust = 0;
            double ispWeighted = 0;
            int count = 0;
            for (Radial r : radial) {
                dry += r.part.dryMass * r.count;
                fuel += r.part.fuel * r.count;
                drag += r.part.dragArea * r.count;
                thrust += r.part.thrust * r.count;
                ispWeighted += r.part.isp * r.part.thrust * r.count;
                count += r.count;
            }
            double isp = thrust > 0 ? ispWeighted / thrust : 0;
            stages.set(0, new Stage(base.parts, base.engine, dry, fuel, drag,
                    base.stability, base.height, base.top, thrust, isp, count));
        }
        stagesCache = stages;
        return stages;
    }

    private Stage makeStage(List<Part> parts, boolean top) {
        Part engine = null;
        double dry = 0;
        double fuel = 0;
        double drag = 0;
        double stability = 0;
        double height = 0;
        for (Part p : parts) {
            dry += p.dryMass;
            fuel += p.fuel;
            drag += p.dragArea;
            stability += p.stability;
            height += p.height;
            if (engine == null && (p.kind == Part.Kind.ENGINE || p.kind == Part.Kind.ION)) {
                engine = p;
            }
        }
        return new Stage(new ArrayList<>(parts), engine, dry, fuel, drag, stability, height, top);
    }

    public String validate() {
        if (!hasPod()) return "Нужна кабина";
        if (stack.size() < 3) return "Добавьте бак и двигатель";
        Part.Kind bottom = stack.get(stack.size() - 1).kind;
        if (bottom != Part.Kind.ENGINE && bottom != Part.Kind.ION) {
            return "Двигатель должен быть в самом низу";
        }
        List<Stage> stages = stages();
        for (int i = 0; i < stages.size(); i++) {
            Stage s = stages.get(i);
            if (s.engine == null && !s.top) return "В ступени " + (i + 1) + " нет двигателя";
            if (s.fuel <= 0 && s.engine != null) return "В ступени " + (i + 1) + " нет топлива";
            if (s.top && s.engine != null && s.fuel <= 0) return "В верхней ступени нет топлива";
        }
        return null;
    }

    public boolean isValid() {
        return validate() == null;
    }

    public Stats stats(double homeGravity) {
        if (statsCache != null) return statsCache;
        List<Stage> stages = stages();
        List<StageStat> stats = new ArrayList<>();
        double totalWet = 0;
        double totalDry = 0;
        double height = 0;
        for (Stage s : stages) {
            totalWet += s.dryMass + s.fuel;
            totalDry += s.dryMass;
            height += s.height;
        }
        double upperWet = 0;
        double[] dv = new double[stages.size()];
        for (int i = stages.size() - 1; i >= 0; i--) {
            Stage s = stages.get(i);
            double m0 = upperWet + s.dryMass + s.fuel;
            double m1 = upperWet + s.dryMass;
            double stageDv = 0;
            double burn = 0;
            double twr = 0;
            double thrust = s.totalThrust();
            double isp = s.effectiveIsp();
            if (thrust > 0 && s.fuel > 0) {
                stageDv = isp * G0 * Math.log(m0 / Math.max(1, m1));
                double mdot = thrust / (isp * G0);
                burn = mdot > 0 ? s.fuel / mdot : 0;
                twr = thrust / Math.max(1, m0 * homeGravity);
            }
            dv[i] = stageDv;
            stats.add(0, new StageStat(i, s, stageDv, burn, twr, m0, m1));
            upperWet = m0;
        }
        double totalDv = 0;
        for (double d : dv) totalDv += d;
        double launchTwr = 0;
        if (!stages.isEmpty() && stages.get(0).totalThrust() > 0) {
            launchTwr = stages.get(0).totalThrust() / Math.max(1, totalWet * homeGravity);
        }
        List<String> warnings = new ArrayList<>();
        if (launchTwr > 0 && launchTwr < 1.05) warnings.add("Тяги меньше веса — ракета не взлетит");
        if (launchTwr > 4.5) warnings.add("Слишком высокая перегрузка на старте");
        if (!hasChute()) warnings.add("Нет парашюта — посадка будет жёсткой");
        if (!hasKind(Part.Kind.FINS)) warnings.add("Нет стабилизаторов — ракета будет рыскать");
        if (totalDv < 2100) warnings.add("Δv может не хватить для выхода на орбиту Земли");
        statsCache = new Stats(totalWet, totalDry, height, totalDv, launchTwr, stats, warnings);
        return statsCache;
    }

    public static final class StageStat {
        public final int index;
        public final Stage stage;
        public final double dv;
        public final double burnTime;
        public final double twr;
        public final double startMass;
        public final double endMass;

        StageStat(int index, Stage stage, double dv, double burnTime, double twr,
                  double startMass, double endMass) {
            this.index = index;
            this.stage = stage;
            this.dv = dv;
            this.burnTime = burnTime;
            this.twr = twr;
            this.startMass = startMass;
            this.endMass = endMass;
        }
    }

    public static final class Stats {
        public final double totalMass;
        public final double dryMass;
        public final double height;
        public final double totalDv;
        public final double launchTwr;
        public final List<StageStat> stages;
        public final List<String> warnings;

        Stats(double totalMass, double dryMass, double height, double totalDv, double launchTwr,
              List<StageStat> stages, List<String> warnings) {
            this.totalMass = totalMass;
            this.dryMass = dryMass;
            this.height = height;
            this.totalDv = totalDv;
            this.launchTwr = launchTwr;
            this.stages = stages;
            this.warnings = warnings;
        }
    }
}
