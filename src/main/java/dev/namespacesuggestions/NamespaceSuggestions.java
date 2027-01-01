package dev.namespacesuggestions;

import dev.namespacesuggestions.logic.Settings;
import net.fabricmc.api.ModInitializer;

public final class NamespaceSuggestions implements ModInitializer {
    @Override
    public void onInitialize() {
        Settings.CONFIG.enabled();
    }
}
