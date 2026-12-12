package eu.algites.lib.common.object.cloning;

/** Identity-preserving original/clone pair for one graph-cloning operation. */
public interface AIiDeepCloneEntry {
    /** @return original object, kept strongly reachable during cloning */
    Object getOriginalObject();
    /** @return already allocated clone, possibly still being populated */
    Object getClonedObject();
}
