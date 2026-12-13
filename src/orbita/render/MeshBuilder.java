package orbita.render;

import java.util.ArrayList;
import java.util.List;

public final class MeshBuilder {
    private final List<Float> vertices = new ArrayList<>();
    private final List<Integer> indices = new ArrayList<>();
    private float r = 1, g = 1, b = 1;

    public MeshBuilder color(float r, float g, float b) {
        this.r = r;
        this.g = g;
        this.b = b;
        return this;
    }

    public int vertex(float x, float y, float z, float nx, float ny, float nz, float u, float v) {
        int index = vertices.size() / Mesh.FLOATS_PER_VERTEX;
        vertices.add(x);
        vertices.add(y);
        vertices.add(z);
        vertices.add(nx);
        vertices.add(ny);
        vertices.add(nz);
        vertices.add(u);
        vertices.add(v);
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        return index;
    }

    private void tri(int a, int b, int c) {
        indices.add(a);
        indices.add(b);
        indices.add(c);
    }

    public void triangle(int a, int b, int c) {
        tri(a, b, c);
    }

    public void addTriangle(float[] a, float[] b, float[] c, float[] n) {
        int ia = vertex(a[0], a[1], a[2], n[0], n[1], n[2], 0, 0);
        int ib = vertex(b[0], b[1], b[2], n[0], n[1], n[2], 1, 0);
        int ic = vertex(c[0], c[1], c[2], n[0], n[1], n[2], 0.5f, 1);
        tri(ia, ib, ic);
    }

    public void addCylinder(float y0, float y1, float rb, float rt, int segments, boolean caps) {
        float h = Math.max(y1 - y0, 0.0001f);
        float slope = (rb - rt) / h;
        float nLen = (float) Math.sqrt(1 + slope * slope);
        float ny = slope / nLen;
        float nr = 1f / nLen;
        int start = vertices.size() / Mesh.FLOATS_PER_VERTEX;
        for (int i = 0; i <= segments; i++) {
            float a = (float) (Math.PI * 2 * i / segments);
            float c = (float) Math.cos(a);
            float s = (float) Math.sin(a);
            float u = (float) i / segments;
            vertex(c * rb, y0, s * rb, c * nr, ny, s * nr, u, 0);
            vertex(c * rt, y1, s * rt, c * nr, ny, s * nr, u, 1);
        }
        for (int i = 0; i < segments; i++) {
            int b0 = start + i * 2;
            int t0 = b0 + 1;
            int b1 = b0 + 2;
            int t1 = b0 + 3;
            tri(b0, t0, t1);
            tri(b0, t1, b1);
        }
        if (caps) {
            if (rb > 0.0001f) {
                int center = vertex(0, y0, 0, 0, -1, 0, 0.5f, 0.5f);
                int first = vertices.size() / Mesh.FLOATS_PER_VERTEX;
                for (int i = 0; i <= segments; i++) {
                    float a = (float) (Math.PI * 2 * i / segments);
                    float c = (float) Math.cos(a);
                    float s = (float) Math.sin(a);
                    vertex(c * rb, y0, s * rb, 0, -1, 0, 0.5f + c * 0.5f, 0.5f + s * 0.5f);
                }
                for (int i = 0; i < segments; i++) {
                    tri(center, first + i, first + i + 1);
                }
            }
            if (rt > 0.0001f) {
                int center = vertex(0, y1, 0, 0, 1, 0, 0.5f, 0.5f);
                int first = vertices.size() / Mesh.FLOATS_PER_VERTEX;
                for (int i = 0; i <= segments; i++) {
                    float a = (float) (Math.PI * 2 * i / segments);
                    float c = (float) Math.cos(a);
                    float s = (float) Math.sin(a);
                    vertex(c * rt, y1, s * rt, 0, 1, 0, 0.5f + c * 0.5f, 0.5f + s * 0.5f);
                }
                for (int i = 0; i < segments; i++) {
                    tri(center, first + i + 1, first + i);
                }
            }
        }
    }

