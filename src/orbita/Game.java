package orbita;

import orbita.core.Input;
import orbita.core.Sound;
import orbita.core.Window;
import orbita.render.Font;
import orbita.render.Renderer;
import orbita.render.Ui;
import orbita.render.UiRenderer;
import orbita.scene.DevConsole;
import orbita.scene.EditorScene;
import orbita.scene.FlightScene;
import orbita.scene.MenuScene;
import orbita.scene.Scene;
import orbita.world.Part;
import orbita.world.PartMeshes;
import orbita.world.PlanetTextures;
import orbita.world.Program;
import orbita.world.Progress;
import orbita.world.RocketDesign;
import orbita.world.Universe;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_F12;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.stb.STBImageWrite.stbi_flip_vertically_on_write;
import static org.lwjgl.stb.STBImageWrite.stbi_write_png;

public final class Game {
    public final Window window;
    public final Renderer renderer;
    public final UiRenderer uiRenderer;
    public final Font font;
    public final Font bold;
    public final Ui ui;
    public final Input input;
    public final DevConsole devConsole = new DevConsole();
    public Universe universe;
    public final PartMeshes partMeshes;
    public final Progress progress;
    public final Program program;
    public RocketDesign design;
    public enum Mode {SANDBOX, CAREER}
    public enum Difficulty {EASY, NORMAL, REALISTIC}
    public Mode mode = Mode.SANDBOX;
    public Difficulty difficulty = Difficulty.NORMAL;
    public int padLevel = 1;
    public int trackingLevel = 1;
    public int labLevel = 1;

    private Scene scene;
    private final boolean screenshotMode;
    private final String screenshotPath;
    private final String screenshotPreset;
    private int frames;
    private Runnable pendingAction;

    public Game(int width, int height, boolean visible, boolean screenshotMode,
                String screenshotPath, String screenshotPreset) {
        this.screenshotMode = screenshotMode;
        this.screenshotPath = screenshotPath;
        this.screenshotPreset = screenshotPreset;
        Sound.setEnabled(!screenshotMode);
        window = new Window("ОРБИТА — космическая программа", width, height, visible);
        input = Input.get();
        renderer = new Renderer();
        uiRenderer = new UiRenderer();
        font = new Font("Segoe UI", java.awt.Font.PLAIN, 24);
        bold = new Font("Segoe UI", java.awt.Font.BOLD, 44);
        ui = new Ui(uiRenderer, font, bold, input);
        universe = new Universe();
        universe.setTime(0);
        PlanetTextures.build(universe);
        partMeshes = new PartMeshes();
        progress = new Progress();
        program = new Program();
        loadSettings();
        design = loadDesign();
    }

    private RocketDesign loadDesign() {
        Path path = Path.of("rocket.txt");
        if (Files.exists(path)) {
            try {
                List<String> ids = Files.readAllLines(path, StandardCharsets.UTF_8);
                List<Part> parts = new ArrayList<>();
                for (String id : ids) {
                    Part p = orbita.world.Parts.byId(id.trim());
                    if (p == null) continue;
                    parts.add(p);
                }
                RocketDesign d = new RocketDesign();
                d.setStack(parts);
                if (d.isValid()) return d;
            } catch (IOException ignored) {
            }
        }
        RocketDesign d = new RocketDesign();
        d.buildDefault();
        return d;
    }

