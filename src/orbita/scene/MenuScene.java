package orbita.scene;

import orbita.Game;
import orbita.core.Input;
import orbita.core.Sound;
import orbita.render.Camera;
import orbita.render.Renderer;
import orbita.render.Ui;
import orbita.world.Program;
import orbita.world.RocketDesign;
import org.joml.Vector3d;

import static org.lwjgl.glfw.GLFW.*;

public final class MenuScene implements Scene {
    private final Game game;
    private final Camera camera = new Camera();
    private double time;
    private boolean help;
    private boolean settings;
    private boolean techOpen;
    private boolean centerOpen;
    private boolean resetConfirm;
    private boolean worldConfirm;
    private long newWorldSeed = System.currentTimeMillis() ^ 0x5DEECE66DL;

    public void openSettings() {
        settings = true;
    }

    public void openTech() {
        techOpen = true;
    }

    public void openCenter() {
        centerOpen = true;
    }

    public MenuScene(Game game) {
        this.game = game;
        camera.near = 0.6f;
        camera.far = 2.0e12f;
        camera.fovDeg = 47;
        updateCamera();
    }

    private void updateCamera() {
        Vector3d terra = game.universe.terra.position;
        Vector3d sunDir = new Vector3d(game.universe.sun.position).sub(terra).normalize();
        Vector3d up = new Vector3d(0, 1, 0);
        Vector3d side = new Vector3d(sunDir).cross(up).normalize();
        Vector3d dir = new Vector3d(sunDir).mul(0.5).add(new Vector3d(side).mul(0.95))
                .add(new Vector3d(up).mul(0.18)).normalize();
        double dist = game.universe.terra.radius * 3.25;
        camera.position.set(terra).add(new Vector3d(dir).mul(dist));
        camera.lookAt(terra);
        Vector3d target = new Vector3d(terra)
                .fma(-game.universe.terra.radius * 0.78, camera.right())
                .fma(game.universe.terra.radius * 0.08, camera.trueUp());
        camera.lookAt(target);
    }

    @Override
    public void update(double dt) {
        time += dt;
        updateCamera();
        Input in = game.input;
        if (in.isKeyPressed(GLFW_KEY_ESCAPE)) {
            if (centerOpen) centerOpen = false;
            else if (techOpen) techOpen = false;
            else if (settings) settings = false;
            else if (help) help = false;
        }
    }

