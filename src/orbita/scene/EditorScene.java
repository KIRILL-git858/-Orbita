package orbita.scene;

import orbita.Game;
import orbita.core.Input;
import orbita.render.Camera;
import orbita.render.Renderer;
import orbita.render.Ui;
import orbita.world.Part;
import orbita.world.Parts;
import orbita.world.RocketDesign;
import orbita.world.SurfacePatch;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

import static org.lwjgl.glfw.GLFW.*;

public final class EditorScene implements Scene {
    private final Game game;
    private final Camera camera = new Camera();
    private double yaw = 0.88;
    private double pitch = 0.11;
    private double zoom = 1.0;
    private double time;
    private Part hovered;
    private Part draggedPart;
    private boolean draggedDisabled;
    private int dropIndex = -1;
    private boolean cameraDrag;
    private int partScroll;
    private int symmetry = 2;
    private static final int VISIBLE_PARTS = 13;
    private final SurfacePatch surface;

    public EditorScene(Game game) {
        this.game = game;
        camera.fovDeg = 45;
        camera.near = 0.08f;
        camera.far = 2.0e12f;
        surface = new SurfacePatch(game.universe.terra, SceneUtil.padPosition(game.universe),
                6000, 160, 20261212L);
    }

    @Override
    public void update(double dt) {
        time += dt;
        Input in = game.input;
        int w = game.window.width();
        int h = game.window.height();
        double mx = in.mouseX();
        double my = in.mouseY();
        boolean overUi = mx < 380 || mx > w - 380 || my < 70 || my > h - 92;
        if (in.isMouseDown(0) && !overUi) {
            yaw -= in.mouseDX() * 0.007;
            pitch = Math.max(-0.35, Math.min(1.15, pitch + in.mouseDY() * 0.005));
            cameraDrag = true;
        } else {
            cameraDrag = false;
        }
        if (in.scroll() != 0 && !overUi) {
            zoom = Math.max(0.35, Math.min(4.0, zoom * Math.exp(-in.scroll() * 0.12)));
        }
        if (in.scroll() != 0 && mx > 24 && mx < 364 && my > 120 && my < h - 190) {
            int max = Math.max(0, Parts.ALL.size() - VISIBLE_PARTS);
            partScroll = Math.max(0, Math.min(max,
                    partScroll - (int) Math.signum(in.scroll())));
        }
        if (in.isKeyPressed(GLFW_KEY_ESCAPE)) {
            game.saveDesign();
            game.post(game::startMenu);
        }
        if (in.isKeyPressed(GLFW_KEY_ENTER) || in.isKeyPressed(GLFW_KEY_KP_ENTER)) {
            if (game.design.isValid()) {
                game.saveDesign();
                game.post(game::startFlight);
            }
        }
        if (in.isKeyPressed(GLFW_KEY_Y)) {
            symmetry = symmetry == 2 ? 4 : 2;
        }
        if ((in.isKeyDown(GLFW_KEY_LEFT_CONTROL) || in.isKeyDown(GLFW_KEY_RIGHT_CONTROL))
                && in.isKeyPressed(GLFW_KEY_Z)) {
            game.design.undo();
        }
        if (in.isKeyPressed(GLFW_KEY_DELETE) || in.isKeyPressed(GLFW_KEY_BACKSPACE)) {
            game.design.removeLast();
        }
    }

    @Override
    public void render() {
        int w = game.window.width();
        int h = game.window.height();
        RocketDesign design = game.design;
        RocketDesign.Stats stats = design.stats(game.universe.terra.surfaceGravity());
        Vector3d pad = SceneUtil.padPosition(game.universe);
        Vector3d rocketBottom = new Vector3d(pad).add(0, orbita.world.Vehicle.PAD_OFFSET, 0);
        double height = Math.max(2.5, stats.height);
        Vector3d target = new Vector3d(rocketBottom).add(0, height * 0.52, 0);
        double distance = Math.max(16, height * 1.72) * zoom;
        SceneUtil.orbitCamera(camera, target, yaw, pitch, distance);

        SceneUtil.Sky sky = SceneUtil.sky(game.universe, new Vector3d(rocketBottom).add(0, 4, 0));
        Renderer r = game.renderer;
        r.beginFrame(camera, w, h, game.universe.sun.position);
        r.clear(sky.r, sky.g, sky.b);
        r.drawSky(sky.r, sky.g, sky.b, sky.atmosphere);
        r.drawStars(sky.stars);
        SceneUtil.drawSystem(game, time, true, true);
        surface.draw(game.renderer);
        SceneUtil.drawPad(game);
        SceneUtil.drawScenery(game);
        SceneUtil.drawRocketDesign(game, design, rocketBottom, new org.joml.Quaternionf());

        Ui ui = game.ui;
        ui.begin(w, h);
        drawHeader(ui, w);
        drawParts(ui, w, h);
        drawStats(ui, w, h, stats);
        drawFooter(ui, w, h, stats);
        ui.end();
    }

