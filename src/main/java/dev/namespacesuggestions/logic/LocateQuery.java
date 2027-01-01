package dev.namespacesuggestions.logic;

public final class LocateQuery {
    private LocateQuery() {}

    /** Returns the argument start for a locate registry query, or -1. */
    public static int argumentStart(String input) {
        if (!input.startsWith("/")) return -1;
        int start = input.lastIndexOf(' ') + 1;
        String prefix = input.substring(0, start);
        for (String kind : new String[] {"biome", "structure", "poi"}) {
            String suffix = "locate " + kind + " ";
            String namespaced = "minecraft:" + suffix;
            for (String candidate : new String[] {suffix, namespaced}) {
                if (prefix.endsWith(candidate)) {
                    int before = prefix.length() - candidate.length() - 1;
                    if (before == 0 && prefix.charAt(before) == '/') return start;
                    if (before >= 0 && prefix.charAt(before) == ' '
                        && (prefix.startsWith("/execute ") || prefix.startsWith("/minecraft:execute "))
                        && prefix.substring(0, before + 1).endsWith(" run ")) return start;
                }
            }
        }
        return -1;
    }
}