    @Override
    public void render() {
        int w = game.window.width();
        int h = game.window.height();
        Renderer r = game.renderer;
        r.beginFrame(camera, w, h, game.universe.sun.position);
        r.clear(0.006f, 0.009f, 0.019f);
        r.drawSky(0.006f, 0.009f, 0.019f, 0f);
        r.drawStars(1f);
        SceneUtil.drawSystem(game, time, true, true);

        Ui ui = game.ui;
        ui.begin(w, h);

        float px = 62;
        float py = 74;
        float pw = 486;
        float ph = h - 118;
        ui.panel(px, py, pw, ph);
        ui.gfx.rect(px, py, 4, ph, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 0.9f);

        ui.textBold("ОРБИТА", px + 38, py + 30, 1.78f, Ui.TEXT);
        ui.text("КОСМИЧЕСКАЯ ПРОГРАММА", px + 41, py + 145, 0.72f, Ui.ACCENT);
        ui.accentLine(px + 40, py + 178, 120);
        ui.textBlock("Соберите ракету, выйдите на орбиту и исследуйте Солнечную систему.",
                px + 40, py + 202, 390, 0.80f, 5, Ui.MUTED);

        RocketDesign design = game.design;
        boolean valid = design.isValid();
        RocketDesign.Stats stats = design.stats(game.universe.terra.surfaceGravity());

        float bx = px + 40;
        float bw = 330;
        float by = py + 270;
        if (ui.button("editor", bx, by, bw, 50, "КОНСТРУКТОР", true)) {
            game.post(game::startEditor);
        }
        if (ui.button("flight", bx, by + 62, bw, 50, "ПОЛЁТ", valid, valid)) {
            game.post(game::startFlight);
        }
        if (ui.button("help", bx, by + 124, bw, 50, "ПОМОЩЬ", true)) {
            help = true;
        }
        if (ui.button("exit", bx, by + 186, bw, 50, "ВЫХОД", true)) {
            game.post(game.window::requestClose);
        }

        String status = valid
                ? String.format("Ракета готова · %.0f кг · Δv %s м/с",
                stats.totalMass, SceneUtil.num(stats.totalDv))
                : "Ракета не собрана · " + design.validate();
        ui.text(status, bx + 2, by + 250, 0.63f, valid ? Ui.SUCCESS : Ui.ORANGE);

        ui.divider(px + 40, py + 540, 390);
        ui.text("ПРОГРАММА", px + 40, py + 552, 0.70f, Ui.MUTED);
        float my = py + 578;
        mission(ui, px + 40, my, "earth", "Орбита Земли", "orbit");
        mission(ui, px + 40, my + 22, "moon", "Посадка на Луну", "land");
        mission(ui, px + 40, my + 44, "mars", "Посадка на Марс", "land");
        mission(ui, px + 40, my + 66, "jupiter", "Орбита Юпитера", "orbit");
        boolean returned = game.progress.returnedHome();
        ui.gfx.rect(px + 40, my + 88, 13, 13, returned ? Ui.SUCCESS.x : 0.14f,
                returned ? Ui.SUCCESS.y : 0.18f, returned ? Ui.SUCCESS.z : 0.22f, 0.9f);
        ui.text("Возвращение на Землю", px + 62, my + 84, 0.72f, returned ? Ui.TEXT : Ui.MUTED);

        if (ui.ghostButton("settings", px + 40, py + ph - 100, 250, 30,
                "РЕЖИМ: " + game.modeLabel() + " · " + game.difficultyLabel(), true)) {
            settings = true;
        }
        String resetLabel = resetConfirm ? "ПОДТВЕРДИТЬ СБРОС" : "СБРОСИТЬ ПРОГРЕСС";
        if (ui.ghostButton("reset", px + 40, py + ph - 62, 250, 30, resetLabel, true)) {
            if (resetConfirm) {
                game.progress.reset();
                resetConfirm = false;
            } else {
                resetConfirm = true;
            }
        }
        if (ui.ghostButton("sound", px + 300, py + ph - 62, 130, 30, Sound.label(), true)) {
            Sound.cycle();
        }
        ui.text("v1.0 · Java 17 · LWJGL", px + 40, py + ph - 24, 0.60f, Ui.MUTED);

        drawProgramPanel(ui, w, h);

        if (help) {
            ui.flushLayer();
            drawHelp(ui, w, h);
        } else if (settings) {
            ui.flushLayer();
            drawSettings(ui, w, h);
        } else if (techOpen) {
            ui.flushLayer();
            drawTech(ui, w, h);
        } else if (centerOpen) {
            ui.flushLayer();
            drawCenter(ui, w, h);
        }

        ui.end();
    }

    private void mission(Ui ui, float x, float y, String body, String label, String kind) {
        boolean done = kind.equals("orbit") ? game.progress.orbited(body) : game.progress.landedOn(body);
        ui.gfx.rect(x, y, 13, 13, done ? Ui.SUCCESS.x : 0.14f,
                done ? Ui.SUCCESS.y : 0.18f, done ? Ui.SUCCESS.z : 0.22f, 0.9f);
        if (done) {
            ui.gfx.rect(x + 3, y + 6, 3, 3, 0.03f, 0.08f, 0.05f, 1f);
            ui.gfx.rect(x + 5, y + 4, 6, 2, 0.03f, 0.08f, 0.05f, 1f);
        }
        ui.text(label, x + 22, y - 4, 0.72f, done ? Ui.TEXT : Ui.MUTED);
    }

