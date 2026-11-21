package eu.algites.lib.common.object.cloning;

import java.util.IdentityHashMap;

/** Shared state for one graph clone. Keys use object identity, never equals/hashCode. */
public interface AIiDeepCloneContext {
    /**
     * Returns the live identity map used by all participating cloners.
     * Every entry retains both the original node and its allocated clone.
     * @return non-null mutable identity map, scoped to one cloning operation
     */
    IdentityHashMap<Object, AIiDeepCloneEntry> getClonedObjects();
}
