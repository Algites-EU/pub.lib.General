package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.smartdataobject.AInSdoFieldValueLoadingMode;
import eu.algites.lib.text.format.AIiTextFormatProfile;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Format-independent, human-readable SDO diagnostic renderer.
 *
 * <p>The output resembles a generated Java {@code toString()} implementation,
 * but visits SDOs, lists, sets, maps and arrays with one identity-aware traversal
 * instead of invoking a container's potentially recursive {@code toString()}.
 * Field values are selected through the existing raw/effective virtual mapping.
 * The representation is intended for diagnostics, not round-trip parsing.</p>
 */
public final class AIcDefaultSdoStringRenderer implements AIiSdoStringRenderer {
    /** {@inheritDoc} */
    @Override public AIiTextFormatProfile getTextFormatProfile() {
        return AIsSdoStringRenderingDefaults.BUILTIN_DEFAULT_PROFILE;
    }

    /** {@inheritDoc} */
    @Override public String render(AIiSmartDataObject aObject,
            AInSdoFieldValueLoadingMode aValueMode, AInTextOutputObjectReferenceMode aReferenceMode) {
        Objects.requireNonNull(aObject, "object");
        Objects.requireNonNull(aValueMode, "valueMode");
        Objects.requireNonNull(aReferenceMode, "referenceMode");
        State state = new State(aValueMode, aReferenceMode);
        state.scan(aObject);
        state.selectReferences();
        return state.write(aObject);
    }

    /** A distinct structural graph-node class; scalar values never receive reference IDs. */
    private enum Kind { SDO, MAP, LIST, SET, ARRAY }

    /**
     * Unwraps generated read-only projections before recording graph identity.
     * @param aValue input SDO, proxy, container or scalar
     * @return canonical graph member
     */
    private static Object normalize(Object aValue) {
        return AIsSdoRendererGraphNodeAccess.normalize(aValue);
    }

    /**
     * Classifies containers before scalar formatting, avoiding native recursive toString calls.
     * @param aValue normalized graph member
     * @return structural kind or null for a scalar
     */
    private static Kind kind(Object aValue) {
        if (aValue instanceof AIiSmartDataObject) return Kind.SDO;
        if (aValue instanceof Map<?, ?>) return Kind.MAP;
        if (aValue instanceof List<?>) return Kind.LIST;
        if (aValue instanceof Set<?>) return Kind.SET;
        if (aValue != null && aValue.getClass().isArray()) return Kind.ARRAY;
        return null;
    }

    /** One rendering operation's virtual-value snapshots and identity bookkeeping. */
    private static final class State {
        private final AInSdoFieldValueLoadingMode valueMode;
        private final AInTextOutputObjectReferenceMode referenceMode;
        private final IdentityHashMap<Object, Map<String, Object>> fieldCache = new IdentityHashMap<>();
        private final IdentityHashMap<Object, Integer> counts = new IdentityHashMap<>();
        private final Set<Object> scanned = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> active = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> cycleTargets = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Object> referenceTargets = Collections.newSetFromMap(new IdentityHashMap<>());
        private final IdentityHashMap<Object, Integer> assigned = new IdentityHashMap<>();
        private final Set<Object> writing = Collections.newSetFromMap(new IdentityHashMap<>());
        private int nextId = 1;

        /** Initializes a fresh independent traversal. */
        private State(AInSdoFieldValueLoadingMode aValueMode,
                AInTextOutputObjectReferenceMode aReferenceMode) {
            valueMode = aValueMode;
            referenceMode = aReferenceMode;
        }

        /**
         * Reads each SDO's virtual fields only once, including effective defaults.
         * @param aSdo normalized SDO
         * @return ordered fields and values shared by scanning and printing
         */
        private Map<String, Object> fields(AIiSmartDataObject aSdo) {
            Map<String, Object> cached = fieldCache.get(aSdo);
            if (cached != null) return cached;
            Map<String, Object> values = new LinkedHashMap<>();
            aSdo._toMapping(valueMode, false).forEach((name, field) ->
                    values.put(name, field.getValueRepresentation()));
            fieldCache.put(aSdo, values);
            return values;
        }

        /** Visits direct graph edges without invoking their native toString. */
        private void children(Object aNode, Kind aKind, Consumer<Object> aConsumer) {
            switch (aKind) {
                case SDO -> fields((AIiSmartDataObject) aNode).values().forEach(aConsumer);
                case MAP -> ((Map<?, ?>) aNode).forEach((key, value) -> {
                    aConsumer.accept(key);
                    aConsumer.accept(value);
                });
                case LIST -> ((List<?>) aNode).forEach(aConsumer);
                case SET -> ((Set<?>) aNode).forEach(aConsumer);
                case ARRAY -> {
                    for (int i = 0; i < Array.getLength(aNode); i++)
                        aConsumer.accept(Array.get(aNode, i));
                }
            }
        }

        /** Records shared nodes and back-edges using identity rather than equals/hashCode. */
        private void scan(Object aSource) {
            Object node = normalize(aSource);
            Kind nodeKind = kind(node);
            if (nodeKind == null) return;
            counts.merge(node, 1, Integer::sum);
            if (active.contains(node)) { cycleTargets.add(node); return; }
            if (!scanned.add(node)) return;
            active.add(node);
            try { children(node, nodeKind, this::scan); }
            finally { active.remove(node); }
        }

