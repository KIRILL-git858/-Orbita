package orbita.scene;

import orbita.Game;
import orbita.core.Input;
import orbita.core.Sound;
import orbita.render.Camera;
import orbita.render.LineBuilder;
import orbita.render.Particles;
import orbita.render.Renderer;
import orbita.render.Ui;
import orbita.world.Astronaut;
import orbita.world.CelestialBody;
import orbita.world.Part;
import orbita.world.Stage;
import orbita.world.SurfacePatch;
import orbita.world.Trajectory;
import orbita.world.Vehicle;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.lwjgl.glfw.GLFW.*;

public final class FlightScene implements Scene {
    private static final int[] WARPS = {1, 5, 25, 100, 500, 2500, 10000, 50000, 250000, 1000000};

    private final Game game;
    public final Vehicle vehicle;
    private final Camera camera = new Camera();
    private final Camera mapCamera = new Camera();
    private final Particles particles = new Particles();
    private final LineBuilder lines = new LineBuilder();
    private final List<Toast> toasts = new ArrayList<>();
    private final Set<String> orbitSeen = new HashSet<>();

    private int warpIndex;
    private int currentWarp = 1;
    private boolean paused;
    private boolean mapMode;
    private boolean help;
    private boolean crashNotified;
    private double signal = 1;
    private boolean controlLocked;
    private boolean commWarned;
    private final Vector3d stationPos = new Vector3d();
    private final Vector3d stationVel = new Vector3d();
    private boolean stationReady;
    private boolean docked;
    private boolean autopilot;
    private double shake;
    private double universeTime;
    private double time;
    private double yaw;
    private double pitch = 0.08;
    private double camDistance;
    private double mapYaw = 2.3;
    private double mapPitch = 0.95;
    private double mapZoom = 1.0;
    private boolean camInit;
    private final Vector3d camTarget = new Vector3d();
    private double smokeTimer;
    private Astronaut eva;
    private SurfacePatch surface;
    private CelestialBody surfaceBody;
    private final Vector3d surfaceSite = new Vector3d();

    private static final class Toast {
        final String text;
        final Vector4f color;
        double life = 5.5;

        Toast(String text, Vector4f color) {
            this.text = text;
            this.color = color;
        }
    }

    public FlightScene(Game game) {
        this.game = game;
        this.vehicle = new Vehicle(game.design, game.universe);
        this.vehicle.fuelFactor = game.fuelFactor();
        this.vehicle.heatFactor = game.heatFactor();
        this.vehicle.landingFactor = game.landingFactor();
        double fuelBonus = 1.0 + game.padFuelBonus();
        for (int i = 0; i < vehicle.fuel.length; i++) {
            vehicle.fuelMax[i] *= fuelBonus;
            vehicle.fuel[i] = vehicle.fuelMax[i];
        }
        camera.fovDeg = 55;
        camera.near = 0.08f;
        camera.far = 2.0e12f;
        mapCamera.fovDeg = 50;
        mapCamera.near = 0.8f;
        mapCamera.far = 5.0e12f;
        camDistance = Math.max(27, vehicle.totalHeight() * 1.75);
        if (game.screenshotMode()) {
            camDistance = Math.max(32, vehicle.totalHeight() * 2.0);
        }
        if (!game.screenshotMode()) {
            toast("Миссия началась. Shift — тяга, Space — ступень", Ui.ACCENT);
        }
    }

    public void setMapMode(boolean map) {
        this.mapMode = map;
        if (map) mapZoom = 1.0;
    }

    public void setCameraOrbit(double yaw, double pitch, double distance) {
        this.yaw = yaw;
        this.pitch = pitch;
        this.camDistance = distance;
        this.camInit = false;
    }

    public void enterEva() {
        if (vehicle.landed && vehicle.landedBody != null && !vehicle.destroyed) {
            eva = new Astronaut();
            eva.spawn(vehicle);
            camDistance = 6;
            pitch = 0.28;
        }
    }

    private void toast(String text, Vector4f color) {
        toasts.add(new Toast(text, color));
        if (toasts.size() > 5) toasts.remove(0);
    }

