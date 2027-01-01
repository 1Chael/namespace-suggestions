package dev.namespacesuggestions.client;

public interface ClearBlindRequests {
    java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions>
        namespaceSuggestions$request(String command);
    java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions>
        namespaceSuggestions$requestFresh(String command);
    void namespaceSuggestions$clear();
}
