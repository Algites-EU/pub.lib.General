package eu.algites.lib.common.object.change;

/** Internal, already validated mutation split into notification and publication phases.
 * Prepared changes are single-use, sequential and are not a cross-thread transaction. */
public interface AIiPreparedChange {
    /** All validation and veto callbacks run before any prepared change is committed. */
    void beforeChange();
    /** Publishes prevalidated state without invoking validation or listeners. */
    void commitWithoutValidation();
    /** Notifies observers after publication; this phase cannot veto the change. */
    void afterChange();

    /** A lightweight state guard prevents accidental bypass of beforeChange, repeated
     * publication, or duplicate afterChange. The commit itself does no validation. */
    static AIiPreparedChange guarded(AIiPreparedChange delegate) {
        return new AIiPreparedChange() {
            private int state;
            @Override public void beforeChange() {
                if (state != 0) throw new IllegalStateException("Change already prepared or committed");
                delegate.beforeChange();
                state = 1;
            }
            @Override public void commitWithoutValidation() {
                if (state != 1) throw new IllegalStateException("Change has not passed beforeChange");
                state = 2;
                delegate.commitWithoutValidation();
            }
            @Override public void afterChange() {
                if (state != 2) throw new IllegalStateException("Change was not committed");
                state = 3;
                delegate.afterChange();
            }
        };
    }

}