    @Override
    public void update(double dt) {
        time += dt;
        updateStation();
        updateSignal();
        Sound.setEngine(help || paused || vehicle.landed || vehicle.destroyed
                ? 0 : vehicle.throttle);
        Input in = game.input;
        if (in.isKeyPressed(GLFW_KEY_ESCAPE)) {
            if (help) {
                help = false;
            } else {
                paused = !paused;
            }
            return;
        }
        if (in.isKeyPressed(GLFW_KEY_F1)) {
            help = !help;
            return;
        }
        if (help) return;

        if (paused) {
            updateToasts(dt);
            return;
        }

        for (Toast t : toasts) t.life -= dt;
        toasts.removeIf(t -> t.life <= 0);

        if (in.isKeyPressed(GLFW_KEY_F)) {
            if (eva == null) {
                if (vehicle.landed && vehicle.landedBody != null && !vehicle.destroyed) {
                    eva = new Astronaut();
                    eva.spawn(vehicle);
                    camDistance = 6;
                    pitch = 0.28;
                    mapMode = false;
                    toast("Выход на поверхность: WASD — идти, F — вернуться", Ui.SUCCESS);
                } else {
                    toast("Сначала посадите аппарат", Ui.MUTED);
                }
            } else if (eva.pos.distance(vehicle.pos) < 12) {
                eva = null;
                toast("Экипаж вернулся в кабину", Ui.ACCENT);
            } else {
                toast("Подойдите к аппарату, чтобы вернуться", Ui.MUTED);
            }
        }

        if (in.isKeyPressed(GLFW_KEY_J)) {
            double moved = vehicle.transferFuel(100);
            if (moved > 0.01) {
                toast(String.format(java.util.Locale.ROOT, "Перелив топлива: %.0f кг", moved),
                        Ui.ACCENT);
            } else {
                toast("Нет свободного бака или топлива ниже", Ui.MUTED);
            }
        }
        if (in.isKeyPressed(GLFW_KEY_G)) {
            if (docked) undock();
            else tryDock();
        }

        if (eva != null && !mapMode) {
            double forward = (in.isKeyDown(GLFW_KEY_W) ? 1 : 0)
                    - (in.isKeyDown(GLFW_KEY_S) ? 1 : 0);
            double strafe = (in.isKeyDown(GLFW_KEY_D) ? 1 : 0)
                    - (in.isKeyDown(GLFW_KEY_A) ? 1 : 0);
            eva.move(new Vector3d(camera.forward), forward, strafe, dt);
        }

        if (in.isKeyPressed(GLFW_KEY_M)) {
            mapMode = !mapMode;
            if (mapMode) mapZoom = 1.0;
        }
        if (in.isKeyPressed(GLFW_KEY_COMMA) || in.isKeyPressed(GLFW_KEY_LEFT_BRACKET)) {
            warpIndex = Math.max(0, warpIndex - 1);
        }
        if (in.isKeyPressed(GLFW_KEY_PERIOD) || in.isKeyPressed(GLFW_KEY_RIGHT_BRACKET)) {
            warpIndex = Math.min(WARPS.length - 1, warpIndex + 1);
        }
        if (in.isKeyPressed(GLFW_KEY_T)) vehicle.sas = !vehicle.sas;
        if (in.isKeyPressed(GLFW_KEY_P)) {
            vehicle.sas = true;
            vehicle.sasMode = vehicle.sasMode == 1 ? 2 : vehicle.sasMode == 2 ? 3 : 1;
            toast("SAS: " + SceneUtil.sasLabel(vehicle), Ui.ACCENT);
        }
        if (in.isKeyPressed(GLFW_KEY_H)) {
            if (vehicle.landed && vehicle.landedBody != null) {
                String id = "surface:" + vehicle.landedBody.id;
                if (game.program.hasExperiment(id)) {
                    toast("Образец с этого тела уже взят", Ui.MUTED);
                } else {
                    game.program.addExperiment(id, 0);
                    game.program.collectSample(vehicle.landedBody.id);
                    game.program.onScience(game.mode == Game.Mode.CAREER);
                    toast("Образец: " + vehicle.landedBody.name
                            + " · верните его на Землю", Ui.SUCCESS);
                }
            } else if (vehicle.dominant != null) {
                String id = "orbit:" + vehicle.dominant.id;
                if (game.program.addExperiment(id, 4 + game.labBonus())) {
                    game.program.onScience(game.mode == Game.Mode.CAREER);
                    toast("Исследование: " + vehicle.dominant.name + " · +4 науки", Ui.SUCCESS);
                } else {
                    toast("Здесь уже всё исследовано", Ui.MUTED);
                }
            }
        }
        if (in.isKeyPressed(GLFW_KEY_SPACE)) {
            if (vehicle.stageNow()) {
                Sound.stage();
                toast("Ступень отделена", Ui.ORANGE);
            } else if (vehicle.landed) {
                toast("Нельзя отделить ступень на стартовом столе", Ui.MUTED);
            }
        }

        double throttle = vehicle.throttle;
        if (in.isKeyDown(GLFW_KEY_LEFT_SHIFT) || in.isKeyDown(GLFW_KEY_RIGHT_SHIFT)) {
            throttle += dt * 0.65;
        }
        if (in.isKeyDown(GLFW_KEY_LEFT_CONTROL) || in.isKeyDown(GLFW_KEY_RIGHT_CONTROL)) {
            throttle -= dt * 0.65;
        }
        if (in.isKeyDown(GLFW_KEY_Z)) throttle = 1;
        if (in.isKeyDown(GLFW_KEY_X)) throttle = 0;
        vehicle.throttle = Math.max(0, Math.min(1, throttle));

        vehicle.inputPitch = (in.isKeyDown(GLFW_KEY_S) ? 1 : 0) - (in.isKeyDown(GLFW_KEY_W) ? 1 : 0);
        vehicle.inputYaw = (in.isKeyDown(GLFW_KEY_D) ? 1 : 0) - (in.isKeyDown(GLFW_KEY_A) ? 1 : 0);
        vehicle.inputRoll = (in.isKeyDown(GLFW_KEY_E) ? 1 : 0) - (in.isKeyDown(GLFW_KEY_Q) ? 1 : 0);
        if (controlLocked) {
            vehicle.throttle = 0;
            vehicle.inputPitch = 0;
            vehicle.inputYaw = 0;
            vehicle.inputRoll = 0;
        }
        if (autopilot && !vehicle.landed && !vehicle.destroyed) {
            vehicle.sas = true;
            vehicle.sasMode = 2;
            vehicle.throttle = 1;
        }

        boolean overHud = mouseOverHud(in);
        if ((in.isMouseDown(0) || in.isMouseDown(1)) && !overHud) {
            if (mapMode) {
                mapYaw -= in.mouseDX() * 0.006;
                mapPitch = Math.max(0.12, Math.min(1.48, mapPitch + in.mouseDY() * 0.004));
            } else {
                yaw -= in.mouseDX() * 0.006;
                pitch = Math.max(-0.9, Math.min(1.1, pitch + in.mouseDY() * 0.004));
            }
        }
        if (in.scroll() != 0 && !overHud) {
            if (mapMode) {
                mapZoom = Math.max(0.2, Math.min(8, mapZoom * Math.exp(-in.scroll() * 0.14)));
            } else {
                camDistance = Math.max(8, Math.min(600, camDistance * Math.exp(-in.scroll() * 0.12)));
            }
        }

        currentWarp = effectiveWarp();
        boolean landedOnPad = vehicle.landed && vehicle.landedBody != null
                && vehicle.landedBody.id.equals("earth");
        if (!vehicle.destroyed) {
            double simDt = dt * currentWarp;
            if (docked) {
                game.universe.setTime(game.universe.time() + simDt);
                vehicle.pos.set(stationPos);
                vehicle.vel.set(stationVel);
                vehicle.updateState(game.universe);
                universeTime = game.universe.time();
            } else {
                double maxStep = 0.04;
                if (currentWarp > 4 && vehicle.altitude > (vehicle.dominant.hasAtmosphere()
                        ? vehicle.dominant.atmosphereHeight + 2000 : 0)) {
                    maxStep = currentWarp <= 100 ? 0.5 : currentWarp <= 2500 ? 2 : 10;
                }
                int steps = (int) Math.ceil(simDt / maxStep);
                steps = Math.max(1, Math.min(80, steps));
                double step = simDt / steps;
                for (int i = 0; i < steps; i++) {
                    vehicle.update(step, game.universe);
                    if (vehicle.destroyed) break;
                }
                universeTime = game.universe.time();
                if (!game.screenshotMode()) checkAchievements();
                if (vehicle.landed) {
                    reactorPadHint(landedOnPad);
                }
            }
        }

        updateEngineParticles(dt);
        particles.update(dt, game.universe);

        if (!vehicle.landed && !vehicle.destroyed) {
            shake = Math.max(shake, vehicle.throttle * 0.022);
        }
        shake *= Math.exp(-dt * 4.5);
        if (vehicle.destroyed && !crashNotified) {
            crashNotified = true;
            shake = 0.35;
            Sound.stopEngine();
            Sound.alert();
            game.program.onCrash(game.mode == Game.Mode.CAREER);
            particles.explosion(vehicle.pos, 170);
            toast("Аппарат разрушен: " + vehicle.destroyReason, Ui.DANGER);
        }

        if (mapMode) {
            updateMapCamera();
        } else if (eva != null) {
            updateEvaCamera();
        } else {
            updateChaseCamera(dt);
        }
    }

