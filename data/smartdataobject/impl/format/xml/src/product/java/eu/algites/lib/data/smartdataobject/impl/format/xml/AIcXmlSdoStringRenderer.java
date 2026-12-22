package eu.algites.lib.data.smartdataobject.impl.format.xml;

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
 * Diagnostic XML 1.0 representation of SDO graphs with explicit identity references.
 * All elements belong to the {@code https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/diagnostics_1.xsd}
 * namespace. Fields, map keys and list items have distinct XML elements; cycles
 * and shared references use {@code sdo:ref} rather than object-recursion.
 * This class is intentionally not an XSD-backed wire marshaller: {@code xml-xsd-1}
 * requires format-specific schema binding and must not be handled here.
 */
public final class AIcXmlSdoStringRenderer implements AIiSdoStringRenderer {
    private static final String NS = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/diagnostics_1.xsd";
    private final AIiTextFormatProfile profile;

    /**
     * Creates the diagnostic XML renderer bound to the exact standard descriptor.
     * @param aProfile the complete xml-diagnostic-1 profile, including reference modes
     * @throws IllegalArgumentException for any other identifier or text syntax
     */
    public AIcXmlSdoStringRenderer(AIiTextFormatProfile aProfile) {
        profile = Objects.requireNonNull(aProfile, "profile");
        if (!"XML".equalsIgnoreCase(profile.getFormatTypeCode())
                || !"xml-diagnostic-1".equals(profile.getId()))
            throw new IllegalArgumentException("XML diagnostic renderer requires xml-diagnostic-1 profile");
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
        State state = new State(aValueMode, aReferenceMode);
        state.scan(aObject);
        state.selectReferences();
        return "<sdo:graph xmlns:sdo=\"" + NS + "\" version=\"1\">"
                + state.emit(aObject, false) + "</sdo:graph>";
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

    private static String escaped(String value) {
        StringBuilder result = new StringBuilder();
        value.codePoints().forEach(code -> {
            if (code != 9 && code != 10 && code != 13
                    && (code < 32 || code > 0xD7FF && code < 0xE000
                        || code > 0xFFFD && code < 0x10000 || code > 0x10FFFF))
                throw new IllegalArgumentException("XML diagnostic contains an invalid XML 1.0 character");
            switch (code) {
                case '&' -> result.append("&amp;");
                case '<' -> result.append("&lt;");
                case '>' -> result.append("&gt;");
                case '"' -> result.append("&quot;");
                case '\'' -> result.append("&apos;");
                default -> result.appendCodePoint(code);
            }
        });
        return result.toString();
    }

    private static String scalar(Object value) {
        if (value instanceof AIiEnumItem<?> member) return scalar(member.code());
        if (value instanceof Enum<?> member) return scalar(member.name());
        if (value == null) return "<sdo:value type=\"null\"/>";
        String type;
        String lexeme;
        if (value instanceof String || value instanceof Character || value instanceof java.net.URI || value instanceof java.util.UUID
                || value instanceof java.time.temporal.TemporalAccessor) {
            type = "string"; lexeme = value.toString();
        } else if (value instanceof Boolean bool) {
            type = "boolean"; lexeme = bool ? "true" : "false";
        } else if (value instanceof BigDecimal bigDecimal) {
            type = "decimal"; lexeme = bigDecimal.toString();
        } else if (value instanceof Integer || value instanceof Long || value instanceof Short
                || value instanceof Byte || value instanceof BigInteger) {
            type = "integer"; lexeme = value.toString();
        } else if (value instanceof Float f) {
            if (!Float.isFinite(f)) throw new IllegalArgumentException("Non-finite XML Float");
            type = "float"; lexeme = f.toString();
        } else if (value instanceof Double d) {
            if (!Double.isFinite(d)) throw new IllegalArgumentException("Non-finite XML Double");
            type = "float"; lexeme = d.toString();
        } else throw new IllegalArgumentException("Unsupported XML diagnostic scalar: " + value.getClass());
        return "<sdo:value type=\"" + type + "\">" + escaped(lexeme) + "</sdo:value>";
    }

    private static final class State {
        private final AInSdoFieldValueLoadingMode mode;
        private final AInTextOutputObjectReferenceMode referencesMode;
        private final IdentityHashMap<AIiSmartDataObject, Map<String, Object>> fields = new IdentityHashMap<>();
        private final IdentityHashMap<Object, Integer> counts = new IdentityHashMap<>();
        private final Set<Object> scanned = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> active = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> cycles = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> references = Collections.newSetFromMap(new IdentityHashMap<>());
        private final IdentityHashMap<Object, String> assigned = new IdentityHashMap<>();
        private final Set<Object> rendering = Collections.newSetFromMap(new IdentityHashMap<>());

        private State(AInSdoFieldValueLoadingMode aMode, AInTextOutputObjectReferenceMode aReferences) {
            mode = aMode;
            referencesMode = aReferences;
        }

        private Map<String, Object> sdoFields(AIiSmartDataObject value) {
            Map<String, Object> snapshot = fields.get(value);
            if (snapshot != null) return snapshot;
            Map<String, Object> result = new LinkedHashMap<>();
            value._toMapping(mode, false).forEach((name, field) ->
                    result.put(name, field.getValueRepresentation()));
            fields.put(value, result);
            return result;
        }

        private void children(Object source, Kind nodeKind, java.util.function.Consumer<Object> consumer) {
            if (nodeKind == Kind.SDO) sdoFields((AIiSmartDataObject) source).values().forEach(consumer);
            else if (nodeKind == Kind.MAP) ((Map<?, ?>) source).forEach((key, item) -> {
                consumer.accept(key); consumer.accept(item);
            });
            else if (nodeKind == Kind.LIST) ((List<?>) source).forEach(consumer);
            else if (nodeKind == Kind.SET) ((Set<?>) source).forEach(consumer);
            else if (nodeKind == Kind.ARRAY) {
                for (int i = 0; i < Array.getLength(source); i++) consumer.accept(Array.get(source, i));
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
            if (referencesMode == AInTextOutputObjectReferenceMode.NO_REFERENCES && !cycles.isEmpty())
                throw new IllegalArgumentException("NO_REFERENCES cannot represent cyclic SDO graph");
            counts.forEach((node, count) -> {
                if (referencesMode == AInTextOutputObjectReferenceMode.ALL_OBJECTS
                        || referencesMode == AInTextOutputObjectReferenceMode.REPEATED_OBJECTS && count > 1
                        || (referencesMode == AInTextOutputObjectReferenceMode.CYCLIC_REFERENCES_ONLY
                            || referencesMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE)
                            && cycles.contains(node)) references.add(node);
            });
            if (referencesMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE)
                counts.forEach((node, count) -> {
                    if (count <= 1 || cycles.contains(node)) return;
                    int length = emit(node, true).length();
                    String identity = "id" + (references.size() + 1);
                    int overhead = (" id=\"" + identity + "\"").length()
                            + (count - 1) * ("<sdo:ref target=\"" + identity + "\"/>").length();
                    if ((count - 1L) * length > overhead) references.add(node);
                });
        }

        private String emit(Object source, boolean preview) {
            Object value = normalize(source);
            Kind nodeKind = kind(value);
            if (nodeKind == null) return scalar(value);
            String previous = preview ? null : assigned.get(value);
            if (previous != null) return "<sdo:ref target=\"" + previous + "\"/>";
            if (rendering.contains(value)) {
                if (preview) return "<sdo:ref target=\"cycle\"/>";
                throw new IllegalArgumentException("Graph cycle without XML identity target");
            }
            StringBuilder out = new StringBuilder("<sdo:object kind=\"")
                    .append(nodeKind == Kind.SDO ? "sdo" : nodeKind == Kind.MAP ? "map" :
                            nodeKind == Kind.SET ? "set" : "list").append('"');
            if (nodeKind == Kind.SDO)
                out.append(" type=\"").append(escaped(value.getClass().getSimpleName())).append('"');
            if (!preview && references.contains(value)) {
                String identity = "id" + (assigned.size() + 1);
                assigned.put(value, identity);
                out.append(" id=\"").append(identity).append('"');
            }
            out.append('>');
            rendering.add(value);
            try {
                if (nodeKind == Kind.SDO)
                    sdoFields((AIiSmartDataObject) value).forEach((name, member) -> out
                            .append("<sdo:field name=\"").append(escaped(name)).append("\">")
                            .append(emit(member, preview)).append("</sdo:field>"));
                else if (nodeKind == Kind.MAP)
                    ((Map<?, ?>) value).forEach((key, member) -> out
                            .append("<sdo:entry><sdo:key>").append(emit(key, preview))
                            .append("</sdo:key><sdo:value-container>").append(emit(member, preview))
                            .append("</sdo:value-container></sdo:entry>"));
                else children(value, nodeKind, member -> out.append("<sdo:item>")
                        .append(emit(member, preview)).append("</sdo:item>"));
            } finally { rendering.remove(value); }
            return out.append("</sdo:object>").toString();
        }
    }
}
