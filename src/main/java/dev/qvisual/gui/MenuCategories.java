package dev.qvisual.gui;

/** Категорії меню та розподіл модулів по них. */
public final class MenuCategories {
    public static final String[] IDS =
            {"All", "HUD", "Visuals", "Utility", "Combat", "HolyWorld", "Settings"};
    public static final String[] TITLES =
            {"Все", "HUD", "Візуали", "Утиліти", "Бій", "HolyWorld", "Конфіги"};
    public static final int[] DOTS =
            {0xFFF4F5FA, 0xFF38BDF8, 0xFFC084FC, 0xFF34D399, 0xFFF87171, 0xFFFBBF24, 0xFF9CA3AF};

    private MenuCategories() {}

    public static String of(String name, String fallback) {
        return switch (name) {
            case "Target ESP", "Hit Sound", "Hit Bubble", "Hit Color", "Particles",
                 "FX Вибух удару" -> "Combat";
            case "Totem Tracker", "Pickup Logger", "Module Status" -> "HUD";
            case "Lock Slot", "Item Scroller", "Predictions", "Zoom (C)", "Item Highlighter",
                 "Streamer Mode", "Auto Respawn" -> "Utility";
            case "Custom Hand" -> "Visuals";
            default -> fallback;
        };
    }
}