    private void drawProgramPanel(Ui ui, int w, int h) {
        float pw = 360;
        float x = w - pw - 32;
        float y = 74;
        float ph = 268;
        ui.panel(x, y, pw, ph);
        ui.text("ПРОГРАММА", x + 18, y + 16, 0.72f, Ui.ACCENT);
        if (game.mode == Game.Mode.CAREER) {
            ui.text("ФОНДЫ", x + 18, y + 48, 0.56f, Ui.MUTED);
            ui.textRight(SceneUtil.num(game.program.funds) + " кр.", x + pw - 18, y + 48, 0.64f, Ui.TEXT);
            ui.text("РЕПУТАЦИЯ", x + 18, y + 72, 0.56f, Ui.MUTED);
            ui.textRight(String.format(java.util.Locale.ROOT, "%.0f", game.program.reputation),
                    x + pw - 18, y + 72, 0.64f, Ui.TEXT);
            ui.text("НАУКА", x + 18, y + 96, 0.56f, Ui.MUTED);
            ui.textRight(SceneUtil.num(game.program.science), x + pw - 18, y + 96, 0.64f, Ui.TEXT);
            Program.Contract next = game.program.nextContract();
            ui.text("КОНТРАКТ", x + 18, y + 126, 0.56f, Ui.ACCENT);
            if (next == null) {
                ui.text("Все контракты выполнены", x + 18, y + 148, 0.60f, Ui.SUCCESS);
            } else {
                ui.textBlock(next.title, x + 18, y + 148, pw - 36, 0.64f, 2, Ui.TEXT);
                ui.text("+" + SceneUtil.num(next.funds) + " кр. · +"
                                + String.format(java.util.Locale.ROOT, "%.0f", next.reputation) + " реп.",
                        x + 18, y + 194, 0.56f, Ui.MUTED);
            }
        } else {
            ui.text("ПЕСОЧНИЦА", x + 18, y + 52, 0.72f, Ui.SUCCESS);
            ui.textBlock("Фонды и наука не ограничены. Все детали открыты; контракты доступны в карьере.",
                    x + 18, y + 82, pw - 36, 0.64f, 3, Ui.MUTED);
        }
        if (ui.ghostButton("tech", x + 18, y + ph - 48, 180, 30, "ТЕХНОЛОГИИ", true)) {
            techOpen = true;
        }
        if (ui.ghostButton("center", x + 204, y + ph - 48, 138, 30, "КОСМОЦЕНТР", true)) {
            centerOpen = true;
        }
    }

