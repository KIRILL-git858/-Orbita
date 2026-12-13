package orbita.world;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * Управляемый член экипажа на поверхности. Держится сферы планеты,
 * ходит по касательной и разворачивается по направлению движения.
 */
public final class Astronaut {
    public final Vector3d pos = new Vector3d();
    public final Vector3d up = new Vector3d(0, 1, 0);
    public final Quaternionf rot = new Quaternionf();
    public CelestialBody body;
    public double speed;
    public double walkPhase;

    private final Vector3d face = new Vector3d(0, 0, 1);

    public void spawn(Vehicle vehicle) {
        body = vehicle.landedBody;
        up.set(vehicle.pos).sub(body.position).normalize();
        pos.set(body.position).fma(body.radius + 0.15, up);
        speed = 0;
        Vector3d tangent = new Vector3d(0, 0, 1).fma(-up.z, up);
        if (tangent.lengthSquared() < 1e-6) tangent.set(1, 0, 0);
        face.set(tangent.normalize());
        updateRotation();
    }

    public void followBody() {
        if (body == null) return;
        Vector3d radial = new Vector3d(pos).sub(body.position);
        if (radial.lengthSquared() < 1e-9) radial.set(up);
        up.set(radial).normalize();
        pos.set(body.position).fma(body.radius + 0.15, up);
        updateRotation();
    }

    public void move(Vector3d cameraForward, double forward, double strafe, double dt) {
        if (body == null) return;
        Vector3d radial = new Vector3d(pos).sub(body.position);
        if (radial.lengthSquared() < 1e-9) radial.set(up);
        up.set(radial).normalize();
        pos.set(body.position).fma(body.radius + 0.15, up);
        Vector3d fwd = new Vector3d(cameraForward).fma(-cameraForward.dot(up), up);
        if (fwd.lengthSquared() < 1e-8) {
            fwd.set(face);
        } else {
            fwd.normalize();
        }
        Vector3d right = new Vector3d(fwd).cross(up).normalize();
        Vector3d direction = new Vector3d(fwd).mul(forward).fma(strafe, right);
        double len = direction.length();
        if (len > 1e-5) {
            direction.div(len);
            face.set(direction);
        }
        speed = len > 1e-5 ? 4.5 : 0;
        walkPhase += dt * (len > 1e-5 ? 9.0 : 2.2);
        if (len > 1e-5) {
            pos.fma(speed * dt, direction);
            up.set(pos).sub(body.position).normalize();
            pos.set(body.position).fma(body.radius + 0.15, up);
        }
        updateRotation();
    }

    private void updateRotation() {
        Vector3f y = new Vector3f((float) up.x, (float) up.y, (float) up.z).normalize();
        Vector3f z = new Vector3f((float) face.x, (float) face.y, (float) face.z);
        z.fma(-z.dot(y), y);
        if (z.lengthSquared() < 1e-6) z.set(0, 0, 1);
        z.normalize();
        Vector3f x = new Vector3f(y).cross(z).normalize();
        z.set(x).cross(y).normalize();
        Matrix3f basis = new Matrix3f();
        basis.setColumn(0, x);
        basis.setColumn(1, y);
        basis.setColumn(2, z);
        rot.setFromNormalized(basis);
    }
}
