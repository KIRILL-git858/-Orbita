package orbita.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Экономика программы: фонды, репутация, наука, контракты и технологии.
 * Данные лежат рядом с игрой в career.txt.
 */
public final class Program {
    public static final class Contract {
        public final String id;
        public final String title;
        public final String kind;
        public final String target;
        public final double funds;
        public final double reputation;
        public final double science;

        Contract(String id, String title, String kind, String target,
                 double funds, double reputation, double science) {
            this.id = id;
            this.title = title;
            this.kind = kind;
            this.target = target;
            this.funds = funds;
            this.reputation = reputation;
            this.science = science;
        }
    }

    public double funds = 250_000;
    public double reputation = 0;
    public double science = 0;

    private final List<Contract> contracts = new ArrayList<>();
    private final Set<String> completed = new LinkedHashSet<>();
    private final Set<String> tech = new LinkedHashSet<>();
    private final Set<String> experiments = new LinkedHashSet<>();
    private final List<String> samples = new ArrayList<>();

    public Program() {
        initContracts();
        load();
    }

    private void initContracts() {
        contracts.clear();
        contracts.add(new Contract("orbit-earth", "Вывести аппарат на орбиту Земли",
                "ORBIT", "earth", 60_000, 5, 10));
        contracts.add(new Contract("orbit-moon", "Облететь Луну",
                "ORBIT", "moon", 80_000, 6, 12));
        contracts.add(new Contract("land-moon", "Мягкая посадка на Луну",
                "LAND", "moon", 120_000, 10, 20));
        contracts.add(new Contract("dock-earth", "Стыковка с орбитальной станцией",
                "DOCK", "earth", 90_000, 8, 15));
        contracts.add(new Contract("science-first", "Провести первые исследования",
                "SCIENCE", "any", 40_000, 4, 10));
        contracts.add(new Contract("land-mars", "Посадка на Марс",
                "LAND", "mars", 250_000, 20, 30));
        contracts.add(new Contract("return-home", "Вернуться на Землю",
                "RETURN", "earth", 80_000, 6, 10));
    }

    public List<Contract> contracts() {
        return contracts;
    }

    public Contract nextContract() {
        for (Contract c : contracts) {
            if (!completed.contains(c.id)) return c;
        }
        return null;
    }

    public boolean isCompleted(String id) {
        return completed.contains(id);
    }

    public double techCost(String id) {
        return switch (id) {
            case "ion" -> 20;
            case "science" -> 15;
            case "docking" -> 35;
            default -> 0;
        };
    }

    public boolean hasTech(String id) {
        return tech.contains(id);
    }

    public boolean unlockTech(String id) {
        if (hasTech(id)) return true;
        double cost = techCost(id);
        if (cost <= 0 || science < cost) return false;
        science -= cost;
        tech.add(id);
        save();
        return true;
    }

    public Set<String> tech() {
        return tech;
    }

    public boolean hasExperiment(String id) {
        return experiments.contains(id);
    }

    public boolean addExperiment(String id, double points) {
        if (!experiments.add(id)) return false;
        science += points;
        save();
        return true;
    }

    public void addScience(double points) {
        science += points;
        save();
    }

    public void collectSample(String bodyId) {
        if (!samples.contains(bodyId)) {
            samples.add(bodyId);
            save();
        }
    }

    public int samples() {
        return samples.size();
    }

    public void onOrbit(String bodyId, boolean career) {
        if (!career) return;
        complete("ORBIT", bodyId);
        save();
    }

    public void onLand(String bodyId, boolean career, int crew) {
        if (!career) return;
        complete("LAND", bodyId);
        if (bodyId.equals("earth")) {
            if (!samples.isEmpty()) {
                science += samples.size() * 5;
                samples.clear();
            }
            complete("RETURN", "earth");
            funds -= Math.max(0, crew) * 500;
        }
        save();
    }

    public void onDock(boolean career) {
        if (!career) return;
        complete("DOCK", "earth");
        save();
    }

    public void onScience(boolean career) {
        if (!career) return;
        complete("SCIENCE", "any");
        save();
    }

    public void onCrash(boolean career) {
        if (!career) return;
        reputation = Math.max(0, reputation - 2);
        funds = Math.max(0, funds - 10_000);
        save();
    }

    public boolean payLaunch(double mass, int crew) {
        double cost = mass * 2.0 + crew * 1_000;
        if (funds < cost) return false;
        funds -= cost;
        save();
        return true;
    }

    private void complete(String kind, String target) {
        for (Contract c : contracts) {
            if (!c.kind.equals(kind) || completed.contains(c.id)) continue;
            if (!c.target.equals("any") && !c.target.equals(target)) continue;
            completed.add(c.id);
            funds += c.funds;
            reputation += c.reputation;
            science += c.science;
        }
    }

    public void reset() {
        funds = 250_000;
        reputation = 0;
        science = 0;
        completed.clear();
        tech.clear();
        experiments.clear();
        samples.clear();
        save();
    }

    private void load() {
        Path path = Path.of("career.txt");
        if (!Files.exists(path)) return;
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (line.startsWith("funds=")) funds = Double.parseDouble(line.substring(6));
                else if (line.startsWith("rep=")) reputation = Double.parseDouble(line.substring(4));
                else if (line.startsWith("science=")) science = Double.parseDouble(line.substring(8));
                else if (line.startsWith("done=")) addCsv(completed, line.substring(5));
                else if (line.startsWith("tech=")) addCsv(tech, line.substring(5));
                else if (line.startsWith("exp=")) addCsv(experiments, line.substring(4));
                else if (line.startsWith("sample=")) addCsv(samples, line.substring(7));
            }
        } catch (Exception ignored) {
        }
    }

    private void addCsv(Set<String> target, String csv) {
        for (String s : csv.split(",")) {
            if (!s.isBlank()) target.add(s.trim());
        }
    }

    private void addCsv(List<String> target, String csv) {
        for (String s : csv.split(",")) {
            if (!s.isBlank() && !target.contains(s.trim())) target.add(s.trim());
        }
    }

    public void save() {
        StringBuilder sb = new StringBuilder();
        sb.append("funds=").append(funds).append('\n');
        sb.append("rep=").append(reputation).append('\n');
        sb.append("science=").append(science).append('\n');
        sb.append("done=").append(String.join(",", completed)).append('\n');
        sb.append("tech=").append(String.join(",", tech)).append('\n');
        sb.append("exp=").append(String.join(",", experiments)).append('\n');
        sb.append("sample=").append(String.join(",", samples)).append('\n');
        try {
            Files.writeString(Path.of("career.txt"), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
