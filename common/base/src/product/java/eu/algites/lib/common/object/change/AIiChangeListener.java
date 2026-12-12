package eu.algites.lib.common.object.change;

/** Two-phase observer. A before callback may veto a change by throwing. */
public interface AIiChangeListener<CE extends AIiChangeEvent> {
    /** Invoked before mutation; throwing rejects the entire operation. */
    void beforeChange(CE aEvent);
    /** Invoked only after the actual mutation; must not attempt to veto it. */
    void afterChange(CE aEvent);
}
