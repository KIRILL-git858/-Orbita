package orbita.scene;

import orbita.Game;
import orbita.core.Input;
import orbita.render.Ui;
import orbita.world.CelestialBody;
import org.joml.Vector4f;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Отдельная консоль разработчика. Открывается по F12, пароль 1243.
 * Внутри — телепорт, автопилот и переключатели неуязвимости/топлива.
 */
public final class DevConsole {
    private static final String PASSWORD = "1243";
    private final StringBuilder code = new StringBuilder();
    private boolean open;
    private boolean unlocked;
    private String message = "";

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
    }

    public void unlock() {
        unlocked = true;
        message = "ДОСТУП РАЗРЕШЁН";
    }

    public void toggle() {
        open = !open;
        if (!open) {
            code.setLength(0);
            message = "";
        }
    }

    public void update(Input in, Game game) {
        if (!open || unlocked) return;
        for (int key = GLFW_KEY_0; key <= GLFW_KEY_9; key++) {
            if (in.isKeyPressed(key)) code.append((char) ('0' + (key - GLFW_KEY_0)));
        }
        for (int key = GLFW_KEY_KP_0; key <= GLFW_KEY_KP_9; key++) {
            if (in.isKeyPressed(key)) code.append((char) ('0' + (key - GLFW_KEY_KP_0)));
        }
        if (in.isKeyPressed(GLFW_KEY_BACKSPACE) && code.length() > 0) {
            code.setLength(code.length() - 1);
        }
        if (code.length() >= 4) {
            if (code.toString().equals(PASSWORD)) {
                unlocked = true;
                message = "ДОСТУП РАЗРЕШЁН";
            } else {
                message = "НЕВЕРНЫЙ ПАРОЛЬ";
            }
            code.setLength(0);
        }
    }

    public void draw(Ui ui, Game game, int w, int h) {
        ui.begin(w, h);
        ui.gfx.rect(0, 0, w, h, 0.002f, 0.006f, 0.012f, 0.90f);
        float pw = 700;
        float ph = 470;
        float x = (w - pw) / 2;
        float y = (h - ph) / 2;
        ui.panelLight(x, y, pw, ph);
        ui.gfx.rect(x, y, 4, ph, 0.92f, 0.25f, 0.16f, 1f);
        ui.textBold("КОНСОЛЬ РАЗРАБОТЧИКА", x + 34, y + 24, 0.88f, Ui.TEXT);

        if (!unlocked) {
            ui.text("ВВЕДИТЕ ПАРОЛЬ", x + 34, y + 104, 0.68f, Ui.ACCENT);
            for (int i = 0; i < 4; i++) {
                boolean filled = i < code.length();
                ui.gfx.rect(x + 34 + i * 56, y + 136, 44, 52, 0.04f, 0.08f, 0.10f, 1f);
                ui.textCentered(filled ? String.valueOf(code.charAt(i)) : "·",
                        x + 56 + i * 56, y + 148, ui.font, 0.9f,
                        filled ? Ui.TEXT : Ui.MUTED);
            }
            ui.text("цифры 0–9 · Backspace · F12 — закрыть", x + 34, y + 214, 0.60f, Ui.MUTED);
            if (!message.isEmpty()) {
                ui.text(message, x + 34, y + 250, 0.72f,
                        message.startsWith("ДОСТУП") ? Ui.SUCCESS : Ui.DANGER);
            }
            if (ui.button("devclose", x + pw - 170, y + ph - 58, 136, 38, "ЗАКРЫТЬ", true)) {
                open = false;
            }
            ui.end();
            return;
        }

        FlightScene flight = game.scene() instanceof FlightScene f ? f : null;
        ui.text("ГЛАВНЫЕ ЧИТЫ", x + 34, y + 84, 0.64f, Ui.ACCENT);
        if (ui.button("dev_earth", x + 34, y + 108, 190, 38, "ОРБИТА ЗЕМЛИ", flight != null)) {
            flight.teleportTo(game.universe.terra, 180_000, false);
        }
        if (ui.button("dev_moon", x + 240, y + 108, 190, 38, "ОРБИТА ЛУНЫ", flight != null)) {
            flight.teleportTo(game.universe.luna, 50_000, false);
        }
        if (ui.button("dev_mars", x + 34, y + 156, 190, 38, "ОРБИТА МАРСА", flight != null)) {
            flight.teleportTo(game.universe.ares, 180_000, false);
        }
        if (ui.button("dev_moonland", x + 240, y + 156, 190, 38, "ЛУНА · ПОВЕРХНОСТЬ", flight != null)) {
            flight.teleportTo(game.universe.luna, 0, true);
        }
        if (flight == null) {
            ui.text("Телепорт доступен только в полёте", x + 34, y + 206, 0.58f, Ui.MUTED);
        }

        ui.divider(x + 34, y + 234, pw - 68);
        if (ui.button("dev_auto", x + 34, y + 252, 300, 40,
                flight != null && flight.autopilot() ? "АВТОПИЛОТ: ВКЛ" : "АВТОПИЛОТ: ВЫКЛ",
                flight != null)) {
            flight.toggleAutopilot();
        }
        if (ui.button("dev_fuel", x + 34, y + 304, 300, 40,
                flight != null && flight.vehicle.infiniteFuel ? "ТОПЛИВО: БЕЗ ЛИМИТА" : "ТОПЛИВО: ОБЫЧНОЕ",
                flight != null)) {
            flight.vehicle.infiniteFuel = !flight.vehicle.infiniteFuel;
        }
        if (ui.button("dev_god", x + 34, y + 356, 300, 40,
                flight != null && flight.vehicle.immortal ? "БЕССМЕРТИЕ: ВКЛ" : "БЕССМЕРТИЕ: ВЫКЛ",
                flight != null)) {
            flight.vehicle.immortal = !flight.vehicle.immortal;
        }

        ui.textBlock("F12 — закрыть консоль. Читы действуют только в текущем полёте.",
                x + 360, y + 260, 306, 0.64f, 3, Ui.MUTED);
        ui.text("ПАРОЛЬ ПРИНЯТ", x + 360, y + 90, 0.64f, Ui.SUCCESS);
        ui.text("v1.0-dev", x + pw - 100, y + ph - 24, 0.52f, Ui.MUTED);
        if (ui.button("devclose2", x + pw - 170, y + ph - 58, 136, 38, "ЗАКРЫТЬ", true)) {
            open = false;
        }
        ui.end();
    }
}
