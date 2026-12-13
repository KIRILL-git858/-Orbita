package orbita.world;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public final class Vehicle {
    public static final double G0 = 9.80665;
    public static final double GROUND_OFFSET = 0.15;
    public static final double PAD_OFFSET = 2.25;

    public final RocketDesign design;
    public final List<Stage> stages;
    public final double[] fuel;
    public final double[] fuelMax;
    public int stageIndex;

    public final Vector3d pos = new Vector3d();
    public final Vector3d vel = new Vector3d();
    public final Quaternionf rot = new Quaternionf();
    public final Vector3f angVel = new Vector3f();

    public double throttle;
    public boolean sas = true;
    public int sasMode = 1;
    public double inputPitch;
    public double inputYaw;
    public double inputRoll;

    public boolean landed;
    public CelestialBody landedBody;
    public final Vector3d landedUp = new Vector3d(0, 1, 0);
    public boolean landedOnPad;
    public boolean destroyed;
    public double destroyedTimer;
    public String destroyReason = "";
    public double crashSpeed;

    public double missionTime;
    public double launchTime = -1;
    public double chute;
    public boolean chuteDeployed;
    public double stageCooldown;

    public CelestialBody dominant;
    public Orbit orbit = null;
    public double altitude;
    public double surfaceSpeed;
    public double verticalSpeed;
    public double apoapsisAltitude;
    public double periapsisAltitude;
    public double orbitalPeriod;
    public double eccentricity;
    public double massNow;
    public double thrustNow;
    public double twrNow;
    public double heat;
    public boolean heating;
    public double fuelFactor = 1.0;
    public double heatFactor = 1.0;
    public double landingFactor = 1.0;
    public boolean infiniteFuel;
    public boolean immortal;

    public final Vector3d eventLanded = new Vector3d();
    public CelestialBody eventLandedBody;
    public boolean eventOrbit;
    public double maxAltitude;

    private final List<Debris> debris = new ArrayList<>();

    public Vehicle(RocketDesign design, Universe universe) {
        this.design = design;
        this.stages = new ArrayList<>(design.stages());
        fuel = new double[stages.size()];
        fuelMax = new double[stages.size()];
        for (int i = 0; i < stages.size(); i++) {
            fuel[i] = stages.get(i).fuel;
            fuelMax[i] = Math.max(1, stages.get(i).fuel);
        }
        resetOnPad(universe);
    }

    public void resetOnPad(Universe universe) {
        CelestialBody terra = universe.terra;
        pos.set(terra.position);
        pos.y += terra.radius + PAD_OFFSET;
        vel.set(terra.velocity);
        rot.identity();
        angVel.zero();
        landed = true;
        landedBody = terra;
        landedUp.set(0, 1, 0);
        landedOnPad = true;
        destroyed = false;
        destroyedTimer = 0;
        missionTime = 0;
        launchTime = -1;
        chute = 0;
        chuteDeployed = false;
        stageIndex = 0;
        throttle = 0;
        heat = 0;
        heating = false;
        sas = true;
        sasMode = 1;
        massNow = totalMass();
        updateState(universe);
    }

    public void placeInOrbit(Universe universe, CelestialBody body, double altitude, double inclination) {
        landed = false;
        landedOnPad = false;
        destroyed = false;
        CelestialBody b = body;
        double r = b.radius + altitude;
        double lat = Math.toRadians(28);
        Vector3f up = new Vector3f((float) Math.cos(lat), (float) Math.sin(lat), 0);
        Vector3f velocityDir = new Vector3f(0, 0, 1);
        Quaternionf inc = new Quaternionf().rotateAxis((float) inclination, 0, 0, 1);
        up.rotate(inc);
        pos.set(b.position).add(new Vector3d(up).mul(r));
        double speed = Math.sqrt(b.mu / r);
        vel.set(b.velocity).add(new Vector3d(velocityDir).mul(speed));
        rot.set(quaternionFromUp(velocityDir, up));
        angVel.zero();
        stageIndex = 0;
        heat = 0;
        heating = false;
        for (int i = 0; i < stages.size(); i++) fuel[i] = stages.get(i).fuel;
        missionTime = 0;
        updateState(universe);
        sas = true;
        sasMode = 2;
    }

    public int stageCount() {
        return stages.size();
    }

    public void placeLanded(Universe universe, CelestialBody body, double latitude, double longitude) {
        double cl = Math.cos(latitude);
        Vector3d up = new Vector3d(cl * Math.cos(longitude), Math.sin(latitude), cl * Math.sin(longitude));
        landed = true;
        landedBody = body;
        landedUp.set(up);
        landedOnPad = false;
        destroyed = false;
        heat = 0;
        heating = false;
        pos.set(body.position).add(new Vector3d(up).mul(body.radius + GROUND_OFFSET));
        vel.set(body.velocity);
        rot.set(quaternionFromUp(new Vector3f((float) up.x, (float) up.y, (float) up.z),
                new Vector3f(0, 0, 1)));
        angVel.zero();
        throttle = 0;
        chute = 0;
        stageIndex = 0;
        for (int i = 0; i < stages.size(); i++) fuel[i] = stages.get(i).fuel;
        updateState(universe);
    }

    public double remainingDeltaV() {
        double upper = 0;
        double dv = 0;
        for (int i = stages.size() - 1; i >= stageIndex; i--) {
            Stage s = stages.get(i);
            double m0 = upper + s.dryMass + fuel[i];
            double m1 = upper + s.dryMass;
            if (s.totalThrust() > 0 && fuel[i] > 0 && m1 > 0) {
                dv += s.effectiveIsp() * G0 * Math.log(m0 / m1);
            }
            upper = m0;
        }
        return dv;
    }

    public Stage stage() {
        return stageIndex < stages.size() ? stages.get(stageIndex) : stages.get(stages.size() - 1);
    }

    public boolean hasRemaining(Part.Kind kind) {
        for (int i = stageIndex; i < stages.size(); i++) {
            for (Part p : stages.get(i).parts) {
                if (p.kind == kind) return true;
            }
        }
        return false;
    }

    public double totalMass() {
        double m = 0;
        for (int i = stageIndex; i < stages.size(); i++) {
            m += stages.get(i).dryMass + fuel[i];
        }
        return m;
    }

    public double remainingHeight() {
        double h = 0;
        for (int i = stageIndex; i < stages.size(); i++) h += stages.get(i).height;
        return h;
    }

    public double totalHeight() {
        double h = 0;
        for (Stage s : stages) h += s.height;
        return h;
    }

    public double transferFuel(double amount) {
        int to = stageIndex;
        int from = stageIndex + 1;
        if (from >= stages.size()) return 0;
        double space = fuelMax[to] - fuel[to];
        double moved = Math.max(0, Math.min(amount, Math.min(space, fuel[from])));
        fuel[to] += moved;
        fuel[from] -= moved;
        return moved;
    }

    public int crew() {
        return hasRemaining(Part.Kind.POD) ? 3 : 0;
    }

    public Vector3f localUp() {
        return new Vector3f(0, 1, 0).rotate(rot);
    }

    public double stageFuelFraction() {
        if (stageIndex >= stages.size()) return 0;
        return fuel[stageIndex] / fuelMax[stageIndex];
    }

    public double currentThrustPotential() {
        if (stageIndex >= stages.size()) return 0;
        Stage s = stages.get(stageIndex);
        if (s.totalThrust() <= 0 || fuel[stageIndex] <= 0) return 0;
        return s.totalThrust() * throttle;
    }

    public void update(double dt, Universe universe) {
        if (dt <= 0) return;
        missionTime += dt;
        if (destroyed) {
            destroyedTimer += dt;
            universe.setTime(universe.time() + dt);
            updateDebris(dt, universe);
            return;
        }
        if (stageCooldown > 0) stageCooldown -= dt;

        if (landed) {
            universe.setTime(universe.time() + dt);
            CelestialBody b = landedBody;
            double offset = landedOnPad ? PAD_OFFSET : GROUND_OFFSET;
            pos.set(b.position).add(new Vector3d(landedUp).mul(b.radius + offset));
            vel.set(b.velocity);
            alignToUp(universe);
            updateState(universe);
            massNow = totalMass();
            double g = b.mu / (b.radius * b.radius);
            if (throttle > 0.001 && currentThrustPotential() > massNow * g * 1.02) {
                landed = false;
                landedOnPad = false;
                launchTime = missionTime;
                chute = 0;
                chuteDeployed = false;
            }
            updateDebris(dt, universe);
            return;
        }

        if (stageCooldown < 0) stageCooldown = 0;

        CelestialBody body = universe.dominantBody(pos);
        Vector3d r = new Vector3d(pos).sub(body.position);
        double dist = r.length();
        if (dist < 1) dist = 1;
        double alt = dist - body.radius;
        Vector3d vRel = new Vector3d(vel).sub(body.velocity);
        double speed = vRel.length();
        double rho = body.densityAt(alt);
        double shield = hasRemaining(Part.Kind.HEATSHIELD) ? 0.35 : 1.0;
        double heatTarget = Math.min(100,
                rho * speed * speed * speed / 1_000_000.0 * shield * heatFactor);
        double heatBlend = 1 - Math.exp(-dt * (heatTarget > heat ? 2.5 : 0.8));
        heat += (heatTarget - heat) * heatBlend;
        heating = heat > 0.6 && alt < body.atmosphereHeight;

        massNow = totalMass();
        double g = body.mu / (dist * dist);
        Vector3d acc = new Vector3d(r).mul(-body.mu / (dist * dist * dist));

        if (rho > 1e-7 && speed > 0.1) {
            double cda = aeroCdA();
            double dragAcc = 0.5 * rho * speed * speed * cda / Math.max(1, massNow);
            acc.fma(-dragAcc / speed, vRel);
        }

        if (hasRemaining(Part.Kind.CHUTE) && alt < 2600 && vRel.dot(new Vector3d(r).normalize()) < -2
                && !chuteDeployed) {
            chuteDeployed = true;
        }
        if (chuteDeployed) {
            double target = alt < 950 ? 1.0 : 0.55;
            if (landed || alt < 0.5) target = 0;
            chute += (target - chute) * (1 - Math.exp(-dt * 1.4));
            if (chute < 0.01) chute = 0;
        }

        double thrust = 0;
        Stage s = stages.get(stageIndex);
        if (s.totalThrust() > 0 && (fuel[stageIndex] > 0 || infiniteFuel) && throttle > 0.001) {
            double isp = s.effectiveIsp();
            double maxThrust = s.totalThrust() * throttle;
            if (infiniteFuel) {
                if (fuel[stageIndex] <= 0) fuel[stageIndex] = fuelMax[stageIndex];
                thrust = maxThrust;
            } else {
                double mdot = maxThrust / (isp * G0);
                double need = mdot * dt;
                double used = Math.min(fuel[stageIndex], need * fuelFactor);
                fuel[stageIndex] -= used;
                if (fuelFactor > 1e-6) {
                    double effective = used / fuelFactor;
                    if (need > 1e-9) thrust = effective / dt * isp * G0;
                }
                if (fuel[stageIndex] <= 0) {
                    fuel[stageIndex] = 0;
                    thrust = 0;
                }
            }
        }
        thrustNow = thrust;
        if (thrust > 0) {
            Vector3f up = localUp();
            acc.fma(thrust / Math.max(1, massNow), new Vector3d(up));
        }

        vRel.fma(dt, acc);
        r.fma(dt, vRel);

        universe.setTime(universe.time() + dt);

        pos.set(body.position).add(r);
        vel.set(body.velocity).add(vRel);

        Vector3d rNew = new Vector3d(pos).sub(body.position);
        Vector3d vNew = new Vector3d(vel).sub(body.velocity);
        double altNew = rNew.length() - body.radius;
        double rhoNew = body.densityAt(altNew);
        updateAttitude(dt, body, vNew, vNew.length(), rhoNew, altNew);
        updateDebris(dt, universe);
        intakeGround(universe);

        updateState(universe);
        massNow = totalMass();
        twrNow = thrustNow / Math.max(1, massNow * (body.mu / (body.radius * body.radius)));
        if (altNew > maxAltitude) maxAltitude = altNew;
        if (!landed && launchTime < 0 && altNew > 10) launchTime = missionTime;
    }

    private void updateAttitude(double dt, CelestialBody body, Vector3d vRel, double speed,
                                double rho, double alt) {
        double pitch = Math.max(-1, Math.min(1, inputPitch));
        double yaw = Math.max(-1, Math.min(1, inputYaw));
        double roll = Math.max(-1, Math.min(1, inputRoll));
        double input = Math.abs(pitch) + Math.abs(yaw) + Math.abs(roll);

        Vector3f tx = new Vector3f(1, 0, 0).rotate(rot);
        Vector3f ty = new Vector3f(0, 1, 0).rotate(rot);
        Vector3f tz = new Vector3f(0, 0, 1).rotate(rot);

        double damping = 1.1;
        if (sas) damping += 3.8;
        if (hasRemaining(Part.Kind.RCS)) damping += 2.4;
        if (rho > 1e-4) damping += Math.min(2.5, rho * 0.25);
        if (chute > 0.01) damping += 3.5;
        if (landed) damping += 6.5;

        if (input > 0.05 && !landed) {
            Vector3f torque = new Vector3f();
            torque.fma((float) pitch, tx);
            torque.fma((float) yaw, ty);
            torque.fma((float) roll, tz);
            torque.mul(2.2f);
            angVel.fma((float) dt, torque);
        } else if (sas && !landed) {
            if (sasMode == 2 || sasMode == 3) {
                if (speed > 1.0) {
                    Vector3f dir = new Vector3f(
                            (float) vRel.x, (float) vRel.y, (float) vRel.z).normalize();
                    if (sasMode == 3) dir.negate();
                    Vector3f ref = new Vector3f(
                            (float) (pos.x - body.position.x),
                            (float) (pos.y - body.position.y),
                            (float) (pos.z - body.position.z)).normalize();
                    Quaternionf target = quaternionFromUp(dir, ref);
                    Quaternionf err = new Quaternionf(target).mul(new Quaternionf(rot).conjugate());
                    if (err.w < 0) err.set(-err.x, -err.y, -err.z, -err.w);
                    double half = Math.acos(Math.max(-1, Math.min(1, err.w)));
                    double angle = half * 2;
                    Vector3f axis = new Vector3f(err.x, err.y, err.z);
                    if (axis.lengthSquared() > 1e-8) {
                        axis.normalize();
                        Vector3f desired = axis.mul((float) Math.min(1.6, angle * 2.2));
                        float k = (float) (1 - Math.exp(-6 * dt));
                        angVel.lerp(desired, k);
                    } else {
                        angVel.mul((float) Math.exp(-6 * dt));
                    }
                } else {
                    angVel.mul((float) Math.exp(-5 * dt));
                }
            } else {
                angVel.mul((float) Math.exp(-5 * dt));
            }
        }

        angVel.mul((float) Math.exp(-damping * dt));
        float len = angVel.length();
        if (len > 2.4f) angVel.mul(2.4f / len);

        Quaternionf omega = new Quaternionf(angVel.x, angVel.y, angVel.z, 0).mul(rot);
        rot.x += omega.x * 0.5f * (float) dt;
        rot.y += omega.y * 0.5f * (float) dt;
        rot.z += omega.z * 0.5f * (float) dt;
        rot.w += omega.w * 0.5f * (float) dt;
        rot.normalize();
    }

    private Quaternionf quaternionFromUp(Vector3f up, Vector3f ref) {
        Vector3f y = new Vector3f(up).normalize();
        Vector3f x = new Vector3f(y).cross(ref);
        if (x.lengthSquared() < 1e-6) {
            ref = Math.abs(y.y) > 0.9 ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
            x.set(y).cross(ref);
        }
        x.normalize();
        Vector3f z = new Vector3f(x).cross(y).normalize();
        Matrix3f basis = new Matrix3f();
        basis.setColumn(0, x);
        basis.setColumn(1, y);
        basis.setColumn(2, z);
        return new Quaternionf().setFromNormalized(basis);
    }

    private void alignToUp(Universe universe) {
        Vector3f up = new Vector3f((float) landedUp.x, (float) landedUp.y, (float) landedUp.z);
        Vector3f ref = new Vector3f(0, 0, 1);
        Quaternionf target = quaternionFromUp(up, ref);
        rot.set(target);
        angVel.zero();
    }

    public double aeroCdA() {
        double cda = 0;
        for (int i = stageIndex; i < stages.size(); i++) {
            cda += stages.get(i).dragArea;
        }
        cda += 300 * chute;
        return cda;
    }

    public void intakeGround(Universe universe) {
        for (CelestialBody b : universe.bodies) {
            double dist = pos.distance(b.position);
            double offset = groundOffset(b);
            if (dist <= b.radius + offset) {
                Vector3d up = new Vector3d(pos).sub(b.position).normalize();
                Vector3d vRel = new Vector3d(vel).sub(b.velocity);
                double vr = vRel.dot(up);
                Vector3d horiz = new Vector3d(vRel).fma(-vr, up);
                double hSpeed = horiz.length();
                if (b.star) {
                    if (immortal) return;
                    crash("Сгорел в атмосфере звезды");
                    return;
                }
                if (!b.solid) {
                    if (immortal) return;
                    crash("Плотные слои " + b.name + ": посадка невозможна");
                    return;
                }
                boolean legs = hasRemaining(Part.Kind.LEGS);
                double vLimit = (legs ? 23 : 16) * landingFactor;
                double hLimit = (legs ? 16 : 11) * landingFactor;
                if (immortal || (vr < 0.25 && -vr <= vLimit && hSpeed <= hLimit)) {
                    landed = true;
                    landedBody = b;
                    landedUp.set(up);
                    landedOnPad = isPad(b);
                    chute = 0;
                    chuteDeployed = false;
                    heat = 0;
                    heating = false;
                    double go = landedOnPad ? PAD_OFFSET : GROUND_OFFSET;
                    pos.set(b.position).add(new Vector3d(up).mul(b.radius + go));
                    vel.set(b.velocity);
                    angVel.zero();
                    alignToUp(universe);
                    eventLandedBody = b;
                    eventLanded.set(pos);
                    throttle = 0;
                } else {
                    crash(String.format("Жёсткая посадка: %s %.0f м/с",
                            b.name, Math.max(-vr, hSpeed)));
                }
                return;
            }
            if (b.star && dist < b.radius * 1.15) {
                crash("Слишком близко к звезде");
                return;
            }
        }
    }

    private boolean isPad(CelestialBody b) {
        if (b.id != "earth") return false;
        Vector3d pad = new Vector3d(b.position).add(0, b.radius, 0);
        double dx = pos.x - pad.x;
        double dz = pos.z - pad.z;
        return dx * dx + dz * dz < 15 * 15 && pos.y > pad.y;
    }

    public double groundOffset(CelestialBody b) {
        if (isPad(b)) return PAD_OFFSET;
        return GROUND_OFFSET;
    }

    public void crash(String reason) {
        if (immortal) return;
        destroyed = true;
        destroyedTimer = 0;
        destroyReason = reason;
        crashSpeed = surfaceSpeed;
        throttle = 0;
    }

    public boolean stageNow() {
        if (stageIndex >= stages.size() - 1 || stageCooldown > 0 || landed || destroyed) return false;
        Stage dropped = stages.get(stageIndex);
        Vector3f up = localUp();
        debris.add(new Debris(dropped, new Vector3d(pos), new Vector3d(vel),
                new Quaternionf(rot), new Vector3f(angVel)));
        if (debris.size() > 6) debris.remove(0);
        pos.add(up.x * dropped.height, up.y * dropped.height, up.z * dropped.height);
        stageIndex++;
        stageCooldown = 0.9;
        chute = 0;
        chuteDeployed = false;
        return true;
    }

    public void updateState(Universe universe) {
        dominant = universe.dominantBody(pos);
        Vector3d r = new Vector3d(pos).sub(dominant.position);
        double dist = r.length();
        altitude = Math.max(0, dist - dominant.radius);
        Vector3d vRel = new Vector3d(vel).sub(dominant.velocity);
        surfaceSpeed = vRel.length();
        Vector3d up = new Vector3d(r).normalize();
        verticalSpeed = vRel.dot(up);
        orbit = Orbit.fromState(dominant, pos, vel);
        apoapsisAltitude = orbit.apoapsis - dominant.radius;
        periapsisAltitude = orbit.periapsis - dominant.radius;
        orbitalPeriod = orbit.period;
        eccentricity = orbit.eccentricity;
        if (!Double.isFinite(apoapsisAltitude)) apoapsisAltitude = Double.POSITIVE_INFINITY;
    }

    public void updateDebris(double dt, Universe universe) {
        for (int i = debris.size() - 1; i >= 0; i--) {
            Debris d = debris.get(i);
            d.life -= dt;
            if (d.life <= 0) {
                debris.remove(i);
                continue;
            }
            CelestialBody body = universe.dominantBody(d.pos);
            Vector3d r = new Vector3d(d.pos).sub(body.position);
            double dist = Math.max(1, r.length());
            Vector3d acc = new Vector3d(r).mul(-body.mu / (dist * dist * dist));
            Vector3d vRel = new Vector3d(d.vel).sub(body.velocity);
            double alt = dist - body.radius;
            double rho = body.densityAt(alt);
            if (rho > 1e-8) {
                double cd = 12;
                double speed = vRel.length();
                if (speed > 0.1) {
                    acc.fma(-0.5 * rho * speed * speed * cd / 1000.0 / speed, vRel);
                }
            }
            d.vel.fma(dt, acc);
            d.pos.fma(dt, d.vel);
            Quaternionf omega = new Quaternionf(d.angVel.x, d.angVel.y, d.angVel.z, 0).mul(d.rot);
            d.rot.x += omega.x * 0.5f * (float) dt;
            d.rot.y += omega.y * 0.5f * (float) dt;
            d.rot.z += omega.z * 0.5f * (float) dt;
            d.rot.w += omega.w * 0.5f * (float) dt;
            d.rot.normalize();
            for (CelestialBody b : universe.bodies) {
                if (d.pos.distance(b.position) < b.radius + 0.2) {
                    d.life = 0;
                    break;
                }
            }
        }
    }

    public List<Debris> debris() {
        return debris;
    }

    public static final class Debris {
        public final Stage stage;
        public final Vector3d pos;
        public final Vector3d vel;
        public final Quaternionf rot;
        public final Vector3f angVel;
        public double life = 90;

        Debris(Stage stage, Vector3d pos, Vector3d vel, Quaternionf rot, Vector3f angVel) {
            this.stage = stage;
            this.pos = pos;
            this.vel = vel;
            this.rot = rot;
            this.angVel = angVel;
            this.angVel.add((float) (Math.random() - 0.5) * 0.4f,
                    (float) (Math.random() - 0.5) * 0.4f,
                    (float) (Math.random() - 0.5) * 0.4f);
        }
    }
}
