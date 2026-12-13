package orbita;

import orbita.world.RocketDesign;
import orbita.world.Universe;
import orbita.world.Vehicle;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

public final class SelfTest {
    private SelfTest() {
    }

    public static void run() {
        System.out.println("=== ОРБИТА: самопроверка ===");
        RocketDesign design = new RocketDesign();
        design.buildDefault();
        String issue = design.validate();
        System.out.println("Конструкция: " + (issue == null ? "OK" : issue));
        RocketDesign.Stats stats = design.stats(9.81);
        System.out.printf("Масса: %.0f кг | высота %.1f м | dv %.0f м/с | TWR %.2f%n",
                stats.totalMass, stats.height, stats.totalDv, stats.launchTwr);
        for (RocketDesign.StageStat s : stats.stages) {
            System.out.printf("  Ступень %d: dv %.0f, топливо %.0f кг, TWR %.2f, время %.0f с%n",
                    s.index + 1, s.dv, s.stage.fuel, s.twr, s.burnTime);
        }

        Universe universe = new Universe();
        universe.setTime(0);
        Vehicle v = new Vehicle(design, universe);
        v.throttle = 1;
        double t = 0;
        double dt = 0.02;
        double maxAlt = 0;
        boolean staged = false;
        double stageTime = -1;
        double orbitTime = -1;
        double startFuel = v.fuel[0];
        while (t < 1800 && !v.destroyed) {
            double alt = v.altitude;
            maxAlt = Math.max(maxAlt, alt);
            Vector3d up = new Vector3d(v.pos).sub(universe.terra.position).normalize();
            Vector3d vRel = new Vector3d(v.vel).sub(universe.terra.velocity);
            Vector3d east = new Vector3d(0, 0, 1);
            east.fma(-east.dot(up), up);
            if (east.lengthSquared() < 0.1) {
                east.set(1, 0, 0);
                east.fma(-east.dot(up), up);
            }
            east.normalize();

            Vector3d target;
            if (alt < 70_000) {
                double pitch = Math.min(1.55, 1.55 * Math.pow(Math.max(0, alt - 500) / 70_000.0, 0.45));
                target = new Vector3d(up).mul(Math.cos(pitch))
                        .add(new Vector3d(east).mul(Math.sin(pitch)));
            } else {
                target = new Vector3d(vRel);
            }
            if (target.lengthSquared() < 1e-9) target.set(up);
            target.normalize();
            Vector3d ref = v.stageIndex == 0 ? east : up;
            v.rot.set(quaternionFromUp(target, ref));
            v.angVel.zero();

            if (v.stageIndex == 0) {
                v.throttle = 1;
            } else {
                boolean needApo = v.apoapsisAltitude < 180_000;
                boolean circular = v.altitude > 120_000 && v.verticalSpeed < 60
                        && v.periapsisAltitude < 130_000;
                v.throttle = (needApo || circular) && v.fuel[v.stageIndex] > 0 ? 1 : 0;
            }

            if (v.fuel[v.stageIndex] <= 0.01 && v.stageIndex < v.stageCount() - 1) {
                if (!staged && v.stageIndex == 0) {
                    staged = true;
                    stageTime = t;
                    System.out.printf("Отделение 1-й ступени: t=%.1f с, высота %.0f м, скорость %.0f м/с%n",
                            t, alt, v.surfaceSpeed);
                }
                v.stageNow();
            }

            v.update(dt, universe);
            t += dt;

            if (orbitTime < 0 && v.periapsisAltitude > 80_000 && v.apoapsisAltitude > 100_000) {
                orbitTime = t;
                break;
            }
            if (v.landed && t > 5) break;
        }

        System.out.printf("Итог: t=%.0f с, высота %.0f км, скорость %.0f м/с, Ap %.0f км, Pe %.0f км, e=%.2f%n",
                t, v.altitude / 1000, v.surfaceSpeed, v.apoapsisAltitude / 1000,
                v.periapsisAltitude / 1000, v.eccentricity);
        System.out.printf("Максимальная высота: %.0f км, первая ступень: %.0f с, топливо 1: %.0f / %.0f%n",
                maxAlt / 1000, stageTime, v.fuel[0], startFuel);
        for (int i = 0; i < v.fuel.length; i++) {
            System.out.printf("  Топливо ступени %d: %.0f / %.0f кг%n", i + 1, v.fuel[i], v.fuelMax[i]);
        }
        if (v.destroyed) {
            System.out.println("ПРОВЕРКА: аппарат разрушен — " + v.destroyReason);
        } else if (orbitTime > 0) {
            System.out.printf("OK: устойчивая орбита достигнута за %.0f с%n", orbitTime);
        } else {
            System.out.println("ПРОВЕРКА: орбита не достигнута");
        }
    }

    private static Quaternionf quaternionFromUp(Vector3d up, Vector3d ref) {
        Vector3f y = new Vector3f((float) up.x, (float) up.y, (float) up.z).normalize();
        Vector3f r = new Vector3f((float) ref.x, (float) ref.y, (float) ref.z).normalize();
        Vector3f x = new Vector3f(y).cross(r);
        if (x.lengthSquared() < 1e-6) {
            r.set(1, 0, 0);
            x.set(y).cross(r);
        }
        x.normalize();
        Vector3f z = new Vector3f(x).cross(y).normalize();
        Matrix3f basis = new Matrix3f();
        basis.setColumn(0, x);
        basis.setColumn(1, y);
        basis.setColumn(2, z);
        return new Quaternionf().setFromNormalized(basis);
    }
}
