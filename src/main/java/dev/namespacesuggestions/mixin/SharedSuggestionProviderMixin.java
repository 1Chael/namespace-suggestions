package dev.namespacesuggestions.mixin;

import dev.namespacesuggestions.logic.Matcher;
import dev.namespacesuggestions.logic.Settings;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SharedSuggestionProvider.class)
public interface SharedSuggestionProviderMixin {
    @Inject(method = "filterResources(Ljava/lang/Iterable;Ljava/lang/String;Ljava/util/function/Function;Ljava/util/function/Consumer;)V",
        at = @At("HEAD"), cancellable = true)
    private static <T> void namespaceSuggestions$filter(Iterable<T> values, String query,
            Function<T, Identifier> id, Consumer<T> output, CallbackInfo ci) {
        var config = Settings.CONFIG;
        if (!config.enabled()) return;
        for (T value : values) {
            Identifier key = id.apply(value);
            String ns = key.getNamespace(), path = key.getPath();
            boolean vanilla = query.indexOf(':') >= 0
                ? SharedSuggestionProvider.matchesSubStr(query, key.toString())
                : SharedSuggestionProvider.matchesSubStr(query, ns) || SharedSuggestionProvider.matchesSubStr(query, path);
            if (vanilla || Matcher.matches(query, ns, path, config.substring(), config.minimum())) output.accept(value);
        }
        ci.cancel();
    }

    @Inject(method = "matchesSubStr", at = @At("RETURN"), cancellable = true)
    private static void namespaceSuggestions$strings(String query, String input, CallbackInfoReturnable<Boolean> cir) {
        var config = Settings.CONFIG;
        if (cir.getReturnValueZ() || !config.enabled() || query.indexOf(':') >= 0 || !Matcher.idLike(input)) return;
        boolean tag = input.startsWith("#");
        if (tag != query.startsWith("#")) return;
        int colon = input.indexOf(':');
        String q = tag ? query.substring(1) : query;
        if (Matcher.matches(q, input.substring(tag ? 1 : 0, colon), input.substring(colon + 1),
                config.substring(), config.minimum())) cir.setReturnValue(true);
    }
}
