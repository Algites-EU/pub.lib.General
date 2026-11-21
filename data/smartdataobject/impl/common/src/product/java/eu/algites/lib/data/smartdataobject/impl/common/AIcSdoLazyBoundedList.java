package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIcdBoundedListValidationIssue;
import eu.algites.lib.common.list.AIiBoundedList;
import eu.algites.lib.common.list.AInBoundsMutationPolicy;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Writable, field-bound list that does not materialize an absent SDO field when
 * retrieved or read. A successful change is first applied to a fresh validated
 * list, then installed through the owner's normal setter. A failed or no-op
 * mutation leaves an absent raw field absent. Existing list fields are updated
 * in place using their transactional mutation contract.
 *
 * <p>This is a live view: reads resolve the owner's current list, so instances
 * retained across field replacement or unsetting continue to observe the
 * current field. It is not a snapshot or a thread-safe synchronization layer.
 * The wrapper does not provide indexed-list semantics; see the separate SDO
 * multi-mapped collection implementation for that case.</p>
 *
 * @param <T> collection member type
 */
public final class AIcSdoLazyBoundedList<T> extends AbstractList<T>
        implements AIiBoundedList<T>, RandomAccess {
    private final Supplier<? extends AIiBoundedList<T>> currentSource;
    private final Supplier<? extends AIiBoundedList<T>> emptyFactory;
    private final Consumer<AIiBoundedList<T>> attach;
    private final Supplier<Boolean> isPresent;

    /**
     * Binds a writable collection view to the actual SDO field storage.
     * All functions must be non-null; the source must be a non-null valid
     * bounded list whenever the field is absent or contains a list. A
     * freshly created empty candidate is detached until it is attached.
     *
     * @param aCurrentSource supplier of the current field list or an unattached prototype
     * @param aEmptyFactory supplier of a fresh validated collection with matching bounds
     * @param aAttach owner callback that validates and stores a newly changed list
     * @param aIsPresent supplier of the raw field's explicit presence status
     */
    public AIcSdoLazyBoundedList(
            Supplier<? extends AIiBoundedList<T>> aCurrentSource,
            Supplier<? extends AIiBoundedList<T>> aEmptyFactory,
            Consumer<AIiBoundedList<T>> aAttach,
            Supplier<Boolean> aIsPresent) {
        currentSource = Objects.requireNonNull(aCurrentSource, "aCurrentSource");
        emptyFactory = Objects.requireNonNull(aEmptyFactory, "aEmptyFactory");
        attach = Objects.requireNonNull(aAttach, "aAttach");
        isPresent = Objects.requireNonNull(aIsPresent, "aIsPresent");
    }

    /**
     * Resolves the current collection without creating or storing a field.
     * @return current live bounded collection
     * @throws IllegalStateException when the field is no longer a list
     */
    private AIiBoundedList<T> current() {
        AIiBoundedList<T> value = currentSource.get();
        if (value == null || value == this)
            throw new IllegalStateException("Field no longer contains a writable bounded list");
        return value;
    }

    /** {@inheritDoc} */
    @Override public T get(int aIndex) { return current().get(aIndex); }
    /** {@inheritDoc} */
    @Override public int size() { return current().size(); }
    /** {@inheritDoc} */
    @Override public Integer getMinSize() { return current().getMinSize(); }
    /** {@inheritDoc} */
    @Override public Integer getMaxSize() { return current().getMaxSize(); }
    /** {@inheritDoc} */
    @Override public AInBoundsMutationPolicy getMutationPolicy() { return current().getMutationPolicy(); }
    /** {@inheritDoc} */
    @Override public boolean isValid() { return current().isValid(); }
    /** {@inheritDoc} */
    @Override public List<AIcdBoundedListValidationIssue> getValidationIssues() {
        return List.copyOf(current().getValidationIssues());
    }

    /**
     * Validates and publishes an atomic change without materializing an absent
     * field for a no-op or a failed callback. A newly absent field can only
     * contain the empty collection prior to this first successful mutation.
     *
     * @param aChange modification of a detached candidate
     */
    @Override public void modifyAtomically(Consumer<List<T>> aChange) {
        Objects.requireNonNull(aChange, "aChange");
        if (isPresent.get()) {
            current().modifyAtomically(aChange);
            return;
        }
        AIiBoundedList<T> candidate = Objects.requireNonNull(emptyFactory.get(), "Empty candidate");
        if (!candidate.isEmpty())
            throw new IllegalStateException("Fresh collection candidate must be empty");
        candidate.modifyAtomically(aChange);
        if (!candidate.isEmpty()) {
            attach.accept(candidate);
            modCount++;
        }
    }

    /** {@inheritDoc} */
    @Override public T set(int aIndex, T aValue) {
        T previous = get(aIndex);
        modifyAtomically(items -> items.set(aIndex, aValue));
        return previous;
    }
    /** {@inheritDoc} */
    @Override public void add(int aIndex, T aValue) {
        modifyAtomically(items -> items.add(aIndex, aValue));
    }
    /** {@inheritDoc} */
    @Override public T remove(int aIndex) {
        T previous = get(aIndex);
        modifyAtomically(items -> items.remove(aIndex));
        return previous;
    }
    /** {@inheritDoc} */
    @Override public boolean addAll(Collection<? extends T> aValues) {
        return addAll(size(), aValues);
    }
    /** {@inheritDoc} */
    @Override public boolean addAll(int aIndex, Collection<? extends T> aValues) {
        Objects.requireNonNull(aValues, "aValues");
        List<T> incoming = new ArrayList<>(aValues);
        if (incoming.isEmpty()) return false;
        modifyAtomically(items -> items.addAll(aIndex, incoming));
        return true;
    }
    /** {@inheritDoc} */
    @Override protected void removeRange(int aStart, int aEnd) {
        modifyAtomically(items -> items.subList(aStart, aEnd).clear());
    }
    /** {@inheritDoc} */
    @Override public void clear() { modifyAtomically(List::clear); }
    /** {@inheritDoc} */
    @Override public boolean removeAll(Collection<?> aItems) {
        Objects.requireNonNull(aItems, "aItems");
        boolean changed = current().stream().anyMatch(aItems::contains);
        if (changed) modifyAtomically(items -> items.removeAll(aItems));
        return changed;
    }
    /** {@inheritDoc} */
    @Override public boolean retainAll(Collection<?> aItems) {
        Objects.requireNonNull(aItems, "aItems");
        boolean changed = current().stream().anyMatch(item -> !aItems.contains(item));
        if (changed) modifyAtomically(items -> items.retainAll(aItems));
        return changed;
    }
    /** {@inheritDoc} */
    @Override public boolean removeIf(Predicate<? super T> aPredicate) {
        Objects.requireNonNull(aPredicate, "aPredicate");
        final boolean[] changed = { false };
        modifyAtomically(items -> changed[0] = items.removeIf(aPredicate));
        return changed[0];
    }
    /** {@inheritDoc} */
    @Override public void replaceAll(UnaryOperator<T> aOperator) {
        Objects.requireNonNull(aOperator, "aOperator");
        modifyAtomically(items -> items.replaceAll(aOperator));
    }
    /** {@inheritDoc} */
    @Override public void sort(java.util.Comparator<? super T> aComparator) {
        modifyAtomically(items -> items.sort(aComparator));
    }
}