        /** Chooses identity markers according to the requested reference policy. */
        private void selectReferences() {
            if (referenceMode == AInTextOutputObjectReferenceMode.NO_REFERENCES && !cycleTargets.isEmpty())
                throw new IllegalArgumentException("NO_REFERENCES cannot render a cyclic SDO graph");
            counts.forEach((node, count) -> {
                if (referenceMode == AInTextOutputObjectReferenceMode.ALL_OBJECTS
                        || referenceMode == AInTextOutputObjectReferenceMode.REPEATED_OBJECTS && count > 1
                        || (referenceMode == AInTextOutputObjectReferenceMode.CYCLIC_REFERENCES_ONLY
                                || referenceMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE)
                                && cycleTargets.contains(node))
                    referenceTargets.add(node);
            });
            if (referenceMode == AInTextOutputObjectReferenceMode.OPTIMIZED_TEXT_OUTPUT_SIZE) {
                for (Map.Entry<Object, Integer> entry : counts.entrySet()) {
                    Object node = entry.getKey();
                    int incoming = entry.getValue();
                    if (incoming <= 1 || cycleTargets.contains(node)) continue;
                    int inlineLength = write(node).length();
                    referenceTargets.add(node);
                    int annotatedLength = write(node).length();
                    referenceTargets.remove(node);
                    if ((long) (incoming - 1) * inlineLength
                            > annotatedLength - inlineLength + (long) (incoming - 1) * "<ref#1>".length())
                        referenceTargets.add(node);
                }
            }
        }

        /** Clears temporary emission state before starting a fresh encoding. */
        private String write(Object aValue) {
            assigned.clear();
            writing.clear();
            nextId = 1;
            StringBuilder text = new StringBuilder();
            append(aValue, text);
            return text.toString();
        }

        /** Recursively renders a graph edge with shared identity markers when needed. */
        private void append(Object aSource, StringBuilder aOutput) {
            Object node = normalize(aSource);
            Kind nodeKind = kind(node);
            if (nodeKind == null) {
                scalar(node, aOutput);
                return;
            }
            Integer previous = assigned.get(node);
            if (previous != null) {
                aOutput.append("<ref#").append(previous).append('>');
                return;
            }
            if (!writing.add(node))
                throw new IllegalArgumentException("Graph contains a cycle without a reference identity");
            Integer id = null;
            if (referenceTargets.contains(node)) {
                id = nextId++;
                assigned.put(node, id);
            }
            try {
                if (nodeKind == Kind.SDO) {
                    aOutput.append(node.getClass().getSimpleName());
                    identifier(id, aOutput);
                    aOutput.append('{');
                    boolean first = true;
                    for (Map.Entry<String, Object> field : fields((AIiSmartDataObject) node).entrySet()) {
                        if (!first) aOutput.append(", ");
                        first = false;
                        aOutput.append(field.getKey()).append('=');
                        append(field.getValue(), aOutput);
                    }
                    aOutput.append('}');
                } else if (nodeKind == Kind.MAP) {
                    aOutput.append("Map");
                    identifier(id, aOutput);
                    aOutput.append('{');
                    boolean first = true;
                    for (Map.Entry<?, ?> entry : ((Map<?, ?>) node).entrySet()) {
                        if (!first) aOutput.append(", ");
                        first = false;
                        append(entry.getKey(), aOutput);
                        aOutput.append('=');
                        append(entry.getValue(), aOutput);
                    }
                    aOutput.append('}');
                } else {
                    aOutput.append(nodeKind == Kind.SET ? "Set" : nodeKind == Kind.ARRAY ? "Array" : "List");
                    identifier(id, aOutput);
                    aOutput.append(nodeKind == Kind.SET ? '{' : '[');
                    List<Object> items = new ArrayList<>();
                    if (nodeKind == Kind.ARRAY) {
                        for (int i = 0; i < Array.getLength(node); i++) items.add(Array.get(node, i));
                    } else if (nodeKind == Kind.LIST) items.addAll((List<?>) node);
                    else items.addAll((Set<?>) node);
                    for (int i = 0; i < items.size(); i++) {
                        if (i > 0) aOutput.append(", ");
                        append(items.get(i), aOutput);
                    }
                    aOutput.append(nodeKind == Kind.SET ? '}' : ']');
                }
            } finally { writing.remove(node); }
        }

        /** Writes a reference declaration for nodes selected to retain identity. */
        private static void identifier(Integer aId, StringBuilder aOutput) {
            if (aId != null) aOutput.append('#').append(aId);
        }

        /** Escapes textual leaf values while leaving other immutable/scalar values readable. */
        private static void scalar(Object aValue, StringBuilder aOutput) {
            if (aValue == null) { aOutput.append("null"); return; }
            if (aValue instanceof CharSequence || aValue instanceof Character) {
                aOutput.append('"');
                for (char ch : aValue.toString().toCharArray()) {
                    switch (ch) {
                        case '\\' -> aOutput.append("\\\\");
                        case '"' -> aOutput.append("\\\"");
                        case '\n' -> aOutput.append("\\n");
                        case '\r' -> aOutput.append("\\r");
                        case '\t' -> aOutput.append("\\t");
                        default -> aOutput.append(ch);
                    }
                }
                aOutput.append('"');
            } else aOutput.append(aValue);
        }
    }
}
