package eu.algites.lib.common.object.assignment;
/** Assigns values after isolating the source graph. @param <S> source type */
public interface AIiDeeplyAssignable<S> {
    /** Assign references from one deep-cloned source graph. */
    void assignFromDeepCloneOf(S source);
}
