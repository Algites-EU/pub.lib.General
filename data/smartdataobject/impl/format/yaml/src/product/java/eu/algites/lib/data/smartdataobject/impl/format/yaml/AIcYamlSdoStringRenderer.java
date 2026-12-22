package eu.algites.lib.data.smartdataobject.impl.format.yaml;

import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.data.smartdataobject.impl.common.AIsSdoRendererGraphNodeAccess;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.smartdataobject.AInSdoFieldValueLoadingMode;
import eu.algites.lib.text.format.AIiStandardTextFormatProfile;
import eu.algites.lib.text.format.AIiTextFormatProfile;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Renders SDO graphs as YAML 1.2 flow mappings/sequences with native anchors and aliases.
 * The implementation uses JSON-compatible quoted keys and scalars, so no optional YAML
 * dependency is required by the common runtime. Each rendering has its own graph state
 * and caches effective field values exactly once without modifying field presence.
 * Diagnostic objects use tagged semantic wrappers to distinguish an SDO, a map, and a list.
 * This renderer does not implement schema-based YAML wire marshalling.
 */
public final class AIcYamlSdoStringRenderer implements AIiSdoStringRenderer {
    private final AIiTextFormatProfile profile;

    /**
     * Creates a renderer for one complete immutable YAML profile.
     * @param aProfile profile descriptor including diagnostic and reference conventions
     * @throws IllegalArgumentException if the profile specifies non-YAML syntax
     */
    public AIcYamlSdoStringRenderer(AIiTextFormatProfile aProfile) {
        profile = Objects.requireNonNull(aProfile, "profile");
        if (!"YAML".equalsIgnoreCase(profile.getFormatTypeCode()))
            throw new IllegalArgumentException("YAML renderer requires YAML profile");
    }

    /** {@inheritDoc} */
    @Override public AIiTextFormatProfile getTextFormatProfile() { return profile; }

    /** {@inheritDoc} */
    @Override public String render(AIiSmartDataObject aObject,
            AInSdoFieldValueLoadingMode aValueMode, AInTextOutputObjectReferenceMode aReferenceMode) {
        Objects.requireNonNull(aObject, "object");
        Objects.requireNonNull(aValueMode, "valueMode");
        Objects.requireNonNull(aReferenceMode, "referenceMode");
        if (profile instanceof AIiStandardTextFormatProfile p && !p.isReferenceModeSupported(aReferenceMode))
            throw new IllegalArgumentException("Reference mode not supported by profile " + profile.getId());
        boolean diagnostic = profile instanceof AIiStandardTextFormatProfile p && p.isDiagnostic();
        State state = new State(aValueMode, aReferenceMode, diagnostic);
        state.scan(aObject);
        state.selectReferences();
        String text = state.emit(aObject, false);
        return text + "\n";
    }

    private enum Kind { SDO, MAP, LIST, SET, ARRAY }

    private static Object normalize(Object value) {
        return AIsSdoRendererGraphNodeAccess.normalize(value);
    }

    private static Kind kind(Object value) {
        if (value instanceof AIiSmartDataObject) return Kind.SDO;
        if (value instanceof Map<?, ?>) return Kind.MAP;
        if (value instanceof List<?>) return Kind.LIST;
        if (value instanceof Set<?>) return Kind.SET;
        if (value != null && value.getClass().isArray()) return Kind.ARRAY;
        return null;
    }

