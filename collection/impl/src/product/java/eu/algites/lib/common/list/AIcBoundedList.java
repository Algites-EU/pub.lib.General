package eu.algites.lib.common.list;

import eu.algites.lib.common.object.change.AIiChangeListener;
import eu.algites.lib.common.object.change.AIiChangeObservable;
import eu.algites.lib.common.object.change.AIcChangeListenersManager;
import eu.algites.lib.common.object.change.AIiPreparedChange;
import eu.algites.lib.common.object.cloning.AIiDeeplyCloneable;
import eu.algites.lib.common.object.cloning.AIiDeepCloneContext;
import eu.algites.lib.common.object.cloning.AIsDeepCloneUtils;
import eu.algites.lib.common.interval.AIiInterval;
import eu.algites.lib.common.interval.AInIntervalBoundary;
import eu.algites.lib.common.interval.AIsIntervalUtils;
import eu.algites.lib.common.validation.AIiValidatable;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Mutable list with nullable minimum and maximum cardinality constraints.
 * A null bound means no constraint on that side. Minimum cardinality affects
 * validity, not initial construction. Mutation policy applies to both bounds.
 *
 * <p>{@link #modifyAtomically(Consumer)} validates the final size of a working
 * copy and publishes the change only on successful completion. This provides
 * all-or-nothing mutation semantics, not cross-thread synchronization. No
 * callback should modify this list directly while modifying its working copy.</p>
 *
 * @param <T> element type
 */
public class AIcBoundedList<T> extends AbstractList<T> implements RandomAccess, AIiBoundedList<T>, AIiDeeplyCloneable<AIcBoundedList<T>>,
        AIiChangeObservable<AIcdListChangeEvent<T>> {
    private List<T> values = new ArrayList<>();
    private AIcChangeListenersManager<AIcdListChangeEvent<T>> changeListenersManager =
            new AIcChangeListenersManager<>();

    @Override public final void addChangeListener(
            AIiChangeListener<? super AIcdListChangeEvent<T>> aListener) {
        changeListenersManager.addChangeListener(aListener);
    }

    @Override public final void removeChangeListener(
            AIiChangeListener<? super AIcdListChangeEvent<T>> aListener) {
        changeListenersManager.removeChangeListener(aListener);
    }
    private final Integer minSize;
    private final Integer maxSize;
    private final AInBoundsMutationPolicy mutationPolicy;

    /** Constructs an unrestricted-size list with the default mutation policy. */
    public AIcBoundedList() { this((Integer) null, (Integer) null); }

    /** Constructs a list enforcing non-worsening size changes. */
    public AIcBoundedList(Integer aMinSize, Integer aMaxSize) {
        this(aMinSize, aMaxSize, AInBoundsMutationPolicy.PREVENT_WORSENING);
    }

    /** Constructs a list with explicit size bounds and mutation policy. */
    public AIcBoundedList(Integer aMinSize, Integer aMaxSize, AInBoundsMutationPolicy aPolicy) {
        if (aMinSize != null && aMinSize < 0) throw new IllegalArgumentException("Minimum size cannot be negative");
        if (aMaxSize != null && aMaxSize < 0) throw new IllegalArgumentException("Maximum size cannot be negative");
        if (aMinSize != null && aMaxSize != null && aMinSize > aMaxSize)
            throw new IllegalArgumentException("Minimum size exceeds maximum size");
        minSize = aMinSize;
        maxSize = aMaxSize;
        mutationPolicy = Objects.requireNonNull(aPolicy, "Mutation policy");
    }

    /** Constructs a list from an integer-valued interval. */
    public AIcBoundedList(AIiInterval<Integer> aInterval) {
        this(aInterval, AInBoundsMutationPolicy.PREVENT_WORSENING);
    }

    /** Constructs a list from an integer-valued interval with explicit policy. */
    public AIcBoundedList(AIiInterval<Integer> aInterval, AInBoundsMutationPolicy aPolicy) {
        this(intervalMin(aInterval), intervalMax(aInterval), aPolicy);
    }

    private static Integer intervalMin(AIiInterval<Integer> aInterval) {
        validateInterval(aInterval);
        if (aInterval.getLeftBoundary().isBoundaryValueIgnored()) return null;
        int locValue = aInterval.getLeftValue();
        if (!aInterval.getLeftBoundary().isOpen()) return locValue;
        if (locValue == Integer.MAX_VALUE) throw new IllegalArgumentException("Open lower bound exceeds integer sizes");
        return locValue + 1;
    }

    private static Integer intervalMax(AIiInterval<Integer> aInterval) {
        validateInterval(aInterval);
        if (aInterval.getRightBoundary().isBoundaryValueIgnored()) return null;
        int locValue = aInterval.getRightValue();
        if (!aInterval.getRightBoundary().isOpen()) return locValue;
        if (locValue == Integer.MIN_VALUE) throw new IllegalArgumentException("Open upper bound exceeds integer sizes");
        return locValue - 1;
    }

    private static void validateInterval(AIiInterval<Integer> aInterval) {
        Objects.requireNonNull(aInterval, "Size interval");
        AIsIntervalUtils.validateInterval(aInterval);
    }

    /** Returns the inclusive lower size bound or null. */
    public Integer getMinSize() { return minSize; }
    /** Returns the inclusive upper size bound or null. */
    public Integer getMaxSize() { return maxSize; }
    /** Returns the selected mutation policy. */
    public AInBoundsMutationPolicy getMutationPolicy() { return mutationPolicy; }

    /**
     * Copies list storage and cardinality policy but preserves value references.
     * A subclass inherits the same runtime-class-preserving shallow operation.
     * @return a new list with independent storage and the same element references
     */
    @SuppressWarnings("unchecked")
    @Override public AIcBoundedList<T> clone() {
        try {
            AIcBoundedList<T> cloned = (AIcBoundedList<T>) super.clone();
            cloned.values = new ArrayList<>(values);
            cloned.changeListenersManager = new AIcChangeListenersManager<>();
            cloned.modCount = 0;
            return AIsDeepCloneUtils.checkedClone(this, cloned);
        } catch (CloneNotSupportedException error) {
            throw new AssertionError("AIcBoundedList implements Cloneable", error);
        }
    }

    /**
     * Deep-clones elements using one shared identity map for reference cycles.
     * @param aContext context shared by all nested graph nodes
     * @return a detached list with cloned supported element graphs
     */
    @SuppressWarnings("unchecked")
    @Override public AIcBoundedList<T> deepCloneWithContext(AIiDeepCloneContext aContext) {
        Object existing = AIsDeepCloneUtils.findClone(this, aContext);
        if (existing != null) return (AIcBoundedList<T>) existing;
        AIcBoundedList<T> cloned = clone();
        cloned.values.clear();
        AIsDeepCloneUtils.registerClone(this, cloned, aContext);
        for (T value : values) cloned.values.add((T) AIsDeepCloneUtils.deepCloneValue(value, aContext));
        return cloned;
    }

    /** {@inheritDoc} */
    @Override public int size() { return values.size(); }
    /** {@inheritDoc} */
    @Override public T get(int aIndex) { return values.get(aIndex); }

    /** Replaces an element; the list size is unchanged. */
    @Override public T set(int aIndex, T aElement) {
        T previous = values.get(aIndex);
        List<T> candidate = new ArrayList<>(values);
        candidate.set(aIndex, aElement);
        publish(candidate, true);
        return previous;
    }

    /** {@inheritDoc} */
    @Override public void add(int aIndex, T aElement) {
        mutate(locItems -> locItems.add(aIndex, aElement));
    }

    /** {@inheritDoc} */
    @Override public T remove(int aIndex) {
        List<T> locCandidate = new ArrayList<>(values);
        T locRemoved = locCandidate.remove(aIndex);
        publish(locCandidate, true);
        return locRemoved;
    }

    /** {@inheritDoc} */
    @Override public boolean addAll(Collection<? extends T> aItems) { return addAll(size(), aItems); }

    /** {@inheritDoc} */
    @Override public boolean addAll(int aIndex, Collection<? extends T> aItems) {
        Objects.requireNonNull(aItems, "Items");
        List<T> locCandidate = new ArrayList<>(values);
        boolean locChanged = locCandidate.addAll(aIndex, aItems);
        if (locChanged) publish(locCandidate, true);
        return locChanged;
    }

    /** Ensures that subList(...).clear() also observes all-or-nothing bounds. */
    @Override protected void removeRange(int aFromIndex, int aToIndex) {
        List<T> locCandidate = new ArrayList<>(values);
        locCandidate.subList(aFromIndex, aToIndex).clear();
        if (aFromIndex != aToIndex) publish(locCandidate, true);
    }

    /** {@inheritDoc} */
    @Override public boolean removeAll(Collection<?> aItems) {
        Objects.requireNonNull(aItems, "Items");
        return modifySelection(locItems -> locItems.removeAll(aItems));
    }

    /** {@inheritDoc} */
    @Override public boolean retainAll(Collection<?> aItems) {
        Objects.requireNonNull(aItems, "Items");
        return modifySelection(locItems -> locItems.retainAll(aItems));
    }

    /** {@inheritDoc} */
    @Override public boolean removeIf(Predicate<? super T> aFilter) {
        Objects.requireNonNull(aFilter, "Filter");
        return modifySelection(locItems -> locItems.removeIf(aFilter));
    }

    /** {@inheritDoc} */
    @Override public void clear() {
        if (!values.isEmpty()) publish(new ArrayList<>(), true);
    }

    private boolean modifySelection(java.util.function.Function<List<T>, Boolean> aChange) {
        List<T> locCandidate = new ArrayList<>(values);
        boolean locChanged = aChange.apply(locCandidate);
        if (locChanged) publish(locCandidate, true);
        return locChanged;
    }

    private void mutate(Consumer<List<T>> aChange) {
        List<T> locCandidate = new ArrayList<>(values);
        aChange.accept(locCandidate);
        publish(locCandidate, true);
    }

    /**
     * Applies a series of mutations to a detached working list. The candidate
     * is committed only if the callback succeeds and its final size satisfies
     * the selected mutation policy relative to the initial list size.
     * Intermediate candidate sizes are intentionally unrestricted.
     */
    public void modifyAtomically(Consumer<List<T>> aChange) {
        Objects.requireNonNull(aChange, "Change callback");
        List<T> locCandidate = new ArrayList<>(values);
        aChange.accept(locCandidate);
        publish(locCandidate, !locCandidate.equals(values));
    }

    /** Validates and stages a complete list replacement without modifying the list. */
    public AIiPreparedChange prepareAtomicReplacement(List<? extends T> aValues) {
        AIcChangeListenersManager.requireMutationAllowed();
        List<T> candidate = new ArrayList<>(Objects.requireNonNull(aValues, "values"));
        if (mutationPolicy == AInBoundsMutationPolicy.PREVENT_WORSENING &&
                (below(candidate.size()) > below(values.size()) ||
                 above(candidate.size()) > above(values.size())))
            throw new IllegalStateException("List mutation increases a cardinality constraint violation");
        var event = new AIcdListChangeEvent<>(this, values, candidate);
        return AIiPreparedChange.guarded(new AIiPreparedChange() {
            @Override public void beforeChange() { changeListenersManager.beforeChange(event); }
            @Override public void commitWithoutValidation() {
                values.clear();
                values.addAll(candidate);
                modCount++;
            }
            @Override public void afterChange() { changeListenersManager.afterChange(event); }
        });
    }

    private void publish(List<T> aCandidate, boolean aChanged) {
        if (!aChanged) return;
        AIiPreparedChange mutation = prepareAtomicReplacement(aCandidate);
        mutation.beforeChange();
        mutation.commitWithoutValidation();
        mutation.afterChange();
    }

    private long below(long aSize) { return minSize == null ? 0 : Math.max(0L, (long) minSize - aSize); }
    private long above(long aSize) { return maxSize == null ? 0 : Math.max(0L, aSize - maxSize); }

    /** {@inheritDoc} */
    @Override public boolean isValid() { return below(size()) == 0 && above(size()) == 0; }

    /** {@inheritDoc} */
    @Override public List<AIcdBoundedListValidationIssue> getValidationIssues() {
        if (below(size()) > 0) return List.of(new AIcdBoundedListValidationIssue("MIN_ITEMS", size(), minSize));
        if (above(size()) > 0) return List.of(new AIcdBoundedListValidationIssue("MAX_ITEMS", size(), maxSize));
        return List.of();
    }

    /** {@inheritDoc} */
    @Override public String getInvalidStateMessage(Locale aLocale) {
        return AIiBoundedList.super.getInvalidStateMessage(aLocale);
    }
}
