package dev.namespacesuggestions.logic;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class Settings {
    private Settings() {}
    public static final Config CONFIG = Config.read(
        FabricLoader.getInstance().getConfigDir().resolve("namespace_suggestions.json"),
        message -> LoggerFactory.getLogger("namespace_suggestions").warn(message));
}
