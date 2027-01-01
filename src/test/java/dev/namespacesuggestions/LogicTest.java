package dev.namespacesuggestions;

import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.namespacesuggestions.logic.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LogicTest {
    @TempDir Path dir;

    @Test void matching() {
        assertTrue(Matcher.matches("CRYSTAL_FOREST", "custom_mod", "crystal_forest", false, 3));
        assertTrue(Matcher.matches("custom_mod:forest", "custom_mod", "crystal_forest", false, 3));
        assertFalse(Matcher.matches("other:forest", "custom_mod", "crystal_forest", false, 3));
        for (String path : List.of("a/b", "a.b", "a_b"))
            assertTrue(Matcher.matches("b", "custom", path, false, 3));
        assertFalse(Matcher.matches("yst", "custom", "crystal", false, 3));
        assertTrue(Matcher.matches("yst", "custom", "crystal", true, 3));
        assertFalse(Matcher.matches("ys", "custom", "crystal", true, 3));
        assertTrue(Matcher.idLike("#custom:crystal_forest"));
        assertFalse(Matcher.idLike("crystal_forest"));
        assertFalse(Matcher.idLike("bad::id"));
    }

    @Test void superset() {
        for (String ns : List.of("minecraft", "custom_mod", "a.b"))
            for (String path : List.of("stone", "crystal_forest", "a/b.c"))
                for (String q : List.of("", "stone", "forest", "crystal_forest", "mod", "b", "c",
                        ns + ":stone", ns + ":forest", ns + ":crystal")) {
                    boolean vanilla = q.contains(":") ? Matcher.segment(q, ns + ":" + path)
                        : Matcher.segment(q, ns) || Matcher.segment(q, path);
                    if (vanilla) assertTrue(Matcher.matches(q, ns, path, false, 3), q);
                }
    }

    @Test void ranking() {
        assertEquals(0, Ranker.tier("stone", "minecraft:stone"));
        assertEquals(1, Ranker.tier("sto", "minecraft:stone"));
        assertEquals(2, Ranker.tier("custom", "custom_mod:stone"));
        assertEquals(3, Ranker.tier("forest", "custom:crystal_forest"));
        assertEquals(4, Ranker.tier("other", "custom:stone"));
        var input = List.of("custom:stone", "minecraft:stone", "other:stone");
        assertEquals(List.of("minecraft:stone", "custom:stone", "other:stone"),
            Ranker.rank(input, "stone", s -> s, Config.DEFAULT));
        assertEquals(input, Ranker.rank(input, "stone", s -> s, new Config(true, false, 3, true, false, true)));
        var words = List.of("z", "a");
        assertSame(words, Ranker.rank(words, "a", s -> s, Config.DEFAULT));
    }

    @Test void fallback() {
        assertNull(FallbackPlanner.plan("start"));
        assertEquals("function foo:", FallbackPlanner.plan("function foo:bar").blind());
        assertNull(FallbackPlanner.plan("function foo:"));
        assertNull(FallbackPlanner.plan("function foo:bar:baz"));
        assertNull(FallbackPlanner.plan("function "));
        var req = FallbackPlanner.plan("execute if biome ~ ~ ~ #forest");
        assertEquals("#", req.blind().substring(req.blind().length() - 1));
        String cmd = "function start";
        var plan = FallbackPlanner.plan(cmd);
        var range = StringRange.between(9, cmd.length());
        var original = new Suggestions(range, List.of(new Suggestion(range, "minecraft:start")));
        var blind = new Suggestions(range, List.of(new Suggestion(range, "minecraft:start"),
            new Suggestion(range, "custom:start"), new Suggestion(range, "custom:other")));
        assertEquals(2, FallbackPlanner.merge(cmd, plan, original, blind).getList().size());
        assertEquals(2, FallbackPlanner.merge(cmd, plan, Suggestions.empty().join(), blind).getList().size());
        assertSame(original, FallbackPlanner.merge(cmd, new FallbackPlanner.Request(0, "", ""), original, blind));
        assertTrue(FallbackPlanner.empty(cmd).isEmpty());
        String qualified = "locate structure deeper_dark:mineshaft";
        var qualifiedPlan = FallbackPlanner.plan(qualified);
        assertEquals("locate structure deeper_dark:", qualifiedPlan.blind());
        var structureRange = StringRange.between(17, qualified.length());
        var structures = new Suggestions(structureRange, List.of(
            new Suggestion(structureRange, "deeper_dark:amethyst_mineshaft")));
        assertEquals(1, FallbackPlanner.merge(qualified, qualifiedPlan, Suggestions.empty().join(), structures).getList().size());
        String tagged = "execute if biome ~ ~ ~ #forest";
        var tagPlan = FallbackPlanner.plan(tagged);
        var tagRange = StringRange.between(tagPlan.start(), tagged.length());
        var tags = new Suggestions(tagRange, List.of(new Suggestion(tagRange, "#custom:crystal_forest")));
        assertEquals(1, FallbackPlanner.merge(tagged, tagPlan, Suggestions.empty().join(), tags).getList().size());
    }

    @Test void locateGuiRouting() {
        assertEquals(14, LocateQuery.argumentStart("/locate biome "));
        assertEquals(18, LocateQuery.argumentStart("/locate structure mineshaft"));
        assertEquals(12, LocateQuery.argumentStart("/locate poi home"));
        assertTrue(LocateQuery.argumentStart("/execute as @s run locate biome dark") > 0);
        assertTrue(LocateQuery.argumentStart("/minecraft:locate biome dark") > 0);
        assertEquals(-1, LocateQuery.argumentStart("/function start"));
        assertEquals(-1, LocateQuery.argumentStart("/locate biome"));
        assertEquals(-1, LocateQuery.argumentStart("/say relocate biome dark"));
        assertEquals(-1, LocateQuery.argumentStart("/say locate biome dark"));
    }

    @Test void registryResponsesPreserveLocalSuggestions() {
        String cmd = "locate biome dark";
        var range = StringRange.between(13, cmd.length());
        var local = new Suggestions(range, List.of(new Suggestion(range, "minecraft:dark_forest")));
        var remote = new Suggestions(range, List.of(new Suggestion(range, "deeper_dark:deeper_dark")));
        assertEquals(2, FallbackPlanner.mergeRemote(cmd, 13, local, remote).getList().size());
        assertSame(local, FallbackPlanner.mergeRemote(cmd, 13, local, Suggestions.empty().join()));
        assertSame(local, FallbackPlanner.mergeRemote(cmd, 0, local, remote));
    }

    @Test void config() throws Exception {
        Path file = dir.resolve("config.json");
        AtomicInteger warnings = new AtomicInteger();
        assertEquals(Config.DEFAULT, Config.read(file, s -> warnings.incrementAndGet()));
        Files.writeString(file, "{\"matchMode\":\"substring\",\"substringMinLength\":1,\"unknown\":42}");
        var config = Config.read(file, s -> warnings.incrementAndGet());
        assertTrue(config.substring());
        assertEquals(2, config.minimum());
        Files.writeString(file, "{broken");
        assertEquals(Config.DEFAULT, Config.read(file, s -> warnings.incrementAndGet()));
        assertEquals("{broken", Files.readString(file));
        assertEquals(1, warnings.get());
    }
}
