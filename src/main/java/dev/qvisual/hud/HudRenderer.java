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

    private void begin(GuiGraphicsExtractor g, Minecraft mc, Widget widget, HudConfig.Element e,
                       int w, int h) {
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        int bw = Math.round(w * e.scale), bh = Math.round(h * e.scale);
        int x = Math.max(0, Math.min(sw - bw, Math.round(e.x * sw)));
        int y = Math.max(0, Math.min(sh - bh, Math.round(e.y * sh)));
        bounds.put(widget, new int[]{x, y, bw, bh});

        float gs = (float) mc.getWindow().getGuiScale();
        float p = gs * e.scale;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / gs, 1f / gs);
        IslandRenderer.shape(g, Math.round(w * p), Math.round(h * p), 8 * p, 0,
                (Math.round(e.background * 2.55f) << 24) | 0x0B0B0D, 0);
        g.pose().popMatrix();

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(e.scale, e.scale);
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
        g.text(mc.font, text(widget.label), 8, 6, color(e, 0x9A9CA3), false);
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
        g.text(mc.font, hp, textX, 19, color(e, 0x9A9CA3), false);
        float part = Math.max(0, Math.min(1, shown.getHealth() / shown.getMaxHealth()));
        g.fill(textX, 31, w - 8, 34, color(e, 0x2A2A2E));
        g.fill(textX, 31, textX + Math.round((w - 8 - textX) * part), 34, color(e, 0xB8BCC4));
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
