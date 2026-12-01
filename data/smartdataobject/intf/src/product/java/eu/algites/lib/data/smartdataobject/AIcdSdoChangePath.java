package eu.algites.lib.data.smartdataobject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Persistent, immutable path from the current observer down to a changed field.
 * Each upward propagation allocates one node, not a joined String or ArrayList.
 * Owner identity also detects graph cycles without invoking SDO equals/hashCode.
 */
public final class AIcdSdoChangePath {
    private final Object owner;
    private final Object segment;
    private final AIcdSdoChangePath tail;

    /** @param aOwner object owning this path edge @param aSegment field or integer occurrence
     * @param aTail downstream path, null only for an originating field */
    public AIcdSdoChangePath(Object aOwner, Object aSegment, AIcdSdoChangePath aTail) {
        owner = Objects.requireNonNull(aOwner, "owner");
        segment = Objects.requireNonNull(aSegment, "segment");
        tail = aTail;
    }

    /** @return original field name or list occurrence marker */
    public Object getSegment() { return segment; }
    /** @return suffix toward the changed field, or null */
    public AIcdSdoChangePath getTail() { return tail; }

    /** Identity-only check, deliberately never invokes mutable SDO equality. */
    public boolean containsOwner(Object aOwner) {
        for (AIcdSdoChangePath step = this; step != null; step = step.tail)
            if (step.owner == aOwner) return true;
        return false;
    }

    /** @return this path with an upstream edge, or null if it would create a cycle */
    public AIcdSdoChangePath prepend(Object aOwner, Object aSegment) {
        return containsOwner(aOwner) ? null : new AIcdSdoChangePath(aOwner, aSegment, this);
    }

    /** Materializes the path only for diagnostics, not during event propagation. */
    public List<Object> getSegments() {
        var result = new ArrayList<Object>();
        for (AIcdSdoChangePath step = this; step != null; step = step.tail)
            result.add(step.segment);
        return Collections.unmodifiableList(result);
    }

    @Override public String toString() {
        StringBuilder text = new StringBuilder();
        for (Object part : getSegments()) {
            if (part instanceof Integer) text.append('[').append(part).append(']');
            else {
                if (!text.isEmpty()) text.append('.');
                text.append(part);
            }
        }
        return text.toString();
    }
}