    private void reactorPadHint(boolean ignored) {
    }

    private void updateToasts(double dt) {
        for (Toast t : toasts) t.life -= dt;
        toasts.removeIf(t -> t.life <= 0);
    }

    private int effectiveWarp() {
        int requested = WARPS[warpIndex];
        if (vehicle.destroyed || docked) return 1;
        if (help) return 1;
        int cap;
        if (vehicle.landed) {
            cap = 10;
        } else if (vehicle.throttle > 0.01) {
            cap = 4;
        } else if (vehicle.altitude < (vehicle.dominant.hasAtmosphere()
                ? vehicle.dominant.atmosphereHeight : 0) + 1500) {
            cap = 4;
        } else {
            cap = 1000000;
        }
        return Math.min(requested, cap);
    }

    private void checkAchievements() {
        if (vehicle.eventLandedBody != null) {
            CelestialBody landed = vehicle.eventLandedBody;
            Sound.landing();
            game.progress.land(landed.id);
            game.program.onLand(landed.id, game.mode == Game.Mode.CAREER, vehicle.crew());
            String text = "Посадка: " + landed.name;
            if (landed.id.equals("earth") && game.progress.returnedHome()) {
                text += " · возвращение домой";
            }
            toast(text, Ui.SUCCESS);
            vehicle.eventLandedBody = null;
        }
        if (vehicle.landed || vehicle.destroyed || vehicle.orbit == null) return;
        CelestialBody body = vehicle.dominant;
        double safe = body.radius + Math.max(body.atmosphereHeight, 3000) + 200;
        if (vehicle.orbit.periapsis > safe && vehicle.orbit.apoapsis > vehicle.orbit.periapsis) {
            if (orbitSeen.add(body.id)) {
                game.progress.orbit(body.id);
            game.program.onOrbit(body.id, game.mode == Game.Mode.CAREER);
                toast("Орбита: " + body.name, Ui.SUCCESS);
            }
        }
    }

    private void updateEngineParticles(double dt) {
        if (vehicle.destroyed || paused || help) return;
        Stage stage = vehicle.stage();
        boolean thrusting = !vehicle.landed && vehicle.throttle > 0.02
                && stage.engine != null && vehicle.fuel[vehicle.stageIndex] > 0.01;
        if (thrusting) {
            Vector3f up = vehicle.localUp();
            int count = 1 + (int) (vehicle.throttle * 5);
            particles.engine(vehicle.pos, up, vehicle.vel, count);
            smokeTimer += dt;
            if (smokeTimer > 0.045 && vehicle.altitude < 1200) {
                smokeTimer = 0;
                particles.smoke(vehicle.pos, new Vector3d(vehicle.vel).mul(0.3), 2);
            }
        }
    }

    private void updateStation() {
        CelestialBody earth = game.universe.terra;
        double r = earth.radius + 220_000;
        double w = Math.sqrt(earth.mu / (r * r * r));
        double a = 0.65 + w * game.universe.time();
        double ca = Math.cos(a);
        double sa = Math.sin(a);
        stationPos.set(earth.position).add(0, ca * r, sa * r);
        stationVel.set(earth.velocity)
                .add(0, -sa * Math.sqrt(earth.mu / r), ca * Math.sqrt(earth.mu / r));
        stationReady = true;
    }

    public boolean autopilot() {
        return autopilot;
    }

    public void toggleAutopilot() {
        autopilot = !autopilot;
        toast(autopilot ? "Автопилот включён" : "Автопилот выключен",
                autopilot ? Ui.SUCCESS : Ui.MUTED);
    }

    public void teleportTo(CelestialBody body, double altitude, boolean landed) {
        docked = false;
        eva = null;
        autopilot = false;
        if (landed) {
            vehicle.placeLanded(game.universe, body, 0.25, 0.35);
            vehicle.stageIndex = 0;
        } else {
            vehicle.placeInOrbit(game.universe, body, altitude, 0.18);
        }
        vehicle.updateState(game.universe);
        camInit = false;
        setCameraOrbit(0.45, 0.55, landed ? 18 : 52);
        toast("Телепорт: " + body.name, Ui.ACCENT);
    }

    public void setupDockingDemo() {
        updateStation();
        vehicle.pos.set(stationPos).add(0, 22, 0);
        vehicle.vel.set(stationVel);
        vehicle.updateState(game.universe);
        docked = false;
        setCameraOrbit(0.9, 0.35, 32);
    }

    private void tryDock() {
        if (docked || vehicle.destroyed || vehicle.landed) return;
        if (!vehicle.hasRemaining(Part.Kind.DOCK)) {
            toast("Для стыковки нужен стыковочный модуль", Ui.MUTED);
            return;
        }
        double dist = vehicle.pos.distance(stationPos);
        double rel = new Vector3d(vehicle.vel).sub(stationVel).length();
        if (dist > 28 || rel > 3.0) {
            toast(String.format(java.util.Locale.ROOT, "Стыковка: %.0f м · %.1f м/с", dist, rel),
                    Ui.MUTED);
            return;
        }
        docked = true;
        vehicle.throttle = 0;
        for (int i = 0; i < vehicle.fuel.length; i++) vehicle.fuel[i] = vehicle.fuelMax[i];
        vehicle.pos.set(stationPos);
        vehicle.vel.set(stationVel);
        vehicle.updateState(game.universe);
        game.program.onDock(game.mode == Game.Mode.CAREER);
        Sound.landing();
        toast("СТЫКОВКА ВЫПОЛНЕНА", Ui.SUCCESS);
    }

    private void undock() {
        if (!docked) return;
        docked = false;
        vehicle.pos.set(stationPos).add(0, 16, 0);
        vehicle.vel.set(stationVel);
        vehicle.updateState(game.universe);
        toast("Расстыковка", Ui.ACCENT);
    }
    private void updateSignal() {
        if (vehicle.landed || vehicle.destroyed) {
            signal = 1;
            controlLocked = false;
            return;
        }
        double range = (vehicle.hasRemaining(Part.Kind.ANTENNA) ? 12.0e9 : 20.0e6)
                * game.trackingFactor();
        double dist = vehicle.pos.distance(game.universe.terra.position);
        if (vehicle.pos.distance(stationPos) < 2.0e6) {
            signal = 1;
        } else if (dist <= range) {
            signal = 1;
        } else {
            signal = Math.max(0, 1 - (dist - range) / (range * 0.55));
        }
        controlLocked = signal < 0.04;
        if (controlLocked && !commWarned) {
            commWarned = true;
            toast("НЕТ СВЯЗИ С ЗЕМЛЁЙ — управление недоступно", Ui.DANGER);
        } else if (!controlLocked) {
            commWarned = false;
        }
    }
    private void updateEvaCamera() {
        eva.followBody();
        Vector3d center = new Vector3d(eva.pos).fma(1.15, eva.up);
        float cp = (float) Math.cos(pitch);
        Vector3d desired = new Vector3d(center).add(
                Math.sin(yaw) * cp * camDistance,
                Math.sin(pitch) * camDistance + 1.0,
                Math.cos(yaw) * cp * camDistance);
        double minDist = eva.body.radius + 0.6;
        if (desired.distance(eva.body.position) < minDist) {
            Vector3d up = new Vector3d(desired).sub(eva.body.position).normalize();
            desired.set(eva.body.position).fma(minDist, up);
        }
        camera.position.set(desired);
        camTarget.set(center);
        camera.up.set((float) eva.up.x, (float) eva.up.y, (float) eva.up.z);

        camera.lookAt(camTarget);
    }

