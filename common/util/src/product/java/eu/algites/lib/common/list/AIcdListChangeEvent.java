package eu.algites.lib.common.list;

import eu.algites.lib.common.object.change.AIiChangeEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Candidate, validated whole-list mutation; snapshots retain item references. */
public final class AIcdListChangeEvent<T> implements AIiChangeEvent {
    private final Object source;
    private final List<T> oldValues;
    private final List<T> newValues;

    /** @param aSource changed list @param aOldValues previous items
     * @param aNewValues proposed items, already validated by the owning list */
    public AIcdListChangeEvent(Object aSource, List<T> aOldValues, List<T> aNewValues) {
        source = Objects.requireNonNull(aSource, "source");
        oldValues = Collections.unmodifiableList(new ArrayList<>(aOldValues));
        newValues = Collections.unmodifiableList(new ArrayList<>(aNewValues));
    }

    /** @return original list, by identity */
    public Object getSource() { return source; }
    /** @return read-only snapshot of previous list values */
    public List<T> getOldValues() { return oldValues; }
    /** @return read-only snapshot of proposed list values */
    public List<T> getNewValues() { return newValues; }
}
