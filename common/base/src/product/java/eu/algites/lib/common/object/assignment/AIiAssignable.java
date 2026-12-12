package eu.algites.lib.common.object.assignment;
/** Assigns source references without cloning. @param <S> source type */
public interface AIiAssignable<S> {
    /** Assign explicitly supplied source values. */
    void assignReferencesFrom(S source);
}