    private boolean mouseOverHud(Input in) {
        double x = in.mouseX();
        double y = in.mouseY();
        int w = game.window.width();
        int h = game.window.height();
        if (mapMode) {
            return (x < 390 && y < 210);
        }
        if (x < 380 && y < 190) return true;
        if (x > w - 370 && y < 190) return true;
        if (x < 390 && y > h - 210) return true;
        if (x > w - 380 && y > h - 210) return true;
        return y > h - 100;
    }

    private void updateChaseCamera(double dt) {
        if (vehicle.dominant == null) return;
        double height = Math.max(2.0, vehicle.remainingHeight());
        Vector3d shipCenter = new Vector3d(vehicle.pos);
        Vector3f up = vehicle.localUp();
        shipCenter.fma(height * 0.45, new Vector3d(up));

        float cp = (float) Math.cos(pitch);
        Vector3f offset = new Vector3f(
                (float) (Math.sin(yaw) * cp * camDistance),
                (float) (Math.sin(pitch) * camDistance + height * 0.18),
                (float) (Math.cos(yaw) * cp * camDistance));
        offset.rotate(vehicle.rot);
        Vector3d desired = new Vector3d(shipCenter).add(offset.x, offset.y, offset.z);

        camera.position.set(desired);
        if (shake > 0.0001) {
            camera.position.x += (Math.random() - 0.5) * shake;
            camera.position.y += (Math.random() - 0.5) * shake;
            camera.position.z += (Math.random() - 0.5) * shake;
        }
        camTarget.set(shipCenter);
        camInit = true;

        CelestialBody near = game.universe.nearestBody(camera.position, true);
        if (near != null) {
            double d = camera.position.distance(near.position);
            if (d < near.radius + 2.5) {
                Vector3d upv = new Vector3d(camera.position).sub(near.position).normalize();
                camera.position.set(near.position).fma(near.radius + 2.5, upv);
            }
        }

        Vector3f camUp;
        if (vehicle.dominant != null) {
            Vector3d radial = new Vector3d(vehicle.pos).sub(vehicle.dominant.position).normalize();
            camUp = new Vector3f((float) radial.x, (float) radial.y, (float) radial.z);
        } else {
            camUp = new Vector3f(up);
        }
        Vector3f viewDir = new Vector3f(
                (float) (camTarget.x - camera.position.x),
                (float) (camTarget.y - camera.position.y),
                (float) (camTarget.z - camera.position.z)).normalize();
        if (Math.abs(viewDir.dot(camUp)) > 0.97f) {
            camUp.set(up);
            if (Math.abs(viewDir.dot(camUp)) > 0.97f) {
                camUp.set(1, 0, 0);
            }
        }
        camera.up.set(camUp);
        camera.lookAt(camTarget);
    }

    private void updateMapCamera() {
        CelestialBody focus = vehicle.dominant != null ? vehicle.dominant : game.universe.terra;
        double base;
        if (vehicle.landed) {
            base = focus.radius * 4;
        } else {
            double ap = vehicle.orbit != null && Double.isFinite(vehicle.orbit.apoapsis)
                    ? vehicle.orbit.apoapsis : vehicle.pos.distance(focus.position) * 2;
            base = Math.max(ap * 3.5, focus.radius * 5.5);
        }
        base = Math.max(base, 1.0e6);
        double dist = base * mapZoom;
        SceneUtil.orbitCamera(mapCamera, focus.position, mapYaw, mapPitch, dist);
        mapCamera.near = (float) Math.max(1, dist * 1e-4);
        mapCamera.far = (float) Math.max(5.0e12, dist * 8);
    }

    @Override
    public void render() {
        int w = game.window.width();
        int h = game.window.height();
        if (mapMode) {
            renderMap(w, h);
        } else {
            renderScene(w, h);
        }

        Ui ui = game.ui;
        ui.begin(w, h);
        if (mapMode) {
            drawMapUi(ui, w, h);
        } else {
            drawHud(ui, w, h);
        }
        drawToasts(ui, w, h);
        if (help || paused || (vehicle.destroyed && vehicle.destroyedTimer > 1.1)) {
            ui.flushLayer();
            if (help) drawHelp(ui, w, h);
            else if (paused) drawPause(ui, w, h);
            else drawCrash(ui, w, h);
        }
        ui.end();
    }

    private void renderScene(int w, int h) {
        SceneUtil.Sky sky = SceneUtil.sky(game.universe, vehicle.pos);
        Renderer r = game.renderer;
        r.beginFrame(camera, w, h, game.universe.sun.position);
        r.clear(sky.r, sky.g, sky.b);
        r.drawSky(sky.r, sky.g, sky.b, sky.atmosphere);
        r.drawStars(sky.stars);
        SceneUtil.drawSystem(game, time, true, true);
        if (stationReady) SceneUtil.drawStation(game, stationPos, (float) (time * 0.08));

        ensureSurface();
        if (surface != null) {
            Vector3d center = surface.center();
            if (camera.position.distance(center) < 45_000 && vehicle.altitude < 45_000) {
                surface.draw(r);
            }
        }

        Vector3d pad = SceneUtil.padPosition(game.universe);
        if (camera.position.distance(pad) < 120_000) {
            SceneUtil.drawPad(game);
            SceneUtil.drawScenery(game);
        }
        for (Vehicle.Debris d : vehicle.debris()) {
            SceneUtil.drawDebris(game, d);
        }
        if (!vehicle.destroyed) {
            SceneUtil.drawVehicle(game, vehicle);
            if (eva != null) SceneUtil.drawAstronaut(game, eva);
            if (vehicle.heating) {
                float alpha = (float) Math.min(0.62, 0.18 + vehicle.heat * 0.035);
                r.drawGlow(vehicle.pos, vehicle.totalHeight() * 1.15,
                        new Vector4f(1f, 0.34f, 0.10f, alpha));
            }
        }
        particles.render(r);
    }

