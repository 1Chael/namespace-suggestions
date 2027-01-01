package dev.namespacesuggestions;

import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.MixinEnvironment;
import static org.junit.jupiter.api.Assertions.*;

class InjectedSuggestionsTest {
    @Test void realResourceAndStringHooks() {
        var id = Identifier.fromNamespaceAndPath("custom_mod", "crystal_forest");
        var found = new ArrayList<Identifier>();
        SharedSuggestionProvider.filterResources(List.of(id), "crystal_forest", Function.identity(), found::add);
        assertEquals(List.of(id), found);
        var suggestions = SharedSuggestionProvider.suggest(List.of(id.toString()),
            new SuggestionsBuilder("crystal_forest", 0)).join();
        assertEquals("custom_mod:crystal_forest", suggestions.getList().getFirst().getText());
    }

    @Test void auditMixins() {
        MixinEnvironment.getCurrentEnvironment().audit();
    }
}
