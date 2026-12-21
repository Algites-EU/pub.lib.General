package eu.algites.lib.data.smartdataobject.impl.common;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Parses semantic fields separated by dots, with optional collection selectors. */
public final class AIcSdoPropertyPathParser {
    private static final Pattern SEGMENT = Pattern.compile("([^\\s.\\[\\]=:]+)(?:\\[([^\\[\\]=]+)\\])?");
    private AIcSdoPropertyPathParser() { }
    public record Segment(String field, String selector) { }
    public static List<Segment> parse(String aPath) {
        if (aPath == null || aPath.isEmpty()) throw new IllegalArgumentException("Empty SDO path");
        var result = new ArrayList<Segment>();
        var matcher = SEGMENT.matcher(aPath);
        int start = 0;
        while (start < aPath.length()) {
            matcher.region(start, aPath.length());
            if (!matcher.lookingAt()) throw new IllegalArgumentException("Invalid SDO path: " + aPath);
            result.add(new Segment(matcher.group(1), matcher.group(2)));
            start = matcher.end();
            if (start == aPath.length()) return List.copyOf(result);
            if (aPath.charAt(start++) != '.' || start == aPath.length())
                throw new IllegalArgumentException("Invalid SDO path: " + aPath);
        }
        throw new IllegalArgumentException("Invalid SDO path: " + aPath);
    }
}
