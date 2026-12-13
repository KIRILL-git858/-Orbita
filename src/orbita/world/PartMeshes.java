package orbita.world;

import orbita.render.Mesh;
import orbita.render.MeshBuilder;

import java.util.HashMap;
import java.util.Map;

public final class PartMeshes implements AutoCloseable {
    private final Map<String, Mesh> meshes = new HashMap<>();
    public final Mesh flame;
    public final Mesh canopy;
    public final Mesh astronaut;
    public final Mesh station;
    public final Mesh pad;
    public final Mesh scenery;

    public PartMeshes() {
        meshes.put("pod", buildPod());
        meshes.put("chute", buildChute());
        meshes.put("heatshield", buildHeatShield());
        meshes.put("tank_s", buildTank(1.8f, 1));
        meshes.put("tank_m", buildTank(3.6f, 2));
        meshes.put("tank_l", buildTank(6.0f, 3));
        meshes.put("engine_s", buildEngineS());
        meshes.put("engine_m", buildEngineM());
        meshes.put("engine_l", buildEngineL());
        meshes.put("ion", buildIon());
        meshes.put("battery", buildBattery());
        meshes.put("solar", buildSolar());
        meshes.put("antenna", buildAntenna());
        meshes.put("ai", buildAi());
        meshes.put("rcs", buildRcs());
        meshes.put("dock", buildDock());
        meshes.put("booster", buildBooster());
        meshes.put("fairing", buildFairing());
        meshes.put("decoupler", buildDecoupler());
        meshes.put("fins", buildFins());
        meshes.put("legs", buildLegs());
        flame = buildFlame();
        canopy = buildCanopy();
        astronaut = buildAstronaut();
        station = buildStation();
        pad = buildPad();
        scenery = buildScenery();
    }

    public Mesh mesh(Part part) {
        return meshes.get(part.id);
    }

