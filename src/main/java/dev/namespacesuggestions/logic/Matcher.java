package dev.namespacesuggestions.logic;

import java.util.Locale;

public final class Matcher {
    private Matcher() {}

    public static String lower(String s) { return s.toLowerCase(Locale.ROOT); }

    public static boolean segment(String q, String s) {
        if (s.startsWith(q)) return true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c == '.' || c == '_' || c == '/') && s.startsWith(q, i + 1)) return true;
        }
        return false;
    }

    public static boolean matches(String query, String namespace, String path, boolean substring, int minimum) {
        String q = lower(query), ns = lower(namespace), p = lower(path);
        if (q.isEmpty()) return true;
        int colon = q.indexOf(':');
        if (colon >= 0) {
            String qns = q.substring(0, colon), qp = q.substring(colon + 1);
            return segment(q, ns + ":" + p) || (ns.equals(qns)
                && (segment(qp, p) || substring && qp.length() >= minimum && p.contains(qp)));
        }
        return segment(q, ns) || segment(q, p) || substring && q.length() >= minimum && p.contains(q);
    }

    public static boolean idLike(String s) {
        int start = s.startsWith("#") ? 1 : 0;
        int colon = s.indexOf(':', start);
        if (colon <= start || colon == s.length() - 1) return false;
        for (int i = start; i < s.length(); i++) {
            if (i == colon) continue;
            char c = s.charAt(i);
            if (!(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '.' || c == '-'
                || c == '/' && i > colon)) return false;
        }
        return true;
    }

    public static boolean pathChar(char c) {
        return c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '.' || c == '-' || c == '/';
    }
}
