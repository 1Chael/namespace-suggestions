package dev.namespacesuggestions.client.mixin;

import dev.namespacesuggestions.client.ClearBlindRequests;
import dev.namespacesuggestions.logic.FallbackPlanner;
import dev.namespacesuggestions.logic.LocateQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.namespacesuggestions.logic.Ranker;
import dev.namespacesuggestions.logic.Settings;
import java.util.List;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {
    @Shadow @Final private EditBox input;
    @Shadow @Final private Minecraft minecraft;

    @WrapOperation(method = "updateCommandInfo", at = @At(value = "INVOKE",
        target = "Lcom/mojang/brigadier/CommandDispatcher;getCompletionSuggestions(Lcom/mojang/brigadier/ParseResults;I)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Suggestions> namespaceSuggestions$locate(
            CommandDispatcher<ClientSuggestionProvider> dispatcher, ParseResults<ClientSuggestionProvider> parse,
            int cursor, Operation<CompletableFuture<Suggestions>> original) {
        var vanilla = original.call(dispatcher, parse, cursor);
        var config = Settings.CONFIG;
        String value = input.getValue();
        if (!config.enabled() || !config.askServerFallback() || cursor < 0 || cursor > value.length()
            || minecraft.player == null) return vanilla;
        String command = value.substring(0, cursor);
        int start = LocateQuery.argumentStart(command);
        if (start < 0) return vanilla;
        var provider = (ClearBlindRequests) minecraft.player.connection.getSuggestionsProvider();
        var server = provider.namespaceSuggestions$requestFresh(command);
        var plan = FallbackPlanner.plan(command);
        if (plan != null) {
            server = server.thenCombine(provider.namespaceSuggestions$request(plan.blind()),
                (result, blind) -> FallbackPlanner.merge(command, plan, result, blind, config));
        }
        var local = vanilla.handle((result, error) -> error == null ? result : FallbackPlanner.empty(command));
        var timeout = new CompletableFuture<Suggestions>();
        CompletableFuture.delayedExecutor(1500, TimeUnit.MILLISECONDS, minecraft)
            .execute(() -> timeout.complete(FallbackPlanner.empty(command)));
        return local.applyToEither(timeout, result -> result).thenCombine(server,
            (result, remote) -> FallbackPlanner.mergeRemote(command, start, result, remote));
    }

    @ModifyReturnValue(method = "sortSuggestions", at = @At("RETURN"))
    private List<Suggestion> namespaceSuggestions$rank(List<Suggestion> original, Suggestions suggestions) {
        String value = input.getValue();
        int end = Math.min(input.getCursorPosition(), value.length());
        int start = Math.min(suggestions.getRange().getStart(), end);
        return Ranker.rank(original, value.substring(start, end), Suggestion::getText, Settings.CONFIG);
    }
}
