package dev.namespacesuggestions.client.mixin;

import dev.namespacesuggestions.client.*;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Shadow @Final private ClientSuggestionProvider suggestionsProvider;
    @Shadow @Final private ClientSuggestionProvider restrictedSuggestionsProvider;

    @Inject(method = "close", at = @At("HEAD"))
    private void namespaceSuggestions$close(CallbackInfo ci) {
        ((ClearBlindRequests) suggestionsProvider).namespaceSuggestions$clear();
        ((ClearBlindRequests) restrictedSuggestionsProvider).namespaceSuggestions$clear();
    }
}
