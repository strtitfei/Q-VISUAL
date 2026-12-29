package dev.qvisual.module.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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

public final class Fx {
    private static final String BOOM = "FX Вибух удару", TRAIL = "FX Слід", WORLD = "FX Вогники";
    private static final String[] COLOR_NAMES = {"фіолетовий", "синій", "золотий", "червоний", "білий"};
    private static final int[] COLORS = {0x8B5CF6, 0x38BDF8, 0xFBBF24, 0xF43F5E, 0xF4F5FA};

    private static final class Spark {
        Vec3 pos, velocity;
        double gravity;
        float size, age, life;
        int color;
    }

    private record Wave(Vec3 pos, long born, int color) {}

    private static final List<Spark> SPARKS = new ArrayList<>();
    private static final List<Wave> WAVES = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static long last = System.nanoTime(), lastHit;
    private static Vec3 previous;
    private static Object world;

    private Fx() {}

    public static void register() {
        Modules.add("Visuals", BOOM,
                Modules.slider("fx.boom.count", "Іскри", 10, 80, 40),
                Modules.slider("fx.boom.size", "Сила %", 30, 250, 100),
                Modules.choice("fx.boom.color", "Колір", COLOR_NAMES));
        Modules.add("Visuals", TRAIL, Modules.choice("fx.trail.color", "Колір", COLOR_NAMES));
        Modules.add("Visuals", WORLD,
                Modules.slider("fx.world.count", "Кількість", 1, 8, 3),
                Modules.choice("fx.world.color", "Колір", COLOR_NAMES));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            long now = System.currentTimeMillis();
            if (level.isClientSide() && player == Minecraft.getInstance().player && !player.isSpectator()
                    && Modules.enabled(BOOM) && entity instanceof LivingEntity && entity.isAlive()
                    && now - lastHit > 150) {
                lastHit = now;
                explode(new Vec3(entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ()));
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(Fx::tick);

        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            update();
            if (SPARKS.isEmpty() && WAVES.isEmpty()) return;
            Vec3 camera = context.levelState().cameraRenderState.pos;
            PoseStack pose = context.poseStack();
            context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.lightning(),
                    (entry, buffer) -> draw(entry, buffer, camera));
        });
    }

    private static int color(String key) {
        return COLORS[Math.floorMod(Modules.get(key, 0), COLORS.length)];
    }

    private static Vec3 random(double scale) {
        return new Vec3(RANDOM.nextDouble() - 0.5, RANDOM.nextDouble() - 0.5,
                RANDOM.nextDouble() - 0.5).scale(scale);
    }

    private static void spark(Vec3 pos, Vec3 velocity, double gravity, float size, float life, int color) {
        if (SPARKS.size() >= 600) SPARKS.remove(0);
        Spark s = new Spark();
        s.pos = pos;
        s.velocity = velocity;
        s.gravity = gravity;
        s.size = size;
        s.life = life;
        s.color = color;
        SPARKS.add(s);
    }

    private static void explode(Vec3 pos) {
        int color = color("fx.boom.color");
        double power = Modules.get("fx.boom.size", 100) / 100.0;
        for (int i = 0; i < Modules.get("fx.boom.count", 40); i++) {
            Vec3 direction = random(1).normalize().scale((2 + RANDOM.nextDouble() * 3) * power);
            spark(pos, direction, 6, 0.05f, 0.4f + RANDOM.nextFloat() * 0.4f, color);
        }
        spark(pos, Vec3.ZERO, 0, (float) (0.45 * power), 0.18f, 0xFFFFFF);
        WAVES.add(new Wave(pos, System.currentTimeMillis(), color));
    }

    private static void tick(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.level != world) {
            world = mc.level;
            SPARKS.clear();
            WAVES.clear();
            previous = null;
            return;
        }
        if (mc.isPaused()) return;
        Vec3 now = new Vec3(player.getX(), player.getY() + 0.15, player.getZ());
        if (Modules.enabled(TRAIL) && previous != null && !player.isInvisible()) {
            double moved = now.distanceTo(previous);
            if (moved > 0.05 && moved < 5) {
                for (int i = 0; i < 4; i++) {
                    spark(previous.lerp(now, i / 4.0), Vec3.ZERO, 0, 0.12f, 0.7f, color("fx.trail.color"));
                }
            }
        }
        previous = now;
        if (Modules.enabled(WORLD)) {
            for (int i = 0; i < Modules.get("fx.world.count", 3); i++) {
                Vec3 offset = new Vec3((RANDOM.nextDouble() - 0.5) * 20,
                        RANDOM.nextDouble() * 6, (RANDOM.nextDouble() - 0.5) * 20);
                spark(now.add(offset), random(0.6), -0.1, 0.05f, 2.5f, color("fx.world.color"));
            }
        }
    }

    private static void update() {
        long time = System.nanoTime();
        float dt = (float) Math.min(0.05, (time - last) / 1e9);
        last = time;
        if (Minecraft.getInstance().isPaused()) return;
        SPARKS.removeIf(s -> {
            s.age += dt;
            s.velocity = s.velocity.add(0, -s.gravity * dt, 0).scale(1 - 1.5 * dt);
            s.pos = s.pos.add(s.velocity.scale(dt));
            return s.age >= s.life;
        });
        WAVES.removeIf(w -> System.currentTimeMillis() - w.born > 450);
    }

    private static int alpha(int rgb, float amount) {
        return (Math.round(Math.max(0, Math.min(1, amount)) * 255) << 24) | rgb;
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera) {
        for (Spark s : SPARKS) {
            Vec3 center = s.pos.subtract(camera);
            Vec3 right = center.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 up = right.cross(center).normalize();
            float fade = 1 - s.age / s.life;
            // Яскраве ядро і м'яке світіння навколо.
            diamond(pose, buffer, center, right.scale(s.size), up.scale(s.size), alpha(s.color, fade));
            diamond(pose, buffer, center, right.scale(s.size * 2.5), up.scale(s.size * 2.5),
                    alpha(s.color, fade * 0.25f));
        }
        for (Wave w : WAVES) {
            float t = (System.currentTimeMillis() - w.born) / 450f;
            Vec3 center = w.pos.subtract(camera);
            double radius = 0.2 + t * 1.6;
            int color = alpha(w.color, 1 - t);
            for (int i = 0; i < 32; i++) {
                double a = Math.PI * 2 * i / 32, b = Math.PI * 2 * (i + 1) / 32;
                quad(pose, buffer, color,
                        center.add(Math.cos(a) * radius, 0, Math.sin(a) * radius),
                        center.add(Math.cos(b) * radius, 0, Math.sin(b) * radius),
                        center.add(Math.cos(b) * (radius - 0.12), 0, Math.sin(b) * (radius - 0.12)),
                        center.add(Math.cos(a) * (radius - 0.12), 0, Math.sin(a) * (radius - 0.12)));
            }
        }
    }

    private static void diamond(PoseStack.Pose pose, VertexConsumer buffer, Vec3 c, Vec3 right, Vec3 up,
                                int color) {
        quad(pose, buffer, color, c.add(right), c.add(up), c.subtract(right), c.subtract(up));
    }

    /** Чотирикутник з обох боків, щоб його було видно з будь-якого напрямку. */
    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int color,
                             Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        for (Vec3 v : new Vec3[]{a, b, c, d, d, c, b, a}) {
            buffer.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(color);
        }
    }
}
