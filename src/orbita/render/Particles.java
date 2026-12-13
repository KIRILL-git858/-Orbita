package orbita.render;

import orbita.world.CelestialBody;
import orbita.world.Universe;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class Particles {
    private static final class P {
        final Vector3d pos = new Vector3d();
        final Vector3d vel = new Vector3d();
        double life;
        double maxLife;
        double size;
        double grow;
        double drag;
        float r;
        float g;
        float b;
        float a;
        boolean gravity;
    }

    private final List<P> additive = new ArrayList<>();
    private final List<P> alpha = new ArrayList<>();
    private final Random random = new Random(1234567);

    public void clear() {
        additive.clear();
        alpha.clear();
    }

    public void update(double dt, Universe universe) {
        updateList(additive, dt, universe);
        updateList(alpha, dt, universe);
    }

    private void updateList(List<P> list, double dt, Universe universe) {
        for (int i = list.size() - 1; i >= 0; i--) {
            P p = list.get(i);
            p.life -= dt;
            if (p.life <= 0) {
                list.remove(i);
                continue;
            }
            if (p.gravity) {
                CelestialBody body = universe.dominantBody(p.pos);
                Vector3d r = new Vector3d(p.pos).sub(body.position);
                double d = Math.max(1, r.length());
                p.vel.fma(dt, new Vector3d(r).mul(-body.mu / (d * d * d)));
            }
            p.vel.mul(Math.exp(-p.drag * dt));
            p.pos.fma(dt, p.vel);
            p.size += p.grow * dt;
            p.a *= (float) Math.exp(-dt * 0.8);
        }
    }

    public void engine(Vector3d pos, Vector3f up, Vector3d velocity, int count) {
        for (int i = 0; i < count; i++) {
            P p = new P();
            p.pos.set(pos.x + (random.nextDouble() - 0.5) * 0.8,
                    pos.y + (random.nextDouble() - 0.5) * 0.8,
                    pos.z + (random.nextDouble() - 0.5) * 0.8);
            p.vel.set(-up.x * (55 + random.nextDouble() * 65),
                    -up.y * (55 + random.nextDouble() * 65),
                    -up.z * (55 + random.nextDouble() * 65));
            p.vel.add(velocity.x * 0.55, velocity.y * 0.55, velocity.z * 0.55);
            p.vel.x += (random.nextDouble() - 0.5) * 12;
            p.vel.y += (random.nextDouble() - 0.5) * 12;
            p.vel.z += (random.nextDouble() - 0.5) * 12;
            p.life = 0.45 + random.nextDouble() * 0.5;
            p.maxLife = p.life;
            p.size = 0.75 + random.nextDouble() * 1.5;
            p.grow = 2.2;
            p.drag = 2.6;
            p.r = 1f;
            p.g = 0.55f + random.nextFloat() * 0.25f;
            p.b = 0.12f;
            p.a = 0.9f;
            additive.add(p);
        }
    }

    public void smoke(Vector3d pos, Vector3d vel, int count) {
        for (int i = 0; i < count; i++) {
            P p = new P();
            p.pos.set(pos).add((random.nextDouble() - 0.5) * 2, 0,
                    (random.nextDouble() - 0.5) * 2);
            p.vel.set(vel).add((random.nextDouble() - 0.5) * 20,
                    random.nextDouble() * 8,
                    (random.nextDouble() - 0.5) * 20);
            p.life = 1.2 + random.nextDouble() * 2.0;
            p.maxLife = p.life;
            p.size = 2.5 + random.nextDouble() * 4;
            p.grow = 3.2;
            p.drag = 1.4;
            p.r = 0.62f;
            p.g = 0.63f;
            p.b = 0.65f;
            p.a = 0.26f;
            alpha.add(p);
        }
    }

    public void explosion(Vector3d pos, int count) {
        for (int i = 0; i < count; i++) {
            P p = new P();
            p.pos.set(pos);
            double theta = random.nextDouble() * Math.PI * 2;
            double phi = Math.acos(2 * random.nextDouble() - 1);
            double speed = 15 + random.nextDouble() * 95;
            p.vel.set(Math.sin(phi) * Math.cos(theta) * speed,
                    Math.cos(phi) * speed,
                    Math.sin(phi) * Math.sin(theta) * speed);
            p.life = 0.6 + random.nextDouble() * 1.4;
            p.maxLife = p.life;
            p.size = 1.2 + random.nextDouble() * 3.5;
            p.grow = 1.8;
            p.drag = 0.5;
            p.r = 1f;
            p.g = 0.35f + random.nextFloat() * 0.45f;
            p.b = 0.06f;
            p.a = 0.95f;
            p.gravity = true;
            additive.add(p);
        }
        for (int i = 0; i < count / 3; i++) {
            P p = new P();
            p.pos.set(pos).add((random.nextDouble() - 0.5) * 4,
                    (random.nextDouble() - 0.5) * 4,
                    (random.nextDouble() - 0.5) * 4);
            p.vel.set((random.nextDouble() - 0.5) * 30,
                    10 + random.nextDouble() * 25,
                    (random.nextDouble() - 0.5) * 30);
            p.life = 1.5 + random.nextDouble() * 2.0;
            p.maxLife = p.life;
            p.size = 2.5 + random.nextDouble() * 4;
            p.grow = 4.0;
            p.drag = 0.9;
            p.r = 0.35f;
            p.g = 0.33f;
            p.b = 0.30f;
            p.a = 0.4f;
            p.gravity = true;
            alpha.add(p);
        }
        if (additive.size() > 1800) additive.subList(0, additive.size() - 1800).clear();
        if (alpha.size() > 900) alpha.subList(0, alpha.size() - 900).clear();
    }

    public void render(Renderer renderer) {
        if (!alpha.isEmpty()) {
            float[] data = new float[alpha.size() * 8];
            for (int i = 0; i < alpha.size(); i++) {
                P p = alpha.get(i);
                int o = i * 8;
                data[o] = (float) p.pos.x;
                data[o + 1] = (float) p.pos.y;
                data[o + 2] = (float) p.pos.z;
                data[o + 3] = p.r;
                data[o + 4] = p.g;
                data[o + 5] = p.b;
                data[o + 6] = p.a;
                data[o + 7] = (float) p.size;
            }
            renderer.drawParticles(data, alpha.size(), false);
        }
        if (!additive.isEmpty()) {
            float[] data = new float[additive.size() * 8];
            for (int i = 0; i < additive.size(); i++) {
                P p = additive.get(i);
                int o = i * 8;
                data[o] = (float) p.pos.x;
                data[o + 1] = (float) p.pos.y;
                data[o + 2] = (float) p.pos.z;
                data[o + 3] = p.r;
                data[o + 4] = p.g;
                data[o + 5] = p.b;
                data[o + 6] = p.a;
                data[o + 7] = (float) p.size;
            }
            renderer.drawParticles(data, additive.size(), true);
        }
    }
}
