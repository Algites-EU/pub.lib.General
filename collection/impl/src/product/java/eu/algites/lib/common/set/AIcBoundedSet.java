package eu.algites.lib.common.set;

import eu.algites.lib.common.list.*;
import eu.algites.lib.common.interval.AIiInterval;
import eu.algites.lib.common.object.change.*;
import eu.algites.lib.common.object.cloning.*;
import java.util.*;
import java.util.function.*;

/** List-backed, insertion-ordered set. Membership uses value equality, not hashing. */
public class AIcBoundedSet<T> extends AbstractSet<T> implements AIiBoundedSet<T>,
        AIiDeeplyCloneable<AIcBoundedSet<T>>, AIiChangeObservable<AIcdListChangeEvent<T>> {
    private AIiBoundedList<T> delegate;
    private AIcChangeListenersManager<AIcdListChangeEvent<T>> listeners;
    private AIiChangeListener<AIcdListChangeEvent<T>> bridge;
    private void initializeListeners() {
        listeners = new AIcChangeListenersManager<>();
        bridge = new AIiChangeListener<>() {
            private AIcdListChangeEvent<T> translate(AIcdListChangeEvent<T> aEvent) {
                return new AIcdListChangeEvent<>(AIcBoundedSet.this, aEvent.getOldValues(), aEvent.getNewValues());
            }
            public void beforeChange(AIcdListChangeEvent<T> aEvent) { listeners.beforeChange(translate(aEvent)); }
            public void afterChange(AIcdListChangeEvent<T> aEvent) { listeners.afterChange(translate(aEvent)); }
        };
        observable().addChangeListener(bridge);
    }
    public AIcBoundedSet() { this(new AIcBoundedList<>()); }
    public AIcBoundedSet(Integer aMin, Integer aMax) { this(new AIcBoundedList<>(aMin, aMax)); }
    public AIcBoundedSet(Integer aMin, Integer aMax, AInBoundsMutationPolicy aPolicy) {
        this(new AIcBoundedList<>(aMin, aMax, aPolicy));
    }
    public AIcBoundedSet(AIiInterval<Integer> aInterval) { this(new AIcBoundedList<>(aInterval)); }
    public AIcBoundedSet(AIiInterval<Integer> aInterval, AInBoundsMutationPolicy aPolicy) {
        this(new AIcBoundedList<>(aInterval, aPolicy));
    }
    AIcBoundedSet(AIiBoundedList<T> aDelegate) { delegate = aDelegate; initializeListeners(); }
    final AIiBoundedList<T> delegate() { return delegate; }
    @Override public int size() { return delegate.size(); }
    @Override public boolean contains(Object aValue) { return delegate.contains(aValue); }
    @Override public Iterator<T> iterator() { return delegate.iterator(); }
    @Override public Spliterator<T> spliterator() {
        return Spliterators.spliterator(this, Spliterator.ORDERED | Spliterator.DISTINCT);
    }
    @Override public boolean add(T aValue) {
        if (contains(aValue)) return false;
        return delegate.add(aValue);
    }
    @Override public boolean addAll(Collection<? extends T> aValues) {
        List<T> locNew = new ArrayList<>();
        for (T locValue : aValues)
            if (!contains(locValue) && !locNew.contains(locValue)) locNew.add(locValue);
        return delegate.addAll(locNew);
    }
    @Override public boolean remove(Object aValue) { return delegate.remove(aValue); }
    @Override public boolean removeAll(Collection<?> aValues) { return delegate.removeAll(aValues); }
    @Override public boolean retainAll(Collection<?> aValues) { return delegate.retainAll(aValues); }
    @Override public boolean removeIf(Predicate<? super T> aPredicate) { return delegate.removeIf(aPredicate); }
    @Override public void clear() { delegate.clear(); }
    @Override public Integer getMinSize() { return delegate.getMinSize(); }
    @Override public Integer getMaxSize() { return delegate.getMaxSize(); }
    @Override public AInBoundsMutationPolicy getMutationPolicy() { return delegate.getMutationPolicy(); }
    @Override public boolean isValid() { return delegate.isValid(); }
    @Override public List<? extends AIcdBoundedListValidationIssue> getValidationIssues() { return delegate.getValidationIssues(); }
    @Override public void modifyAtomically(Consumer<Set<T>> aChange) {
        Objects.requireNonNull(aChange);
        delegate.modifyAtomically(aItems -> {
            Set<T> locCandidate = new AIcBoundedSet<>();
            locCandidate.addAll(aItems);
            aChange.accept(locCandidate);
            aItems.clear();
            aItems.addAll(locCandidate);
        });
    }
    /** Prepare a strict replacement without publishing changes before commit. */
    @SuppressWarnings("unchecked")
    public AIiPreparedChange prepareAtomicReplacement(List<? extends T> aValues) {
        return prepareAtomicReplacement(aValues, java.util.Objects::equals);
    }

    /** Prepare a replacement using a caller-supplied prospective equality relation. */
    @SuppressWarnings("unchecked")
    public AIiPreparedChange prepareAtomicReplacement(List<? extends T> aValues,
            java.util.function.BiPredicate<? super T, ? super T> aEquivalent) {
        for (int locIndex = 0; locIndex < aValues.size(); locIndex++)
            for (int locOther = 0; locOther < locIndex; locOther++)
                if (aEquivalent.test(aValues.get(locIndex), aValues.get(locOther)))
                    throw new AIxDuplicateSetItemException(aValues.get(locIndex), "Duplicate set item");
        if (delegate instanceof AIcMultiMappedList<?> locMapped)
            return ((AIcMultiMappedList<T>) locMapped).prepareAtomicReplacement(aValues);
        return ((AIcBoundedList<T>) delegate).prepareAtomicReplacement(aValues);
    }
    @SuppressWarnings("unchecked")
    private AIiChangeObservable<AIcdListChangeEvent<T>> observable() {
        return (AIiChangeObservable<AIcdListChangeEvent<T>>) delegate;
    }
    @Override public void addChangeListener(AIiChangeListener<? super AIcdListChangeEvent<T>> aListener) { listeners.addChangeListener(aListener); }
    @Override public void removeChangeListener(AIiChangeListener<? super AIcdListChangeEvent<T>> aListener) { listeners.removeChangeListener(aListener); }
    @SuppressWarnings("unchecked")
    @Override public AIcBoundedSet<T> clone() {
        try {
            AIcBoundedSet<T> locClone = (AIcBoundedSet<T>) super.clone();
            locClone.delegate = (AIiBoundedList<T>) ((AIiDeeplyCloneable<?>) delegate).clone();
            locClone.initializeListeners();
            return locClone;
        } catch (CloneNotSupportedException aError) { throw new AssertionError(aError); }
    }
    @SuppressWarnings("unchecked")
    @Override public AIcBoundedSet<T> deepCloneWithContext(AIiDeepCloneContext aContext) {
        Object locExisting = AIsDeepCloneUtils.findClone(this, aContext);
        if (locExisting != null) return (AIcBoundedSet<T>) locExisting;
        AIcBoundedSet<T> locClone = clone();
        AIsDeepCloneUtils.registerClone(this, locClone, aContext);
        locClone.delegate = (AIiBoundedList<T>) AIsDeepCloneUtils.deepCloneValue(delegate, aContext);
        locClone.initializeListeners();
        return locClone;
    }
}
