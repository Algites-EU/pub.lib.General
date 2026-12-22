package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.data.smartdataobject.impl.common.AIsSdoRendererGraphNodeAccess;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.smartdataobject.AInSdoFieldValueLoadingMode;
import eu.algites.lib.text.format.AIiStandardTextFormatProfile;
import eu.algites.lib.text.format.AIiTextFormatProfile;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import eu.algites.lib.text.format.AInTextReferenceEncoding;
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
 * Graph-aware JSON diagnostic and standard SDO rendering, independent of
 * schema-oriented wire marshalling. Each call has its own reference table;
 * repeated, cyclic and non-referenced output obey distinct policies.
 *
 * <p>Diagnostic objects encapsulate semantic fields under {@code $fields}, so
 * a user field named {@code $id} or {@code $ref} cannot collide with renderer
 * metadata. No mutable state is kept between calls.</p>
 */
public final class AIcJsonSdoStringRenderer implements AIiSdoStringRenderer {
    private final AIiTextFormatProfile profile;

    /**
     * Binds this renderer to a full immutable JSON profile descriptor.
     * @param aProfile requested profile, including optional reference conventions
     * @throws IllegalArgumentException for non-JSON syntax
     */
    public AIcJsonSdoStringRenderer(AIiTextFormatProfile aProfile) {
        profile = Objects.requireNonNull(aProfile, "profile");
        if (!"JSON".equalsIgnoreCase(profile.getFormatTypeCode()))
            throw new IllegalArgumentException("JSON renderer requires JSON profile");
    }

    /** {@inheritDoc} */
    @Override public AIiTextFormatProfile getTextFormatProfile() { return profile; }

    /** {@inheritDoc} */
    @Override public String render(AIiSmartDataObject aObject,
            AInSdoFieldValueLoadingMode aValueMode,
            AInTextOutputObjectReferenceMode aReferenceMode) {
        Objects.requireNonNull(aObject, "object");
        Objects.requireNonNull(aValueMode, "valueMode");
        Objects.requireNonNull(aReferenceMode, "referenceMode");
        if (profile instanceof AIiStandardTextFormatProfile p && !p.isReferenceModeSupported(aReferenceMode))
            throw new IllegalArgumentException("Reference mode not supported by profile " + profile.getId());
        boolean diagnostic = profile instanceof AIiStandardTextFormatProfile p && p.isDiagnostic();
        boolean dotnet = profile instanceof AIiStandardTextFormatProfile p
                && p.getReferenceEncoding() == AInTextReferenceEncoding.JSON_DOTNET;
        if (aReferenceMode != AInTextOutputObjectReferenceMode.NO_REFERENCES && !diagnostic && !dotnet)
            throw new IllegalArgumentException("JSON profile has no reference encoding");
        State state = new State(aValueMode, aReferenceMode, diagnostic);
        state.scan(aObject);
        state.selectReferences();
        Object result = state.convert(aObject);
        StringBuilder text = new StringBuilder();
        json(result, text);
        return text.toString();
    }

    private enum Kind { SDO, MAP, SEQUENCE, SET, ARRAY }

    private static Object normalize(Object value) {
        return AIsSdoRendererGraphNodeAccess.normalize(value);
    }

    private static Kind kind(Object value) {
        if (value instanceof AIiSmartDataObject) return Kind.SDO;
        if (value instanceof Map<?, ?>) return Kind.MAP;
        if (value instanceof List<?>) return Kind.SEQUENCE;
        if (value instanceof Set<?>) return Kind.SET;
        if (value != null && value.getClass().isArray()) return Kind.ARRAY;
        return null;
    }

    private static final class State {
        private final AInSdoFieldValueLoadingMode valueMode;
        private final AInTextOutputObjectReferenceMode referenceMode;
        private final boolean diagnostic;
        private final IdentityHashMap<AIiSmartDataObject, Map<String, Object>> fieldCache = new IdentityHashMap<>();
        private final IdentityHashMap<Object, Integer> counts = new IdentityHashMap<>();
        private final Set<Object> scanned = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> active = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> cycleTargets = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> referenceTargets = Collections.newSetFromMap(new IdentityHashMap<>());
        private final IdentityHashMap<Object, String> assigned = new IdentityHashMap<>();
        private final Set<Object> rendering = Collections.newSetFromMap(new IdentityHashMap<>());