    private static String quoted(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 32) {
                        String hex = Integer.toHexString(c);
                        out.append("\\u").append("0".repeat(4 - hex.length())).append(hex);
                    } else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }

    private static String scalar(Object source) {
        if (source == null) return "null";
        if (source instanceof String s) return quoted(s);
        if (source instanceof Character c) return quoted(c.toString());
        if (source instanceof Boolean || source instanceof BigDecimal || source instanceof BigInteger
                || source instanceof Byte || source instanceof Short || source instanceof Integer
                || source instanceof Long) return source.toString();
        if (source instanceof Float f) {
            if (!Float.isFinite(f)) throw new IllegalArgumentException("Non-finite YAML float");
            return f.toString();
        }
        if (source instanceof Double d) {
            if (!Double.isFinite(d)) throw new IllegalArgumentException("Non-finite YAML double");
            return d.toString();
        }
        if (source instanceof AIiEnumItem<?> item) return scalar(item.code());
        if (source instanceof Enum<?> item) return quoted(item.name());
        if (source instanceof java.net.URI || source instanceof java.util.UUID || source instanceof java.time.temporal.TemporalAccessor)
            return quoted(source.toString());
        throw new IllegalArgumentException("Unsupported YAML scalar: " + source.getClass());
    }

    private static String sequence(List<String> items) { return "[" + String.join(", ", items) + "]"; }

    private static String mapping(List<String> pairs) { return "{" + String.join(", ", pairs) + "}"; }

    private static final class State {
        private final AInSdoFieldValueLoadingMode valueMode;
        private final AInTextOutputObjectReferenceMode referenceMode;
        private final boolean diagnostic;
        private final IdentityHashMap<AIiSmartDataObject, Map<String, Object>> fields = new IdentityHashMap<>();
        private final IdentityHashMap<Object, Integer> counts = new IdentityHashMap<>();
        private final Set<Object> scanned = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> active = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> cycles = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> references = Collections.newSetFromMap(new IdentityHashMap<>());
        private final IdentityHashMap<Object, String> assigned = new IdentityHashMap<>();
        private final Set<Object> rendering = Collections.newSetFromMap(new IdentityHashMap<>());

        private State(AInSdoFieldValueLoadingMode aMode,
                AInTextOutputObjectReferenceMode aReferences, boolean aDiagnostic) {
            valueMode = aMode;
            referenceMode = aReferences;
            diagnostic = aDiagnostic;
        }

        private Map<String, Object> sdoFields(AIiSmartDataObject value) {
            Map<String, Object> result = fields.get(value);
            if (result != null) return result;
            Map<String, Object> snapshot = new LinkedHashMap<>();
            value._toMapping(valueMode, false).forEach((name, field) ->
                    snapshot.put(name, field.getValueRepresentation()));
            fields.put(value, snapshot);
            return snapshot;
        }

        private void children(Object value, Kind nodeKind, java.util.function.Consumer<Object> accept) {
            if (nodeKind == Kind.SDO) sdoFields((AIiSmartDataObject) value).values().forEach(accept);
            else if (nodeKind == Kind.MAP) ((Map<?, ?>) value).forEach((key, member) -> {
                accept.accept(key); accept.accept(member);
            });
            else if (nodeKind == Kind.LIST) ((List<?>) value).forEach(accept);
            else if (nodeKind == Kind.SET) ((Set<?>) value).forEach(accept);
            else if (nodeKind == Kind.ARRAY) {
                for (int i = 0; i < Array.getLength(value); i++) accept.accept(Array.get(value, i));
            }
        }

        private void scan(Object source) {
            Object value = normalize(source);
            Kind nodeKind = kind(value);
            if (nodeKind == null) return;
            counts.merge(value, 1, Integer::sum);
            if (active.contains(value)) { cycles.add(value); return; }
            if (!scanned.add(value)) return;
            active.add(value);
            try { children(value, nodeKind, this::scan); }
            finally { active.remove(value); }
        }

        private void selectReferences() {
            if (referenceMode == AInTextOutputObjectReferenceMode.NO_REFERENCES && !cycles.isEmpty())
                throw new IllegalArgumentException("NO_REFERENCES cannot represent a cyclic SDO graph");
            counts.forEach((value, count) -> {
                if (referenceMode == AInTextOutputObjectReferenceMode.ALL_OBJECTS
                        || referenceMode == AInTextOutputObjectReferenceMode.REPEATED_OBJECTS && count > 1
                        || (referenceMode == AInTextOutputObjectReferenceMode.CYCLIC_REFERENCES_ONLY
                            || referenceMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE)
                                && cycles.contains(value)) references.add(value);
            });
            if (referenceMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE) {
                counts.forEach((value, count) -> {
                    if (count <= 1 || cycles.contains(value)) return;
                    int estimated = emit(value, true).length();
                    String alias = "id" + (references.size() + 1);
                    int overhead = ("&" + alias + " ").length() + (count - 1) * ("*" + alias).length();
                    if ((count - 1L) * estimated > overhead) references.add(value);
                });
            }
        }

        private String emit(Object source, boolean preview) {
            Object value = normalize(source);
            Kind nodeKind = kind(value);
            if (nodeKind == null) return scalar(value);
            String old = preview ? null : assigned.get(value);
            if (old != null) return "*" + old;
            if (rendering.contains(value)) {
                if (preview) return "*cycle";
                throw new IllegalArgumentException("Graph cycle without YAML anchor");
            }
            String anchor = null;
            if (!preview && references.contains(value)) {
                anchor = "id" + (assigned.size() + 1);
                assigned.put(value, anchor);
            }
            rendering.add(value);
            String output;
            try {
                if (nodeKind == Kind.SDO) {
                    List<String> pairs = new ArrayList<>();
                    sdoFields((AIiSmartDataObject) value).forEach((key, member) ->
                            pairs.add(quoted(key) + ": " + emit(member, preview)));
                    String rendered = mapping(pairs);
                    output = diagnostic ? mapping(List.of(
                            quoted("$kind") + ": " + quoted("sdo"),
                            quoted("$type") + ": " + quoted(value.getClass().getSimpleName()),
                            quoted("$fields") + ": " + rendered)) : rendered;
                } else if (nodeKind == Kind.MAP) {
                    List<String> pairs = new ArrayList<>();
                    ((Map<?, ?>) value).forEach((key, member) -> {
                        if (diagnostic) pairs.add(sequence(List.of(emit(key, preview), emit(member, preview))));
                        else {
                            if (!(key instanceof String s))
                                throw new IllegalArgumentException("Non-string YAML map key requires diagnostic profile");
                            pairs.add(quoted(s) + ": " + emit(member, preview));
                        }
                    });
                    output = diagnostic ? mapping(List.of(
                            quoted("$kind") + ": " + quoted("map"),
                            quoted("$entries") + ": " + sequence(pairs))) : mapping(pairs);
                } else {
                    List<String> items = new ArrayList<>();
                    children(value, nodeKind, member -> items.add(emit(member, preview)));
                    String rendered = sequence(items);
                    output = diagnostic ? mapping(List.of(
                            quoted("$kind") + ": " + quoted(nodeKind == Kind.SET ? "set" : "list"),
                            quoted("$items") + ": " + rendered)) : rendered;
                }
            } finally { rendering.remove(value); }
            return (anchor == null ? "" : "&" + anchor + " ") + output;
        }
    }
}