    public void addRing(float inner, int segments) {
        int start = vertices.size() / Mesh.FLOATS_PER_VERTEX;
        for (int i = 0; i <= segments; i++) {
            float a = (float) (Math.PI * 2 * i / segments);
            float c = (float) Math.cos(a);
            float s = (float) Math.sin(a);
            vertex(c * inner, 0, s * inner, 0, 1, 0, 0, 0.5f);
            vertex(c, 0, s, 0, 1, 0, 1, 0.5f);
        }
        for (int i = 0; i < segments; i++) {
            int i0 = start + i * 2;
            int o0 = i0 + 1;
            int i1 = i0 + 2;
            int o1 = i0 + 3;
            tri(i0, o0, o1);
            tri(i0, o1, i1);
        }
    }

    public void addSphere(float cx, float cy, float cz, float radius, int segments, int rings) {
        int start = vertices.size() / Mesh.FLOATS_PER_VERTEX;
        for (int lat = 0; lat <= rings; lat++) {
            float theta = (float) (Math.PI * lat / rings);
            float st = (float) Math.sin(theta);
            float ct = (float) Math.cos(theta);
            for (int lon = 0; lon <= segments; lon++) {
                float phi = (float) (Math.PI * 2 * lon / segments);
                float sp = (float) Math.sin(phi);
                float cp = (float) Math.cos(phi);
                float nx = st * cp;
                float ny = ct;
                float nz = st * sp;
                vertex(cx + nx * radius, cy + ny * radius, cz + nz * radius, nx, ny, nz,
                        (float) lon / segments, (float) lat / rings);
            }
        }
        int row = segments + 1;
        for (int lat = 0; lat < rings; lat++) {
            for (int lon = 0; lon < segments; lon++) {
                int a = start + lat * row + lon;
                int b = a + 1;
                int c = a + row;
                int d = c + 1;
                tri(a, b, c);
                tri(b, d, c);
            }
        }
    }

    public void addBox(float cx, float cy, float cz, float sx, float sy, float sz) {
        addRotatedBox(cx, cy, cz, sx, sy, sz, 0);
    }

    public void addRotatedBox(float cx, float cy, float cz, float sx, float sy, float sz, float angle) {
        float hx = sx / 2, hy = sy / 2, hz = sz / 2;
        float ca = (float) Math.cos(angle);
        float sa = (float) Math.sin(angle);

        float[][] corners = {
                {-hx, -hy, -hz}, {hx, -hy, -hz}, {hx, -hy, hz}, {-hx, -hy, hz},
                {-hx, hy, -hz}, {hx, hy, -hz}, {hx, hy, hz}, {-hx, hy, hz}
        };
        for (float[] p : corners) {
            float x = p[0] * ca - p[2] * sa;
            float z = p[0] * sa + p[2] * ca;
            p[0] = x + cx;
            p[2] = z + cz;
            p[1] += cy;
        }
        float[][] normals = {
                {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
        };
        int[][] faces = {
                {1, 2, 6, 5}, {4, 7, 3, 0}, {4, 5, 6, 7}, {3, 2, 1, 0}, {2, 3, 7, 6}, {0, 1, 5, 4}
        };
        for (int f = 0; f < faces.length; f++) {
            int[] quad = faces[f];
            float[] n = normals[f];
            addQuad(corners[quad[0]], corners[quad[1]], corners[quad[2]], corners[quad[3]], n);
        }
    }

    public void addQuad(float[] a, float[] b, float[] c, float[] d, float[] n) {
        int ia = vertex(a[0], a[1], a[2], n[0], n[1], n[2], 0, 0);
        int ib = vertex(b[0], b[1], b[2], n[0], n[1], n[2], 1, 0);
        int ic = vertex(c[0], c[1], c[2], n[0], n[1], n[2], 1, 1);
        int id = vertex(d[0], d[1], d[2], n[0], n[1], n[2], 0, 1);
        tri(ia, ib, ic);
        tri(ia, ic, id);
    }

    public Mesh build() {
        float[] v = new float[vertices.size()];
        for (int i = 0; i < v.length; i++) v[i] = vertices.get(i);
        int[] idx = new int[indices.size()];
        for (int i = 0; i < idx.length; i++) idx[i] = indices.get(i);
        return new Mesh(v, idx, org.lwjgl.opengl.GL11.GL_TRIANGLES);
    }
}
