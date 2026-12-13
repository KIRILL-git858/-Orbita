package orbita.render;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.nio.FloatBuffer;
import java.util.Random;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public final class Renderer {
    private static final float[] IDENTITY = new float[]{
            1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1
    };

    private final Shader scene;
    private final Shader atmo;
    private final Shader point;
    private final Shader star;
    private final Shader sky;
    private final Texture white;
    private final Texture glow;
    private final Mesh skyTri;
    private final Mesh sphere;
    private final Mesh ring;
    private final Mesh quad;
    private final Mesh lineMesh;

    private final int starVao;
    private final int starVbo;
    private final int starCount;

    private final int particleVao;
    private final int particleVbo;

    private final Matrix4f projection = new Matrix4f();
    private final Matrix4f view = new Matrix4f();
    private final Vector3d camPos = new Vector3d();
    private final Vector3f sunRel = new Vector3f();
    private Camera camera;
    private int width;
    private int height;
    private float pointScale;

    private float[] particleScratch = new float[8 * 4096];
    private float[] lineScratch = new float[Mesh.FLOATS_PER_VERTEX * 2 * 8192];

    public Renderer() {
        scene = new Shader("scene", Shaders.SCENE_VERT, Shaders.SCENE_FRAG);
        atmo = new Shader("atmo", Shaders.ATMO_VERT, Shaders.ATMO_FRAG);
        point = new Shader("point", Shaders.POINT_VERT, Shaders.POINT_FRAG);
        star = new Shader("star", Shaders.STAR_VERT, Shaders.STAR_FRAG);
        sky = new Shader("sky", Shaders.SKY_VERT, Shaders.SKY_FRAG);
        white = Texture.white();

        MeshBuilder skyB = new MeshBuilder();
        skyB.vertex(-1, -1, 0, 0, 0, 1, 0, 0);
        skyB.vertex(3, -1, 0, 0, 0, 1, 0, 0);
        skyB.vertex(-1, 3, 0, 0, 0, 1, 0, 0);
        skyTri = skyB.build();

        MeshBuilder sb = new MeshBuilder();
        sb.addSphere(0, 0, 0, 1f, 192, 96);
        sphere = sb.build();

        MeshBuilder rb = new MeshBuilder();
        rb.addRing(0.5517f, 192);
        ring = rb.build();

        MeshBuilder qb = new MeshBuilder();
        qb.addQuad(new float[]{-1, -1, 0}, new float[]{1, -1, 0}, new float[]{1, 1, 0}, new float[]{-1, 1, 0},
                new float[]{0, 0, 1});
        quad = qb.build();

        glow = createGlowTexture();

        starCount = 2400;
        float[] stars = new float[starCount * 6];
        Random rnd = new Random(97531);
        for (int i = 0; i < starCount; i++) {
            double u = rnd.nextDouble() * 2 - 1;
            double phi = rnd.nextDouble() * Math.PI * 2;
            double s = Math.sqrt(1 - u * u);
            float x = (float) (s * Math.cos(phi) * 1.0e6);
            float y = (float) (u * 1.0e6);
            float z = (float) (s * Math.sin(phi) * 1.0e6);
            float b = 0.45f + rnd.nextFloat() * 0.55f;
            float warm = rnd.nextFloat();
            stars[i * 6] = x;
            stars[i * 6 + 1] = y;
            stars[i * 6 + 2] = z;
            stars[i * 6 + 3] = b;
            stars[i * 6 + 4] = b * (0.88f + warm * 0.12f);
            stars[i * 6 + 5] = b * (0.82f + (1 - warm) * 0.18f);
        }
        starVao = glGenVertexArrays();
        starVbo = glGenBuffers();
        glBindVertexArray(starVao);
        glBindBuffer(GL_ARRAY_BUFFER, starVbo);
        uploadArray(stars, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 6 * 4, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 3, GL_FLOAT, false, 6 * 4, 3 * 4L);
        glEnableVertexAttribArray(1);
        glBindVertexArray(0);

        particleVao = glGenVertexArrays();
        particleVbo = glGenBuffers();
        glBindVertexArray(particleVao);
        glBindBuffer(GL_ARRAY_BUFFER, particleVbo);
        glBufferData(GL_ARRAY_BUFFER, (long) 8 * 4 * 4096, GL_DYNAMIC_DRAW);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 8 * 4, 0);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(1, 4, GL_FLOAT, false, 8 * 4, 3 * 4L);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(2, 1, GL_FLOAT, false, 8 * 4, 7 * 4L);
        glEnableVertexAttribArray(2);
        glBindVertexArray(0);

        float[] dummy = new float[Mesh.FLOATS_PER_VERTEX * 2];
        lineMesh = new Mesh(dummy, null, GL_LINES, true);
    }

    private void uploadArray(float[] data, int usage) {
        FloatBuffer fb = MemoryUtil.memAllocFloat(data.length);
        fb.put(data).flip();
        glBufferData(GL_ARRAY_BUFFER, fb, usage);
        MemoryUtil.memFree(fb);
    }

    private static Texture createGlowTexture() {
        int size = 128;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        float[] fractions = {0f, 0.18f, 0.45f, 1f};
        Color[] colors = {
                new Color(255, 255, 240, 255),
                new Color(255, 235, 180, 210),
                new Color(255, 170, 80, 70),
                new Color(255, 120, 40, 0)
        };
        RadialGradientPaint paint = new RadialGradientPaint(size / 2f, size / 2f, size / 2f, fractions, colors);
        g.setPaint(paint);
        g.fillRect(0, 0, size, size);
        g.dispose();
        return Texture.fromImage(img, false);
    }

    public void beginFrame(Camera camera, int width, int height, Vector3d sunAbsolute) {
        this.camera = camera;
        this.width = width;
        this.height = height;
        glViewport(0, 0, width, height);
        projection.set(camera.projection(width, height));
        view.set(camera.viewMatrix());
        camPos.set(camera.position);
        sunRel.set(
                (float) (sunAbsolute.x - camPos.x),
                (float) (sunAbsolute.y - camPos.y),
                (float) (sunAbsolute.z - camPos.z));
        pointScale = (float) (height / (2.0 * Math.tan(Math.toRadians(camera.fovDeg) * 0.5)));

        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);
        glDepthMask(true);
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        glDisable(GL_BLEND);

        scene.use();
        scene.set("uProj", projection);
        scene.set("uView", view);
        scene.set("uNear", camera.near);
        scene.set("uFar", camera.far);
        scene.set("uSunPos", sunRel);
        scene.set("uAmbient", 1.0f);

        atmo.use();
        atmo.set("uProj", projection);
        atmo.set("uView", view);
        atmo.set("uNear", camera.near);
        atmo.set("uFar", camera.far);

        point.use();
        point.set("uProj", projection);
        point.set("uView", view);
        point.set("uNear", camera.near);
        point.set("uFar", camera.far);
        point.set("uScale", pointScale);
        point.set("uFixedSize", 0);
        point.set("uSoft", 1);
    }

    public void clear(float r, float g, float b) {
        glClearColor(r, g, b, 1f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    public void drawSky(float r, float g, float b, float atmosphere) {
        sky.use();
        sky.set("uHorizon", r, g, b);
        sky.set("uTop", r * 0.42f, g * 0.48f, b * 0.62f);
        sky.set("uAtmo", atmosphere);
        glDisable(GL_DEPTH_TEST);
        glDepthMask(false);
        glDisable(GL_CULL_FACE);
        skyTri.draw();
        glEnable(GL_CULL_FACE);
        glDepthMask(true);
        glEnable(GL_DEPTH_TEST);
    }

    public void drawStars(float alpha) {
        if (alpha <= 0.01f) return;
        star.use();
        star.set("uProj", projection);
        star.set("uView", view);
        star.set("uSize", 2.2f);
        star.set("uAlpha", alpha);
        glDisable(GL_DEPTH_TEST);
        glDepthMask(false);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glBindVertexArray(starVao);
        glDrawArrays(GL_POINTS, 0, starCount);
        glBindVertexArray(0);
        glDisable(GL_BLEND);
        glDepthMask(true);
        glEnable(GL_DEPTH_TEST);
    }

    public void drawMesh(Mesh mesh, Matrix4f model, Vector3f color, Texture texture, boolean lit) {
        scene.use();
        scene.set("uProj", projection);
        scene.set("uView", view);
        scene.set("uModel", model);
        scene.set("uColor", color.x, color.y, color.z, 1f);
        scene.set("uUseTex", texture != null ? 1 : 0);
        scene.set("uUnlit", lit ? 0 : 1);
        scene.set("uTexAlpha", 0);
        (texture != null ? texture : white).bind(GL_TEXTURE0);
        scene.set("uTex", 0);
        mesh.draw();
    }

    public void drawMeshTransparent(Mesh mesh, Matrix4f model, Vector4f color, Texture texture,
                                    boolean lit, boolean additive) {
        scene.use();
        scene.set("uProj", projection);
        scene.set("uView", view);
        scene.set("uModel", model);
        scene.set("uColor", color.x, color.y, color.z, color.w);
        scene.set("uUseTex", texture != null ? 1 : 0);
        scene.set("uUnlit", lit ? 0 : 1);
        scene.set("uTexAlpha", texture != null ? 1 : 0);
        (texture != null ? texture : white).bind(GL_TEXTURE0);
        scene.set("uTex", 0);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, additive ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        mesh.draw();
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    public void drawSphere(Texture texture, Vector3d center, double radius, float spin,
                           boolean lit, Vector3f tint) {
        Matrix4f model = new Matrix4f()
                .translation(rel(center))
                .rotateY(spin)
                .scale((float) radius);
        drawMesh(sphere, model, tint, texture, lit);
    }

    public void drawClouds(Texture texture, Vector3d center, double radius, float spin, float alpha) {
        if (texture == null) return;
        Matrix4f model = new Matrix4f()
                .translation(rel(center))
                .rotateY(spin)
                .scale((float) radius);
        drawMeshTransparent(sphere, model, new Vector4f(1f, 1f, 1f, alpha), texture, true, false);
    }

    public void drawRing(Texture texture, Vector3d center, double outerRadius, float tilt,
                         float spin, float alpha) {
        if (texture == null) return;
        Matrix4f model = new Matrix4f()
                .translation(rel(center))
                .rotateZ(tilt)
                .rotateY(spin)
                .scale((float) outerRadius);
        glDisable(GL_CULL_FACE);
        drawMeshTransparent(ring, model, new Vector4f(1f, 1f, 1f, alpha), texture, false, false);
        glEnable(GL_CULL_FACE);
    }

    public void drawAtmosphere(Vector3d center, double radius, Vector3f color, float strength) {
        Matrix4f model = new Matrix4f()
                .translation(rel(center))
                .scale((float) (radius * 1.018));
        atmo.use();
        atmo.set("uProj", projection);
        atmo.set("uView", view);
        atmo.set("uModel", model);
        atmo.set("uColor", color);
        atmo.set("uStrength", strength);
        atmo.set("uNear", camera.near);
        atmo.set("uFar", camera.far);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glDepthMask(false);
        sphere.draw();
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    public void drawGlow(Vector3d center, double size, Vector4f color) {
        Vector3f rel = rel(center);
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 0, 1),
                new Vector3f(camera.forward).negate());
        Matrix4f model = new Matrix4f()
                .translation(rel)
                .rotate(q)
                .scale((float) size);
        drawMeshTransparent(quad, model, color, glow, false, true);
    }

    public void drawSunGlow(Vector3d center, double radius, float intensity) {
        Vector3f rel = rel(center);
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 0, 1),
                new Vector3f(camera.forward).negate());
        Matrix4f model = new Matrix4f()
                .translation(rel)
                .rotate(q)
                .scale((float) (radius * 3.2));
        drawMeshTransparent(quad, model, new Vector4f(1f, 0.86f, 0.55f, intensity), glow, false, true);
    }

    public void drawParticles(float[] data, int count, boolean additive) {
        if (count <= 0) return;
        int floats = count * 8;
        if (particleScratch.length < floats) particleScratch = new float[floats];
        for (int i = 0; i < count; i++) {
            int o = i * 8;
            particleScratch[o] = (float) (data[o] - camPos.x);
            particleScratch[o + 1] = (float) (data[o + 1] - camPos.y);
            particleScratch[o + 2] = (float) (data[o + 2] - camPos.z);
            particleScratch[o + 3] = data[o + 3];
            particleScratch[o + 4] = data[o + 4];
            particleScratch[o + 5] = data[o + 5];
            particleScratch[o + 6] = data[o + 6];
            particleScratch[o + 7] = data[o + 7];
        }
        point.use();
        point.set("uProj", projection);
        point.set("uView", view);
        point.set("uScale", pointScale);
        point.set("uFixedSize", 0);
        point.set("uSoft", 1);
        glBindVertexArray(particleVao);
        glBindBuffer(GL_ARRAY_BUFFER, particleVbo);
        FloatBuffer fb = MemoryUtil.memAllocFloat(floats);
        fb.put(particleScratch, 0, floats).flip();
        glBufferData(GL_ARRAY_BUFFER, fb, GL_DYNAMIC_DRAW);
        MemoryUtil.memFree(fb);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, additive ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        glDrawArrays(GL_POINTS, 0, count);
        glDepthMask(true);
        glDisable(GL_BLEND);
        glBindVertexArray(0);
    }

    public void drawLines(float[] data, int vertexCount, float alpha) {
        if (vertexCount < 2) return;
        if (lineScratch.length < vertexCount * Mesh.FLOATS_PER_VERTEX) {
            lineScratch = new float[vertexCount * Mesh.FLOATS_PER_VERTEX];
        }
        lineMesh.update(data, vertexCount);
        scene.use();
        scene.set("uProj", projection);
        scene.set("uView", view);
        scene.set("uModel", new Matrix4f());
        scene.set("uColor", 1f, 1f, 1f, alpha);
        scene.set("uUseTex", 0);
        scene.set("uUnlit", 1);
        scene.set("uTexAlpha", 0);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);
        lineMesh.draw();
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    public void drawLineSegments(java.util.List<Vector3f> points, float r, float g, float b, float alpha) {
        int count = points.size();
        if (count < 2) return;
        int need = count * Mesh.FLOATS_PER_VERTEX;
        if (lineScratch.length < need) lineScratch = new float[need];
        for (int i = 0; i < count; i++) {
            Vector3f p = points.get(i);
            int o = i * Mesh.FLOATS_PER_VERTEX;
            lineScratch[o] = p.x;
            lineScratch[o + 1] = p.y;
            lineScratch[o + 2] = p.z;
            lineScratch[o + 3] = 0;
            lineScratch[o + 4] = 0;
            lineScratch[o + 5] = 0;
            lineScratch[o + 6] = 0;
            lineScratch[o + 7] = 0;
            lineScratch[o + 8] = r;
            lineScratch[o + 9] = g;
            lineScratch[o + 10] = b;
        }
        drawLines(lineScratch, count, alpha);
    }

    public float[] project(Vector3d world) {
        Vector3f p = screenSpace(world);
        if (p == null) return null;
        return new float[]{p.x, p.y, p.z};
    }

    public Vector3f screenSpace(Vector3d world) {
        Vector4f v = new Vector4f(
                (float) (world.x - camPos.x),
                (float) (world.y - camPos.y),
                (float) (world.z - camPos.z), 1f);
        view.transform(v);
        projection.transform(v);
        if (v.w <= 0.001f) return null;
        float x = v.x / v.w;
        float y = v.y / v.w;
        float z = v.z / v.w;
        if (z < -1f || z > 1f) return null;
        return new Vector3f((x * 0.5f + 0.5f) * width, (1f - (y * 0.5f + 0.5f)) * height, z);
    }

    public Vector3f rel(Vector3d world) {
        return new Vector3f(
                (float) (world.x - camPos.x),
                (float) (world.y - camPos.y),
                (float) (world.z - camPos.z));
    }

    public Vector3f rel(double x, double y, double z) {
        return new Vector3f(
                (float) (x - camPos.x),
                (float) (y - camPos.y),
                (float) (z - camPos.z));
    }

    public Camera camera() {
        return camera;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public Texture white() {
        return white;
    }

    public void dispose() {
        scene.dispose();
        atmo.dispose();
        point.dispose();
        star.dispose();
        sky.dispose();
        white.dispose();
        glow.dispose();
        skyTri.close();
        sphere.close();
        ring.close();
        quad.close();
        lineMesh.close();
        glDeleteBuffers(starVbo);
        glDeleteVertexArrays(starVao);
        glDeleteBuffers(particleVbo);
        glDeleteVertexArrays(particleVao);
    }
}
