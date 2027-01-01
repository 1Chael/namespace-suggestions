package dev.namespacesuggestions.logic;

import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public final class FallbackPlanner {
    private FallbackPlanner() {}
    public record Request(int start, String word, String blind) {}

    public static Request plan(String cmd) {
        int start = cmd.lastIndexOf(' ') + 1;
        if (start == 0 || start == cmd.length()) return null;
        String word = cmd.substring(start);
        int offset = word.startsWith("#") ? 1 : 0;
        if (offset == word.length()) return null;
        int colon = word.indexOf(':', offset);
        String prefix = offset == 1 ? "#" : "";
        if (colon >= 0) {
            if (colon == offset || colon == word.length() - 1) return null;
            for (int i = offset; i < colon; i++)
                if (!Matcher.pathChar(word.charAt(i)) || word.charAt(i) == '/') return null;
            prefix += word.substring(offset, colon + 1);
        }
        for (int i = colon < 0 ? offset : colon + 1; i < word.length(); i++)
            if (!Matcher.pathChar(word.charAt(i))) return null;
        return new Request(start, word, cmd.substring(0, start) + prefix);
    }

    public static Suggestions merge(String cmd, Request request, Suggestions vanilla, Suggestions blind) {
        return merge(cmd, request, vanilla, blind, Config.DEFAULT);
    }

    public static Suggestions merge(String cmd, Request request, Suggestions vanilla, Suggestions blind, Config config) {
        // Brigadier uses the shared empty range at zero when no candidates match.
        if (vanilla.getRange().getStart() != request.start()
            && !(vanilla.isEmpty() && vanilla.getRange().getStart() == 0)) return vanilla;
        var list = new ArrayList<>(vanilla.getList());
        Set<String> seen = new HashSet<>();
        for (Suggestion s : list) seen.add(s.getText());
        for (Suggestion s : blind.getList()) {
            String text = s.getText();
            if (s.getRange().getStart() != request.start() || !Matcher.idLike(text)) continue;
            boolean tag = request.word().startsWith("#");
            if (tag != text.startsWith("#")) continue;
            int colon = text.indexOf(':');
            String query = tag ? request.word().substring(1) : request.word();
            if (Matcher.matches(query, text.substring(tag ? 1 : 0, colon), text.substring(colon + 1), config.substring(), config.minimum())
                && seen.add(text)) list.add(new Suggestion(StringRange.between(request.start(), cmd.length()), text, s.getTooltip()));
        }
        return Suggestions.create(cmd, list);
    }

    public static Suggestions mergeRemote(String input, int start, Suggestions local, Suggestions remote) {
        if (remote.isEmpty() || remote.getRange().getStart() != start
            || remote.getRange().getEnd() > input.length()) return local;
        if (local.isEmpty()) return remote;
        return Suggestions.merge(input, java.util.List.of(local, remote));
    }

    public static Suggestions empty(String cmd) {
        return new Suggestions(StringRange.at(cmd.length()), java.util.List.of());
    }
}