    private void drawHeader(Ui ui, int w) {
        ui.gfx.rect(386, 10, 540, 70, 0.012f, 0.028f, 0.045f, 0.58f);
        ui.gfx.rect(386, 80, 540, 1, Ui.BORDER.x, Ui.BORDER.y, Ui.BORDER.z, 0.7f);
        ui.textBold("КОНСТРУКТОР", 400, 22, 0.86f, Ui.TEXT);
        ui.text("СБОРКА СВЕРХУ ВНИЗ · ДЕТАЛИ ДОБАВЛЯЮТСЯ ВНИЗ СТЕКЛА", 400, 68, 0.62f,
                new org.joml.Vector4f(0.70f, 0.80f, 0.89f, 0.95f));
        ui.accentLine(400, 58, 82);
    }

    private void drawParts(Ui ui, int w, int h) {
        float x = 24;
        float y = 80;
        float pw = 340;
        float ph = h - 168;
        ui.panel(x, y, pw, ph);
        ui.text("ДЕТАЛИ", x + 18, y + 16, 0.72f, Ui.ACCENT);
        ui.text("ЛКМ/перетащить на ракету · Y — ×" + symmetry, x + pw - 190, y + 18, 0.56f, Ui.MUTED);

        int maxScroll = Math.max(0, Parts.ALL.size() - VISIBLE_PARTS);
        partScroll = Math.max(0, Math.min(maxScroll, partScroll));
        hovered = null;
        float rowY = y + 50;
        float rowH = 40;
        Input in = game.input;
        if (draggedPart != null && in.isMouseReleased(0)) {
            finishDrag(in, w, h);
        }
        int end = Math.min(Parts.ALL.size(), partScroll + VISIBLE_PARTS);
        for (int index = partScroll; index < end; index++) {
            Part p = Parts.ALL.get(index);
            boolean locked = !game.partUnlocked(p);
            boolean disabled = locked
                    || (p.kind == Part.Kind.POD && game.design.hasPod())
                    || (p.kind == Part.Kind.CHUTE && game.design.hasChute())
                    || (p.kind == Part.Kind.HEATSHIELD && game.design.hasKind(Part.Kind.HEATSHIELD))
                    || (p.kind == Part.Kind.FAIRING && game.design.hasKind(Part.Kind.FAIRING))
                    || (p.kind == Part.Kind.BOOSTER
                    && game.design.radialCount() + symmetry > 4);
            boolean over = ui.canClick(x + 10, rowY, pw - 20, rowH - 6);
            if (over) hovered = p;
            if (over && in.isMousePressed(0)) {
                draggedPart = p;
                draggedDisabled = disabled;
            }
            if (over) {
                ui.gfx.rect(x + 10, rowY, pw - 20, rowH - 6, 0.10f, 0.16f, 0.22f, 0.65f);
            }
            ui.gfx.rect(x + 12, rowY + 7, 4, rowH - 20, p.color.x, p.color.y, p.color.z, 0.95f);
            float alpha = disabled ? 0.34f : 1f;
            ui.text(p.name, x + 26, rowY + 3, 0.68f,
                    new org.joml.Vector4f(Ui.TEXT.x, Ui.TEXT.y, Ui.TEXT.z, alpha));
            ui.text(shortInfo(p), x + 26, rowY + 23, 0.58f,
                    new org.joml.Vector4f(Ui.MUTED.x, Ui.MUTED.y, Ui.MUTED.z, disabled ? 0.4f : 0.9f));
            String tag = locked ? "ЗАКРЫТО" : tag(p);
            ui.textRight(tag, x + pw - 18, rowY + 6, 0.52f,
                    locked ? Ui.DANGER : disabled ? Ui.MUTED : Ui.ACCENT);
            rowY += rowH;
        }
        if (draggedPart != null) {
            dropIndex = pickPartIndex(in.mouseX(), in.mouseY(), w, h);
            float mx = (float) in.mouseX();
            float my = (float) in.mouseY();
            ui.gfx.rect(mx + 12, my + 4, 260, 28, 0.02f, 0.08f, 0.12f, 0.9f);
            String where = dropIndex >= 0
                    ? "вставить после: " + game.design.stack().get(dropIndex).name
                    : "отпустите — в конец стека";
            ui.text(draggedPart.name + " · " + where, mx + 20, my + 10, 0.56f, Ui.ACCENT);
            if (in.isMouseReleased(0)) finishDrag(in, w, h);
        }
        if (maxScroll > 0) {
            float trackY = y + 50;
            float trackH = VISIBLE_PARTS * rowH - 6;
            ui.gfx.rect(x + pw - 8, trackY, 3, trackH, 0.16f, 0.20f, 0.24f, 0.8f);
            float thumbH = Math.max(34, trackH * VISIBLE_PARTS / Parts.ALL.size());
            float thumbY = trackY + (trackH - thumbH) * partScroll / maxScroll;
            ui.gfx.rect(x + pw - 9, thumbY, 5, thumbH, Ui.ACCENT.x, Ui.ACCENT.y,
                    Ui.ACCENT.z, 0.9f);
        }

        float descY = y + ph - 108;
        ui.divider(x + 16, descY - 8, pw - 32);
        if (hovered != null) {
            ui.text(hovered.name, x + 18, descY, 0.64f, Ui.ORANGE);
            ui.textBlock(hovered.description, x + 18, descY + 22, pw - 36, 0.62f, 3, Ui.MUTED);
        } else {
            ui.text("Наведите на деталь", x + 18, descY, 0.62f, Ui.MUTED);
            ui.text("Сборка идёт сверху вниз:", x + 18, descY + 20, 0.62f, Ui.MUTED);
            ui.text("кабина → баки → двигатель", x + 18, descY + 40, 0.62f, Ui.ACCENT);
        }
    }

