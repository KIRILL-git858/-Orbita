package orbita.render;

import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

public final class Camera {
    public final Vector3d position = new Vector3d();
    public final Vector3f forward = new Vector3f(0, 0, -1);
    public final Vector3f up = new Vector3f(0, 1, 0);
    public float fovDeg = 55f;
    public float near = 0.15f;
    public float far = 2.0e12f;

    private final Matrix4f view = new Matrix4f();

    public void lookAt(Vector3d target) {
        Vector3f dir = new Vector3f(
                (float) (target.x - position.x),
                (float) (target.y - position.y),
                (float) (target.z - position.z));
        if (dir.lengthSquared() > 1e-12f) {
            forward.set(dir).normalize();
        }
        view.identity().lookAt(0, 0, 0, forward.x, forward.y, forward.z, up.x, up.y, up.z);
    }

    public void lookAlong(Vector3f dir, Vector3f upVec) {
        forward.set(dir).normalize();
        up.set(upVec).normalize();
        view.identity().lookAt(0, 0, 0, forward.x, forward.y, forward.z, up.x, up.y, up.z);
    }

    public Matrix4f viewMatrix() {
        return view;
    }

    public Matrix4f projection(int width, int height) {
        float aspect = (float) width / Math.max(1, height);
        return new Matrix4f().perspective((float) Math.toRadians(fovDeg), aspect, near, far);
    }

    public Vector3f right() {
        return new Vector3f(forward).cross(up).normalize();
    }

    public Vector3f trueUp() {
        return new Vector3f(right()).cross(forward).normalize();
    }
}
