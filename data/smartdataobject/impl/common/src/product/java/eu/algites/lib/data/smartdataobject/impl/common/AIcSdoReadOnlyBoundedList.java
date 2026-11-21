package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcReadOnlyBoundedList;
import eu.algites.lib.common.list.AIiBoundedList;
import java.util.function.Supplier;

/**
 * Read-only live bounded-list view that projects nested writable SDO elements
 * to their stable per-instance read-only proxies on every read. Its iteration,
 * sublists and bulk reads use the same safe projection without exposing the
 * original mutable list as a public member.
 *
 * @param <T> read-interface type of the elements
 */
public final class AIcSdoReadOnlyBoundedList<T> extends AIcReadOnlyBoundedList<T> {
    /**
     * Constructs a live read-only SDO collection projection.
     * @param aDelegate writable collection, with element types assignable to T
     * @throws NullPointerException if aDelegate is null
     */
    public AIcSdoReadOnlyBoundedList(AIiBoundedList<? extends T> aDelegate) {
        super(aDelegate);
    }

    /**
     * Wraps a field-backed source that may appear or be replaced after this
     * wrapper was created without mutating the source object on read.
     * @param aSupplier non-null supplier of the current bounded list
     */
    public AIcSdoReadOnlyBoundedList(Supplier<? extends AIiBoundedList<? extends T>> aSupplier) {
        super(aSupplier);
    }

    /** {@inheritDoc} */
    @SuppressWarnings("unchecked")
    @Override public T get(int aIndex) {
        return (T) AIcSmartDataObject.readOnlyValue(super.get(aIndex));
    }
}
