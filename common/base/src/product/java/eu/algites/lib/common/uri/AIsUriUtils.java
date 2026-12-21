package eu.algites.lib.common.uri;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Language-independent lexical extraction of URI naming components. */
public final class AIsUriUtils {
    private static final Pattern HIERARCHICAL = Pattern.compile(
            "^[A-Za-z][A-Za-z0-9+.-]*://([^/?#]*)([^?#]*)(?:[?#].*)?$", Pattern.DOTALL);
    private static final Pattern URN = Pattern.compile("^urn:([^?#]*)(?:[?#].*)?$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private AIsUriUtils() {}

    /**
     * Extracts naming components without decoding escapes or interpreting versions.
     * Hierarchical identifiers use raw authority followed by slash-separated path;
     * URNs use colon and dot separators. Empty components are omitted.
     * Other identifiers are returned unchanged as a single component.
     * This is not a URI validator or a lossless identity key.
     */
    public static List<String> extractIdentityPathComponents(String aIdentifier) {
        if (aIdentifier == null || aIdentifier.isEmpty()) {
            throw new IllegalArgumentException("Identifier must not be null or empty");
        }
        var locResult = new ArrayList<String>();
        var locHierarchical = HIERARCHICAL.matcher(aIdentifier);
        var locUrn = URN.matcher(aIdentifier);
        if (locHierarchical.matches()) {
            if (!locHierarchical.group(1).isEmpty()) locResult.add(locHierarchical.group(1));
            appendNonempty(locResult, locHierarchical.group(2).split("/", -1));
        } else if (locUrn.matches()) {
            appendNonempty(locResult, locUrn.group(1).split("[:.]", -1));
        }
        if (locResult.isEmpty()) locResult.add(aIdentifier);
        return List.copyOf(locResult);
    }

    private static void appendNonempty(List<String> aTarget, String[] aParts) {
        for (String locPart : aParts) {
            if (!locPart.isEmpty()) aTarget.add(locPart);
        }
    }
}