    private void renderMap(int w, int h) {
        Renderer r = game.renderer;
        r.beginFrame(mapCamera, w, h, game.universe.sun.position);
        r.clear(0.004f, 0.007f, 0.014f);
        r.drawStars(1f);

        lines.reset();
        CelestialBody focus = vehicle.dominant != null ? vehicle.dominant : game.universe.terra;
        for (CelestialBody b : game.universe.bodies) {
            if (b.parent == null) continue;
            if (focus.star) {
                if (b.parent != focus) continue;
            } else {
                if (b.parent != focus) continue;
            }
            {
                int segments = 220;
                Vector3d prev = null;
                for (int i = 0; i <= segments; i++) {
                    double a = Math.PI * 2 * i / segments;
                    double ct = Math.cos(b.orbitInclination);
                    double st = Math.sin(b.orbitInclination);
                    double x = Math.cos(a) * b.orbitRadius;
                    double z = Math.sin(a) * b.orbitRadius * ct;
                    double y = Math.sin(a) * b.orbitRadius * st;
                    Vector3d p = new Vector3d(b.parent.position.x + x,
                            b.parent.position.y + y, b.parent.position.z + z);
                    if (prev != null) {
                        lines.segment(r, prev, p, 0.22f, 0.40f, 0.58f);
                    }
                    prev = p;
                }
            }
        }

        List<Vector3d> path = Trajectory.sample(game.universe, vehicle, 360);
        float tr = 0.35f, tg = 0.90f, tb = 1f;
        if (vehicle.orbit != null && vehicle.orbit.periapsis < vehicle.dominant.radius
                && !vehicle.landed) {
            tr = 1f;
            tg = 0.55f;
            tb = 0.25f;
        }
        if (stationReady && focus == game.universe.terra) {
            Vector3d prev = null;
            double sr = game.universe.terra.radius + 220_000;
            for (int i = 0; i <= 160; i++) {
                double a = Math.PI * 2 * i / 160;
                Vector3d p = new Vector3d(game.universe.terra.position)
                        .add(0, Math.cos(a) * sr, Math.sin(a) * sr);
                if (prev != null) lines.segment(r, prev, p, 0.85f, 0.62f, 0.20f);
                prev = p;
            }
        }
        lines.polyline(r, path, tr, tg, tb);
        if (!vehicle.landed && !vehicle.destroyed) {
            Vector3d velPoint = new Vector3d(vehicle.pos).fma(120, vehicle.vel);
            lines.segment(r, vehicle.pos, velPoint, 0.35f, 1f, 0.55f);
        }
        lines.draw(r, 0.9f);

        for (CelestialBody b : game.universe.bodies) {
            double dist = mapCamera.position.distance(b.position);
            double drawRadius = Math.max(b.radius, dist * 0.011);
            if (b.star) {
                r.drawSunGlow(b.position, drawRadius, 0.8f);
                r.drawSphere(b.texture, b.position, drawRadius, 0, false, new Vector3f(1, 1, 1));
            } else {
                r.drawSphere(b.texture, b.position, drawRadius, 0, true, new Vector3f(1, 1, 1));
                if (b.ringTexture != null && b.ringOuter > 0) {
                    r.drawRing(b.ringTexture, b.position, drawRadius * b.ringOuter,
                            (float) b.ringTilt, 0, 0.9f);
                }
            }
        }

        if (stationReady) {
            double dist = mapCamera.position.distance(stationPos);
            double size = Math.max(1200, dist * 0.0045);
            r.drawSphere(r.white(), stationPos, size, 0, false,
                    new Vector3f(1f, 0.72f, 0.25f));
        }
        if (!vehicle.landed && !vehicle.destroyed) {
            double dist = mapCamera.position.distance(vehicle.pos);
            double size = Math.max(900, dist * 0.0042);
            r.drawSphere(r.white(), vehicle.pos, size, 0, false, new Vector3f(0.45f, 1f, 0.7f));
        }
        Vector3d ap = Trajectory.apoapsisPoint(vehicle);
        Vector3d pe = Trajectory.periapsisPoint(vehicle);
        double marker = Math.max(700, mapCamera.position.distance(vehicle.pos) * 0.003);
        if (ap != null && mapCamera.position.distance(ap) > 1) {
            r.drawSphere(r.white(), ap, marker, 0, false, new Vector3f(1f, 0.85f, 0.35f));
        }
        if (pe != null) {
            r.drawSphere(r.white(), pe, marker, 0, false, new Vector3f(0.4f, 0.9f, 1f));
        }
    }