    private Mesh buildPod() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.22f, 0.23f, 0.25f);
        b.addCylinder(0f, 0.14f, 0.72f, 0.70f, 32, true);
        b.color(0.88f, 0.89f, 0.90f);
        b.addCylinder(0.14f, 1.18f, 0.70f, 0.70f, 32, false);
        b.color(0.10f, 0.14f, 0.20f);
        b.addCylinder(0.76f, 0.98f, 0.705f, 0.705f, 32, false);
        b.color(0.13f, 0.18f, 0.25f);
        b.addBox(0f, 0.87f, 0.63f, 0.30f, 0.26f, 0.10f);
        b.color(0.08f, 0.12f, 0.18f);
        b.addBox(-0.63f, 0.87f, 0f, 0.06f, 0.22f, 0.28f);
        b.addBox(0.63f, 0.87f, 0f, 0.06f, 0.22f, 0.28f);
        b.color(0.62f, 0.66f, 0.70f);
        b.addBox(0f, 1.10f, 0f, 0.05f, 0.05f, 0.62f);
        b.addBox(0f, 1.10f, 0f, 0.62f, 0.05f, 0.05f);
        b.color(0.90f, 0.91f, 0.92f);
        b.addCylinder(1.18f, 1.72f, 0.70f, 0.16f, 32, false);
        b.color(0.35f, 0.36f, 0.39f);
        b.addCylinder(1.72f, 1.80f, 0.17f, 0.17f, 16, true);
        return b.build();
    }

    private Mesh buildChute() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.35f, 0.36f, 0.38f);
        b.addCylinder(0f, 0.18f, 0.26f, 0.24f, 20, true);
        b.color(0.95f, 0.74f, 0.28f);
        b.addCylinder(0.18f, 0.48f, 0.22f, 0.22f, 20, false);
        b.color(0.92f, 0.90f, 0.84f);
        b.addCylinder(0.48f, 0.60f, 0.22f, 0.12f, 20, true);
        return b.build();
    }

    private Mesh buildHeatShield() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.30f, 0.22f, 0.16f);
        b.addCylinder(0f, 0.08f, 0.80f, 0.72f, 32, true);
        b.color(0.56f, 0.40f, 0.25f);
        b.addCylinder(0.08f, 0.16f, 0.72f, 0.66f, 32, false);
        b.color(0.24f, 0.20f, 0.17f);
        b.addCylinder(0.16f, 0.22f, 0.66f, 0.62f, 32, true);
        return b.build();
    }

    private Mesh buildTank(float h, int bands) {
        MeshBuilder b = new MeshBuilder();
        b.color(0.79f, 0.78f, 0.73f);
        b.addCylinder(0.04f, h - 0.04f, 0.625f, 0.625f, 32, false);
        b.color(0.80f, 0.80f, 0.82f);
        b.addCylinder(0f, 0.05f, 0.635f, 0.635f, 32, true);
        b.addCylinder(h - 0.05f, h, 0.635f, 0.635f, 32, true);
        for (int i = 0; i < bands; i++) {
            float y = 0.18f + i * (h - 0.55f) / Math.max(1, bands - 1);
            b.color(0.88f, 0.52f, 0.20f);
            b.addCylinder(y, y + 0.10f, 0.637f, 0.637f, 32, false);
        }
        b.color(0.45f, 0.46f, 0.48f);
        b.addCylinder(h * 0.5f - 0.03f, h * 0.5f + 0.03f, 0.63f, 0.63f, 32, false);
        return b.build();
    }

    private Mesh buildEngineS() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.24f, 0.25f, 0.27f);
        b.addCylinder(0f, 0.52f, 0.58f, 0.28f, 28, false);
        b.color(0.35f, 0.30f, 0.24f);
        b.addCylinder(0.52f, 0.62f, 0.30f, 0.30f, 20, false);
        b.color(0.30f, 0.31f, 0.34f);
        b.addCylinder(0.62f, 1.00f, 0.30f, 0.30f, 20, false);
        b.color(0.42f, 0.43f, 0.46f);
        b.addCylinder(1.00f, 1.25f, 0.44f, 0.44f, 24, true);
        return b.build();
    }

    private Mesh buildEngineM() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.21f, 0.22f, 0.24f);
        b.addCylinder(0f, 0.90f, 0.84f, 0.40f, 32, false);
        b.color(0.40f, 0.33f, 0.24f);
        b.addCylinder(0.90f, 1.02f, 0.42f, 0.42f, 24, false);
        b.color(0.29f, 0.30f, 0.33f);
        b.addCylinder(1.02f, 1.55f, 0.42f, 0.42f, 24, false);
        b.color(0.44f, 0.45f, 0.48f);
        b.addCylinder(1.55f, 2.00f, 0.58f, 0.58f, 28, true);
        b.color(0.82f, 0.55f, 0.22f);
        b.addCylinder(1.45f, 1.53f, 0.60f, 0.60f, 28, false);
        return b.build();
    }

    private Mesh buildEngineL() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.19f, 0.20f, 0.22f);
        b.addCylinder(0f, 1.10f, 1.04f, 0.52f, 36, false);
        b.color(0.38f, 0.31f, 0.23f);
        b.addCylinder(1.10f, 1.24f, 0.54f, 0.54f, 28, false);
        b.color(0.27f, 0.28f, 0.31f);
        b.addCylinder(1.24f, 2.00f, 0.54f, 0.54f, 28, false);
        b.color(0.46f, 0.47f, 0.50f);
        b.addCylinder(2.00f, 2.60f, 0.72f, 0.72f, 32, true);
        b.color(0.86f, 0.56f, 0.20f);
        b.addCylinder(1.86f, 1.96f, 0.74f, 0.74f, 32, false);
        return b.build();
    }

    private Mesh buildIon() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.24f, 0.28f, 0.36f);
        b.addCylinder(0f, 0.55f, 0.44f, 0.20f, 28, false);
        b.color(0.30f, 0.52f, 0.88f);
        b.addCylinder(0.55f, 0.68f, 0.23f, 0.23f, 24, false);
        b.color(0.32f, 0.34f, 0.40f);
        b.addCylinder(0.68f, 1.10f, 0.30f, 0.30f, 24, true);
        b.color(0.55f, 0.75f, 1f);
        b.addCylinder(0.22f, 0.30f, 0.46f, 0.46f, 28, false);
        return b.build();
    }

    private Mesh buildBattery() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.16f, 0.22f, 0.32f);
        b.addCylinder(0f, 0.80f, 0.62f, 0.62f, 28, true);
        b.color(0.88f, 0.58f, 0.18f);
        b.addCylinder(0.18f, 0.26f, 0.64f, 0.64f, 28, false);
        b.addCylinder(0.54f, 0.62f, 0.64f, 0.64f, 28, false);
        b.color(0.42f, 0.48f, 0.56f);
        b.addBox(0, 0.40f, 0.63f, 0.18f, 0.12f, 0.03f);
        return b.build();
    }

    private Mesh buildSolar() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.34f, 0.36f, 0.40f);
        b.addCylinder(0f, 0.35f, 0.25f, 0.25f, 20, true);
        b.color(0.12f, 0.28f, 0.62f);
        b.addBox(-1.02f, 0.18f, 0, 1.45f, 0.04f, 0.62f);
        b.addBox(1.02f, 0.18f, 0, 1.45f, 0.04f, 0.62f);
        b.color(0.52f, 0.58f, 0.66f);
        b.addBox(-1.02f, 0.20f, 0, 1.50f, 0.015f, 0.05f);
        b.addBox(1.02f, 0.20f, 0, 1.50f, 0.015f, 0.05f);
        b.addBox(-1.02f, 0.20f, 0.31f, 1.50f, 0.015f, 0.04f);
        b.addBox(1.02f, 0.20f, 0.31f, 1.50f, 0.015f, 0.04f);
        return b.build();
    }

    private Mesh buildAntenna() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.50f, 0.54f, 0.60f);
        b.addCylinder(0f, 0.52f, 0.08f, 0.08f, 16, true);
        b.color(0.78f, 0.82f, 0.88f);
        b.addCylinder(0.46f, 0.62f, 0.42f, 0.10f, 28, true);
        b.color(0.30f, 0.34f, 0.40f);
        b.addCylinder(0.62f, 0.90f, 0.10f, 0.04f, 16, false);
        return b.build();
    }

    private Mesh buildAi() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.18f, 0.24f, 0.22f);
        b.addBox(0, 0.25f, 0, 0.62f, 0.50f, 0.50f);
        b.color(0.35f, 0.85f, 0.58f);
        b.addBox(0, 0.25f, 0.255f, 0.28f, 0.10f, 0.01f);
        b.color(0.55f, 0.60f, 0.62f);
        b.addCylinder(0f, 0.05f, 0.52f, 0.62f, 24, true);
        return b.build();
    }

    private Mesh buildRcs() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.48f, 0.52f, 0.56f);
        for (int i = 0; i < 4; i++) {
            float a = (float) (Math.PI / 4 + i * Math.PI / 2);
            float cx = (float) Math.cos(a) * 0.48f;
            float cz = (float) Math.sin(a) * 0.48f;
            b.addRotatedBox(cx, 0.22f, cz, 0.18f, 0.18f, 0.12f, a);
            b.color(0.20f, 0.22f, 0.25f);
            b.addRotatedBox(cx, 0.31f, cz, 0.06f, 0.08f, 0.06f, a);
            b.color(0.48f, 0.52f, 0.56f);
        }
        return b.build();
    }

    private Mesh buildBooster() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.86f, 0.48f, 0.18f);
        b.addCylinder(0.15f, 3.4f, 0.42f, 0.42f, 24, false);
        b.color(0.90f, 0.92f, 0.94f);
        b.addCylinder(3.4f, 4.0f, 0.42f, 0.10f, 24, true);
        b.color(0.20f, 0.21f, 0.23f);
        b.addCylinder(0f, 0.45f, 0.32f, 0.48f, 24, false);
        b.color(0.55f, 0.58f, 0.62f);
        b.addCylinder(0.45f, 0.60f, 0.48f, 0.42f, 24, false);
        return b.build();
    }

    private Mesh buildFairing() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.82f, 0.84f, 0.86f);
        b.addCylinder(0f, 0.35f, 0.90f, 0.90f, 32, true);
        b.addCylinder(0.35f, 1.9f, 0.90f, 0.55f, 32, false);
        b.color(0.92f, 0.93f, 0.94f);
        b.addCylinder(1.9f, 2.4f, 0.55f, 0.18f, 32, true);
        b.color(0.65f, 0.68f, 0.72f);
        b.addCylinder(0.30f, 0.38f, 0.92f, 0.92f, 32, false);
        return b.build();
    }

    private Mesh buildDock() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.62f, 0.54f, 0.32f);
        b.addCylinder(0f, 0.50f, 0.68f, 0.60f, 32, true);
        b.color(0.22f, 0.23f, 0.25f);
        b.addCylinder(0.50f, 0.54f, 0.52f, 0.52f, 32, true);
        b.color(0.78f, 0.70f, 0.44f);
        b.addCylinder(0.12f, 0.18f, 0.70f, 0.70f, 32, false);
        return b.build();
    }

    private Mesh buildDecoupler() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.92f, 0.62f, 0.20f);
        b.addCylinder(0f, 0.40f, 0.64f, 0.64f, 28, true);
        b.color(0.16f, 0.16f, 0.17f);
        b.addCylinder(0.07f, 0.12f, 0.645f, 0.645f, 28, false);
        b.addCylinder(0.28f, 0.33f, 0.645f, 0.645f, 28, false);
        return b.build();
    }

    private Mesh buildFins() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.52f, 0.54f, 0.58f);
        for (int i = 0; i < 4; i++) {
            float ang = (float) (Math.PI / 4 + i * Math.PI / 2);
            float cx = (float) Math.cos(ang) * 0.78f;
            float cz = (float) Math.sin(ang) * 0.78f;
            b.addRotatedBox(cx, 0.34f, cz, 0.52f, 0.68f, 0.07f, ang);
            b.color(0.86f, 0.56f, 0.20f);
            b.addRotatedBox(cx, 0.65f, cz, 0.52f, 0.06f, 0.075f, ang);
            b.color(0.52f, 0.54f, 0.58f);
        }
        return b.build();
    }

    private Mesh buildLegs() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.48f, 0.50f, 0.53f);
        for (int i = 0; i < 4; i++) {
            float ang = (float) (Math.PI / 4 + i * Math.PI / 2);
            float cx = (float) Math.cos(ang) * 0.86f;
            float cz = (float) Math.sin(ang) * 0.86f;
            b.addRotatedBox(cx, -0.45f, cz, 0.09f, 1.70f, 0.09f, ang);
            b.color(0.32f, 0.33f, 0.35f);
            b.addRotatedBox(cx, -1.32f, cz, 0.30f, 0.08f, 0.22f, ang);
            b.color(0.48f, 0.50f, 0.53f);
        }
        return b.build();
    }

    private Mesh buildStation() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.62f, 0.64f, 0.68f);
        b.addCylinder(-3.0f, 3.0f, 0.75f, 0.75f, 24, true);
        b.color(0.82f, 0.84f, 0.88f);
        b.addCylinder(-3.4f, -3.0f, 0.95f, 0.75f, 24, true);
        b.color(0.14f, 0.28f, 0.58f);
        b.addBox(-4.0f, 0f, 0f, 5.0f, 0.08f, 1.5f);
        b.addBox(4.0f, 0f, 0f, 5.0f, 0.08f, 1.5f);
        b.color(0.55f, 0.58f, 0.62f);
        b.addBox(0f, 0f, 1.8f, 1.0f, 1.0f, 1.0f);
        b.color(0.85f, 0.65f, 0.22f);
        b.addCylinder(3.0f, 3.4f, 0.55f, 0.55f, 20, true);
        return b.build();
    }

    private Mesh buildAstronaut() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.86f, 0.87f, 0.90f);
        b.addBox(0f, 1.18f, 0f, 0.48f, 0.52f, 0.30f);
        b.color(0.92f, 0.94f, 0.96f);
        b.addSphere(0f, 1.60f, 0.02f, 0.23f, 20, 12);
        b.color(0.10f, 0.16f, 0.24f);
        b.addBox(0f, 1.61f, 0.21f, 0.30f, 0.15f, 0.04f);
        b.color(0.90f, 0.92f, 0.95f);
        b.addBox(-0.31f, 1.18f, 0f, 0.14f, 0.46f, 0.16f);
        b.addBox(0.31f, 1.18f, 0f, 0.14f, 0.46f, 0.16f);
        b.color(0.72f, 0.74f, 0.78f);
        b.addBox(-0.15f, 0.55f, 0f, 0.16f, 0.72f, 0.20f);
        b.addBox(0.15f, 0.55f, 0f, 0.16f, 0.72f, 0.20f);
        b.color(0.38f, 0.42f, 0.48f);
        b.addBox(0f, 1.20f, -0.24f, 0.40f, 0.54f, 0.18f);
        b.color(0.92f, 0.55f, 0.18f);
        b.addBox(0f, 1.37f, 0.16f, 0.10f, 0.08f, 0.02f);
        b.color(0.72f, 0.74f, 0.78f);
        b.addBox(-0.15f, 0.12f, 0.03f, 0.20f, 0.14f, 0.32f);
        b.addBox(0.15f, 0.12f, 0.03f, 0.20f, 0.14f, 0.32f);
        return b.build();
    }

    private Mesh buildFlame() {
        MeshBuilder b = new MeshBuilder();
        b.color(1f, 0.46f, 0.10f);
        b.addCylinder(-4.6f, 0f, 0.07f, 0.62f, 20, false);
        b.color(1f, 0.80f, 0.42f);
        b.addCylinder(-2.6f, 0f, 0.04f, 0.38f, 16, false);
        b.color(1f, 0.98f, 0.85f);
        b.addCylinder(-1.2f, 0f, 0.02f, 0.18f, 12, false);
        return b.build();
    }

    private Mesh buildCanopy() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.96f, 0.94f, 0.88f);
        b.addCylinder(0f, 1.30f, 0.32f, 2.40f, 32, true);
        b.color(0.90f, 0.46f, 0.16f);
        b.addCylinder(1.20f, 1.32f, 2.34f, 2.42f, 32, false);
        b.color(0.55f, 0.55f, 0.57f);
        b.addCylinder(0f, 0.10f, 0.36f, 0.30f, 16, true);
        return b.build();
    }

    private Mesh buildPad() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.34f, 0.35f, 0.37f);
        b.addBox(0, 1.0f, 0, 26f, 2f, 26f);
        b.color(0.42f, 0.43f, 0.45f);
        b.addBox(0, 2.06f, 0, 20f, 0.12f, 20f);
        b.color(0.85f, 0.66f, 0.20f);
        b.addBox(0, 2.14f, -9.6f, 18f, 0.04f, 0.35f);
        b.addBox(0, 2.14f, 9.6f, 18f, 0.04f, 0.35f);
        b.addBox(-9.6f, 2.14f, 0, 0.35f, 0.04f, 18f);
        b.addBox(9.6f, 2.14f, 0, 0.35f, 0.04f, 18f);
        b.color(0.48f, 0.50f, 0.53f);
        b.addBox(-12.5f, 8.5f, 0, 1.4f, 15f, 1.4f);
        for (int i = 0; i < 4; i++) {
            b.addBox(-12.5f, 2.2f + i * 3.4f, 0, 12f, 0.45f, 0.45f);
        }
        b.color(0.55f, 0.57f, 0.60f);
        b.addBox(-12.5f, 16.2f, 0, 3.4f, 0.5f, 3.4f);
        b.color(0.20f, 0.21f, 0.23f);
        b.addBox(0, 2.10f, 0, 7f, 0.08f, 7f);
        return b.build();
    }

    private Mesh buildScenery() {
        MeshBuilder b = new MeshBuilder();
        b.color(0.88f, 0.68f, 0.22f);
        b.addBox(0, 0.42f, -49.6f, 98f, 0.05f, 0.8f);
        b.addBox(0, 0.42f, 49.6f, 98f, 0.05f, 0.8f);
        b.addBox(-49.6f, 0.42f, 0, 0.8f, 0.05f, 98f);
        b.addBox(49.6f, 0.42f, 0, 0.8f, 0.05f, 98f);

        b.color(0.27f, 0.28f, 0.30f);
        b.addBox(0, 0.20f, -180f, 12f, 0.16f, 260f);
        b.color(0.55f, 0.54f, 0.48f);
        for (int i = 0; i < 16; i++) {
            b.addBox(0, 0.29f, -60f - i * 15f, 0.5f, 0.05f, 6f);
        }

        b.color(0.56f, 0.58f, 0.61f);
        b.addBox(-54, 7f, -74, 30f, 14f, 22f);
        b.color(0.42f, 0.44f, 0.47f);
        b.addBox(-54, 14.4f, -74, 32f, 0.8f, 24f);
        b.color(0.13f, 0.15f, 0.18f);
        b.addBox(-54, 5.5f, -62.8f, 13f, 9f, 0.5f);
        b.color(0.55f, 0.57f, 0.60f);
        b.addBox(-54, 15.2f, -74, 4f, 1.2f, 4f);
        b.color(0.78f, 0.52f, 0.20f);
        b.addBox(-54, 12.3f, -62.9f, 16f, 0.35f, 0.3f);

        b.color(0.80f, 0.80f, 0.76f);
        b.addSphere(38, 5.2f, -60, 4.2f, 24, 16);
        b.addSphere(50, 5.2f, -55, 4.2f, 24, 16);
        b.color(0.32f, 0.33f, 0.35f);
        b.addBox(34.5f, 1.4f, -60, 0.7f, 2.8f, 0.7f);
        b.addBox(41.5f, 1.4f, -60, 0.7f, 2.8f, 0.7f);
        b.addBox(46.5f, 1.4f, -55, 0.7f, 2.8f, 0.7f);
        b.addBox(53.5f, 1.4f, -55, 0.7f, 2.8f, 0.7f);
        float[][] lamps = {{-36, -36}, {36, -36}, {-42, 18}, {42, 18}};
        for (float[] l : lamps) {
            b.color(0.32f, 0.33f, 0.35f);
            b.addBox(l[0], 7f, l[1], 0.5f, 14f, 0.5f);
            b.color(1f, 0.78f, 0.35f);
            b.addBox(l[0], 14.4f, l[1], 1.3f, 0.9f, 1.3f);
        }

        b.color(0.58f, 0.48f, 0.28f);
        b.addBox(24, 1.8f, -28, 4.5f, 3.6f, 8f);
        b.color(0.34f, 0.43f, 0.52f);
        b.addBox(30, 1.8f, -30, 4.5f, 3.6f, 8f);

        for (int i = 0; i < 44; i++) {
            double ang = i * 2.399 + 0.7;
            double rr = 58 + ((i * 37) % 120);
            float x = (float) Math.cos(ang) * (float) rr;
            float z = (float) Math.sin(ang) * (float) rr;
            if (Math.abs(x) < 8 && z < 0) continue;
            float s = 0.8f + ((i * 13) % 26) / 10f;
            float shade = 0.38f + ((i * 7) % 14) / 100f;
            b.color(shade, shade + 0.01f, shade + 0.03f);
            b.addBox(x, s * 0.35f, z, s, s * 0.7f, s * 1.25f);
        }

        b.color(0.90f, 0.55f, 0.18f);
        for (int i = 0; i < 4; i++) {
            b.addBox(-12.5f, 3.6f + i * 3.4f, 0.85f, 0.30f, 0.30f, 0.10f);
        }
        return b.build();
    }

    @Override
    public void close() {
        for (Mesh m : meshes.values()) m.close();
        flame.close();
        canopy.close();
        pad.close();
        scenery.close();
    }
}
