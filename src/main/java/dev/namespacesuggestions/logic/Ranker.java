package dev.namespacesuggestions.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

public final class Ranker {
    private Ranker() {}

    private static String strip(String s) {
        return s.startsWith("#") || s.startsWith("!") ? s.substring(1) : s;
    }

    public static int tier(String query, String candidate) {
        String q = Matcher.lower(strip(query)), id = Matcher.lower(strip(candidate));
        int colon = id.indexOf(':');
        if (colon < 0) return 4;
        String ns = id.substring(0, colon), path = id.substring(colon + 1);
        if (id.equals(q) || path.equals(q)) return 0;
        if (path.startsWith(q) || q.indexOf(':') >= 0 && id.startsWith(q)) return 1;
        if (ns.startsWith(q)) return 2;
        if (Matcher.segment(q, path)) return 3;
        return 4;
    }

    public static <T> List<T> rank(List<T> input, String query, Function<T, String> text, Config config) {
        if (!config.enabled() || !config.rankSuggestions() || strip(query).isEmpty()
            || input.stream().noneMatch(v -> Matcher.idLike(text.apply(v).startsWith("!")
                ? text.apply(v).substring(1) : text.apply(v)))) return input;
        List<T> out = new ArrayList<>(input);
        out.sort(Comparator.<T>comparingInt(v -> tier(query, text.apply(v)))
            .thenComparingInt(v -> config.preferVanilla() && strip(text.apply(v)).startsWith("minecraft:") ? 0 : 1));
        return out;
    }
}