    private void finishDrag(Input in, int w, int h) {
        if (draggedPart == null) return;
        if (!draggedDisabled) {
            if (draggedPart.kind == Part.Kind.BOOSTER) {
                game.design.addRadial(draggedPart, symmetry);
            } else {
                int target = pickPartIndex(in.mouseX(), in.mouseY(), w, h);
                if (target >= 0) {
                    int insert = target + 1;
                    if (target == game.design.stack().size() - 1) {
                        insert = target;
                    }
                    while (insert < game.design.stack().size()) {
                        Part.Kind kind = game.design.stack().get(insert).kind;
                        if (kind != Part.Kind.POD && kind != Part.Kind.CHUTE
                                && kind != Part.Kind.HEATSHIELD && kind != Part.Kind.FAIRING) {
                            break;
                        }
                        insert++;
                    }
                    game.design.insertAt(insert, draggedPart);
                } else {
                    game.design.add(draggedPart);
                }
            }
        }
        draggedPart = null;
        dropIndex = -1;
    }

    private int pickPartIndex(double mouseX, double mouseY, int w, int h) {
        Vector3d bottom = SceneUtil.padPosition(game.universe);
        bottom.y += orbita.world.Vehicle.PAD_OFFSET;
        Matrix4f vp = new Matrix4f(camera.projection(w, h)).mul(camera.viewMatrix());
        java.util.List<Part> stack = game.design.stack();
        double y = 0;
        int best = -1;
        double bestDist = 48 * 48;
        for (int i = stack.size() - 1; i >= 0; i--) {
            Part p = stack.get(i);
            Vector4f clip = new Vector4f(
                    (float) bottom.x,
                    (float) (bottom.y + y + p.height * 0.5),
                    (float) bottom.z, 1f);
            vp.transform(clip);
            if (clip.w > 0.0001) {
                double sx = (clip.x / clip.w * 0.5 + 0.5) * w;
                double sy = (1 - (clip.y / clip.w * 0.5 + 0.5)) * h;
                double dx = sx - mouseX;
                double dy = sy - mouseY;
                double d = dx * dx + dy * dy;
                if (d < bestDist) {
                    bestDist = d;
                    best = i;
                }
            }
            y += p.height;
        }
        return best;
    }
    private String shortInfo(Part p) {
        return switch (p.kind) {
            case POD -> String.format("%.0f кг · кабина", p.dryMass);
            case CHUTE -> String.format("%.0f кг · парашют", p.dryMass);
            case HEATSHIELD -> String.format("%.0f кг · теплозащита", p.dryMass);
            case FAIRING -> String.format("%.0f кг · обтекатель", p.dryMass);
            case BOOSTER -> String.format("%.0f кН · ускоритель", p.thrust / 1000);
            case TANK -> String.format("%.0f кг · топливо %.0f кг", p.dryMass, p.fuel);
            case ENGINE -> String.format("%.0f кН · Isp %.0f с", p.thrust / 1000, p.isp);
            case ION -> String.format("%.0f кН · Isp %.0f с", p.thrust / 1000, p.isp);
            case BATTERY -> String.format("%.0f кг · энергия", p.dryMass);
            case SOLAR -> String.format("%.0f кг · солнечные панели", p.dryMass);
            case ANTENNA -> String.format("%.0f кг · связь", p.dryMass);
            case AI -> String.format("%.0f кг · ИИ", p.dryMass);
            case RCS -> String.format("%.0f кг · маневрирование", p.dryMass);
            case DOCK -> String.format("%.0f кг · стыковка", p.dryMass);
            case DECOUPLER -> String.format("%.0f кг · разделитель", p.dryMass);
            case FINS -> String.format("%.0f кг · стабилизация", p.dryMass);
            case LEGS -> String.format("%.0f кг · мягкая посадка", p.dryMass);
        };
    }

