package eu.algites.lib.common.list;

import java.util.AbstractList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.function.Supplier;

/**
 * Live, non-mutable view of a cardinality-constrained list. Neither this wrapper
 * nor any of its iterators or sublists can mutate the currentDelegate(). The delegate
 * remains writable to callers already holding the original reference.
 *
 * <p>The wrapper does not transform or freeze elements. For a list of mutable
 * SmartDataObjects use the SDO-aware read-only view instead.</p>
 *
 * @param <T> type of elements exposed by this view
 */
public class AIcReadOnlyBoundedList<T> extends AbstractList<T>
        implements AIiBoundedList<T>, RandomAccess {
    private final Supplier<? extends AIiBoundedList<? extends T>> delegateSupplier;

    /**
     * Creates a live read-only view over a non-null bounded list.
     * @param aDelegate source list; modifications through other references remain visible
     * @throws NullPointerException when aDelegate is null
     */
    public AIcReadOnlyBoundedList(AIiBoundedList<? extends T> aDelegate) {
        Objects.requireNonNull(aDelegate, "aDelegate");
        delegateSupplier = () -> aDelegate;
    }

    /**
     * Creates a view that re-resolves its underlying list on every read. This
     * permits an absent SDO collection to become present later without changing
     * the previously returned read-only view or materializing the raw field.
     * The supplier must never expose a null value or perform a write.
     *
     * @param aSupplier non-null, side-effect-free source of non-null lists
     * @throws NullPointerException if the supplier is null
     */
    public AIcReadOnlyBoundedList(Supplier<? extends AIiBoundedList<? extends T>> aSupplier) {
        delegateSupplier = Objects.requireNonNull(aSupplier, "aSupplier");
    }

    /**
     * Resolves the current backing list rather than caching a potentially
     * obsolete list when the owning field is replaced or unset.
     *
     * @return a non-null live backing list, not exposed through public API
     */
    protected final AIiBoundedList<? extends T> currentDelegate() {
        return Objects.requireNonNull(delegateSupplier.get(), "Current read-only list delegate");
    }

    /** {@inheritDoc} */
    @Override public final boolean isReadOnly() { return true; }
    /** {@inheritDoc} */
    @Override public T get(int aIndex) { return currentDelegate().get(aIndex); }
    /** {@inheritDoc} */
    @Override public int size() { return currentDelegate().size(); }
    /** {@inheritDoc} */
    @Override public Integer getMinSize() { return currentDelegate().getMinSize(); }
    /** {@inheritDoc} */
    @Override public Integer getMaxSize() { return currentDelegate().getMaxSize(); }
    /** {@inheritDoc} */
    @Override public AInBoundsMutationPolicy getMutationPolicy() { return currentDelegate().getMutationPolicy(); }
    /** {@inheritDoc} */
    @Override public boolean isValid() { return currentDelegate().isValid(); }
    /** {@inheritDoc} */
    @Override public List<AIcdBoundedListValidationIssue> getValidationIssues() {
        return List.copyOf(currentDelegate().getValidationIssues());
    }

    /** {@inheritDoc} */
    @Override public final T set(int aIndex, T aValue) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final void add(int aIndex, T aValue) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final T remove(int aIndex) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final boolean add(T aValue) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final boolean addAll(Collection<? extends T> aValues) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final boolean addAll(int aIndex, Collection<? extends T> aValues) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final boolean remove(Object aValue) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final boolean removeAll(Collection<?> aValues) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final boolean retainAll(Collection<?> aValues) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final boolean removeIf(Predicate<? super T> aFilter) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final void replaceAll(UnaryOperator<T> aOperator) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final void sort(java.util.Comparator<? super T> aComparator) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final void clear() { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public final void modifyAtomically(Consumer<List<T>> aChange) { throw notWritable(); }

    private static UnsupportedOperationException notWritable() {
        return new UnsupportedOperationException("Read-only bounded list");
    }
}
