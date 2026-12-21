package eu.algites.lib.naming.convention;

import java.util.LinkedHashMap;
import java.util.Map;

/** A captured naming component: either one string or an ordered sequence of strings. */
public sealed interface AIiNameComponentValue
        permits AIcdSingleNameComponentValue, AIcdMultipleNameComponentValue {

    /** Explicitly constructs scalar components from ordinary string values. */
    static Map<String, AIiNameComponentValue> singleValues(Map<String, String> aValues) {
        Map<String, AIiNameComponentValue> locResult = new LinkedHashMap<>();
        aValues.forEach((name, value) -> locResult.put(name, new AIcdSingleNameComponentValue(value)));
        return Map.copyOf(locResult);
    }

    /** Returns the scalar component, or null if absent. A sequence is never coerced to a scalar. */
    static String singleValueOrNull(Map<String, AIiNameComponentValue> aValues, String aName) {
        AIiNameComponentValue locValue = aValues.get(aName);
        if (locValue == null && !aValues.containsKey(aName)) return null;
        if (locValue instanceof AIcdSingleNameComponentValue locSingle) return locSingle.getValue();
        throw AIsNamingDiagnostics.error(AIsNamingDiagnosticIds.INVALID_COMPONENT_VALUE_KIND, "variableName", aName, "expectedKind", "single", "actualKind", locValue == null ? "null" : "multiple");
    }

    /** Returns a required scalar component, rejecting missing or multiple values. */
    static String requireSingleValue(Map<String, AIiNameComponentValue> aValues, String aName) {
        String locValue = singleValueOrNull(aValues, aName);
        if (locValue == null) throw AIsNamingDiagnostics.error(AIsNamingDiagnosticIds.MISSING_NAMING_VARIABLE, "variableName", aName);
        return locValue;
    }
}