    private String tag(Part p) {
        return switch (p.kind) {
            case POD -> "ВЕРХ";
            case CHUTE -> "ВЕРХ";
            case HEATSHIELD -> "ТЕПЛО";
            case FAIRING -> "КОЖУХ";
            case BOOSTER -> "×" + symmetry;
            case TANK -> "ТОПЛИВО";
            case ENGINE -> "ДВИГАТЕЛЬ";
            case ION -> "ИОННЫЙ";
            case BATTERY -> "ЭНЕРГИЯ";
            case SOLAR -> "ЭНЕРГИЯ";
            case ANTENNA -> "СВЯЗЬ";
            case AI -> "УПРАВЛЕНИЕ";
            case RCS -> "МАНЕВР";
            case DOCK -> "СТЫКОВКА";
            case DECOUPLER -> "СТУПЕНИ";
            case FINS -> "АЭРО";
            case LEGS -> "ОПОРЫ";
        };
    }

    private void drawStats(Ui ui, int w, int h, RocketDesign.Stats stats) {
        float pw = 346;
        float x = w - pw - 24;
        float y = 80;
        float ph = h - 168;
        ui.panel(x, y, pw, ph);
        ui.text("ХАРАКТЕРИСТИКИ", x + 18, y + 16, 0.72f, Ui.ACCENT);
        ui.text("ОРБИТА-1", x + 18, y + 48, 0.66f, Ui.MUTED);

        float yy = y + 76;
        metric(ui, x, pw, yy, "МАССА", SceneUtil.num(stats.totalMass) + " кг", Ui.TEXT);
        yy += 29;
        metric(ui, x, pw, yy, "ВЫСОТА",
                String.format(java.util.Locale.ROOT, "%.1f м", stats.height), Ui.TEXT);
        yy += 29;
        metric(ui, x, pw, yy, "ЗАПАС Δv", SceneUtil.num(stats.totalDv) + " м/с", Ui.ORANGE);
        yy += 29;
        metric(ui, x, pw, yy, "TWR СТАРТА",
                String.format(java.util.Locale.ROOT, "%.2f", stats.launchTwr),
                stats.launchTwr >= 1.05 ? Ui.TEXT : Ui.DANGER);

        yy += 34;
        ui.divider(x + 18, yy, pw - 36);
        yy += 12;
        ui.text("СТУПЕНИ · СНИЗУ ВВЕРХ", x + 18, yy, 0.62f, Ui.MUTED);
        yy += 24;
        int n = 0;
        for (RocketDesign.StageStat s : stats.stages) {
            if (n >= 4) break;
            ui.gfx.rect(x + 18, yy + 4, 3, 38, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 0.7f);
            String engine = s.stage.engine == null ? "без двигателя"
                    : s.stage.engine.name.replace("Двигатель ", "");
            ui.text((s.index + 1) + " · " + engine, x + 28, yy, 0.64f, Ui.TEXT);
            ui.textRight(SceneUtil.num(s.stage.fuel) + " кг", x + pw - 18, yy + 2, 0.56f, Ui.MUTED);
            ui.text(String.format(java.util.Locale.ROOT, "Δv %s · %.0f с",
                            SceneUtil.num(s.dv), s.burnTime),
                    x + 28, yy + 21, 0.56f, Ui.MUTED);
            ui.textRight(String.format(java.util.Locale.ROOT, "TWR %.2f", s.twr),
                    x + pw - 18, yy + 21, 0.56f, Ui.MUTED);
            yy += 50;
            n++;
        }
        if (stats.stages.size() > 4) {
            ui.text("… ещё " + (stats.stages.size() - 4) + " ступени", x + 28, yy, 0.58f, Ui.MUTED);
            yy += 24;
        }

        float warnY = y + ph - 196;
        ui.divider(x + 18, warnY - 10, pw - 36);
        String error = game.design.validate();
        if (error != null) {
            ui.text("ОШИБКА СБОРКИ", x + 18, warnY, 0.60f, Ui.DANGER);
            ui.textBlock(error, x + 18, warnY + 20, pw - 36, 0.64f, 3, Ui.DANGER);
        } else if (!stats.warnings.isEmpty()) {
            ui.text("ЗАМЕЧАНИЯ", x + 18, warnY, 0.60f, Ui.ORANGE);
            float wy = warnY + 20;
            for (int i = 0; i < Math.min(3, stats.warnings.size()); i++) {
                ui.textBlock("· " + stats.warnings.get(i), x + 18, wy, pw - 36, 0.58f, 2, Ui.MUTED);
                wy += 34;
            }
        } else {
            ui.text("КОНСТРУКЦИЯ ГОТОВА", x + 18, warnY, 0.60f, Ui.SUCCESS);
            ui.text("Можно запускать на стартовый стол.", x + 18, warnY + 22, 0.62f, Ui.MUTED);
        }

        float by = y + ph - 64;
        if (ui.button("remove", x + 18, by - 56, (pw - 48) / 2, 38, "УБРАТЬ", true)) {
            game.design.removeLast();
        }
        if (ui.button("clear", x + 18 + (pw - 36) / 2 + 12, by - 56, (pw - 48) / 2, 38, "ОЧИСТИТЬ", true)) {
            game.design.reset();
        }
        if (ui.button("launch", x + 18, by, pw - 36, 46, "ЗАПУСК", game.design.isValid(), true)) {
            game.saveDesign();
            game.post(game::startFlight);
        }
    }

    private void metric(Ui ui, float x, float pw, float y, String label, String value,
                        org.joml.Vector4f color) {
        ui.text(label, x + 18, y, 0.58f, Ui.MUTED);
        ui.textRight(value, x + pw - 18, y - 3, 0.70f, color);
    }

    private void drawFooter(Ui ui, int w, int h, RocketDesign.Stats stats) {
        float y = h - 46;
        ui.gfx.rect(380, y - 6, w - 760, 38, 0.02f, 0.04f, 0.06f, 0.55f);
        ui.text("ЛКМ + движение — камера · колесо — масштаб · Delete — убрать · Enter — запуск",
                400, y + 2, 0.62f, Ui.MUTED);
        ui.textRight("СТАДИЙ: " + stats.stages.size(), w - 396, y + 2, 0.62f, Ui.MUTED);
        if (ui.button("back", w - 200, y - 12, 160, 40, "В МЕНЮ", true)) {
            game.saveDesign();
            game.post(game::startMenu);
        }
    }

    @Override
    public void dispose() {
        surface.close();
    }
}
