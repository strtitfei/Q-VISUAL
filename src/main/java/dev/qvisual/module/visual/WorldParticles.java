package dev.qvisual.module.visual;

import dev.qvisual.module.Modules;

/** Лише пункт меню. Самі вогники малює Fx. */
public final class WorldParticles {
    private WorldParticles() {}

    public static void register() {
        Modules.add("Visuals", "World Particles",
                Modules.slider("wp.count", "Кількість", 1, 8, 3),
                Modules.choice("wp.type", "Колір", Fx.COLOR_NAMES));
    }
}