        private State(AInSdoFieldValueLoadingMode aValueMode,
                AInTextOutputObjectReferenceMode aReferenceMode, boolean aDiagnostic) {
            valueMode = aValueMode;
            referenceMode = aReferenceMode;
            diagnostic = aDiagnostic;
        }

        private Map<String, Object> sdoFields(AIiSmartDataObject object) {
            Map<String, Object> cached = fieldCache.get(object);
            if (cached != null) return cached;
            Map<String, Object> result = new LinkedHashMap<>();
            object._toMapping(valueMode, false).forEach((name, field) ->
                    result.put(name, field.getValueRepresentation()));
            fieldCache.put(object, result);
            return result;
        }

        private void children(Object value, Kind nodeKind, java.util.function.Consumer<Object> consumer) {
            if (nodeKind == Kind.SDO) sdoFields((AIiSmartDataObject) value).values().forEach(consumer);
            else if (nodeKind == Kind.MAP) ((Map<?, ?>) value).forEach((key, item) -> {
                consumer.accept(key); consumer.accept(item);
            });
            else if (nodeKind == Kind.ARRAY) {
                for (int i = 0; i < Array.getLength(value); i++) consumer.accept(Array.get(value, i));
            } else if (nodeKind == Kind.SEQUENCE) ((List<?>) value).forEach(consumer);
            else if (nodeKind == Kind.SET) ((Set<?>) value).forEach(consumer);
        }

        private void scan(Object source) {
            Object value = normalize(source);
            Kind nodeKind = kind(value);
            if (nodeKind == null) return;
            counts.merge(value, 1, Integer::sum);
            if (active.contains(value)) { cycleTargets.add(value); return; }
            if (!scanned.add(value)) return;
            active.add(value);
            try { children(value, nodeKind, this::scan); }
            finally { active.remove(value); }
        }

        private void selectReferences() {
            if (referenceMode == AInTextOutputObjectReferenceMode.NO_REFERENCES && !cycleTargets.isEmpty())
                throw new IllegalArgumentException("NO_REFERENCES cannot represent cyclic SDO graph");
            counts.forEach((value, number) -> {
                if (referenceMode == AInTextOutputObjectReferenceMode.ALL_OBJECTS
                        || referenceMode == AInTextOutputObjectReferenceMode.REPEATED_OBJECTS && number > 1
                        || referenceMode == AInTextOutputObjectReferenceMode.CYCLIC_REFERENCES_ONLY
                            && cycleTargets.contains(value)
                        || referenceMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE
                            && cycleTargets.contains(value))
                    referenceTargets.add(value);
            });
            if (referenceMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE) {
                counts.forEach((value, number) -> {
                    if (number <= 1 || cycleTargets.contains(value)) return;
                    assigned.clear();
                    int without = textLength(convert(value));
                    assigned.clear();
                    referenceTargets.add(value);
                    int withId = textLength(convert(value));
                    referenceTargets.remove(value);
                    assigned.clear();
                    int alias = textLength(Map.of("$ref", "1"));
                    if ((number - 1L) * without > withId - without + (number - 1L) * alias)
                        referenceTargets.add(value);
                });
                assigned.clear();
            }
        }

        private static int textLength(Object node) {
            StringBuilder out = new StringBuilder();
            json(node, out);
            return out.length();
        }

        private Object scalar(Object value) {
            if (value == null || value instanceof String || value instanceof Boolean
                    || value instanceof BigDecimal || value instanceof BigInteger
                    || value instanceof Byte || value instanceof Short || value instanceof Integer
                    || value instanceof Long) return value;
            if (value instanceof Float f) {
                if (!Float.isFinite(f)) throw new IllegalArgumentException("Non-finite JSON Float");
                return f;
            }
            if (value instanceof Double d) {
                if (!Double.isFinite(d)) throw new IllegalArgumentException("Non-finite JSON Double");
                return d;
            }
            if (value instanceof AIiEnumItem<?> enumItem) return scalar(enumItem.code());
            if (value instanceof Enum<?> e) return e.name();
            if (value instanceof Character || value instanceof java.net.URI || value instanceof java.util.UUID
                    || value instanceof java.time.temporal.TemporalAccessor) return value.toString();
            throw new IllegalArgumentException("Unsupported SDO JSON scalar: " + value.getClass());
        }

