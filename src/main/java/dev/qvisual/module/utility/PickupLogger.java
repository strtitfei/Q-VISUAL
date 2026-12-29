package dev.qvisual.module.utility;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PickupLogger {
    private static final String NAME = "Pickup Logger";

    private record Line(String text, long time) {}

    private static final List<Line> LOG = new ArrayList<>();
    private static Map<Item, Integer> counts = new HashMap<>();
    private static Object last;
    private static int wait;

    private PickupLogger() {}

    public static void register() {
        Modules.add("Utility", NAME,
                Modules.slider("log.x", "Позиція X %", 0, 90, 1),
                Modules.slider("log.y", "Позиція Y %", 0, 90, 45),
                Modules.slider("log.time", "Тривалість, с", 2, 20, 6));

        ClientTickEvents.END_CLIENT_TICK.register(PickupLogger::tick);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("qvisual", "pickups"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!Modules.enabled(NAME) || mc.player == null || mc.gui.hud.isHidden()) return;
            int x = g.guiWidth() * Modules.get("log.x", 1) / 100;
            int y = g.guiHeight() * Modules.get("log.y", 45) / 100;
            for (Line line : LOG) {
                g.fill(x, y, x + mc.font.width(line.text) + 8, y + 12, 0xB00B0B0D);
                g.text(mc.font, line.text, x + 4, y + 2, 0xFFF4F5FA, false);
                y += 13;
            }
        });
    }

    private static void tick(Minecraft mc) {
        var player = mc.player;
        if (player == null) {
            LOG.clear();
            last = null;
            return;
        }
        long now = System.currentTimeMillis();
        LOG.removeIf(line -> now - line.time > Modules.get("log.time", 6) * 1000L);

        Map<Item, Integer> current = new HashMap<>();
        Map<Item, String> names = new HashMap<>();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            current.merge(stack.getItem(), stack.getCount(), Integer::sum);
            names.putIfAbsent(stack.getItem(), stack.getHoverName().getString());
        }
        if (player != last) {
            last = player;
            wait = 40;
        }
        if (wait > 0) {
            wait--;
        } else if (mc.gui.screen() == null) {
            current.forEach((item, count) -> {
                int added = count - counts.getOrDefault(item, 0);
                if (added <= 0) return;
                LOG.add(new Line("+" + added + " " + names.get(item), now));
                if (LOG.size() > 6) LOG.remove(0);
            });
        }
        counts = current;
    }
}