    private void drawHud(Ui ui, int w, int h) {
        float x = 24, y = 20;
        ui.panel(x, y, 330, 178);
        String bodyName = vehicle.dominant == null ? "—" : vehicle.dominant.name;
        ui.text(bodyName.toUpperCase(), x + 18, y + 12, 0.88f, Ui.ACCENT);
        ui.text("ВЫСОТА", x + 18, y + 46, 0.58f, Ui.MUTED);
        ui.textBold(SceneUtil.altitude(vehicle.altitude), x + 18, y + 60, 0.80f, Ui.TEXT);
        ui.text("СКОРОСТЬ", x + 18, y + 96, 0.58f, Ui.MUTED);
        ui.text(SceneUtil.speed(vehicle.surfaceSpeed), x + 18, y + 112, 0.72f, Ui.TEXT);
        ui.textRight("ВЕРТ. " + SceneUtil.speed(vehicle.verticalSpeed), x + 312, y + 112, 0.62f,
                vehicle.verticalSpeed < -25 ? Ui.ORANGE : Ui.MUTED);
        ui.text("T+" + SceneUtil.time(vehicle.missionTime), x + 18, y + 136, 0.62f, Ui.MUTED);
        String flightState = vehicle.landed ? "НА ПОВЕРХНОСТИ"
                : vehicle.heating ? "ВХОД В АТМОСФЕРУ" : "В ПОЛЁТЕ";
        ui.textRight(flightState, x + 312, y + 136, 0.60f,
                vehicle.landed ? Ui.SUCCESS : vehicle.heating ? Ui.ORANGE : Ui.MUTED);
        ui.text("ЭКИПАЖ " + vehicle.crew() + " · КАБИНА «ИСКРА»", x + 18, y + 158,
                0.56f, vehicle.crew() > 0 ? Ui.TEXT : Ui.DANGER);

        float cx = w / 2f - 150;
        ui.panel(cx, 20, 300, 64);
        ui.textCentered("ВРЕМЯ " + SceneUtil.warpLabel(warpIndex), cx + 150, 28, ui.font, 0.70f,
                currentWarp < SceneUtil.warpValue(warpIndex) ? Ui.ORANGE : Ui.TEXT);
        ui.textCentered("T+ " + SceneUtil.time(vehicle.missionTime), cx + 150, 50, ui.font, 0.62f,
                Ui.MUTED);
        if (currentWarp < SceneUtil.warpValue(warpIndex)) {
            ui.textCentered("лимит ×" + currentWarp, cx + 150, 70, ui.font, 0.52f, Ui.MUTED);
        }

        float rx = w - 354;
        ui.panel(rx, 20, 330, 158);
        ui.text("ОРБИТА", rx + 18, 32, 0.62f, Ui.ACCENT);
        boolean suborbital = !vehicle.landed && vehicle.periapsisAltitude < 0;
        ui.text("АПОЦЕНТР", rx + 18, 58, 0.56f, Ui.MUTED);
        ui.textRight(vehicle.landed || !Double.isFinite(vehicle.apoapsisAltitude)
                ? (vehicle.landed ? "—" : "∞")
                : SceneUtil.altitude(vehicle.apoapsisAltitude), rx + 312, 58, 0.64f, Ui.TEXT);
        ui.text("ПЕРИЦЕНТР", rx + 18, 82, 0.56f, Ui.MUTED);
        ui.textRight(vehicle.landed || suborbital
                        ? "—" : SceneUtil.altitude(vehicle.periapsisAltitude), rx + 312, 82, 0.64f,
                vehicle.periapsisAltitude < 0 ? Ui.MUTED : Ui.TEXT);
        ui.text("ПЕРИОД", rx + 18, 106, 0.56f, Ui.MUTED);
        ui.textRight(vehicle.landed || suborbital || vehicle.orbit == null
                ? "—" : vehicle.orbit.periodString(), rx + 312, 106, 0.64f, Ui.TEXT);
        ui.text("ЭКСЦЕНТРИСИТЕТ", rx + 18, 130, 0.56f, Ui.MUTED);
        ui.textRight(vehicle.landed ? "—" : String.format(Locale.ROOT, "%.3f", vehicle.eccentricity),
                rx + 312, 130, 0.64f, Ui.TEXT);
        if (suborbital) {
            ui.text("СУБОРБИТАЛЬНАЯ ТРАЕКТОРИЯ", rx + 18, 150, 0.54f, Ui.ORANGE);
        } else if (vehicle.landed) {
            ui.text("АППАРАТ НА ПОВЕРХНОСТИ", rx + 18, 150, 0.54f, Ui.SUCCESS);
        }

        float bx = 24;
        float by = h - 196;
        ui.panel(bx, by, 380, 172);
        Stage stage = vehicle.stage();
        ui.text("СТУПЕНЬ " + (vehicle.stageIndex + 1) + " / " + vehicle.stageCount(),
                bx + 18, by + 12, 0.70f, Ui.ACCENT);
        String engine = stage.engine == null ? "нет двигателя" : stage.engine.name;
        ui.text(engine, bx + 18, by + 36, 0.60f, Ui.MUTED);
        float fuelFrac = (float) vehicle.stageFuelFraction();
        ui.bar(bx + 18, by + 60, 344, 12, fuelFrac, fuelFrac < 0.2 ? Ui.ORANGE : Ui.ACCENT);
        ui.text(String.format(Locale.ROOT, "ТОПЛИВО %.0f%% · %s кг", fuelFrac * 100,
                        SceneUtil.num(vehicle.fuel[Math.min(vehicle.stageIndex, vehicle.fuel.length - 1)])),
                bx + 18, by + 78, 0.60f, Ui.MUTED);
        ui.text(String.format(Locale.ROOT, "ТЯГА %s кН · TWR %.2f",
                        SceneUtil.num(vehicle.thrustNow / 1000), vehicle.twrNow),
                bx + 18, by + 102, 0.62f, Ui.TEXT);
        ui.text("МАССА " + SceneUtil.num(vehicle.massNow) + " кг", bx + 18, by + 126, 0.60f, Ui.MUTED);
        ui.textRight("Δv " + SceneUtil.num(vehicle.remainingDeltaV()) + " м/с",
                bx + 362, by + 126, 0.60f, Ui.ORANGE);
        if (fuelFrac <= 0.001 && vehicle.stageIndex < vehicle.stageCount() - 1 && !vehicle.landed) {
            ui.text("СТУПЕНЬ ПУСТА — ПРОБЕЛ", bx + 18, by + 146, 0.62f, Ui.DANGER);
        } else {
            ui.text("SPACE — ступень · J — перелив топлива", bx + 18, by + 146, 0.56f, Ui.MUTED);
        }

        float tx = w / 2f - 170;
        float ty = h - 74;
        ui.panel(tx - 16, ty - 28, 372, 64);
        ui.text("ТЯГА", tx, ty - 18, 0.58f, Ui.MUTED);
        ui.textRight(String.format(Locale.ROOT, "%.0f%%", vehicle.throttle * 100),
                tx + 340, ty - 18, 0.60f, Ui.TEXT);
        ui.bar(tx, ty, 340, 14, (float) vehicle.throttle, Ui.ACCENT);

        float sr = w - 360;
        ui.panel(sr, h - 196, 336, 172);
        ui.text("СИСТЕМЫ", sr + 18, h - 184, 0.62f, Ui.ACCENT);
        ui.text("SAS: " + SceneUtil.sasLabel(vehicle), sr + 18, h - 156, 0.66f,
                vehicle.sas ? Ui.SUCCESS : Ui.MUTED);
        String comm = vehicle.hasRemaining(Part.Kind.ANTENNA)
                ? String.format(java.util.Locale.ROOT, "СВЯЗЬ: %d%%", (int) (signal * 100))
                : String.format(java.util.Locale.ROOT, "СВЯЗЬ: %d%% · нет антенны", (int) (signal * 100));
        ui.text(comm, sr + 18, h - 132, 0.60f, controlLocked ? Ui.DANGER : Ui.SUCCESS);
        ui.text("M — карта · H — наука", sr + 18, h - 110, 0.60f, Ui.MUTED);
        ui.text(", / . — время ×" + currentWarp, sr + 18, h - 88, 0.60f, Ui.MUTED);
        ui.text("F1 — помощь · Esc — пауза", sr + 18, h - 66, 0.58f, Ui.MUTED);
        if (vehicle.landed) {
            ui.textRight("ПОСАДКА", sr + 318, h - 184, 0.64f, Ui.SUCCESS);
        } else if (vehicle.altitude < 2600 && vehicle.verticalSpeed < -2 && vehicle.hasRemaining(Part.Kind.CHUTE)) {
            ui.textRight(vehicle.chuteDeployed ? "ПАРАШЮТ" : "ПАРАШЮТ ГОТОВ",
                    sr + 318, h - 184, 0.60f, Ui.ORANGE);
        }

        if (vehicle.landed && vehicle.throttle < 0.01 && vehicle.missionTime < 70) {
            float hx = w / 2f - 240;
            ui.panel(hx, h - 156, 480, 60);
            ui.textCentered("SHIFT — ПОДНЯТЬ ТЯГУ · SPACE — СТУПЕНЬ · M — КАРТА",
                    hx + 240, h - 144, ui.font, 0.64f, Ui.TEXT);
            ui.textCentered("Отделение ступени и парашют — в подсказке F1", hx + 240, h - 120,
                    ui.font, 0.56f, Ui.MUTED);
        }

        if (eva != null) {
            ui.panel(w / 2f - 250, 96, 500, 34);
            ui.textCentered("EVA · WASD — идти · F — вернуться в кабину",
                    w / 2f, 104, ui.font, 0.62f, Ui.SUCCESS);
        } else if (stationReady) {
            double dist = vehicle.pos.distance(stationPos);
            double rel = new Vector3d(vehicle.vel).sub(stationVel).length();
            if (docked) {
                ui.panel(w / 2f - 260, 96, 520, 34);
                ui.textCentered("СТЫКОВКА · G — расстыковка", w / 2f, 104,
                        ui.font, 0.62f, Ui.SUCCESS);
            } else if (dist < 50_000) {
                ui.panel(w / 2f - 300, 96, 600, 34);
                String hint = vehicle.hasRemaining(Part.Kind.DOCK)
                        ? String.format(java.util.Locale.ROOT,
                        "СТАНЦИЯ %.0f м · %.1f м/с · G — стыковка", dist, rel)
                        : String.format(java.util.Locale.ROOT,
                        "СТАНЦИЯ %.0f м · нужен стыковочный модуль", dist);
                ui.textCentered(hint, w / 2f, 104, ui.font, 0.60f,
                        rel < 3 && dist < 28 ? Ui.SUCCESS : Ui.ORANGE);
            }
        }
        drawPrograde(ui, w, h);
    }

