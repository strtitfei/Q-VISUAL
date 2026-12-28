package dev.qvisual.dynamicisland;

import dev.qvisual.config.IslandConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class IslandRenderer {
    private static final Style INTER = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("qvisual", "ui")));
    private static final Identifier TTF = Identifier.fromNamespaceAndPath("qvisual", "font/inter.ttf");

    public final IslandConfig config;
    public Boolean preview;

    private Style font = Style.EMPTY;
    private float progress, width, height;
    private long last = System.nanoTime();
    private int boundsX, boundsY, boundsW, boundsH;

    public IslandRenderer(IslandConfig config) {
        this.config = config;
    }

    public boolean contains(double mx, double my) {
        return mx >= boundsX && mx < boundsX + boundsW && my >= boundsY && my < boundsY + boundsH;
    }

    public int boundsX() { return boundsX; }
    public int boundsY() { return boundsY; }
    public int boundsW() { return boundsW; }

    private Component text(String value) {
        return Component.literal(value).withStyle(font);
    }

    private record Part(Component value, Component unit) {}

    public void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        boundsW = boundsH = 0;
        if (mc.player == null || mc.options.hideGui || (!config.enabled && preview == null)) return;

        // Якщо inter.ttf відсутній, замість квадратиків буде стандартний шрифт.
        font = mc.getResourceManager().getResource(TTF).isPresent() ? INTER : Style.EMPTY;

        boolean big = preview != null ? preview : config.expanded;
        long now = System.nanoTime();
        float k = 1f - (float) Math.exp(-Math.min(0.1, (now - last) / 1e9) * config.speed);
        last = now;
        progress += ((big ? 1f : 0f) - progress) * k;

        PlayerInfo info = mc.getConnection() == null ? null
                : mc.getConnection().getPlayerInfo(mc.player.getUUID());

        Component name = text(mc.player.getName().getString());
        List<Part> parts = new ArrayList<>();
        if (config.showPing) {
            parts.add(new Part(text(info == null ? "—" : String.valueOf(info.getLatency())), text(" ms")));
        }
        if (config.showFps) parts.add(new Part(text(String.valueOf(mc.getFps())), text(" FPS")));

        List<Component> lines = new ArrayList<>();
        var server = mc.getCurrentServer();
        lines.add(text("Сервер: " + (server != null ? server.name
                : mc.hasSingleplayerServer() ? "Одиночна гра" : "—")));
        if (mc.gameMode != null) lines.add(text("Режим: " + mc.gameMode.getPlayerMode().getName()));
        if (mc.getConnection() != null) {
            lines.add(text("Гравців: " + mc.getConnection().getOnlinePlayers().size()));
        }

        int content = 9 + 4 + mc.font.width(name);
        if (config.showLogo) content += 12 + 10;
        for (Part part : parts) content += 12 + mc.font.width(part.value) + mc.font.width(part.unit);

        int compactW = content + 22 + config.extraWidth;
        int bigW = compactW;
        for (Component line : lines) bigW = Math.max(bigW, mc.font.width(line) + 22);

        float targetW = big ? bigW : compactW;
        float targetH = big ? config.height + lines.size() * 12 + 5 : config.height;
        if (width == 0) {
            width = targetW;
            height = targetH;
        }
        width += (targetW - width) * k;
        height += (targetH - height) * k;
        int w = Math.round(width), h = Math.round(height);

        float s = config.scale;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        boundsW = Math.round(w * s);
        boundsH = Math.round(h * s);
        boundsX = Math.max(0, Math.min(screenW - boundsW, Math.round(config.x * screenW - boundsW / 2f)));
        boundsY = Math.max(0, Math.min(screenH - boundsH, Math.round(config.y * screenH)));

        var a = config.compact;
        var b = config.big;
        float gs = (float) mc.getWindow().getGuiScale();
        float p = gs * s;
        int pw = Math.round(w * p), ph = Math.round(h * p);
        float radius = Math.min(config.height / 2f * p, ph / 2f);
        int line = Math.max(1, Math.round(p * 0.5f));
        float startX = (w - content) / 2f;

        g.pose().pushMatrix();
        g.pose().translate(boundsX, boundsY);
        g.pose().scale(1f / gs, 1f / gs);
        shadow(g, pw, ph, radius, Math.round(2 * p), argb(mix(a.shadow, b.shadow), 0x000000));
        shape(g, pw, ph, radius, line,
                argb(mix(a.background, b.background), 0x2C3048),
                argb(mix(a.border, b.border), 0x6B7090));
        shape(g, pw, ph, radius, line, argb(mix(a.overlay, b.overlay), 0x8A8F99), 0);
        if (config.showLogo) {
            logo(g, startX * p, (config.height - 10) / 2f * p, p,
                    argb(mix(a.icon, b.icon), 0x8B5CF6));
        }
        g.pose().popMatrix();

        g.pose().pushMatrix();
        g.pose().translate(boundsX, boundsY);
        g.pose().scale(s, s);
        int white = argb(mix(a.text, b.text), 0xF4F5FA);
        int grey = argb(mix(a.text, b.text), 0x9A9FB8);
        int y = (config.height - 8) / 2;
        int x = Math.round(startX) + (config.showLogo ? 22 : 0);

        if (mix(a.icon, b.icon) > 0) {
            PlayerFaceRenderer.draw(g, mc.player.getSkin(), x, (config.height - 9) / 2, 9);
        }
        x += 13;
        g.drawString(mc.font, name, x, y, white, false);
        x += mc.font.width(name);
        for (Part part : parts) {
            x += 12;
            g.drawString(mc.font, part.value, x, y, white, false);
            x += mc.font.width(part.value);
            g.drawString(mc.font, part.unit, x, y, grey, false);
            x += mc.font.width(part.unit);
        }

        if (progress > 0.05f) {
            int lineColor = argb(mix(a.text, b.text) * progress, 0xB9BDD0);
            int ly = config.height + 1;
            for (Component row : lines) {
                if (ly + 10 <= h) g.drawString(mc.font, row, 11, ly, lineColor, false);
                ly += 12;
            }
        }
        g.pose().popMatrix();
    }

    private float mix(int compact, int big) {
        return compact + (big - compact) * progress;
    }

    private static int argb(float percent, int rgb) {
        int alpha = Math.max(0, Math.min(255, Math.round(percent * 2.55f)));
        return (alpha << 24) | rgb;
    }

    /** Значок Q: згладжене кільце з хвостиком. */
    private static void logo(GuiGraphics g, float ox, float oy, float p, int color) {
        float half = 0.75f * p;
        float cx = ox + 5.5f * p, cy = oy + 5f * p, radius = 4f * p;
        float ax = ox + 6.8f * p, ay = oy + 6.3f * p, side = 4f * p;
        for (int py = (int) oy; py <= oy + 11 * p; py++) {
            for (int px = (int) ox; px <= ox + 12 * p; px++) {
                float x = px + 0.5f, y = py + 0.5f;
                float ring = Math.abs((float) Math.hypot(x - cx, y - cy) - radius);
                float t = Math.max(0, Math.min(1, ((x - ax) + (y - ay)) / (2 * side)));
                float tail = (float) Math.hypot(x - ax - t * side, y - ay - t * side);
                pixel(g, px, py, color, half + 0.5f - Math.min(ring, tail));
            }
        }
    }

    private static float inset(float y, float h, float r) {
        float dy = y < r ? r - y : y > h - r ? y - (h - r) : 0;
        return dy <= 0 ? 0 : r - (float) Math.sqrt(Math.max(0, r * r - dy * dy));
    }

    private static void pixel(GuiGraphics g, int x, int y, int color, float coverage) {
        int alpha = Math.round((color >>> 24) * Math.max(0f, Math.min(1f, coverage)));
        if (alpha > 0) g.fill(x, y, x + 1, y + 1, (alpha << 24) | (color & 0xFFFFFF));
    }

    private static void span(GuiGraphics g, float l, float r, int y, int color) {
        if (r <= l || (color >>> 24) == 0) return;
        int il = (int) Math.ceil(l), ir = (int) Math.floor(r);
        if (ir < il) {
            pixel(g, ir, y, color, r - l);
            return;
        }
        if (il > l) pixel(g, il - 1, y, color, il - l);
        if (ir > il) g.fill(il, y, ir, y + 1, color);
        if (r > ir) pixel(g, ir, y, color, r - ir);
    }

    private static void shape(GuiGraphics g, int w, int h, float r, int t, int inner, int border) {
        // Без видимої рамки фон займає всю форму.
        if ((border >>> 24) == 0) t = 0;
        for (int row = 0; row < h; row++) {
            float py = row + 0.5f;
            float in = inset(py, h, r);
            if (row < t || row >= h - t) {
                span(g, in, w - in, row, border);
                continue;
            }
            float innerIn = t + inset(py - t, h - 2f * t, Math.max(0, r - t));
            if (t > 0) {
                span(g, in, innerIn, row, border);
                span(g, w - innerIn, w - in, row, border);
            }
            span(g, innerIn, w - innerIn, row, inner);
        }
    }

    private static void shadow(GuiGraphics g, int w, int h, float r, int off, int color) {
        for (int row = off; row < h + off; row++) {
            float s = inset(row - off + 0.5f, h, r);
            if (row >= h) {
                span(g, s, w - s, row, color);
            } else {
                float p = inset(row + 0.5f, h, r);
                span(g, s, Math.min(w - s, p), row, color);
                span(g, Math.max(s, w - p), w - s, row, color);
            }
        }
    }
}
