package dev.namespacesuggestions.client;

import com.mojang.brigadier.suggestion.Suggestions;
import dev.namespacesuggestions.logic.FallbackPlanner;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

public final class BlindRequests {
    private record Cached(long created, CompletableFuture<Suggestions> future) {}
    private final Map<String, Cached> cache = new HashMap<>();
    private final Map<Integer, CompletableFuture<Suggestions>> pending = new HashMap<>();
    private int nextId = -2;

    public CompletableFuture<Suggestions> request(String command, Executor client, BiConsumer<Integer, String> send) {
        return request(command, client, send, true);
    }

    public CompletableFuture<Suggestions> requestFresh(String command, Executor client, BiConsumer<Integer, String> send) {
        return request(command, client, send, false);
    }

    private CompletableFuture<Suggestions> request(String command, Executor client,
            BiConsumer<Integer, String> send, boolean useCache) {
        long now = System.nanoTime();
        cache.values().removeIf(c -> now - c.created() >= TimeUnit.SECONDS.toNanos(5));
        Cached cached = cache.get(command);
        if (useCache && cached != null) return cached.future();
        if (useCache && cache.size() >= 32) return CompletableFuture.completedFuture(FallbackPlanner.empty(command));
        int id = nextId;
        nextId = nextId == Integer.MIN_VALUE ? -2 : nextId - 1;
        CompletableFuture<Suggestions> future = new CompletableFuture<>();
        pending.put(id, future);
        if (useCache) cache.put(command, new Cached(now, future));
        CompletableFuture.delayedExecutor(1500, TimeUnit.MILLISECONDS, client).execute(() -> {
            CompletableFuture<Suggestions> waiting = pending.remove(id);
            if (waiting != null) waiting.complete(FallbackPlanner.empty(command));
        });
        send.accept(id, command);
        return future;
    }

    public void complete(int id, Suggestions suggestions) {
        CompletableFuture<Suggestions> future = pending.remove(id);
        if (future != null) future.complete(suggestions);
    }

    public void clear() {
        pending.forEach((id, future) -> future.cancel(false));
        pending.clear();
        cache.clear();
    }
}
