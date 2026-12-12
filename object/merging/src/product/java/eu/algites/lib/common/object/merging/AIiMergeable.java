package eu.algites.lib.common.object.merging;
/** Recursively combines values under a policy, retaining source references. @param <S> source type @param <P> merge policy */
public interface AIiMergeable<S, P> {
    /** Merge explicitly supplied source values into this instance. */
    void mergeReferencesFrom(S source, P policy);
}
