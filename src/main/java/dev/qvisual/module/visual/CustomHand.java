package dev.qvisual.module.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.qvisual.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix4f;

public final class CustomHand {
    private static final String NAME = "Custom Hand";

    private CustomHand() {}

    public static void register() {
        Modules.add("Visuals", NAME,
                Modules.slider("hand.x", "Вбік", -50, 50, 0),
                Modules.slider("hand.y", "Вгору", -50, 50, 0),
                Modules.slider("hand.z", "Далі", -50, 50, 0),
                Modules.slider("hand.size", "Розмір %", 30, 150, 100),
                Modules.slider("hand.turn", "Поворот", -90, 90, 0),
                Modules.choice("anim.type", "Анімація", "стандарт", "оберт", "випад", "нахил"),
                Modules.slider("anim.power", "Сила анімації %", 20, 200, 100));
    }

    public static void apply(PoseStack pose, InteractionHand hand) {
        if (!Modules.enabled(NAME)) return;
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1f : -1f;

        pose.translate(side * Modules.get("hand.x", 0) / 100f,
                Modules.get("hand.y", 0) / 100f, -Modules.get("hand.z", 0) / 100f);
        float scale = Modules.get("hand.size", 100) / 100f;
        pose.translate(side * 0.56f, -0.52f, -0.72f);
        pose.mulPose(new Matrix4f().rotationY(
                (float) Math.toRadians(side * Modules.get("hand.turn", 0))));
        pose.scale(scale, scale, scale);

        int type = Math.floorMod(Modules.get("anim.type", 0), 4);
        float swing = player.getAttackAnim(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (type != 0 && hand == InteractionHand.MAIN_HAND && swing > 0) {
            float power = Modules.get("anim.power", 100) / 100f;
            float wave = (float) Math.sin(swing * Math.PI);
            if (type == 1) {
                pose.mulPose(new Matrix4f().rotationY(side * swing * (float) (Math.PI * 2)));
            } else if (type == 2) {
                pose.translate(-side * 0.2f * wave * power, 0.1f * wave * power, -0.4f * wave * power);
            } else {
                pose.mulPose(new Matrix4f().rotationZ(side * wave * power));
            }
        }
        pose.translate(-side * 0.56f, 0.52f, 0.72f);
    }
}
