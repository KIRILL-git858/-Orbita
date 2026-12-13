package orbita.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

public final class Progress {
    private final Path file;
    private final Set<String> orbited = new LinkedHashSet<>();
    private final Set<String> landed = new LinkedHashSet<>();
    private boolean returnedHome;

    public Progress() {
        this(Path.of("progress.txt"));
    }

    public Progress(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (line.startsWith("orbit:")) orbited.add(line.substring(6));
                else if (line.startsWith("land:")) landed.add(line.substring(5));
                else if (line.equals("returned:true")) returnedHome = true;
            }
        } catch (IOException ignored) {
        }
    }

    public void save() {
        StringBuilder sb = new StringBuilder();
        for (String s : orbited) sb.append("orbit:").append(s).append('\n');
        for (String s : landed) sb.append("land:").append(s).append('\n');
        if (returnedHome) sb.append("returned:true\n");
        try {
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public boolean orbit(String bodyId) {
        boolean added = orbited.add(bodyId);
        if (added) save();
        return added;
    }

    public boolean land(String bodyId) {
        boolean added = landed.add(bodyId);
        if (bodyId.equals("earth") && !orbited.isEmpty()) returnedHome = true;
        if (added) save();
        return added;
    }

    public boolean orbited(String bodyId) {
        return orbited.contains(bodyId);
    }

    public boolean landedOn(String bodyId) {
        return landed.contains(bodyId);
    }

    public boolean returnedHome() {
        return returnedHome;
    }

    public int count() {
        int n = orbited.size() + landed.size();
        if (returnedHome) n++;
        return n;
    }

    public void reset() {
        orbited.clear();
        landed.clear();
        returnedHome = false;
        save();
    }

    public String missionLine(String bodyId, String label, String kind) {
        boolean done = kind.equals("orbit") ? orbited(bodyId) : landedOn(bodyId);
        return (done ? "[x] " : "[ ] ") + label;
    }
}
