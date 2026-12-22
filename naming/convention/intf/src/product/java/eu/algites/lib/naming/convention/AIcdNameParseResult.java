package eu.algites.lib.naming.convention;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Captured components and convention IDs associated with the selected composition branch. */
public record AIcdNameParseResult(Map<String, AIiNameComponentValue> components,
                                  List<String> matchedConventionIds) {
    public AIcdNameParseResult {
        components = Collections.unmodifiableMap(new LinkedHashMap<>(components));
        matchedConventionIds = List.copyOf(matchedConventionIds);
    }
}
