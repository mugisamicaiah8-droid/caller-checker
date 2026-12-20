package com.numberlookup.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Pulls the registered name out of a USSD confirmation message. */
public class NameParser {

    private static final String[] DEFAULTS = {
            "(?:[Nn]ame|[Rr]ecipient|[Bb]eneficiary)\\s*[:\\-]\\s*([A-Za-z][A-Za-z'.\\-]+(?:\\s+[A-Za-z][A-Za-z'.\\-]+){0,4})",
            "\\b(?:to|To|TO)\\s+([A-Z][A-Za-z'.\\-]+(?:\\s+[A-Z][A-Za-z'.\\-]+){0,4})",
            "\\(([A-Z][A-Za-z'. \\-]{2,50})\\)"
    };

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "enter", "confirm", "continue", "proceed", "pin", "send", "please", "mobile", "money",
            "ugx", "wallet", "your", "the", "account", "amount", "number", "yes", "no", "cancel",
            "transaction", "fee", "charges", "reply", "ok"));

    public static String parse(String raw, String customRegex) {
        if (raw == null) return null;
        String text = raw.replace('\n', ' ').replaceAll("\\s+", " ");

        List<String> patterns = new ArrayList<>();
        if (customRegex != null && !customRegex.trim().isEmpty()) patterns.add(customRegex.trim());
        patterns.addAll(Arrays.asList(DEFAULTS));

        for (String p : patterns) {
            try {
                Matcher m = Pattern.compile(p).matcher(text);
                while (m.find()) {
                    String g = m.groupCount() >= 1 ? m.group(1) : m.group();
                    String cleaned = clean(g);
                    if (cleaned != null) return cleaned;
                }
            } catch (PatternSyntaxException ignored) {
            }
        }
        return null;
    }

    private static String clean(String s) {
        if (s == null) return null;
        String[] words = s.trim().split("\\s+");
        List<String> kept = new ArrayList<>(Arrays.asList(words));
        while (!kept.isEmpty() && isStop(kept.get(kept.size() - 1))) {
            kept.remove(kept.size() - 1);
        }
        if (kept.isEmpty() || isStop(kept.get(0))) return null;
        StringBuilder sb = new StringBuilder();
        for (String w : kept) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(w);
        }
        String out = sb.toString().replaceAll("[.,:;\\-]+$", "").trim();
        return out.length() >= 2 ? out : null;
    }

    private static boolean isStop(String w) {
        return STOP.contains(w.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", ""));
    }
}