    public void saveDesign() {
        StringBuilder sb = new StringBuilder();
        for (Part p : design.stack()) sb.append(p.id).append('\n');
        try {
            Files.writeString(Path.of("rocket.txt"), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public boolean partUnlocked(Part part) {
        if (mode == Mode.SANDBOX) return true;
        return switch (part.kind) {
            case ION, BATTERY, SOLAR -> progress.orbited("earth") && program.hasTech("ion");
            case ANTENNA, AI -> program.hasTech("science");
            case RCS, DOCK -> progress.landedOn("moon") && program.hasTech("docking");
            default -> true;
        };
    }

    public String modeLabel() {
        return mode == Mode.SANDBOX ? "ПЕСОЧНИЦА" : "КАРЬЕРА";
    }

    public String difficultyLabel() {
        return switch (difficulty) {
            case EASY -> "ЛЁГКАЯ";
            case REALISTIC -> "РЕАЛИСТИЧНАЯ";
            default -> "ОБЫЧНАЯ";
        };
    }

    public double fuelFactor() {
        return switch (difficulty) {
            case EASY -> 0.82;
            case REALISTIC -> 1.12;
            default -> 1.0;
        };
    }

    public double heatFactor() {
        return switch (difficulty) {
            case EASY -> 0.72;
            case REALISTIC -> 1.25;
            default -> 1.0;
        };
    }

    public double landingFactor() {
        return switch (difficulty) {
            case EASY -> 1.20;
            case REALISTIC -> 0.86;
            default -> 1.0;
        };
    }

    public void setMode(Mode value) {
        mode = value;
        saveSettings();
    }

    public void setDifficulty(Difficulty value) {
        difficulty = value;
        saveSettings();
    }

    private void loadSettings() {
        Path path = Path.of("settings.txt");
        if (!Files.exists(path)) return;
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (line.startsWith("mode=")) {
                    mode = line.endsWith("career") ? Mode.CAREER : Mode.SANDBOX;
                } else if (line.startsWith("difficulty=")) {
                    difficulty = switch (line.substring(11).trim()) {
                        case "easy" -> Difficulty.EASY;
                        case "realistic" -> Difficulty.REALISTIC;
                        default -> Difficulty.NORMAL;
                    };
                } else if (line.startsWith("pad=")) {
                    padLevel = Math.max(1, Math.min(3, Integer.parseInt(line.substring(4).trim())));
                } else if (line.startsWith("tracking=")) {
                    trackingLevel = Math.max(1, Math.min(3, Integer.parseInt(line.substring(9).trim())));
                } else if (line.startsWith("lab=")) {
                    labLevel = Math.max(1, Math.min(3, Integer.parseInt(line.substring(4).trim())));
                }
            }
        } catch (IOException ignored) {
        }
    }

    public void saveSettings() {
        String text = "mode=" + (mode == Mode.CAREER ? "career" : "sandbox")
                + "\ndifficulty=" + difficulty.name().toLowerCase(java.util.Locale.ROOT)
                + "\npad=" + padLevel + "\ntracking=" + trackingLevel + "\nlab=" + labLevel + "\n";
        try {
            Files.writeString(Path.of("settings.txt"), text, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public double trackingFactor() {
        return 1.0 + (trackingLevel - 1) * 0.35;
    }

    public double labBonus() {
        return labLevel - 1;
    }

    public double padFuelBonus() {
        return (padLevel - 1) * 0.05;
    }

    public int upgradeCost(String id) {
        int level = switch (id) {
            case "pad" -> padLevel;
            case "tracking" -> trackingLevel;
            case "lab" -> labLevel;
            default -> 3;
        };
        return level >= 3 ? 0 : 80_000 * (level);
    }

    public boolean upgrade(String id) {
        int cost = upgradeCost(id);
        if (cost <= 0) return false;
        if (mode == Mode.CAREER) {
            if (program.funds < cost) return false;
            program.funds -= cost;
            program.save();
        }
        switch (id) {
            case "pad" -> padLevel++;
            case "tracking" -> trackingLevel++;
            case "lab" -> labLevel++;
            default -> {
                return false;
            }
        }
        saveSettings();
        return true;
    }
    public Scene scene() {
        return scene;
    }

    public void setScene(Scene next) {
        if (scene != null) scene.dispose();
        scene = next;
        frames = 0;
    }

    public void post(Runnable action) {
        pendingAction = action;
    }

    public void applyPending() {
        if (pendingAction != null) {
            Runnable action = pendingAction;
            pendingAction = null;
            action.run();
        }
    }

    public void startMenu() {
        setScene(new MenuScene(this));
    }

    public void startEditor() {
        if (!screenshotMode) saveDesign();
        setScene(new EditorScene(this));
    }

    public void startFlight() {
        if (!design.isValid()) {
            setScene(new EditorScene(this));
            return;
        }
        saveDesign();
        setScene(new FlightScene(this));
    }

    public void createWorld(long seed) {
        universe = new Universe(seed);
        universe.setTime(0);
        PlanetTextures.build(universe);
        progress.reset();
        program.reset();
        saveSettings();
        startMenu();
    }

    public void startPreset(String preset) {
        if (!screenshotMode) saveDesign();
        FlightScene scene = new FlightScene(this);
        if (preset.equals("orbit") || preset.equals("map")) {
            scene.vehicle.placeInOrbit(universe, universe.terra, 160_000, 0.18);
            scene.setCameraOrbit(0.45, 0.55, 48);
            if (preset.equals("map")) scene.setMapMode(true);
        } else if (preset.equals("moon")) {
            scene.vehicle.placeInOrbit(universe, universe.luna, 40_000, 0.1);
            scene.setCameraOrbit(0.45, 0.55, 44);
        } else if (preset.equals("dock")) {
            scene.vehicle.placeInOrbit(universe, universe.terra, 220_000, 0.18);
            scene.setupDockingDemo();
        } else if (preset.equals("reentry")) {
            scene.vehicle.placeInOrbit(universe, universe.terra, 56_000, 0.18);
            scene.setCameraOrbit(0.45, 0.55, 48);
        } else if (preset.equals("saturn")) {
            scene.vehicle.placeInOrbit(universe, universe.saturn, 18_000_000, 0.2);
            scene.setMapMode(true);
        } else if (preset.equals("eva")) {
            scene.vehicle.placeLanded(universe, universe.luna, 0.4, 0.2);
            scene.vehicle.stageIndex = 0;
            scene.vehicle.updateState(universe);
            scene.enterEva();
            scene.setCameraOrbit(0.7, 0.45, 12);
        } else if (preset.equals("landing")) {
            scene.vehicle.placeLanded(universe, universe.luna, 0.4, 0.2);
            scene.vehicle.stageIndex = 1;
            scene.vehicle.updateState(universe);
            scene.setCameraOrbit(0.7, 0.32, 18);
        } else if (preset.equals("launch")) {
            scene.vehicle.throttle = 1;
        }
        setScene(scene);
    }

    public void startInitialScene() {
        if (screenshotMode) {
            String preset = screenshotPreset == null ? "menu" : screenshotPreset;
            switch (preset) {
                case "editor" -> startEditor();
                case "center" -> {
                    startMenu();
                    if (scene instanceof MenuScene menu) menu.openCenter();
                }
                case "tech" -> {
                    startMenu();
                    if (scene instanceof MenuScene menu) menu.openTech();
                }
                case "dev" -> {
                    startMenu();
                    devConsole.open();
                    devConsole.unlock();
                }
                case "settings" -> {
                    startMenu();
                    if (scene instanceof MenuScene menu) menu.openSettings();
                }
                case "flight", "launch" -> startPreset("launch");
                case "orbit" -> startPreset("orbit");
                case "map" -> startPreset("map");
                case "moon" -> startPreset("moon");
                case "dock" -> startPreset("dock");
                case "reentry" -> startPreset("reentry");
                case "saturn" -> startPreset("saturn");
                case "eva" -> startPreset("eva");
                case "landing" -> startPreset("landing");
                default -> startMenu();
            }
        } else {
            startMenu();
        }
    }

    public void run() {
        startInitialScene();
        double last = window.time();
        while (!window.shouldClose()) {
            double now = window.time();
            double dt = screenshotMode ? 1.0 / 60.0 : Math.min(0.05, now - last);
            last = now;
            input.beginFrame();
            window.pollEvents();
            if (!screenshotMode && input.isMousePressed(0)) Sound.click();
            if (!screenshotMode && input.isKeyPressed(GLFW_KEY_F12)) devConsole.toggle();
            if (devConsole.isOpen()) {
                devConsole.update(input, this);
                if (scene != null) scene.render();
                devConsole.draw(ui, this, window.width(), window.height());
            } else if (scene != null) {
                scene.update(dt);
                scene.render();
                applyPending();
            }
            if (screenshotMode && frames >= 70) {
                saveScreenshot(screenshotPath);
                break;
            }
            window.swapBuffers();
            input.endFrame();
            frames++;
        }
        if (scene != null) scene.dispose();
        partMeshes.close();
        font.close();
        bold.close();
        uiRenderer.close();
        renderer.dispose();
        Sound.shutdown();
        window.destroy();
    }

    private void saveScreenshot(String path) {
        int w = window.width();
        int h = window.height();
        ByteBuffer buf = MemoryUtil.memAlloc(w * h * 4);
        glReadBuffer(GL_BACK);
        glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, buf);
        stbi_flip_vertically_on_write(true);
        boolean ok = stbi_write_png(path, w, h, 4, buf, w * 4);
        MemoryUtil.memFree(buf);
        System.out.println(ok ? "Скриншот: " + path : "Не удалось сохранить скриншот");
    }

    public boolean screenshotMode() {
        return screenshotMode;
    }
}
