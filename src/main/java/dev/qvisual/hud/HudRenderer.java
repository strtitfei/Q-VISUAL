package dev.qvisual.hud;

import dev.qvisual.config.HudConfig;
import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

import java.util.*;

public final class HudRenderer {
    private static final Style INTER = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("qvisual", "ui")));
    private static final Identifier TTF = Identifier.fromNamespaceAndPath("qvisual", "font/inter.ttf");

    // Матове скло: колір та максимальна щільність кожного шару.
    private static final int GLASS = 0x596074, GLASS_ALPHA = 190;
    private static final int RIM_ALPHA = 75, SHEEN_ALPHA = 14, GRAIN_ALPHA = 22;
    private static final int MUTED = 0xD3D6E0;

    private record Row(ItemStack icon, String value) {}

    public final HudConfig config;
    public boolean editing;
    private final Map<Widget, int[]> bounds = new EnumMap<>(Widget.class);
    private Style font = Style.EMPTY;
    private LivingEntity target;
    private long targetTime;

    public HudRenderer(HudConfig config) {
        this.config = config;
    }

    public HudConfig.Element element(Widget widget) {
        return config.elements.computeIfAbsent(widget.name(), name -> {
            HudConfig.Element e = new HudConfig.Element();
            e.x = widget.x;
            e.y = widget.y;
            return e;
        });
    }

    public Widget at(double mx, double my) {
        for (var entry : bounds.entrySet()) {
            int[] b = entry.getValue();
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) return entry.getKey();
        }
        return null;
    }

    public int[] bounds(Widget widget) {
        return bounds.get(widget);
    }

    private Component text(String value) {
        return Component.literal(value).withStyle(font);
    }

    public void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        bounds.clear();
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        font = mc.getResourceManager().getResource(TTF).isPresent() ? INTER : Style.EMPTY;
        updateTarget(mc);

        for (Widget widget : Widget.values()) {
            HudConfig.Element e = element(widget);
            if (!e.enabled || (!editing && e.hideInChat && mc.gui.screen() instanceof ChatScreen)) continue;
            if (widget == Widget.TARGET) {
                drawTarget(g, mc, e);
            } else {
                drawList(g, mc, widget, e);
            }
        }
    }

    private void updateTarget(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living && !living.isInvisible()) {
            target = living;
            targetTime = now;
        }
        if (target != null && (now - targetTime > 1500 || !target.isAlive()
                || target.isInvisible() || target.level() != mc.level)) {
            target = null;
        }
    }

    private static int alpha(int max, int percent, int rgb) {
        return (max * percent / 100 << 24) | rgb;
    }

    /** Малює матову панель і залишає матрицю в координатах віджета. */
    private void begin(GuiGraphicsExtractor g, Minecraft mc, Widget widget, HudConfig.Element e,
                       int w, int h) {
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        int bw = Math.round(w * e.scale), bh = Math.round(h * e.scale);
        int x = Math.max(0, Math.min(sw - bw, Math.round(e.x * sw)));
        int y = Math.max(0, Math.min(sh - bh, Math.round(e.y * sh)));
        bounds.put(widget, new int[]{x, y, bw, bh});

        float gs = (float) mc.getWindow().getGuiScale();
        float p = gs * e.scale;
        int pw = Math.round(w * p), ph = Math.round(h * p);
        float radius = 9 * p;
        int percent = e.background;

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / gs, 1f / gs);
        IslandRenderer.shape(g, pw, ph, radius, 0, alpha(GLASS_ALPHA, percent, GLASS), 0);
        int top = Math.min(ph, Math.round(22 * p));
        IslandRenderer.shape(g, pw, top, Math.min(radius, top / 2f), 0,
                alpha(SHEEN_ALPHA, percent, 0xFFFFFF), 0);
        IslandRenderer.shape(g, pw, ph, radius, Math.max(1, Math.round(p * 0.6f)), 0,
                alpha(RIM_ALPHA, percent, 0xFFFFFF));
        g.pose().popMatrix();

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(e.scale, e.scale);
        grain(g, w, h, percent);
    }

    /** Дрібна нерухома зернистість, що робить скло матовим. */
    private static void grain(GuiGraphicsExtractor g, int w, int h, int percent) {
        int color = alpha(GRAIN_ALPHA, percent, 0xFFFFFF);
        for (int gy = 4; gy < h - 4; gy += 4) {
            for (int gx = 4; gx < w - 4; gx += 8) {
                int noise = (gx * 73856093) ^ (gy * 19349663);
                int ox = gx + Math.floorMod(noise, 7), oy = gy + Math.floorMod(noise >> 5, 3);
                if (ox < w - 4) g.fill(ox, oy, ox + 1, oy + 1, color);
            }
        }
    }

    private static int color(HudConfig.Element e, int rgb) {
        return (Math.round(e.text * 2.55f) << 24) | (rgb & 0xFFFFFF);
    }

    private void drawList(GuiGraphicsExtractor g, Minecraft mc, Widget widget, HudConfig.Element e) {
        List<Row> rows = rows(mc, widget);
        if (rows.isEmpty() && !editing) return;

        List<Component> texts = new ArrayList<>();
        int w = mc.font.width(text(widget.label)), h = 20;
        for (Row row : rows) {
            Component value = text(row.value);
            texts.add(value);
            w = Math.max(w, mc.font.width(value) + (row.icon.isEmpty() ? 0 : 20));
            h += row.icon.isEmpty() ? 12 : 17;
        }
        begin(g, mc, widget, e, w + 16, h);
        g.text(mc.font, text(widget.label), 8, 6, color(e, MUTED), false);
        int y = 17;
        for (int i = 0; i < rows.size(); i++) {
            ItemStack icon = rows.get(i).icon;
            if (!icon.isEmpty()) g.item(icon, 8, y);
            g.text(mc.font, texts.get(i), icon.isEmpty() ? 8 : 28,
                    y + (icon.isEmpty() ? 2 : 4), color(e, e.color), false);
            y += icon.isEmpty() ? 12 : 17;
        }
        g.pose().popMatrix();
    }

    private void drawTarget(GuiGraphicsExtractor g, Minecraft mc, HudConfig.Element e) {
        LivingEntity shown = target != null ? target : editing ? mc.player : null;
        if (shown == null) return;

        Component name = text(Modules.enabled("Streamer Mode")
                ? "Гравець" : shown.getName().getString());
        Component hp = text(String.format("%.1f HP  ·  %.1f м",
                shown.getHealth(), mc.player.distanceTo(shown)));
        int textX = shown instanceof AbstractClientPlayer ? 40 : 8;
        int w = Math.max(130, textX + Math.max(mc.font.width(name), mc.font.width(hp)) + 8);

        begin(g, mc, Widget.TARGET, e, w, 40);
        if (shown instanceof AbstractClientPlayer player && e.text > 0) {
            PlayerFaceExtractor.extractRenderState(g, player.getSkin(), 7, 6, 28);
        }
        g.text(mc.font, name, textX, 7, color(e, e.color), false);
        g.text(mc.font, hp, textX, 19, color(e, MUTED), false);
        float part = Math.max(0, Math.min(1, shown.getHealth() / shown.getMaxHealth()));
        g.fill(textX, 31, w - 8, 34, color(e, 0x2A2D38));
        g.fill(textX, 31, textX + Math.round((w - 8 - textX) * part), 34, color(e, 0xF4F5FA));
        g.pose().popMatrix();
    }

    private List<Row> rows(Minecraft mc, Widget widget) {
        var player = mc.player;
        List<Row> rows = new ArrayList<>();
        if (widget == Widget.ARMOR) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.isEmpty()) continue;
                rows.add(new Row(stack, stack.isDamageableItem()
                        ? String.valueOf(stack.getMaxDamage() - stack.getDamageValue()) : "∞"));
            }
        } else if (widget == Widget.COOLDOWNS) {
            Set<Item> seen = new HashSet<>();
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.isEmpty() || !seen.add(stack.getItem())) continue;
                float left = player.getCooldowns().getCooldownPercent(stack, 0);
                if (left > 0) rows.add(new Row(stack, (int) Math.ceil(left * 100) + "%"));
            }
        } else if (widget == Widget.POTION) {
            for (MobEffectInstance effect : player.getActiveEffects()) {
                int sec = effect.getDuration() / 20;
                String time = effect.isInfiniteDuration() ? "∞"
                        : String.format("%d:%02d", sec / 60, sec % 60);
                rows.add(new Row(ItemStack.EMPTY, effect.getEffect().value().getDisplayName().getString()
                        + " " + (effect.getAmplifier() + 1) + "   " + time));
            }
        }
        return rows;
    }
}
