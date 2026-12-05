package eu.algites.lib.common.object.merging;
/** Merges from an independently copied source graph. @param <S> source type @param <P> merge policy */
public interface AIiDeeplyMergeable<S, P> {
    /** Deep clone the source graph once, then merge its values. */
    void mergeFromDeepCloneOf(S source, P policy);
}
