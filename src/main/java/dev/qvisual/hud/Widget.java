package dev.qvisual.hud;

public enum Widget {
    ARMOR("Armor", 0.01f, 0.30f),
    COOLDOWNS("Cooldowns", 0.01f, 0.70f),
    POTION("Potion", 0.82f, 0.25f),
    TARGET("Target HUD", 0.58f, 0.55f);

    public final String label;
    public final float x, y;

    Widget(String label, float x, float y) {
        this.label = label;
        this.x = x;
        this.y = y;
    }
}
