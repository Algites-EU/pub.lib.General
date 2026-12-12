package eu.algites.lib.common.object.change;

/** Observable event source with contravariant, strongly typed listeners. */
public interface AIiChangeObservable<CE extends AIiChangeEvent> {
    /** Registers an observer; its lifetime is the caller's responsibility. */
    void addChangeListener(AIiChangeListener<? super CE> aListener);
    /** Removes a previously registered observer by identity. */
    void removeChangeListener(AIiChangeListener<? super CE> aListener);
}
