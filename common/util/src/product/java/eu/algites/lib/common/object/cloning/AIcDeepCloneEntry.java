package eu.algites.lib.common.object.cloning;

import java.util.Objects;

/** Immutable original/clone pair retained by an identity-map context. */
public final class AIcDeepCloneEntry implements AIiDeepCloneEntry {
    private final Object original;
    private final Object cloned;
    /**
     * Retains both graph nodes by strong reference.
     * @param aOriginal source node, non-null
     * @param aCloned allocated clone, non-null
     */
    public AIcDeepCloneEntry(Object aOriginal, Object aCloned) {
        original = Objects.requireNonNull(aOriginal, "original");
        cloned = Objects.requireNonNull(aCloned, "clone");
    }
    /** {@inheritDoc} */
    @Override public Object getOriginalObject() { return original; }
    /** {@inheritDoc} */
    @Override public Object getClonedObject() { return cloned; }
}
