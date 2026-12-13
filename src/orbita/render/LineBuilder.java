package orbita.render;

import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.List;

public final class LineBuilder {
    private static final int STRIDE = Mesh.FLOATS_PER_VERTEX;
    private float[] data = new float[STRIDE * 2 * 4096];
    private int vertexCount;

    public void reset() {
        vertexCount = 0;
    }

    private void ensure(int vertices) {
        int need = (vertexCount + vertices) * STRIDE;
        if (need > data.length) {
            float[] n = new float[Math.max(data.length * 2, need)];
            System.arraycopy(data, 0, n, 0, vertexCount * STRIDE);
            data = n;
        }
    }

    private void vertex(Renderer r, Vector3d p, float cr, float cg, float cb) {
        Vector3f rel = r.rel(p);
        int o = vertexCount * STRIDE;
        data[o] = rel.x;
        data[o + 1] = rel.y;
        data[o + 2] = rel.z;
        data[o + 3] = 0;
        data[o + 4] = 0;
        data[o + 5] = 0;
        data[o + 6] = 0;
        data[o + 7] = 0;
        data[o + 8] = cr;
        data[o + 9] = cg;
        data[o + 10] = cb;
        vertexCount++;
    }

    public void segment(Renderer r, Vector3d a, Vector3d b, float cr, float cg, float cb) {
        ensure(2);
        vertex(r, a, cr, cg, cb);
        vertex(r, b, cr, cg, cb);
    }

    public void polyline(Renderer r, List<Vector3d> points, float cr, float cg, float cb) {
        if (points.size() < 2) return;
        for (int i = 0; i < points.size() - 1; i++) {
            segment(r, points.get(i), points.get(i + 1), cr, cg, cb);
        }
    }

    public void draw(Renderer r, float alpha) {
        if (vertexCount < 2) return;
        r.drawLines(data, vertexCount, alpha);
    }

    public int vertexCount() {
        return vertexCount;
    }
}
