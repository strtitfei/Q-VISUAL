package dev.qvisual.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class QVisualClient implements ClientModInitializer {
    public static final String MOD_ID = "qvisual";
    private static final Logger LOGGER = LoggerFactory.getLogger("Q VISUAL");

    @Override
    public void onInitializeClient() {
        LOGGER.info("Q VISUAL initialized");
    }
}
