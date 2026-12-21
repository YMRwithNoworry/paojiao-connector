package org.kylepitcock.legacyconnector.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client entry point for Legacy Connector's settings and HUD. */
public final class LegacyConnectorClient {
    private LegacyConnectorClient() {}

    public static void register(ModContainer container) {
        CreditsOverlay.register();
        container.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory) (c, parent) -> new LegacyConnectorConfigScreen(parent));
    }
}