    private void drawPrograde(Ui ui, int w, int h) {
        if (vehicle.landed || vehicle.destroyed || vehicle.surfaceSpeed < 3) return;
        Vector3d rel = new Vector3d(vehicle.vel).sub(vehicle.dominant.velocity);
        if (rel.lengthSquared() < 1) return;
        rel.normalize();
        Vector3d point = new Vector3d(vehicle.pos).fma(2000, rel);
        Vector3f p = game.renderer.screenSpace(point);
        if (p == null) return;
        if (p.x < 0 || p.y < 0 || p.x > w || p.y > h) return;
        ui.gfx.circle(p.x, p.y, 9, 1.4f, 0.4f, 1f, 0.6f, 0.9f);
        float tw = ui.measure("V", 0.55f);
        ui.text("V", p.x - tw / 2, p.y - 9, 0.55f, Ui.SUCCESS);
    }

    private void drawMapUi(Ui ui, int w, int h) {
        ui.panel(24, 20, 350, 200);
        ui.text("КАРТА СИСТЕМЫ", 42, 32, 0.68f, Ui.ACCENT);
        String focus = vehicle.dominant == null ? "—" : vehicle.dominant.name;
        ui.textBold(focus, 42, 56, 0.86f, Ui.TEXT);
        ui.text("ВЫСОТА", 42, 102, 0.58f, Ui.MUTED);
        ui.text(SceneUtil.altitude(vehicle.altitude), 42, 118, 0.66f, Ui.TEXT);
        boolean sub = !vehicle.landed && vehicle.periapsisAltitude < 0;
        ui.text("АПО / ПЕРИ", 42, 146, 0.58f, Ui.MUTED);
        String apText = vehicle.landed ? "—" : (Double.isFinite(vehicle.apoapsisAltitude)
                ? SceneUtil.altitude(vehicle.apoapsisAltitude) : "∞");
        ui.text(apText + " / " + (vehicle.landed || sub ? "—"
                        : SceneUtil.altitude(vehicle.periapsisAltitude)),
                42, 162, 0.62f, sub ? Ui.ORANGE : Ui.TEXT);
        ui.text("ПЕРИОД " + (vehicle.landed || sub || vehicle.orbit == null
                ? "—" : vehicle.orbit.periodString()), 42, 190, 0.58f, Ui.MUTED);
        ui.textRight("×" + currentWarp, 356, 190, 0.58f, Ui.ORANGE);

        float cx = w / 2f - 150;
        ui.panel(cx, 20, 300, 56);
        ui.textCentered("M — ВЕРНУТЬСЯ К КОРАБЛЮ · КОЛЕСО — МАСШТАБ",
                cx + 150, 36, ui.font, 0.58f, Ui.MUTED);
        ui.textCentered("T+ " + SceneUtil.time(vehicle.missionTime), cx + 150, 54,
                ui.font, 0.60f, Ui.TEXT);

        for (CelestialBody b : game.universe.bodies) {
            Vector3f p = game.renderer.screenSpace(b.position);
            if (p == null) continue;
            if (p.x < 8 || p.y < 8 || p.x > w - 8 || p.y > h - 8) continue;
            boolean isShipBody = vehicle.dominant == b;
            ui.gfx.circle(p.x, p.y, 3, 1.2f, isShipBody ? 0.4f : 0.3f,
                    isShipBody ? 0.9f : 0.55f, isShipBody ? 1f : 0.7f, 0.9f);
            ui.text(b.name, p.x + 8, p.y - 8, 0.58f, isShipBody ? Ui.ACCENT : Ui.MUTED);
        }

        Vector3d ap = Trajectory.apoapsisPoint(vehicle);
        Vector3d pe = Trajectory.periapsisPoint(vehicle);
        labelPoint(ui, ap, "АПО", Ui.ORANGE);
        labelPoint(ui, pe, "ПЕРИ", Ui.ACCENT);
        if (!vehicle.destroyed) {
            Vector3f p = game.renderer.screenSpace(vehicle.pos);
            if (p != null) {
                ui.gfx.circle(p.x, p.y, 6, 1.6f, 0.5f, 1f, 0.7f, 1f);
                ui.text("ВЫ", p.x + 10, p.y - 10, 0.62f, Ui.SUCCESS);
            }
        }

        ui.panel(24, h - 96, w - 48, 64);
        ui.text("ЛКМ — вращение · колесо — масштаб · , / . — время · M — вид корабля",
                42, h - 80, 0.62f, Ui.MUTED);
        ui.textRight("ЗЕМЛЯ · ЛУНА · МАРС · ЮПИТЕР · САТУРН", w - 42, h - 80, 0.62f, Ui.MUTED);
        ui.text("Орбиты показаны в масштабе. Траектория — цветная линия. "
                        + "Оранжевая траектория пересекает поверхность.",
                42, h - 56, 0.56f, Ui.MUTED);
    }