        private Object convert(Object source) {
            Object value = normalize(source);
            Kind nodeKind = kind(value);
            if (nodeKind == null) return scalar(value);
            String prior = assigned.get(value);
            if (prior != null) return Map.of("$ref", prior);
            if (!rendering.add(value))
                throw new IllegalArgumentException("Cycle without assigned reference identity");
            String marker = null;
            if (referenceTargets.contains(value)) {
                marker = Integer.toString(assigned.size() + 1);
                assigned.put(value, marker);
            }
            try {
                Object node;
                if (nodeKind == Kind.SDO) {
                    Map<String, Object> fields = new LinkedHashMap<>();
                    sdoFields((AIiSmartDataObject) value).forEach((key, item) -> fields.put(key, convert(item)));
                    if (diagnostic) {
                        Map<String, Object> wrap = new LinkedHashMap<>();
                        wrap.put("$kind", "sdo"); wrap.put("$type", value.getClass().getName());
                        wrap.put("$fields", fields);
                        node = wrap;
                    } else node = fields;
                } else if (nodeKind == Kind.MAP) {
                    Map<?, ?> sourceMap = (Map<?, ?>) value;
                    if (diagnostic) {
                        List<Object> entries = new ArrayList<>();
                        sourceMap.forEach((key, item) -> entries.add(java.util.Arrays.asList(convert(key), convert(item))));
                        Map<String, Object> wrap = new LinkedHashMap<>();
                        wrap.put("$kind", "map"); wrap.put("$entries", entries);
                        node = wrap;
                    } else {
                        Map<String, Object> output = new LinkedHashMap<>();
                        sourceMap.forEach((key, item) -> {
                            if (!(key instanceof String stringKey))
                                throw new IllegalArgumentException("Non-string JSON map key requires diagnostic profile");
                            output.put(stringKey, convert(item));
                        });
                        node = output;
                    }
                } else {
                    List<Object> items = new ArrayList<>();
                    children(value, nodeKind, child -> items.add(convert(child)));
                    if (diagnostic) {
                        Map<String, Object> wrap = new LinkedHashMap<>();
                        wrap.put("$kind", nodeKind == Kind.SET ? "set" : "list");
                        wrap.put("$items", items);
                        node = wrap;
                    } else node = items;
                }
                if (marker == null) return node;
                if (node instanceof List<?>) return Map.of("$id", marker, "$values", node);
                @SuppressWarnings("unchecked") Map<String, Object> mapped = (Map<String, Object>) node;
                if (!diagnostic && (mapped.containsKey("$id") || mapped.containsKey("$ref")))
                    throw new IllegalArgumentException("Reserved $id/$ref field collision");
                Map<String, Object> output = new LinkedHashMap<>();
                output.put("$id", marker);
                output.putAll(mapped);
                return output;
            } finally { rendering.remove(value); }
        }
    }

    private static void json(Object value, StringBuilder out) {
        if (value == null) { out.append("null"); return; }
        if (value instanceof String s) { quoted(s, out); return; }
        if (value instanceof Number || value instanceof Boolean) { out.append(value); return; }
        if (value instanceof Map<?, ?> map) {
            out.append('{');
            boolean first = true;
            for (var entry : map.entrySet()) {
                if (!first) out.append(',');
                first = false;
                quoted((String) entry.getKey(), out);
                out.append(':');
                json(entry.getValue(), out);
            }
            out.append('}');
            return;
        }
        if (value instanceof List<?> list) {
            out.append('[');
            boolean first = true;
            for (Object member : list) {
                if (!first) out.append(',');
                first = false;
                json(member, out);
            }
            out.append(']');
            return;
        }
        throw new IllegalArgumentException("Unsupported JSON node: " + value.getClass());
    }

    private static void quoted(String value, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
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
                        out.append("\\u");
                        out.append("0".repeat(4 - hex.length())).append(hex);
                    } else out.append(c);
                }
            }
        }
        out.append('"');
    }
}
