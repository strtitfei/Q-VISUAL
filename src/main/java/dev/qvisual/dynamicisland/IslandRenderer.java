package dev.qvisual.dynamicisland;

import dev.qvisual.config.IslandConfig;
import dev.qvisual.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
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

    // Матове скло, таке саме, як у HUD.
    private static final int GLASS = 0x596074, GLASS_ALPHA = 190;
    private static final int RIM_ALPHA = 75, SHEEN_ALPHA = 14, GRAIN_ALPHA = 22;

    public final IslandConfig config;
    public Boolean preview;
    Notifications notifications;

    private Style font = Style.EMPTY;
    private float width, open;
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

    public void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        boundsW = boundsH = 0;
        if (mc.player == null || mc.gui.hud.isHidden() || (!config.enabled && preview == null)) return;

        font = mc.getResourceManager().getResource(TTF).isPresent() ? INTER : Style.EMPTY;

        long now = System.nanoTime();
        float k = 1f - (float) Math.exp(-Math.min(0.1, (now - last) / 1e9) * config.speed);
        last = now;

        PlayerInfo info = mc.getConnection() == null ? null
                : mc.getConnection().getPlayerInfo(mc.player.getUUID());

        Component name = text(Modules.enabled("Streamer Mode")
                ? "Streamer" : mc.player.getName().getString());
        List<Part> parts = new ArrayList<>();
        if (config.showPing) {
            parts.add(new Part(text(info == null ? "—" : String.valueOf(info.getLatency())), text(" ms")));
        }
        if (config.showFps) parts.add(new Part(text(String.valueOf(mc.getFps())), text(" FPS")));

        int content = 13 + mc.font.width(name);
        if (config.showLogo) content += 22;
        for (Part part : parts) content += 12 + mc.font.width(part.value) + mc.font.width(part.unit);

        Notifications.Notice notice = notifications == null ? null : notifications.current();
        Component message = notice == null ? null : text(notice.text());
        int iconW = notice == null || notice.icon.isEmpty() ? 0 : 16;

        float targetW = content + 22 + config.extraWidth;
        if (notice != null) targetW = Math.max(targetW, mc.font.width(message) + iconW + 30);
        if (width == 0) width = targetW;
        width += (targetW - width) * k;
        open += ((notice != null ? 1f : 0f) - open) * k;
        int w = Math.round(width), header = config.height;
        int h = header + Math.round(18 * open);

        float s = config.scale;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        boundsW = Math.round(w * s);
        boundsH = Math.round(h * s);
        boundsX = Math.max(0, Math.min(screenW - boundsW, Math.round(config.x * screenW - boundsW / 2f)));
        boundsY = Math.max(0, Math.min(screenH - boundsH, Math.round(config.y * screenH)));

        var a = config.compact;
        float gs = (float) mc.getWindow().getGuiScale();
        float p = gs * s;
        int pw = Math.round(w * p), ph = Math.round(h * p);
        float radius = Math.min(header / 2f * p, ph / 2f);
        int rimWidth = Math.max(1, Math.round(p * 0.6f));
        float startX = (w - content) / 2f;

        g.pose().pushMatrix();
        g.pose().translate(boundsX, boundsY);
        g.pose().scale(1f / gs, 1f / gs);
        shadow(g, pw, ph, radius, Math.round(2 * p), argb(a.shadow, 0x000000));
        shape(g, pw, ph, radius, 0, layer(GLASS_ALPHA, a.background, GLASS), 0);
        int top = Math.min(ph, Math.round(header * p));
        shape(g, pw, top, Math.min(radius, top / 2f), 0, layer(SHEEN_ALPHA, a.background, 0xFFFFFF), 0);
        shape(g, pw, ph, radius, 0, argb(a.overlay, 0x8A8F99), 0);
        // Повзунок "Рамка" може зробити кромку яскравішою за стандартну.
        int rim = Math.max(RIM_ALPHA * a.background / 100, Math.round(a.border * 2.55f));
        shape(g, pw, ph, radius, rimWidth, 0, (rim << 24) | 0xFFFFFF);
        if (config.showLogo) {
            logo(g, startX * p, (header - 10) / 2f * p, p, argb(a.icon, 0xF4F5FA));
        }
        g.pose().popMatrix();

        g.pose().pushMatrix();
        g.pose().translate(boundsX, boundsY);
        g.pose().scale(s, s);
        grain(g, w, h, a.background);

        int white = argb(a.text, 0xF4F5FA);
        int grey = argb(a.text, 0xD3D6E0);
        int y = (header - 8) / 2;
        int x = Math.round(startX) + (config.showLogo ? 22 : 0);

        if (a.icon > 0) {
            PlayerFaceExtractor.extractRenderState(g, mc.player.getSkin(), x, (header - 9) / 2, 9);
        }
        x += 13;
        g.text(mc.font, name, x, y, white, false);
        x += mc.font.width(name);
        for (Part part : parts) {
            x += 12;
            g.text(mc.font, part.value, x, y, white, false);
            x += mc.font.width(part.value);
            g.text(mc.font, part.unit, x, y, grey, false);
            x += mc.font.width(part.unit);
        }

        if (notice != null && open > 0.6f) {
            float fade = notifications.alpha();
            int nx = (w - mc.font.width(message) - iconW) / 2;
            if (iconW > 0 && fade > 0.5f) {
                g.pose().pushMatrix();
                g.pose().translate(nx, header);
                g.pose().scale(0.75f, 0.75f);
                g.item(notice.icon, 0, 0);
                g.pose().popMatrix();
            }
            g.text(mc.font, message, nx + iconW, header + 2, argb(a.text * fade, 0xF4F5FA), false);
        }
        g.pose().popMatrix();
    }

    private static int argb(float percent, int rgb) {
        int alpha = Math.max(0, Math.min(255, Math.round(percent * 2.55f)));
        return (alpha << 24) | rgb;
    }

    private static int layer(int max, int percent, int rgb) {
        return (max * percent / 100 << 24) | rgb;
    }

    /** Дрібна нерухома зернистість. Відступ з боків, щоб не виходити за заокруглення. */
    private static void grain(GuiGraphicsExtractor g, int w, int h, int percent) {
        int color = layer(GRAIN_ALPHA, percent, 0xFFFFFF);
        for (int gy = 4; gy < h - 4; gy += 4) {
            for (int gx = 9; gx < w - 9; gx += 8) {
                int noise = (gx * 73856093) ^ (gy * 19349663);
                int ox = gx + Math.floorMod(noise, 7), oy = gy + Math.floorMod(noise >> 5, 3);
                if (ox < w - 9) g.fill(ox, oy, ox + 1, oy + 1, color);
            }
        }
    }

    private static void logo(GuiGraphicsExtractor g, float ox, float oy, float p, int color) {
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

    private static void pixel(GuiGraphicsExtractor g, int x, int y, int color, float coverage) {
        int alpha = Math.round((color >>> 24) * Math.max(0f, Math.min(1f, coverage)));
        if (alpha > 0) g.fill(x, y, x + 1, y + 1, (alpha << 24) | (color & 0xFFFFFF));
    }

    private static void span(GuiGraphicsExtractor g, float l, float r, int y, int color) {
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

    public static void shape(GuiGraphicsExtractor g, int w, int h, float r, int t, int inner, int border) {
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

    private static void shadow(GuiGraphicsExtractor g, int w, int h, float r, int off, int color) {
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
