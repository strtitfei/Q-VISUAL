package dev.qvisual.dynamicisland;

import dev.qvisual.config.IslandConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.ArrayList;
import java.util.List;

public final class IslandRenderer {
    public final IslandConfig config;
    /** null = звичайний режим; інакше режим попереднього перегляду. */
    public Boolean preview;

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

    public void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        boundsW = boundsH = 0;
        if (mc.player == null || mc.options.hideGui || (!config.enabled && preview == null)) return;

        boolean big = preview != null ? preview : config.expanded;
        long now = System.nanoTime();
        float k = 1f - (float) Math.exp(-Math.min(0.1, (now - last) / 1e9) * config.speed);
        last = now;
        progress += ((big ? 1f : 0f) - progress) * k;

        PlayerInfo info = mc.getConnection() == null ? null
                : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        String ping = info == null ? "—" : info.getLatency() + " ms";

        StringBuilder header = new StringBuilder();
        if (config.showFps) header.append(mc.getFps()).append(" FPS");
        if (config.showPing) header.append(header.isEmpty() ? "" : "  ·  ").append(ping);

        List<String> lines = new ArrayList<>();
        var server = mc.getCurrentServer();
        lines.add("Сервер: " + (server != null ? server.name
                : mc.hasSingleplayerServer() ? "Одиночна гра" : "—"));
        if (mc.gameMode != null) lines.add("Режим: " + mc.gameMode.getPlayerMode().getName());
        if (mc.getConnection() != null) lines.add("Гравців: " + mc.getConnection().getOnlinePlayers().size());

        int logoW = config.showLogo ? mc.font.width("Q") + (header.isEmpty() ? 0 : 6) : 0;
        int compactW = 16 + logoW + mc.font.width(header.toString()) + config.extraWidth;
        int bigW = compactW;
        for (String line : lines) bigW = Math.max(bigW, mc.font.width(line) + 16);

        float targetW = big ? bigW : compactW;
        float targetH = big ? config.height + lines.size() * 11 + 4 : config.height;
        if (width == 0) {
            width = targetW;
            height = targetH;
        }
        width += (targetW - width) * k;
        height += (targetH - height) * k;
        int w = Math.round(width), h = Math.round(height);

        float s = config.scale;
        boundsW = Math.round(w * s);
        boundsH = Math.round(h * s);
        boundsX = Math.max(0, Math.min(mc.getWindow().getGuiScaledWidth() - boundsW,
                Math.round(config.x * mc.getWindow().getGuiScaledWidth() - boundsW / 2f)));
        boundsY = Math.max(0, Math.min(mc.getWindow().getGuiScaledHeight() - boundsH,
                Math.round(config.y * mc.getWindow().getGuiScaledHeight())));

        var a = config.compact;
        var b = config.big;
        g.pose().pushMatrix();
        g.pose().translate(boundsX, boundsY);
        g.pose().scale(s, s);

        panel(g, w, h,
                argb(mix(a.background, b.background), 0x141416),
                argb(mix(a.border, b.border), 0xB8BCC4),
                argb(mix(a.shadow, b.shadow), 0x000000),
                argb(mix(a.overlay, b.overlay), 0x8A8F99));

        int textY = (config.height - 8) / 2;
        int textX = (w - logoW - mc.font.width(header.toString())) / 2;
        int iconColor = argb(mix(a.icon, b.icon), 0xE4E6EA);
        int textColor = argb(mix(a.text, b.text), 0xF2F2F2);
        if (config.showLogo) g.drawString(mc.font, "Q", textX, textY, iconColor, false);
        g.drawString(mc.font, header.toString(), textX + logoW, textY, textColor, false);

        if (progress > 0.05f) {
            int lineColor = argb(mix(a.text, b.text) * progress, 0xC4C7CD);
            int y = config.height;
            for (String line : lines) {
                if (y + 9 <= h) g.drawString(mc.font, line, 8, y, lineColor, false);
                y += 11;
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

    private static int inset(int y, int h, int r) {
        double dy = y < r ? r - y - 0.5 : y >= h - r ? y - (h - r) + 0.5 : 0;
        return dy <= 0 ? 0 : (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    private static void span(GuiGraphics g, int l, int r, int y, int color) {
        if (r > l && (color >>> 24) != 0) g.fill(l, y, r, y + 1, color);
    }

    /** Шари малюються рядками: тінь не заходить під панель, рамка не накладається на фон. */
    private static void panel(GuiGraphics g, int w, int h, int bg, int border, int shadow, int overlay) {
        int r = Math.min(8, h / 2);
        for (int y = 3; y < h + 3; y++) {
            int sl = inset(y - 3, h, r), sr = w - sl;
            if (y >= h) {
                span(g, sl, sr, y, shadow);
            } else {
                int pl = inset(y, h, r), pr = w - pl;
                span(g, sl, Math.min(sr, pl), y, shadow);
                span(g, Math.max(sl, pr), sr, y, shadow);
            }
        }
        for (int y = 0; y < h; y++) {
            int l = inset(y, h, r), right = w - l;
            if (y == 0 || y == h - 1) {
                span(g, l, right, y, border);
                continue;
            }
            int edge = Math.max(1, Math.max(inset(y - 1, h, r), inset(y + 1, h, r)) - l);
            span(g, l, l + edge, y, border);
            span(g, right - edge, right, y, border);
            span(g, l + edge, right - edge, y, bg);
            span(g, l + edge, right - edge, y, overlay);
        }
    }
}
