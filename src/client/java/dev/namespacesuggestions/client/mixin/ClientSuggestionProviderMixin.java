package dev.namespacesuggestions.client.mixin;

import dev.namespacesuggestions.client.*;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.namespacesuggestions.logic.FallbackPlanner;
import dev.namespacesuggestions.logic.Settings;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientSuggestionProvider.class)
public abstract class ClientSuggestionProviderMixin implements ClearBlindRequests {
    @Shadow @Final private ClientPacketListener connection;
    @Shadow @Final private Minecraft minecraft;
    @Unique private final BlindRequests namespaceSuggestions$blind = new BlindRequests();

    @Override
    public CompletableFuture<Suggestions> namespaceSuggestions$request(String command) {
        return namespaceSuggestions$blind.request(command, minecraft,
            (id, text) -> connection.send(new ServerboundCommandSuggestionPacket(id, text)));
    }

    @Override
    public CompletableFuture<Suggestions> namespaceSuggestions$requestFresh(String command) {
        return namespaceSuggestions$blind.requestFresh(command, minecraft,
            (id, text) -> connection.send(new ServerboundCommandSuggestionPacket(id, text)));
    }

    @Inject(method = "customSuggestion", at = @At("RETURN"), cancellable = true)
    private void namespaceSuggestions$request(CommandContext<?> context,
            CallbackInfoReturnable<CompletableFuture<Suggestions>> cir) {
        var config = Settings.CONFIG;
        if (!config.enabled() || !config.askServerFallback()) return;
        String command = context.getInput();
        var request = FallbackPlanner.plan(command);
        if (request == null) return;
        var blind = namespaceSuggestions$blind.request(request.blind(), minecraft,
            (id, text) -> connection.send(new ServerboundCommandSuggestionPacket(id, text)));
        cir.setReturnValue(cir.getReturnValue().thenCombine(blind,
            (vanilla, extra) -> FallbackPlanner.merge(command, request, vanilla, extra, config)));
    }

    @Inject(method = "completeCustomSuggestions", at = @At("HEAD"), cancellable = true)
    private void namespaceSuggestions$complete(int id, Suggestions suggestions, CallbackInfo ci) {
        if (id < -1) {
            namespaceSuggestions$blind.complete(id, suggestions);
            ci.cancel();
        }
    }

    @Override
    public void namespaceSuggestions$clear() { namespaceSuggestions$blind.clear(); }
}
