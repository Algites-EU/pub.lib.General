package eu.algites.lib.common.object.cloning;

import java.util.IdentityHashMap;

/** Default operation-scoped deep-cloning context. Not thread-safe across threads. */
public final class AIcDeepCloneContext implements AIiDeepCloneContext {
    private final IdentityHashMap<Object, AIiDeepCloneEntry> clonedObjects = new IdentityHashMap<>();
    /** Creates an empty context. */
    public AIcDeepCloneContext() { }
    /** {@inheritDoc} */
    @Override public IdentityHashMap<Object, AIiDeepCloneEntry> getClonedObjects() {
        return clonedObjects;
    }
}
