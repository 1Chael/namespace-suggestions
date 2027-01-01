package dev.namespacesuggestions.logic;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

public record Config(boolean enabled, boolean substring, int minimum, boolean rankSuggestions,
                     boolean preferVanilla, boolean askServerFallback) {
    public static final Config DEFAULT = new Config(true, false, 3, true, true, true);

    public static Config read(Path file, Consumer<String> warning) {
        if (!Files.exists(file)) return DEFAULT;
        try {
            JsonObject o = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            String mode = o.has("matchMode") ? o.get("matchMode").getAsString() : "segment";
            if (!mode.equals("segment") && !mode.equals("substring")) throw new IllegalArgumentException("Unknown match mode");
            return new Config(bool(o, "enabled"), mode.equals("substring"),
                Math.max(2, o.has("substringMinLength") ? o.get("substringMinLength").getAsInt() : 3),
                bool(o, "rankSuggestions"), bool(o, "preferVanilla"), bool(o, "askServerFallback"));
        } catch (IOException | RuntimeException e) {
            warning.accept("Invalid namespace suggestions config; using defaults: " + e.getMessage());
            return DEFAULT;
        }
    }

    private static boolean bool(JsonObject o, String key) {
        if (!o.has(key)) return true;
        if (!o.get(key).isJsonPrimitive() || !o.getAsJsonPrimitive(key).isBoolean())
            throw new IllegalArgumentException("Expected boolean for " + key);
        return o.get(key).getAsBoolean();
    }
}
