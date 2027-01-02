package dev.qvisual.module.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;

public final class WorldCustomizer {
    private static final String NAME = "World Customizer";
    private static final int AROUND = 48, UP = 14;
    // Центр пульсара: напрямок у небі.
    private static final double PX = 0.35, PY = 0.75, PZ = -0.56;

    private WorldCustomizer() {}

    public static void register() {
        Modules.add("Visuals", NAME,
                Modules.choice("world.sky", "Тип неба",
                        "Standard", "Water", "Caustic", "Thunder", "Pulsar"),
                Modules.color("world.fx", 0x3B5BFF),
                Modules.color("world.rgb", 0x0A0A22),
                Modules.slider("world.strength", "Сила %", 10, 100, 90));

        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            int type = Math.floorMod(Modules.get("world.sky", 0), 5);
            if (type == 0 || !active()) return;
            float radius = Math.max(64, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16f);
            float time = (System.currentTimeMillis() % 600_000L) / 1000f;
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lightning(),
                    (pose, buffer) -> dome(pose, buffer, type, radius, time));
        });
    }

    public static boolean active() {
        var player = Minecraft.getInstance().player;
        return Modules.enabled(NAME) && player != null && !player.isUnderWater() && !player.isInLava();
    }

    /** Змішує канал кольору гри з вибраним; shift: 16 червоний, 8 зелений, 0 синій. */
    public static float mix(float original, int shift) {
        int color = Modules.get("world.rgb", 0x0A0A22);
        float target = ((color >> shift) & 0xFF) / 255f;
        float amount = Modules.get("world.strength", 90) / 100f;
        return original + (target - original) * amount;
    }

    private static void dome(PoseStack.Pose pose, VertexConsumer buffer, int type, float radius, float time) {
        int rgb = Modules.get("world.fx", 0x3B5BFF) & 0xFFFFFF;
        float[][][] points = new float[UP + 1][AROUND + 1][4];
        for (int j = 0; j <= UP; j++) {
            double elevation = -0.05 + (Math.PI / 2 + 0.05) * j / UP;
            for (int i = 0; i <= AROUND; i++) {
                double azimuth = Math.PI * 2 * i / AROUND;
                double dx = Math.cos(elevation) * Math.cos(azimuth);
                double dy = Math.sin(elevation);
                double dz = Math.cos(elevation) * Math.sin(azimuth);
                float[] p = points[j][i];
                p[0] = (float) dx * radius;
                p[1] = (float) dy * radius;
                p[2] = (float) dz * radius;
                p[3] = (float) Math.max(0, Math.min(1, glow(type, dx, dy, dz, time)));
            }
        }
        for (int j = 0; j < UP; j++) {
            for (int i = 0; i < AROUND; i++) {
                float[] a = points[j][i], b = points[j][i + 1], c = points[j + 1][i + 1], d = points[j + 1][i];
                if (a[3] + b[3] + c[3] + d[3] < 0.03f) continue;
                for (float[] v : new float[][]{a, b, c, d, d, c, b, a}) {
                    buffer.addVertex(pose, v[0], v[1], v[2])
                            .setColor((Math.round(v[3] * 255) << 24) | rgb);
                }
            }
        }
        if (type == 3) bolt(pose, buffer, radius * 0.98f, time);
    }

    /** Яскравість точки неба від 0 до 1. */
    private static double glow(int type, double x, double y, double z, double t) {
        switch (type) {
            case 1 -> { // вода: м'які хвилі
                double wave = Math.sin(x * 7 + t * 0.9) + Math.sin(z * 9 - t * 1.1)
                        + Math.sin((x + z + y) * 11 + t * 0.6);
                return 0.12 + 0.13 * wave;
            }
            case 2 -> { // каустика: тонкі світлі прожилки
                double u = x * 9 + Math.sin(z * 6 + t * 0.7), v = z * 9 + Math.sin(x * 6 - t * 0.5);
                double net = Math.abs(Math.sin(u + y * 3) + Math.sin(v - y * 4)) / 2;
                return 0.04 + 0.6 * Math.pow(1 - net, 5);
            }
            case 3 -> { // гроза: темні клуби та спалахи
                double cloud = Math.sin(x * 5 + t * 0.15) * Math.sin(z * 6 - t * 0.1) + Math.sin(y * 9 + x * 4);
                return 0.04 + 0.05 * cloud + flash(t) * (0.25 + 0.1 * cloud);
            }
            default -> { // пульсар: ядро та два промені
                double dot = x * PX + y * PY + z * PZ;
                double angle = Math.acos(Math.max(-1, Math.min(1, dot)));
                double pulse = 0.75 + 0.25 * Math.sin(t * 3);
                double core = Math.exp(-angle * 9) * pulse;
                // Промені вздовж великого кола, яке повільно обертається.
                double turn = t * 0.12;
                double side = x * Math.cos(turn) * 0.83 + z * Math.cos(turn) * 0.55 + y * Math.sin(turn);
                double beam = Math.exp(-Math.abs(side - dot * Math.cos(turn) * 0.1) * 22)
                        * Math.exp(-angle * 1.6);
                return core + beam * 0.8 * pulse;
            }
        }
    }

    /** Спалах блискавки: короткий і не щосекунди. */
    private static double flash(double t) {
        double slot = Math.floor(t / 2.5);
        double noise = Math.abs(Math.sin(slot * 91.7));
        double age = t - slot * 2.5;
        if (noise < 0.45 || age > 0.35) return 0;
        return (1 - age / 0.35) * (Math.sin(age * 60) > -0.3 ? 1 : 0.4);
    }

    private static void bolt(PoseStack.Pose pose, VertexConsumer buffer, float radius, float time) {
        double power = flash(time);
        if (power <= 0) return;
        double seed = Math.floor(time / 2.5);
        double azimuth = seed * 2.399;
        int color = (Math.round((float) power * 255) << 24) | 0xE8ECFF;
        double previous = azimuth;
        for (int i = 0; i < 10; i++) {
            double next = azimuth + Math.sin(seed * 13 + i * 7.3) * 0.07;
            double high = 1.0 - i * 0.09, low = 1.0 - (i + 1) * 0.09;
            float[] a = point(previous, high, radius), b = point(previous + 0.008, high, radius);
            float[] c = point(next + 0.008, low, radius), d = point(next, low, radius);
            for (float[] v : new float[][]{a, b, c, d, d, c, b, a}) {
                buffer.addVertex(pose, v[0], v[1], v[2]).setColor(color);
            }
            previous = next;
        }
    }

    private static float[] point(double azimuth, double elevation, float radius) {
        return new float[]{(float) (Math.cos(elevation) * Math.cos(azimuth)) * radius,
                (float) Math.sin(elevation) * radius,
                (float) (Math.cos(elevation) * Math.sin(azimuth)) * radius};
    }
}
