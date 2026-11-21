package eu.algites.lib.common.object.cloning;

/**
 * Graph-aware extension of the public shallow-cloning contract.
 * Implementations register a newly allocated clone in the context before
 * recursively copying its members. They must preserve the source's concrete
 * runtime class. The default entry point owns and cleans up the thread context.
 *
 * @param <T> declared return type of a clone
 */
public interface AIiDeeplyCloneable<T> extends AIiCloneable<T> {
    /**
     * Deep-clones this object in the current operation or starts a new one.
     * @return clone with preserved supported alias topology and runtime class
     */
    @SuppressWarnings("unchecked")
    default T deepClone() {
        return (T) AIsDeepCloneUtils.executeDeepCloningWithContext(this);
    }

    /**
     * Performs a single graph-clone step using the supplied shared context.
     * A new clone must be entered into the identity map before visiting children.
     * @param aContext non-null context shared by the complete graph
     * @return cloned object of this exact concrete runtime class
     */
    T deepCloneWithContext(AIiDeepCloneContext aContext);
}
