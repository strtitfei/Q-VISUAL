package dev.qvisual.dynamicisland;

import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import dev.qvisual.module.Modules;
import dev.qvisual.module.visual.Visuals;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Notifications {
    public static final class Notice {
        public final ItemStack icon;
        private final String name;
        private int count;

        private Notice(ItemStack icon, String name, int count) {
            this.icon = icon;
            this.name = name;
            this.count = count;
        }

        public String text() {
            return icon.isEmpty() ? name : "+" + count + "  " + name;
        }
    }

    private static final String STATUS = "Module Status";

    private final IslandRenderer island;
    private final HudRenderer hud;
    private final ArrayDeque<Notice> queue = new ArrayDeque<>();
    private final Map<String, Boolean> states = new HashMap<>();
    private Map<Item, Integer> counts = new HashMap<>();
    private Notice current;
    private long start;
    private LocalPlayer last;
    private int wait;

    private Notifications(IslandRenderer island, HudRenderer hud) {
        this.island = island;
        this.hud = hud;
    }

    public static void register(IslandRenderer island, HudRenderer hud) {
        Notifications notifications = new Notifications(island, hud);
        island.notifications = notifications;
        ClientTickEvents.END_CLIENT_TICK.register(notifications::tick);
    }

    private long duration() {
        return Math.max(1, Math.min(10, island.config.noticeSeconds)) * 1000L;
    }

    Notice current() {
        long now = System.currentTimeMillis();
        if (current != null && now - start > duration()) current = null;
        if (current == null && !queue.isEmpty()) {
            current = queue.poll();
            start = now;
        }
        if (current == null && Modules.enabled(STATUS)) return status();
        return current;
    }

    /** Постійний рядок з увімкненими модулями, коли сповіщень немає. */
    private Notice status() {
        var names = states.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .filter(n -> !n.equals(STATUS) && !n.equals("Dynamic Island"))
                .sorted()
                .toList();
        if (names.isEmpty()) return null;
        String list = String.join(", ", names.subList(0, Math.min(3, names.size())));
        if (names.size() > 3) list += "  +" + (names.size() - 3);
        return new Notice(ItemStack.EMPTY, list, 0);
    }

    float alpha() {
        if (current == null) return 1f;
        long age = System.currentTimeMillis() - start;
        return Math.max(0, Math.min(1, Math.min(age / 200f, (duration() - age) / 300f)));
    }

    private void push(Notice notice) {
        if (!island.config.showNotices) return;
        if (queue.size() >= 8) queue.poll();
        queue.add(notice);
    }

    private void module(String name, boolean on) {
        Boolean before = states.put(name, on);
        if (before != null && before != on) {
            push(new Notice(ItemStack.EMPTY, name + (on ? " увімкнено" : " вимкнено"), 0));
        }
    }

    private void tick(Minecraft mc) {
        for (var f : Modules.all()) {
            module(f.name(), f.on().getAsBoolean());
        }
        var v = Visuals.data();
        module("Приціл", v.crosshair);
        module("Підсвітка блоків", v.outline);
        module("Time Changer", v.time);
        module("Trails", v.trails);
        module("Auto Respawn", v.autoRespawn);
        module("Hit Sound", v.hitSound);
        module("Hit Bubble", v.hitBubble);
        module("Dynamic Island", island.config.enabled);
        for (Widget widget : Widget.values()) {
            module(widget.label, hud.element(widget).enabled);
        }

        var player = mc.player;
        if (player == null) {
            last = null;
            queue.clear();
            current = null;
            return;
        }

        Map<Item, Integer> now = new LinkedHashMap<>();
        Map<Item, ItemStack> samples = new HashMap<>();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            now.merge(stack.getItem(), stack.getCount(), Integer::sum);
            samples.putIfAbsent(stack.getItem(), stack);
        }

        if (player != last) {
            last = player;
            wait = 40;
        }
        if (wait > 0 || (mc.gui.screen() != null && !(mc.gui.screen() instanceof ChatScreen))) {
            if (wait > 0) wait--;
            counts = now;
            return;
        }

        now.forEach((item, count) -> {
            int added = count - counts.getOrDefault(item, 0);
            if (added > 0) pickup(samples.get(item), added);
        });
        counts = now;
    }

    private void pickup(ItemStack stack, int added) {
        if (current != null && current.icon.is(stack.getItem())) {
            current.count += added;
            return;
        }
        for (Notice notice : queue) {
            if (notice.icon.is(stack.getItem())) {
                notice.count += added;
                return;
            }
        }
        push(new Notice(stack.copy(), stack.getHoverName().getString(), added));
    }
}
