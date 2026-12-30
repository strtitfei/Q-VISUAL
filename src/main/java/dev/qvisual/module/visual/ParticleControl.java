package dev.qvisual.module.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class ParticleControl {
    private static final String NAME = "Particles";
    private static final int[] COLORS = {0x8B5CF6, 0x38BDF8, 0xFBBF24, 0xF43F5E, 0x4ADE80, 0xF4F5FA};

    private static final class Piece {
        Vec3 pos, velocity;
        float age, life, size;
        int color, shape;
    }

    private static final List<Piece> PIECES = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static long last = System.nanoTime(), lastHit;
    private static Object world;

    private ParticleControl() {}

    public static void register() {
        Modules.add("Visuals", NAME,
                Modules.choice("hp.shape", "Форма", "зірки", "серця", "кристали"),
                Modules.choice("hp.color", "Колір",
                        "фіолетовий", "синій", "золотий", "червоний", "зелений", "білий"),
                Modules.slider("hp.count", "Кількість", 3, 40, 14),
                Modules.slider("hp.size", "Розмір %", 30, 300, 100));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            long now = System.currentTimeMillis();
            if (level.isClientSide() && player == Minecraft.getInstance().player && !player.isSpectator()
                    && Modules.enabled(NAME) && entity instanceof LivingEntity && entity.isAlive()
                    && now - lastHit > 150) {
                lastHit = now;
                burst(new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() * 0.65, entity.getZ()));
            }
            return InteractionResult.PASS;
        });

        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            update();
            if (PIECES.isEmpty()) return;
            Vec3 camera = context.levelState().cameraRenderState.pos;
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lightning(),
                    (pose, buffer) -> draw(pose, buffer, camera));
        });
    }

    private static void burst(Vec3 origin) {
        int count = Modules.get("hp.count", 14);
        for (int i = 0; i < count; i++) {
            if (PIECES.size() >= 300) PIECES.remove(0);
            Piece p = new Piece();
            p.pos = origin;
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            double speed = 1 + RANDOM.nextDouble() * 2;
            p.velocity = new Vec3(Math.cos(angle) * speed, 1 + RANDOM.nextDouble() * 2.5,
                    Math.sin(angle) * speed);
            p.life = 0.7f + RANDOM.nextFloat() * 0.6f;
            p.size = 0.09f * Modules.get("hp.size", 100) / 100f;
            p.color = COLORS[Math.floorMod(Modules.get("hp.color", 0), COLORS.length)];
            p.shape = Math.floorMod(Modules.get("hp.shape", 0), 3);
            PIECES.add(p);
        }
    }

    private static void update() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = (float) Math.min(0.05, (now - last) / 1e9);
        last = now;
        if (mc.level != world) {
            world = mc.level;
            PIECES.clear();
        }
        if (mc.isPaused()) return;
        PIECES.removeIf(p -> {
            p.age += dt;
            p.velocity = p.velocity.add(0, -7 * dt, 0).scale(1 - dt);
            p.pos = p.pos.add(p.velocity.scale(dt));
            return p.age >= p.life;
        });
    }

    /** Точка контуру фігури (i з n) на площині, повернутій до камери. */
    private static double[] outline(int shape, int i, int n) {
        double a = Math.PI * 2 * i / n;
        if (shape == 0) {
            double r = i % 2 == 0 ? 1 : 0.42;
            return new double[]{Math.sin(a) * r, Math.cos(a) * r};
        }
        if (shape == 1) {
            double sin = Math.sin(a);
            double x = 16 * sin * sin * sin;
            double y = 13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a);
            return new double[]{x / 16, y / 16};
        }
        return new double[]{Math.sin(a) * 0.6, Math.cos(a)};
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera) {
        for (Piece p : PIECES) {
            Vec3 center = p.pos.subtract(camera);
            Vec3 right = center.cross(new Vec3(0, 1, 0)).normalize().scale(p.size);
            Vec3 up = right.cross(center).normalize().scale(p.size);
            float fade = Math.max(0, 1 - p.age / p.life);
            int color = (Math.round(fade * 255) << 24) | p.color;
            int n = p.shape == 0 ? 10 : p.shape == 1 ? 20 : 4;
            for (int i = 0; i < n; i++) {
                double[] a = outline(p.shape, i, n), b = outline(p.shape, (i + 1) % n, n);
                Vec3 first = center.add(right.scale(a[0])).add(up.scale(a[1]));
                Vec3 second = center.add(right.scale(b[0])).add(up.scale(b[1]));
                // Трикутник у вигляді чотирикутника, з обох боків.
                for (Vec3 v : new Vec3[]{center, first, second, second, second, second, first, center}) {
                    buffer.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(color);
                }
            }
        }
    }
}