    private void drawCenter(Ui ui, int w, int h) {
        ui.gfx.rect(0, 0, w, h, 0.004f, 0.008f, 0.014f, 0.84f);
        float pw = 660;
        float ph = 470;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 1f);
        ui.textBold("КОСМИЧЕСКИЙ ЦЕНТР", x + 34, y + 24, 0.88f, Ui.TEXT);
        ui.text("УЛУЧШЕНИЯ", x + 34, y + 74, 0.62f, Ui.MUTED);
        centerRow(ui, x, y + 106, "pad", "СТАРТОВЫЙ КОМПЛЕКС",
                "+5% топлива за уровень", game.padLevel);
        centerRow(ui, x, y + 170, "tracking", "ЦЕНТР УПРАВЛЕНИЯ",
                "+35% дальности связи за уровень", game.trackingLevel);
        centerRow(ui, x, y + 234, "lab", "ЛАБОРАТОРИЯ",
                "+1 наука за эксперимент", game.labLevel);
        ui.textBlock("В карьере улучшения стоят фонды. В песочнице — бесплатно.",
                x + 34, y + 316, pw - 68, 0.62f, 2, Ui.MUTED);
        if (ui.button("centerclose", x + pw - 180, y + ph - 58, 146, 38, "ЗАКРЫТЬ", true)) {
            centerOpen = false;
        }
    }

    private void centerRow(Ui ui, float x, float y, String id, String label,
                           String effect, int level) {
        ui.text(label, x + 34, y, 0.66f, Ui.TEXT);
        ui.text("УРОВЕНЬ " + level + "/3 · " + effect, x + 34, y + 22, 0.58f, Ui.MUTED);
        int cost = game.upgradeCost(id);
        if (level >= 3) {
            ui.text("МАКСИМУМ", x + 430, y + 2, 0.60f, Ui.SUCCESS);
            return;
        }
        String button = "УЛУЧШИТЬ · " + SceneUtil.num(cost);
        if (ui.button("up_" + id, x + 400, y - 4, 226, 40, button, true)) {
            game.upgrade(id);
        }
    }
    private void drawTech(Ui ui, int w, int h) {
        ui.gfx.rect(0, 0, w, h, 0.004f, 0.008f, 0.014f, 0.84f);
        float pw = 660;
        float ph = 420;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 1f);
        ui.textBold("ТЕХНОЛОГИИ", x + 34, y + 24, 0.92f, Ui.TEXT);
        ui.text("НАУКА: " + SceneUtil.num(game.program.science), x + 34, y + 72, 0.62f, Ui.MUTED);
        techRow(ui, x, y + 106, "ion", "ИОННЫЕ СИСТЕМЫ", 20);
        techRow(ui, x, y + 164, "science", "НАУЧНЫЙ КОМПЛЕКТ", 15);
        techRow(ui, x, y + 222, "docking", "СТЫКОВКА И РСУ", 35);
        if (ui.button("techclose", x + pw - 180, y + ph - 58, 146, 38, "ЗАКРЫТЬ", true)) {
            techOpen = false;
        }
    }

    private void techRow(Ui ui, float x, float y, String id, String label, double cost) {
        boolean owned = game.program.hasTech(id);
        ui.text(label, x + 34, y, 0.68f, Ui.TEXT);
        ui.text(owned ? "ОТКРЫТО" : "ЦЕНА " + SceneUtil.num(cost),
                x + 34, y + 22, 0.58f, owned ? Ui.SUCCESS : Ui.MUTED);
        String button = owned ? "ГОТОВО" : game.program.science >= cost ? "ОТКРЫТЬ" : "НЕТ НАУКИ";
        if (!owned && ui.button("tech_" + id, x + 430, y - 4, 190, 40, button,
                game.program.science >= cost)) {
            game.program.unlockTech(id);
        }
    }
    private void drawSettings(Ui ui, int w, int h) {
        ui.gfx.rect(0, 0, w, h, 0.004f, 0.008f, 0.014f, 0.84f);
        float pw = 680;
        float ph = 600;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 1f);
        ui.textBold("РЕЖИМ И СЛОЖНОСТЬ", x + 34, y + 24, 0.92f, Ui.TEXT);

        ui.text("РЕЖИМ", x + 34, y + 86, 0.68f, Ui.ACCENT);
        String sandbox = (game.mode == Game.Mode.SANDBOX ? "[X] " : "") + "ПЕСОЧНИЦА";
        String career = (game.mode == Game.Mode.CAREER ? "[X] " : "") + "КАРЬЕРА";
        if (ui.button("mode_sandbox", x + 34, y + 110, 280, 42, sandbox, true)) {
            game.setMode(Game.Mode.SANDBOX);
        }
        if (ui.button("mode_career", x + 330, y + 110, 280, 42, career, true)) {
            game.setMode(Game.Mode.CAREER);
        }
        ui.textBlock("Песочница: все детали доступны сразу. Карьера: ионные системы "
                        + "открываются после орбиты Земли, РСУ и стыковка — после Луны.",
                x + 34, y + 164, pw - 68, 0.70f, 2, Ui.MUTED);

        ui.text("СЛОЖНОСТЬ", x + 34, y + 232, 0.68f, Ui.ACCENT);
        String easy = (game.difficulty == Game.Difficulty.EASY ? "[X] " : "") + "ЛЁГКАЯ";
        String normal = (game.difficulty == Game.Difficulty.NORMAL ? "[X] " : "") + "ОБЫЧНАЯ";
        String real = (game.difficulty == Game.Difficulty.REALISTIC ? "[X] " : "") + "РЕАЛИСТИЧНАЯ";
        if (ui.button("diff_easy", x + 34, y + 256, 190, 42, easy, true)) {
            game.setDifficulty(Game.Difficulty.EASY);
        }
        if (ui.button("diff_normal", x + 234, y + 256, 190, 42, normal, true)) {
            game.setDifficulty(Game.Difficulty.NORMAL);
        }
        if (ui.button("diff_real", x + 434, y + 256, 210, 42, real, true)) {
            game.setDifficulty(Game.Difficulty.REALISTIC);
        }
        ui.textBlock("Лёгкая: меньше расход топлива и нагрева, мягче посадка. "
                        + "Реалистичная: повышенный расход, нагрев и жёсткие ограничения.",
                x + 34, y + 310, pw - 68, 0.70f, 2, Ui.MUTED);

        ui.divider(x + 34, y + 370, pw - 68);
        ui.text("НОВЫЙ МИР", x + 34, y + 386, 0.68f, Ui.ACCENT);
        ui.text("СИД: " + newWorldSeed, x + 34, y + 414, 0.64f, Ui.TEXT);
        if (ui.button("seed_random", x + 330, y + 408, 280, 38,
                "СЛУЧАЙНЫЙ СИД", true)) {
            newWorldSeed = System.nanoTime() ^ (newWorldSeed * 6364136223846793005L);
            worldConfirm = false;
        }
        if (ui.button("world_create", x + 34, y + 458, 280, 42,
                worldConfirm ? "ПОДТВЕРДИТЬ" : "СОЗДАТЬ МИР", true)) {
            if (worldConfirm) {
                long seed = newWorldSeed;
                settings = false;
                worldConfirm = false;
                game.post(() -> game.createWorld(seed));
            } else {
                worldConfirm = true;
            }
        }
        ui.textBlock("Создаст новую систему с другим расположением орбит "
                        + "и сбросит прогресс.",
                x + 330, y + 456, 316, 0.58f, 3, Ui.MUTED);

        if (ui.button("settingsclose", x + pw - 190, y + ph - 60, 156, 38, "ЗАКРЫТЬ", true)) {
            settings = false;
        }
    }

    private void drawHelp(Ui ui, int w, int h) {
        ui.gfx.rect(0, 0, w, h, 0.005f, 0.01f, 0.02f, 0.86f);
        float pw = 920;
        float ph = 590;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 1f);
        ui.textBold("УПРАВЛЕНИЕ", x + 40, y + 26, 0.95f, Ui.TEXT);
        ui.text("Полёт", x + 40, y + 100, 0.72f, Ui.ACCENT);
        ui.text("W / S", x + 40, y + 132, 0.78f, Ui.TEXT);
        ui.text("тангаж", x + 160, y + 132, 0.78f, Ui.MUTED);
        ui.text("A / D", x + 40, y + 164, 0.78f, Ui.TEXT);
        ui.text("рыскание", x + 160, y + 164, 0.78f, Ui.MUTED);
        ui.text("Q / E", x + 40, y + 196, 0.78f, Ui.TEXT);
        ui.text("крен", x + 160, y + 196, 0.78f, Ui.MUTED);
        ui.text("Shift / Ctrl", x + 40, y + 228, 0.78f, Ui.TEXT);
        ui.text("тяга двигателя", x + 190, y + 228, 0.78f, Ui.MUTED);
        ui.text("Z / X", x + 40, y + 260, 0.78f, Ui.TEXT);
        ui.text("полная / нулевая тяга", x + 190, y + 260, 0.78f, Ui.MUTED);
        ui.text("Пробел", x + 40, y + 292, 0.78f, Ui.TEXT);
        ui.text("отделить ступень", x + 190, y + 292, 0.78f, Ui.MUTED);
        ui.text("T / P", x + 40, y + 324, 0.78f, Ui.TEXT);
        ui.text("SAS: вкл/выкл и режим", x + 190, y + 324, 0.78f, Ui.MUTED);

        ui.text("Навигация", x + 500, y + 100, 0.72f, Ui.ACCENT);
        ui.text("M", x + 500, y + 132, 0.78f, Ui.TEXT);
        ui.text("карта орбиты", x + 560, y + 132, 0.78f, Ui.MUTED);
        ui.text(", / .", x + 500, y + 164, 0.78f, Ui.TEXT);
        ui.text("ускорить / замедлить время", x + 590, y + 164, 0.78f, Ui.MUTED);
        ui.text("Колесо", x + 500, y + 196, 0.78f, Ui.TEXT);
        ui.text("приблизить камеру", x + 590, y + 196, 0.78f, Ui.MUTED);
        ui.text("ЛКМ + движение", x + 500, y + 228, 0.78f, Ui.TEXT);
        ui.text("вращать камеру", x + 663, y + 228, 0.78f, Ui.MUTED);
        ui.text("Esc", x + 500, y + 260, 0.78f, Ui.TEXT);
        ui.text("пауза и меню", x + 560, y + 260, 0.78f, Ui.MUTED);
        ui.text("F1", x + 500, y + 292, 0.78f, Ui.TEXT);
        ui.text("подсказка в полёте", x + 560, y + 292, 0.78f, Ui.MUTED);

        ui.divider(x + 40, y + 370, pw - 80);
        ui.textBlock("Цель: собрать ракету с запасом Δv, выйти на устойчивую орбиту Земли, "
                        + "затем перелететь к Луне или Марсу и совершить мягкую посадку. "
                        + "Следите за топливом, тягой и скоростью снижения.",
                x + 40, y + 392, pw - 80, 0.80f, 6, Ui.MUTED);
        ui.textBlock("Совет: на старте держите ракету вертикально до 2–3 км, затем плавно "
                        + "наклоняйте нос по направлению движения. На орбите включите SAS «Проград» "
                        + "и дожигайте до круговой орбиты.",
                x + 40, y + 470, pw - 80, 0.80f, 6, Ui.MUTED);

        if (ui.button("helpclose", x + pw - 190, y + ph - 62, 150, 40, "ЗАКРЫТЬ", true)) {
            help = false;
        }
    }

    @Override
    public void dispose() {
    }
}