    private void labelPoint(Ui ui, Vector3d point, String label, Vector4f color) {
        if (point == null) return;
        Vector3f p = game.renderer.screenSpace(point);
        if (p == null) return;
        ui.gfx.circle(p.x, p.y, 3, 1.2f, color.x, color.y, color.z, 0.9f);
        ui.text(label, p.x + 7, p.y - 7, 0.52f, color);
    }

    private void drawToasts(Ui ui, int w, int h) {
        float y = 96;
        for (Toast t : toasts) {
            float alpha = (float) Math.max(0, Math.min(1, t.life / 1.2));
            String text = t.text;
            float tw = ui.measure(text, 0.64f) + 30;
            float x = w / 2f - tw / 2;
            ui.gfx.rect(x, y, tw, 32, 0.02f, 0.05f, 0.07f, 0.82f * alpha);
            ui.gfx.rect(x, y, 3, 32, t.color.x, t.color.y, t.color.z, alpha);
            ui.gfx.text(ui.font, text, x + 16, y + 6, 0.64f,
                    t.color.x, t.color.y, t.color.z, alpha);
            y += 38;
        }
    }

    private void drawPause(Ui ui, int w, int h) {
        ui.gfx.rect(0, 0, w, h, 0.004f, 0.008f, 0.014f, 0.72f);
        float pw = 440;
        float ph = 430;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 1f);
        ui.textBold("ПАУЗА", x + 32, y + 24, 0.95f, Ui.TEXT);
        ui.text("T+ " + SceneUtil.time(vehicle.missionTime) + " · " + SceneUtil.warpLabel(warpIndex),
                x + 34, y + 80, 0.66f, Ui.MUTED);
        ui.divider(x + 32, y + 108, pw - 64);

        float bw = pw - 64;
        if (ui.button("resume", x + 32, y + 136, bw, 46, "ПРОДОЛЖИТЬ", true)) {
            paused = false;
        }
        if (ui.button("restart", x + 32, y + 194, bw, 42, "НА СТАРТ", true)) {
            game.post(game::startFlight);
        }
        if (ui.button("pause_editor", x + 32, y + 248, bw, 42, "В КОНСТРУКТОР", true)) {
            game.post(game::startEditor);
        }
        if (ui.button("pause_menu", x + 32, y + 302, bw, 42, "ГЛАВНОЕ МЕНЮ", true)) {
            game.post(game::startMenu);
        }
        if (ui.button("pause_exit", x + 32, y + 356, bw, 38, "ВЫХОД", true)) {
            game.post(game.window::requestClose);
        }
    }

    private void drawCrash(Ui ui, int w, int h) {
        ui.gfx.rect(0, 0, w, h, 0.02f, 0.005f, 0.005f, 0.65f);
        float pw = 500;
        float ph = 320;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, Ui.DANGER.x, Ui.DANGER.y, Ui.DANGER.z, 1f);
        ui.textBold("АППАРАТ РАЗРУШЕН", x + 30, y + 24, 0.90f, Ui.DANGER);
        ui.textBlock(vehicle.destroyReason, x + 32, y + 90, pw - 64, 0.72f, 4, Ui.TEXT);
        ui.text("Время миссии: " + SceneUtil.time(vehicle.missionTime), x + 32, y + 150,
                0.64f, Ui.MUTED);
        if (ui.button("crash_restart", x + 32, y + 196, (pw - 76) / 2, 44, "НА СТАРТ", true)) {
            game.post(game::startFlight);
        }
        if (ui.button("crash_editor", x + 32 + (pw - 76) / 2 + 12, y + 196, (pw - 76) / 2, 44,
                "КОНСТРУКТОР", true)) {
            game.post(game::startEditor);
        }
        if (ui.button("crash_menu", x + 32, y + 252, pw - 64, 38, "ГЛАВНОЕ МЕНЮ", true)) {
            game.post(game::startMenu);
        }
    }

    private void drawHelp(Ui ui, int w, int h) {
        ui.gfx.rect(0, 0, w, h, 0.004f, 0.008f, 0.014f, 0.82f);
        float pw = 760;
        float ph = 510;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, Ui.ACCENT.x, Ui.ACCENT.y, Ui.ACCENT.z, 1f);
        ui.textBold("ПОДСКАЗКА", x + 34, y + 22, 0.90f, Ui.TEXT);
        ui.text("W/S — тангаж · A/D — рыскание · Q/E — крен", x + 34, y + 84, 0.72f, Ui.TEXT);
        ui.text("Shift/Ctrl — тяга · Z/X — полная/нулевая · Space — ступень",
                x + 34, y + 116, 0.72f, Ui.TEXT);
        ui.text("T — SAS · P — стабилизация/проград/ретроград", x + 34, y + 148, 0.72f, Ui.TEXT);
        ui.text("M — карта · , / . — время · колесо — камера", x + 34, y + 180, 0.72f, Ui.TEXT);
        ui.divider(x + 34, y + 216, pw - 68);
        ui.textBlock("Как выйти на орбиту: поднимите тягу, держите вертикаль до 2–3 км, "
                + "затем плавно наклоняйте ракету по направлению движения. Следите за апогеем: "
                + "когда он поднимется выше 80 км, выключите двигатель и на апогее снова включите, "
                + "чтобы поднять перицентр над атмосферой (60 км).", x + 34, y + 240, pw - 68,
                0.74f, 6, Ui.MUTED);
        ui.textBlock("Посадка: гасите скорость двигателем или парашютом. Мягкая посадка — "
                        + "вертикальная скорость ниже 16 м/с (23 м/с с опорами). "
                        + "На безатмосферных телах тормозить нужно только двигателем.",
                x + 34, y + 356, pw - 68, 0.74f, 6, Ui.MUTED);
        if (ui.button("helpclose", x + pw - 190, y + ph - 58, 156, 38, "ЗАКРЫТЬ", true)) {
            help = false;
        }
    }

    private void ensureSurface() {
        CelestialBody body = vehicle.landed ? vehicle.landedBody : vehicle.dominant;
        if (body == null || body.star || !body.solid) return;
        if (!vehicle.landed && vehicle.altitude > 12_000) return;
        if (surface == null || surfaceBody != body
                || surfaceSite.distance(vehicle.pos) > 700) {
            if (surface != null) surface.close();
            double size = body.radius < 300_000 ? 6000 : 9000;
            long seed = body.id.hashCode() * 1000003L
                    ^ Double.doubleToLongBits(vehicle.pos.x * 0.01)
                    ^ (Double.doubleToLongBits(vehicle.pos.z * 0.01) << 17);
            surface = new SurfacePatch(body, vehicle.pos, size, 160, seed);
            surfaceBody = body;
            surfaceSite.set(vehicle.pos);
        }
    }

    @Override
    public void dispose() {
        Sound.stopEngine();
        if (surface != null) surface.close();
    }
}
